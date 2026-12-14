package com.goldovskyi.shopmate.data.remote

import android.content.Context
import com.goldovskyi.shopmate.BuildConfig
import com.goldovskyi.shopmate.data.local.entity.CouponEntity
import com.goldovskyi.shopmate.data.local.entity.OfferEntity
import com.goldovskyi.shopmate.data.local.entity.OrderEntity
import com.goldovskyi.shopmate.data.local.entity.OrderItemEntity
import com.goldovskyi.shopmate.data.local.entity.ProductEntity
import com.goldovskyi.shopmate.data.local.entity.ReviewEntity
import com.goldovskyi.shopmate.data.local.entity.StoreEntity
import com.goldovskyi.shopmate.data.local.entity.UserEntity
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.OrderStatus
import com.goldovskyi.shopmate.data.model.PaymentMethod
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import java.io.IOException
import java.util.concurrent.TimeUnit

/*
 * Мережевий шар (розділ 5): Retrofit-клієнт REST API сервера ShopMate.
 * DTO мають ті самі поля, що й на сервері (server/.../model/Dto.kt).
 */

/** Адреса сервера задається в app/build.gradle.kts (за замовчуванням 10.0.2.2 — комп'ютер з емулятором). */
val BASE_URL: String = BuildConfig.SERVER_URL

@Serializable
data class OfferDto(
    val id: Long, val productId: Long, val storeId: Long, val storeName: String, val storeRating: Double,
    val price: Double, val oldPrice: Double? = null, val inStock: Boolean, val deliveryDays: Int,
)

@Serializable
data class ProductDto(
    val id: Long, val title: String, val brand: String, val category: String, val description: String,
    val rating: Double, val reviewsCount: Int, val imageUrl: String? = null, val barcode: String? = null,
    val specs: Map<String, String> = emptyMap(), val offers: List<OfferDto> = emptyList(),
)

@Serializable
data class ReviewDto(val id: Long, val productId: Long, val author: String, val rating: Int, val text: String, val date: String)

@Serializable
data class NewReviewRequest(val rating: Int, val text: String)

@Serializable
data class ProductDetailsDto(val product: ProductDto, val reviews: List<ReviewDto>)

@Serializable
data class CouponDto(
    val code: String, val title: String, val discountPercent: Int? = null, val discountAmount: Double? = null,
    val minOrder: Double, val validUntil: String,
)

@Serializable
data class UserDto(val id: Long, val name: String, val email: String, val phone: String, val address: String)

@Serializable
data class RegisterRequest(val name: String, val email: String, val password: String)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class OrderItemRequest(val offerId: Long, val quantity: Int)

@Serializable
data class OrderRequest(val items: List<OrderItemRequest>, val delivery: String, val payment: String, val address: String, val couponCode: String? = null)

@Serializable
data class OrderItemDto(val productId: Long, val productTitle: String, val storeName: String, val price: Double, val quantity: Int)

@Serializable
data class OrderDto(
    val id: Long, val date: String, val items: List<OrderItemDto>, val subtotal: Double, val discount: Double,
    val deliveryPrice: Double, val status: String, val delivery: String, val payment: String, val address: String,
    val couponCode: String? = null,
)

@Serializable
data class ErrorDto(val error: String)

/** Опис REST API для Retrofit: кожен метод — один HTTP-запит. */
interface ShopApi {
    @GET("api/products") suspend fun products(): List<ProductDto>
    @GET("api/products/{id}") suspend fun product(@Path("id") id: Long): ProductDetailsDto
    @GET("api/products/barcode/{code}") suspend fun byBarcode(@Path("code") code: String): ProductDto
    @POST("api/products/{id}/reviews") suspend fun addReview(@Path("id") id: Long, @Body body: NewReviewRequest): ReviewDto
    @GET("api/coupons") suspend fun coupons(): List<CouponDto>
    @POST("api/auth/register") suspend fun register(@Body body: RegisterRequest): AuthResponse
    @POST("api/auth/login") suspend fun login(@Body body: LoginRequest): AuthResponse
    @GET("api/orders") suspend fun orders(): List<OrderDto>
    @POST("api/orders") suspend fun placeOrder(@Body body: OrderRequest): OrderDto
}

/** Токен входу зберігається в SharedPreferences і додається до кожного запиту. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit().apply { if (value == null) remove("token") else putString("token", value) }.apply()
}

val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

fun createApi(session: SessionStore, baseUrl: String = BASE_URL): ShopApi {
    val auth = Interceptor { chain ->
        val token = session.token
        val request = if (token == null) chain.request()
        else chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        chain.proceed(request)
    }
    val client = OkHttpClient.Builder()
        .addInterceptor(auth)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    return Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ShopApi::class.java)
}

/** Зрозуміле повідомлення про помилку мережі чи сервера. */
fun Throwable.userMessage(): String = when (this) {
    is HttpException -> response()?.errorBody()?.string()
        ?.let { runCatching { json.decodeFromString<ErrorDto>(it).error }.getOrNull() }
        ?: "Помилка сервера (${code()})"
    is IOException -> "Немає з'єднання з сервером. Перевірте, що сервер запущено"
    else -> message ?: "Невідома помилка"
}

/* ---------- Перетворення DTO -> сутності Room ---------- */

fun ProductDto.toEntity() = ProductEntity(
    id = id, title = title, brand = brand,
    category = runCatching { Category.valueOf(category) }.getOrDefault(Category.HOME),
    description = description, rating = rating, reviewsCount = reviewsCount,
    specs = specs, imageUrl = imageUrl, barcode = barcode,
)

fun OfferDto.toEntity() = OfferEntity(id, productId, storeId, price, oldPrice, inStock, deliveryDays)
fun OfferDto.storeEntity() = StoreEntity(storeId, storeName, storeRating)
fun ReviewDto.toEntity() = ReviewEntity(id, productId, author, rating, text, date)
fun CouponDto.toEntity() = CouponEntity(code, title, discountPercent, discountAmount, minOrder, validUntil)
fun UserDto.toEntity() = UserEntity(id, name, email, phone, address)

fun OrderDto.toEntity() = OrderEntity(
    id = id, date = date, subtotal = subtotal, discount = discount, deliveryPrice = deliveryPrice,
    status = runCatching { OrderStatus.valueOf(status) }.getOrDefault(OrderStatus.NEW),
    delivery = runCatching { DeliveryMethod.valueOf(delivery) }.getOrDefault(DeliveryMethod.NOVA_POSHTA),
    payment = runCatching { PaymentMethod.valueOf(payment) }.getOrDefault(PaymentMethod.CARD),
    address = address, couponCode = couponCode,
)

fun OrderDto.itemEntities() = items.map { OrderItemEntity(orderId = id, productId = it.productId, productTitle = it.productTitle, storeName = it.storeName, price = it.price, quantity = it.quantity) }
