package com.goldovskyi.shopmate.server.service

import com.goldovskyi.shopmate.server.db.Coupons
import com.goldovskyi.shopmate.server.db.Offers
import com.goldovskyi.shopmate.server.db.Products
import com.goldovskyi.shopmate.server.db.Reviews
import com.goldovskyi.shopmate.server.db.Settings
import com.goldovskyi.shopmate.server.db.Stores
import com.goldovskyi.shopmate.server.db.dbQuery
import com.goldovskyi.shopmate.server.external.DjProduct
import com.goldovskyi.shopmate.server.external.DummyJsonClient
import com.goldovskyi.shopmate.server.external.NbuClient
import com.goldovskyi.shopmate.server.model.CouponDto
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.deleteAll
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.upsert
import org.slf4j.LoggerFactory
import kotlin.math.roundToLong

/** Магазини-партнери. Реальні API магазинів потребують партнерських угод, тому магазини демонстраційні. */
val STORES = listOf(
    Triple(1L, "МегаМаркет", 4.6),
    Triple(2L, "ТехноДім", 4.4),
    Triple(3L, "Shopik", 4.2),
    Triple(4L, "Bazar UA", 4.0),
)

/** Категорія DummyJSON -> категорія додатку. Транспорт пропускаємо. */
fun mapCategory(source: String): String? = when (source) {
    "smartphones", "laptops", "tablets", "mobile-accessories" -> "ELECTRONICS"
    "furniture", "home-decoration", "kitchen-accessories" -> "HOME"
    "beauty", "fragrances", "skin-care" -> "BEAUTY"
    "sports-accessories" -> "SPORTS"
    "groceries" -> "GROCERIES"
    "vehicle", "motorcycle" -> null
    else -> if (source.startsWith("mens-") || source.startsWith("womens-") || source in setOf("tops", "sunglasses")) "FASHION" else null
}

/** Пропозиція магазину, розрахована для товару. */
data class GeneratedOffer(val id: Long, val storeId: Long, val price: Double, val oldPrice: Double?, val inStock: Boolean, val deliveryDays: Int)

/** Ціна в гривнях, округлена «по-магазинному»: 1234.56 -> 1239. */
fun shopPrice(uah: Double): Double = if (uah < 20) uah.roundToLong().toDouble() else ((uah / 10).roundToLong() * 10 - 1).toDouble()

/**
 * Пропозиції магазинів для товару. Ціна кожного магазину відхиляється від базової на −6…+6 %,
 * частина магазинів дає знижку DummyJSON, частини товару немає в наявності. Розрахунок детермінований:
 * той самий товар завжди має ті самі пропозиції, змінюються лише гривневі ціни разом з курсом.
 */
fun generateOffers(productId: Long, priceUsd: Double, discountPercent: Double, stock: Int, usdRate: Double): List<GeneratedOffer> =
    STORES.mapNotNull { (storeId, _, _) ->
        if ((productId + storeId) % 4 == 3L) return@mapNotNull null // не кожен магазин продає кожен товар
        val k = 0.94 + ((productId * 31 + storeId * 17) % 13) / 100.0
        val base = priceUsd * usdRate * k
        val discounted = (productId * 7 + storeId) % 3 == 0L && discountPercent >= 1
        val price = shopPrice(if (discounted) base * (1 - discountPercent / 100) else base)
        GeneratedOffer(
            id = productId * 10 + storeId,
            storeId = storeId,
            price = price,
            oldPrice = if (discounted) shopPrice(base) else null,
            inStock = stock > 0 && (productId * 7 + storeId * 3) % 9 != 0L,
            deliveryDays = 1 + ((productId + storeId * 2) % 5).toInt(),
        )
    }

class CatalogService(private val dummyJson: DummyJsonClient, private val nbu: NbuClient) {
    private val log = LoggerFactory.getLogger("Catalog")
    private val json = Json

    /** Довідники, які не залежать від імпорту: магазини і купони. */
    suspend fun seedReferenceData() = dbQuery {
        STORES.forEach { (id, name, rating) ->
            Stores.upsert { it[Stores.id] = id; it[Stores.name] = name; it[Stores.rating] = rating }
        }
        listOf(
            CouponDto("WELCOME10", "−10% на перше замовлення", discountPercent = 10, minOrder = 500.0, validUntil = "31.12.2026"),
            CouponDto("SAVE200", "−200 ₴ при замовленні від 2000 ₴", discountAmount = 200.0, minOrder = 2000.0, validUntil = "15.01.2027"),
            CouponDto("SPORT15", "−15% на замовлення від 1000 ₴", discountPercent = 15, minOrder = 1000.0, validUntil = "28.02.2027"),
        ).forEach { c ->
            Coupons.upsert {
                it[code] = c.code; it[title] = c.title
                it[discountPercent] = c.discountPercent; it[discountAmount] = c.discountAmount
                it[minOrder] = c.minOrder; it[validUntil] = c.validUntil
            }
        }
    }

