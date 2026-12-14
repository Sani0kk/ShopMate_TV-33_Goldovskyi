package com.goldovskyi.shopmate.server.repository

import com.goldovskyi.shopmate.server.db.Coupons
import com.goldovskyi.shopmate.server.db.Offers
import com.goldovskyi.shopmate.server.db.OrderItems
import com.goldovskyi.shopmate.server.db.Orders
import com.goldovskyi.shopmate.server.db.Products
import com.goldovskyi.shopmate.server.db.Reviews
import com.goldovskyi.shopmate.server.db.Settings
import com.goldovskyi.shopmate.server.db.Stores
import com.goldovskyi.shopmate.server.db.Users
import com.goldovskyi.shopmate.server.db.dbQuery
import com.goldovskyi.shopmate.server.model.CouponDto
import com.goldovskyi.shopmate.server.model.OfferDto
import com.goldovskyi.shopmate.server.model.OrderDto
import com.goldovskyi.shopmate.server.model.OrderItemDto
import com.goldovskyi.shopmate.server.model.ProductDetailsDto
import com.goldovskyi.shopmate.server.model.ProductDto
import com.goldovskyi.shopmate.server.model.ReviewDto
import com.goldovskyi.shopmate.server.model.StatusDto
import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.JoinType
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.SqlExpressionBuilder.like
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.andWhere
import org.jetbrains.exposed.sql.count
import org.jetbrains.exposed.sql.update
import com.goldovskyi.shopmate.server.service.ApiException
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.lowerCase
import org.jetbrains.exposed.sql.or
import org.jetbrains.exposed.sql.selectAll

/** Дата для клієнта у звичному форматі: 2026-12-14 -> 14.12.2026. */
fun uaDate(iso: String): String = if (Regex("""\d{4}-\d{2}-\d{2}""").matches(iso)) iso.split("-").reversed().joinToString(".") else iso

/** Доступ до каталогу: товари з пропозиціями магазинів і відгуки. */
class ProductRepository {
    private val json = Json

    private fun offerOf(row: ResultRow) = OfferDto(
        id = row[Offers.id], productId = row[Offers.productId], storeId = row[Offers.storeId],
        storeName = row[Stores.name], storeRating = row[Stores.rating],
        price = row[Offers.price], oldPrice = row[Offers.oldPrice],
        inStock = row[Offers.inStock], deliveryDays = row[Offers.deliveryDays],
    )

    private fun productOf(row: ResultRow, offers: List<OfferDto>, reviewsCount: Int) = ProductDto(
        id = row[Products.id], title = row[Products.title], brand = row[Products.brand],
        category = row[Products.category], description = row[Products.description],
        rating = row[Products.rating], reviewsCount = reviewsCount,
        imageUrl = row[Products.imageUrl], barcode = row[Products.barcode],
        specs = json.decodeFromString(row[Products.specs]), offers = offers,
    )

    /** Список товарів з фільтрами. Пропозиції й кількість відгуків вибираються двома запитами на всю сторінку, а не по одному на товар. */
    suspend fun list(query: String?, category: String?, limit: Int, offset: Long): List<ProductDto> = dbQuery {
        val rows = Products.selectAll().apply {
            if (!category.isNullOrBlank()) andWhere { Products.category eq category }
            if (!query.isNullOrBlank()) {
                val q = "%${query.lowercase()}%"
                andWhere { (Products.title.lowerCase() like q) or (Products.brand.lowerCase() like q) }
            }
        }.orderBy(Products.id to SortOrder.ASC).limit(limit).offset(offset).toList()
        val ids = rows.map { it[Products.id] }
        val offers = offersFor(ids)
        val counts = reviewCounts(ids)
        rows.map { productOf(it, offers[it[Products.id]].orEmpty(), counts[it[Products.id]] ?: 0) }
    }

    private fun offersFor(ids: List<Long>): Map<Long, List<OfferDto>> =
        if (ids.isEmpty()) emptyMap()
        else (Offers.join(Stores, JoinType.INNER, Offers.storeId, Stores.id))
            .selectAll().where { Offers.productId inList ids }
            .map(::offerOf).groupBy { it.productId }

    private fun reviewCounts(ids: List<Long>): Map<Long, Int> {
        if (ids.isEmpty()) return emptyMap()
        val cnt = Reviews.id.count()
        return Reviews.select(Reviews.productId, cnt).where { Reviews.productId inList ids }
            .groupBy(Reviews.productId).associate { it[Reviews.productId] to it[cnt].toInt() }
    }

    suspend fun details(id: Long): ProductDetailsDto? = dbQuery {
        val row = Products.selectAll().where { Products.id eq id }.singleOrNull() ?: return@dbQuery null
        val reviews = Reviews.selectAll().where { Reviews.productId eq id }
            .orderBy(Reviews.date to SortOrder.DESC).map(::reviewOf)
        ProductDetailsDto(productOf(row, offersFor(listOf(id))[id].orEmpty(), reviews.size), reviews)
    }

    suspend fun byBarcode(code: String): ProductDto? = dbQuery {
        val row = Products.selectAll().where { Products.barcode eq code }.singleOrNull() ?: return@dbQuery null
        val id = row[Products.id]
        productOf(row, offersFor(listOf(id))[id].orEmpty(), reviewCounts(listOf(id))[id] ?: 0)
    }

    suspend fun exists(id: Long): Boolean = dbQuery { Products.selectAll().where { Products.id eq id }.any() }

    suspend fun addReview(productId: Long, userId: Long, author: String, rating: Int, text: String): ReviewDto = dbQuery {
        val date = java.time.LocalDate.now().toString()
        val id = Reviews.insert {
            it[Reviews.productId] = productId; it[Reviews.userId] = userId; it[Reviews.author] = author
            it[Reviews.rating] = rating; it[Reviews.text] = text; it[Reviews.date] = date
        }[Reviews.id]
        ReviewDto(id, productId, author, rating, text, uaDate(date))
    }

