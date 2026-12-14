package com.goldovskyi.shopmate.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.OrderStatus
import com.goldovskyi.shopmate.data.model.PaymentMethod

/**
 * Сутності Room: таблиці локальної бази даних на телефоні.
 * Каталог (товари, магазини, пропозиції, відгуки) кешується з сервера,
 * а кошик, обране й історія замовлень належать користувачу.
 */

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val brand: String,
    val category: Category,
    val description: String,
    val rating: Double,
    @ColumnInfo(name = "reviews_count") val reviewsCount: Int,
    /** Характеристики у форматі JSON-об'єкта, див. Converters. */
    val specs: Map<String, String>,
    @ColumnInfo(name = "image_url") val imageUrl: String?,
    val barcode: String? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stores")
data class StoreEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val rating: Double,
)

@Entity(
    tableName = "offers",
    foreignKeys = [
        ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = StoreEntity::class, parentColumns = ["id"], childColumns = ["store_id"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("product_id"), Index("store_id")],
)
data class OfferEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "store_id") val storeId: Long,
    val price: Double,
    @ColumnInfo(name = "old_price") val oldPrice: Double?,
    @ColumnInfo(name = "in_stock") val inStock: Boolean,
    @ColumnInfo(name = "delivery_days") val deliveryDays: Int,
)

@Entity(
    tableName = "reviews",
    foreignKeys = [ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("product_id")],
)
data class ReviewEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "product_id") val productId: Long,
    val author: String,
    val rating: Int,
    val text: String,
    val date: String,
)

@Entity(tableName = "coupons")
data class CouponEntity(
    @PrimaryKey val code: String,
    val title: String,
    @ColumnInfo(name = "discount_percent") val discountPercent: Int?,
    @ColumnInfo(name = "discount_amount") val discountAmount: Double?,
    @ColumnInfo(name = "min_order") val minOrder: Double,
    @ColumnInfo(name = "valid_until") val validUntil: String,
)

/** Позиція кошика: посилається на конкретну пропозицію магазину. */
@Entity(
    tableName = "cart_items",
    foreignKeys = [ForeignKey(entity = OfferEntity::class, parentColumns = ["id"], childColumns = ["offer_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["offer_id"], unique = true)],
)
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "offer_id") val offerId: Long,
    val quantity: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long = System.currentTimeMillis(),
)

/** Список бажань: ціна на момент додавання дозволяє показати, що товар подешевшав. */
@Entity(
    tableName = "wishlist",
    foreignKeys = [ForeignKey(entity = ProductEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.CASCADE)],
)
data class WishlistItemEntity(
    @PrimaryKey @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "price_when_added") val priceWhenAdded: Double,
    @ColumnInfo(name = "added_at") val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: Long,
    val date: String,
    val subtotal: Double,
    val discount: Double,
    @ColumnInfo(name = "delivery_price") val deliveryPrice: Double,
    val status: OrderStatus,
    val delivery: DeliveryMethod,
    val payment: PaymentMethod,
    val address: String,
    @ColumnInfo(name = "coupon_code") val couponCode: String?,
)

/** Позиція замовлення копіює назву й ціну, щоб історія не змінювалась разом з каталогом. */
@Entity(
    tableName = "order_items",
    foreignKeys = [ForeignKey(entity = OrderEntity::class, parentColumns = ["id"], childColumns = ["order_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("order_id")],
)
data class OrderItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "order_id") val orderId: Long,
    @ColumnInfo(name = "product_id") val productId: Long,
    @ColumnInfo(name = "product_title") val productTitle: String,
    @ColumnInfo(name = "store_name") val storeName: String,
    val price: Double,
    val quantity: Int,
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
)

/* ---------- Зв'язки для вибірок з кількох таблиць ---------- */

data class OfferWithStore(
    @Embedded val offer: OfferEntity,
    @Relation(parentColumn = "store_id", entityColumn = "id") val store: StoreEntity,
)

data class ProductWithOffers(
    @Embedded val product: ProductEntity,
    @Relation(entity = OfferEntity::class, parentColumn = "id", entityColumn = "product_id")
    val offers: List<OfferWithStore>,
)

data class OrderWithItems(
    @Embedded val order: OrderEntity,
    @Relation(parentColumn = "id", entityColumn = "order_id") val items: List<OrderItemEntity>,
)
