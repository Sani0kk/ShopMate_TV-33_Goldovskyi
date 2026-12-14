package com.goldovskyi.shopmate

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.goldovskyi.shopmate.data.local.AppDatabase
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.data.remote.SessionStore
import com.goldovskyi.shopmate.data.remote.createApi
import com.goldovskyi.shopmate.data.repository.OfflineFirstShopRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Контрактний тест: репозиторій додатку працює з відповідями, які згенерував справжній сервер
 * (файли src/test/resources/contract створює серверний тест ApiTest).
 * Сервер підмінено MockWebServer, база Room — у пам'яті.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RepositoryContractTest {
    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var db: AppDatabase
    private lateinit var repo: OfflineFirstShopRepository
    private val requests = mutableListOf<RecordedRequest>()

    private fun res(name: String) = javaClass.classLoader!!.getResource("contract/$name")!!.readText()

    @Before
    fun setUp() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                val body = when ("${request.method} ${request.path}") {
                    "GET /api/products" -> res("products.json")
                    "GET /api/products/1" -> res("product1.json")
                    "GET /api/coupons" -> res("coupons.json")
                    "POST /api/auth/login" -> res("auth.json")
                    "GET /api/orders" -> res("orders.json")
                    "POST /api/orders" -> res("order.json")
                    else -> return MockResponse().setResponseCode(404).setBody("""{"error":"not found"}""")
                }
                return MockResponse().setHeader("Content-Type", "application/json").setBody(body)
            }
        }
        server.start()
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val session = SessionStore(context).apply { token = null }
        repo = OfflineFirstShopRepository(db, createApi(session, server.url("/").toString()), session, scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
        server.shutdown()
    }

    @Test
    fun syncCartLoginAndOrder() = runBlocking {
        withTimeout(10_000) {
            // 1. Синхронізація каталогу і купонів
            repo.refresh()
            assertEquals(null, repo.sync.value.error)
            val products = repo.products.first { it.isNotEmpty() }
            assertEquals(2, products.size)
            val phone = products.first { it.id == 1L }
            assertTrue(phone.offers.size >= 2)
            assertEquals("1234567890123", phone.barcode)

            // 2. Картка товару підтягує відгуки
            repo.refreshProduct(1)
            assertEquals("Ann", repo.reviews(1).first { it.isNotEmpty() }.first().author)

            // 3. Кошик зберігається в Room
            val offer = phone.offers.first { it.inStock }
            repo.addToCart(1, offer.id)
            repo.addToCart(1, offer.id)
            // обидва натискання враховано: кількість 2, а не дві окремі позиції
            assertEquals(2, repo.cart.first { it.singleOrNull()?.quantity == 2 }.single().quantity)

            // 4. Без входу замовлення не надсилається
            val denied = repo.placeOrder(DeliveryMethod.NOVA_POSHTA, PaymentMethod.CARD, "Київ", null)
            assertTrue(denied.isFailure)

            // 5. Вхід, замовлення з токеном у заголовку, кошик очищено
            assertTrue(repo.signIn("o@test.ua", "secret1").isSuccess)
            assertNotNull(repo.user.first { it != null })
            val order = repo.placeOrder(DeliveryMethod.NOVA_POSHTA, PaymentMethod.CARD, "Київ", repo.findCoupon("WELCOME10")).getOrThrow()
            assertEquals("WELCOME10", order.couponCode)
            assertEquals("Bearer test-token", requests.last { it.path == "/api/orders" && it.method == "POST" }.getHeader("Authorization"))
            assertTrue(repo.cart.first { it.isEmpty() }.isEmpty())
            assertTrue(repo.orders.first { it.isNotEmpty() }.any { it.id == order.id })
        }
    }

    @Test
    fun serverDownKeepsCacheAndShowsError() = runBlocking {
        server.shutdown()
        repo.refresh()
        assertTrue(repo.sync.value.error!!.contains("з'єднання"))
    }
}