    suspend fun productCount(): Long = dbQuery { Products.selectAll().count() }

    /** Курс долара НБУ. Якщо сервіс недоступний — останній збережений або запасний курс. */
    private suspend fun loadRate(): Double = try {
        val r = nbu.usdRate()
        dbQuery {
            Settings.upsert { it[key] = "usd_rate"; it[value] = r.rate.toString() }
            Settings.upsert { it[key] = "usd_rate_date"; it[value] = r.exchangedate }
        }
        log.info("Курс НБУ на {}: 1 USD = {} UAH", r.exchangedate, r.rate)
        r.rate
    } catch (e: Exception) {
        val saved = dbQuery { Settings.selectAll().firstOrNull { it[Settings.key] == "usd_rate" }?.get(Settings.value)?.toDouble() }
        log.warn("НБУ недоступний ({}), використано курс {}", e.message, saved ?: FALLBACK_RATE)
        saved ?: FALLBACK_RATE
    }

    /** Повний імпорт каталогу з DummyJSON. */
    suspend fun importCatalog(): Int {
        val rate = loadRate()
        val products = dummyJson.allProducts().filter { mapCategory(it.category) != null }
        dbQuery {
            Reviews.deleteAll(); Offers.deleteAll(); Products.deleteAll()
            products.forEach { p -> insertProduct(p, rate) }
            Settings.upsert { it[key] = "imported_at"; it[value] = java.time.LocalDateTime.now().withNano(0).toString() }
        }
        log.info("Імпортовано {} товарів з DummyJSON", products.size)
        return products.size
    }

    private fun insertProduct(p: DjProduct, rate: Double) {
        val specs = buildMap {
            p.brand?.let { put("Бренд", it) }
            p.sku?.let { put("Артикул", it) }
            p.weight?.let { put("Вага", "$it кг") }
            p.dimensions?.let { put("Розміри", "${it.width} × ${it.height} × ${it.depth} см") }
            p.warrantyInformation?.let { put("Гарантія", it) }
            p.shippingInformation?.let { put("Відправлення", it) }
        }
        Products.insert {
            it[id] = p.id; it[title] = p.title.take(200); it[brand] = (p.brand ?: "Без бренду").take(100)
            it[category] = mapCategory(p.category)!!; it[sourceCategory] = p.category
            it[description] = p.description; it[rating] = p.rating
            it[imageUrl] = p.thumbnail ?: p.images.firstOrNull()
            it[barcode] = p.meta?.barcode; it[this.specs] = json.encodeToString(specs)
            it[priceUsd] = p.price; it[discountPercent] = p.discountPercentage; it[stock] = p.stock
            it[updatedAt] = System.currentTimeMillis()
        }
        insertOffers(p.id, p.price, p.discountPercentage, p.stock, rate)
        p.reviews.forEach { r ->
            Reviews.insert {
                it[productId] = p.id; it[author] = r.reviewerName; it[rating] = r.rating
                it[text] = r.comment; it[date] = r.date.take(10)
            }
        }
    }

    private fun insertOffers(productId: Long, priceUsd: Double, discount: Double, stock: Int, rate: Double) {
        generateOffers(productId, priceUsd, discount, stock, rate).forEach { o ->
            Offers.insert {
                it[id] = o.id; it[this.productId] = productId; it[storeId] = o.storeId
                it[price] = o.price; it[oldPrice] = o.oldPrice; it[inStock] = o.inStock; it[deliveryDays] = o.deliveryDays
            }
        }
    }

    /**
     * Оновлення цін за новим курсом НБУ без повторного імпорту.
     * Запускається за розкладом, тож додаток при наступній синхронізації отримує актуальні ціни.
     */
    suspend fun refreshPrices(): Double {
        val rate = loadRate()
        dbQuery {
            val rows = Products.selectAll().toList()
            Offers.deleteAll()
            rows.forEach { p ->
                insertOffers(p[Products.id], p[Products.priceUsd], p[Products.discountPercent], p[Products.stock], rate)
            }
        }
        log.info("Ціни перераховано за курсом {}", rate)
        return rate
    }

    companion object {
        const val FALLBACK_RATE = 41.5
    }
}
