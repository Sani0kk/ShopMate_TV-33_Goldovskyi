package com.goldovskyi.shopmate.server

import com.goldovskyi.shopmate.server.external.DummyJsonClient
import com.goldovskyi.shopmate.server.external.NbuClient
import com.goldovskyi.shopmate.server.model.AuthResponse
import com.goldovskyi.shopmate.server.model.ErrorDto
import com.goldovskyi.shopmate.server.model.OrderDto
import com.goldovskyi.shopmate.server.model.OrderItemRequest
import com.goldovskyi.shopmate.server.model.OrderRequest
import com.goldovskyi.shopmate.server.model.ProductDetailsDto
import com.goldovskyi.shopmate.server.model.ProductDto
import com.goldovskyi.shopmate.server.model.RegisterRequest
import com.goldovskyi.shopmate.server.model.LoginRequest
import com.goldovskyi.shopmate.server.service.CatalogService
import com.goldovskyi.shopmate.server.service.generateOffers
import com.goldovskyi.shopmate.server.service.mapCategory
import com.goldovskyi.shopmate.server.service.shopPrice
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Тести сервера: модуль Ktor у пам'яті, база H2 замість PostgreSQL, сторонні API підмінено. */
class ApiTest {

    /** Відповіді DummyJSON і НБУ, які віддає підмінений HTTP-клієнт. */
    private val fakeApis = HttpClient(MockEngine { req ->
        val body = when {
            req.url.host == "bank.test" -> """[{"r030":840,"txt":"Долар США","rate":40.0,"cc":"USD","exchangedate":"14.12.2026"}]"""
            else -> """{"products":[
              {"id":1,"title":"Test Phone","description":"Phone","category":"smartphones","price":100.0,"discountPercentage":10.0,
               "rating":4.5,"stock":5,"brand":"Acme","sku":"SKU-1","meta":{"barcode":"1234567890123"},
               "reviews":[{"rating":5,"comment":"Great","date":"2025-04-30T09:41:02.053Z","reviewerName":"Ann"}],
               "thumbnail":"https://cdn.test/1.webp"},
              {"id":2,"title":"Test Chair","description":"Chair","category":"furniture","price":50.0,"rating":4.0,"stock":0,"brand":"Home"},
              {"id":3,"title":"Test Car","description":"Car","category":"vehicle","price":9000.0}
            ],"total":3,"skip":0,"limit":0}"""
        }
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
    }) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    private fun ApplicationTestBuilder.setup(dbName: String) {
        environment {
            config = MapApplicationConfig(
                "db.url" to "jdbc:h2:mem:$dbName;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "db.user" to "sa", "db.password" to "",
                "catalog.importOnStart" to "false",
                "catalog.dummyJsonUrl" to "https://dummy.test", "catalog.nbuUrl" to "https://bank.test/rates",
            )
        }
        application { module() }
    }

    private fun ApplicationTestBuilder.jsonClient() = createClient { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }

    private fun importFake() = runBlocking {
        CatalogService(DummyJsonClient(fakeApis, "https://dummy.test"), NbuClient(fakeApis, "https://bank.test/rates")).importCatalog()
    }

    @Test
    /** Категорії DummyJSON зводяться до категорій додатку. */
    fun categoryMapping() {
        assertEquals("ELECTRONICS", mapCategory("smartphones"))
        assertEquals("FASHION", mapCategory("womens-dresses"))
        assertNull(mapCategory("vehicle"))
    }

    @Test
    /** Ціни округлюються до дев'ятки, а пропозиції стабільні. */
    fun offerGeneration() {
        assertEquals(1239.0, shopPrice(1236.4))
        val a = generateOffers(7, 100.0, 10.0, 5, 40.0)
        val b = generateOffers(7, 100.0, 10.0, 5, 40.0)
        assertEquals(a, b)
        assertTrue(a.size in 2..4)
        assertTrue(a.all { it.price in 3500.0..4500.0 })
    }