    private fun reviewOf(r: ResultRow) = ReviewDto(r[Reviews.id], r[Reviews.productId], r[Reviews.author], r[Reviews.rating], r[Reviews.text], uaDate(r[Reviews.date]))

    suspend fun categories(): Map<String, Long> = dbQuery {
        val cnt = Products.id.count()
        Products.select(Products.category, cnt).groupBy(Products.category).associate { it[Products.category] to it[cnt] }
    }
}

class CouponRepository {
    suspend fun all(): List<CouponDto> = dbQuery { Coupons.selectAll().map(::couponOf) }

    suspend fun find(code: String): CouponDto? = dbQuery {
        Coupons.selectAll().where { Coupons.code eq code.trim().uppercase() }.singleOrNull()?.let(::couponOf)
    }

    private fun couponOf(r: ResultRow) = CouponDto(
        r[Coupons.code], r[Coupons.title], r[Coupons.discountPercent], r[Coupons.discountAmount], r[Coupons.minOrder], r[Coupons.validUntil],
    )
}

/** Позиції замовлення з цінами, взятими з бази на момент покупки. */
data class PricedItem(val offerId: Long, val productId: Long, val title: String, val storeName: String, val price: Double, val inStock: Boolean, val quantity: Int)

class OrderRepository {
    suspend fun priceItems(items: Map<Long, Int>): List<PricedItem> = dbQuery {
        Offers.join(Stores, JoinType.INNER, Offers.storeId, Stores.id)
            .join(Products, JoinType.INNER, Offers.productId, Products.id)
            .selectAll().where { Offers.id inList items.keys }
            .map {
                PricedItem(
                    it[Offers.id], it[Products.id], it[Products.title], it[Stores.name],
                    it[Offers.price], it[Offers.inStock], items.getValue(it[Offers.id]),
                )
            }
    }

    /**
     * Створення замовлення однією транзакцією: списання залишку і запис замовлення
     * або виконуються разом, або (якщо товару не вистачає) не виконуються зовсім.
     */
    suspend fun create(userId: Long, items: List<PricedItem>, subtotal: Double, discount: Double, deliveryPrice: Double, status: String, delivery: String, payment: String, address: String, coupon: String?): Long = dbQuery {
        reserveStock(items)
        val orderId = Orders.insert {
            it[Orders.userId] = userId; it[date] = java.time.LocalDate.now().toString()
            it[Orders.subtotal] = subtotal; it[Orders.discount] = discount; it[Orders.deliveryPrice] = deliveryPrice
            it[Orders.status] = status; it[Orders.delivery] = delivery; it[Orders.payment] = payment
            it[Orders.address] = address; it[couponCode] = coupon
        }[Orders.id]
        items.forEach { i ->
            OrderItems.insert {
                it[OrderItems.orderId] = orderId; it[offerId] = i.offerId; it[productId] = i.productId
                it[productTitle] = i.title.take(200); it[storeName] = i.storeName; it[price] = i.price; it[quantity] = i.quantity
            }
        }
        orderId
    }

    /**
     * Списує залишок товарів. Рядки товарів блокуються (SELECT ... FOR UPDATE),
     * тож два одночасні замовлення не продадуть останню одиницю двічі.
     * Коли залишок закінчується, усі пропозиції товару стають «немає в наявності».
     */
    private fun reserveStock(items: List<PricedItem>) {
        items.groupBy { it.productId }.forEach { (productId, list) ->
            val wanted = list.sumOf { it.quantity }
            val stock = Products.select(Products.stock).where { Products.id eq productId }.forUpdate()
                .single()[Products.stock]
            if (wanted > stock) {
                val title = list.first().title
                throw ApiException(409, if (stock == 0) "Товар «$title» закінчився" else "Товару «$title» залишилось лише $stock шт.")
            }
            Products.update({ Products.id eq productId }) { it[Products.stock] = stock - wanted }
            if (stock - wanted == 0) Offers.update({ Offers.productId eq productId }) { it[inStock] = false }
        }
    }

    suspend fun forUser(userId: Long): List<OrderDto> = dbQuery {
        val orders = Orders.selectAll().where { Orders.userId eq userId }.orderBy(Orders.id to SortOrder.DESC).toList()
        val items = OrderItems.selectAll().where { OrderItems.orderId inList orders.map { it[Orders.id] } }.groupBy { it[OrderItems.orderId] }
        orders.map { o ->
            OrderDto(
                id = o[Orders.id], date = uaDate(o[Orders.date]),
                items = items[o[Orders.id]].orEmpty().map {
                    OrderItemDto(it[OrderItems.productId], it[OrderItems.productTitle], it[OrderItems.storeName], it[OrderItems.price], it[OrderItems.quantity])
                },
                subtotal = o[Orders.subtotal], discount = o[Orders.discount], deliveryPrice = o[Orders.deliveryPrice],
                status = o[Orders.status], delivery = o[Orders.delivery], payment = o[Orders.payment],
                address = o[Orders.address], couponCode = o[Orders.couponCode],
            )
        }
    }
}

class StatusRepository {
    suspend fun status(): StatusDto = dbQuery {
        val settings = Settings.selectAll().associate { it[Settings.key] to it[Settings.value] }
        StatusDto(
            status = "ok",
            products = Products.selectAll().count(),
            offers = Offers.selectAll().count(),
            users = Users.selectAll().count(),
            usdRate = settings["usd_rate"]?.toDoubleOrNull(),
            importedAt = settings["imported_at"],
        )
    }
}
