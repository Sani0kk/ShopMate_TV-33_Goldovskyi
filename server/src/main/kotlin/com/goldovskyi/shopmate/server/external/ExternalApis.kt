package com.goldovskyi.shopmate.server.external

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * Сторонні сервіси (розділ 7):
 *  - DummyJSON — відкритий API тестового інтернет-магазину: товари, ціни в доларах, відгуки, фото, штрих-коди;
 *  - API Національного банку України — офіційний курс долара для перерахунку цін у гривні.
 */

fun externalHttpClient() = HttpClient(CIO) {
    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(HttpTimeout) { requestTimeoutMillis = 30_000 }
}

@Serializable
data class DjDimensions(val width: Double = 0.0, val height: Double = 0.0, val depth: Double = 0.0)

@Serializable
data class DjReview(val rating: Int, val comment: String, val date: String, val reviewerName: String)

@Serializable
data class DjMeta(val barcode: String? = null)

@Serializable
data class DjProduct(
    val id: Long,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
    val discountPercentage: Double = 0.0,
    val rating: Double = 0.0,
    val stock: Int = 0,
    val brand: String? = null,
    val sku: String? = null,
    val weight: Double? = null,
    val dimensions: DjDimensions? = null,
    val warrantyInformation: String? = null,
    val shippingInformation: String? = null,
    val reviews: List<DjReview> = emptyList(),
    val meta: DjMeta? = null,
    val thumbnail: String? = null,
    val images: List<String> = emptyList(),
)

@Serializable
data class DjProductsPage(val products: List<DjProduct>, val total: Int, val skip: Int, val limit: Int)

class DummyJsonClient(private val http: HttpClient, private val baseUrl: String) {
    /** Усі товари одним запитом (limit=0 у DummyJSON означає «без обмеження»). */
    suspend fun allProducts(): List<DjProduct> =
        http.get("$baseUrl/products") { parameter("limit", 0) }.body<DjProductsPage>().products
}

@Serializable
data class NbuRate(val cc: String, val rate: Double, val exchangedate: String)

class NbuClient(private val http: HttpClient, private val baseUrl: String) {
    /** Офіційний курс гривні до долара США на сьогодні. */
    suspend fun usdRate(): NbuRate =
        http.get(baseUrl) {
            parameter("valcode", "USD")
            parameter("json", "")
        }.body<List<NbuRate>>().first()
}