    @Test
    /** Імпорт каталогу й отримання товарів через API. */
    fun catalogImportAndRead() = testApplication {
        setup("catalog")
        startApplication()
        assertEquals(2, importFake()) // машина відфільтрована
        val client = jsonClient()
        val list = client.get("/api/products").body<List<ProductDto>>()
        assertEquals(2, list.size)
        val phone = list.first { it.id == 1L }
        assertEquals("ELECTRONICS", phone.category)
        assertTrue(phone.offers.isNotEmpty())
        val details = client.get("/api/products/1").body<ProductDetailsDto>()
        assertEquals("Ann", details.reviews.single().author)
        assertEquals(1L, client.get("/api/products/barcode/1234567890123").body<ProductDto>().id)
        assertEquals(HttpStatusCode.NotFound, client.get("/api/products/999").status)
    }

    @Test
    /** Реєстрація, вхід і замовлення з купоном. */
    fun authAndOrder() = testApplication {
        setup("orders")
        startApplication()
        importFake()
        val client = jsonClient()

        val reg = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json); setBody(RegisterRequest("Олександр", "o@test.ua", "secret1"))
        }
        assertEquals(HttpStatusCode.Created, reg.status)
        val dup = client.post("/api/auth/register") {
            contentType(ContentType.Application.Json); setBody(RegisterRequest("Інший", "O@test.ua", "secret1"))
        }
        assertEquals(HttpStatusCode.Conflict, dup.status)
        val bad = client.post("/api/auth/login") { contentType(ContentType.Application.Json); setBody(LoginRequest("o@test.ua", "wrong")) }
        assertEquals(HttpStatusCode.Unauthorized, bad.status)
        val token = client.post("/api/auth/login") { contentType(ContentType.Application.Json); setBody(LoginRequest("o@test.ua", "secret1")) }
            .body<AuthResponse>().token

        // без токена замовлення не приймається
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/orders").status)

        val offer = client.get("/api/products/1").body<ProductDetailsDto>().product.offers.first { it.inStock }
        val created = client.post("/api/orders") {
            bearerAuth(token); contentType(ContentType.Application.Json)
            setBody(OrderRequest(listOf(OrderItemRequest(offer.id, 2)), "NOVA_POSHTA", "CARD", "Київ, відділення 1", "WELCOME10"))
        }
        assertEquals(HttpStatusCode.Created, created.status)
        val order = created.body<OrderDto>()
        assertEquals(offer.price * 2, order.subtotal, 0.01)
        assertEquals(order.subtotal * 0.1, order.discount, 0.01)
        assertEquals(70.0, order.deliveryPrice)
        assertEquals("PAID", order.status)

        // Зразки відповідей для контрактного тесту клієнта Android
        java.io.File("build/contract").apply { mkdirs() }.let { dir ->
            dir.resolve("products.json").writeText(client.get("/api/products").bodyAsText())
            dir.resolve("product1.json").writeText(client.get("/api/products/1").bodyAsText())
            dir.resolve("coupons.json").writeText(client.get("/api/coupons").bodyAsText())
            dir.resolve("orders.json").writeText(client.get("/api/orders") { bearerAuth(token) }.bodyAsText())
        }
        val history = client.get("/api/orders") { bearerAuth(token) }.body<List<OrderDto>>()
        assertEquals(order.id, history.single().id)

        // товару без залишку не можна замовити
        val chairOffer = client.get("/api/products/2").body<ProductDetailsDto>().product.offers.first()
        val noStock = client.post("/api/orders") {
            bearerAuth(token); contentType(ContentType.Application.Json)
            setBody(OrderRequest(listOf(OrderItemRequest(chairOffer.id, 1)), "PICKUP", "CARD", ""))
        }
        assertEquals(HttpStatusCode.Conflict, noStock.status)
        assertNotNull(noStock.body<ErrorDto>().error)
    }
}
