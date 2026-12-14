package com.goldovskyi.shopmate.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.Upsert
import com.goldovskyi.shopmate.data.local.entity.CartItemEntity
import com.goldovskyi.shopmate.data.local.entity.Converters
import com.goldovskyi.shopmate.data.local.entity.CouponEntity
import com.goldovskyi.shopmate.data.local.entity.OfferEntity
import com.goldovskyi.shopmate.data.local.entity.OrderEntity
import com.goldovskyi.shopmate.data.local.entity.OrderItemEntity
import com.goldovskyi.shopmate.data.local.entity.OrderWithItems
import com.goldovskyi.shopmate.data.local.entity.ProductEntity
import com.goldovskyi.shopmate.data.local.entity.ProductWithOffers
import com.goldovskyi.shopmate.data.local.entity.ReviewEntity
import com.goldovskyi.shopmate.data.local.entity.StoreEntity
import com.goldovskyi.shopmate.data.local.entity.UserEntity
import com.goldovskyi.shopmate.data.local.entity.WishlistItemEntity
import kotlinx.coroutines.flow.Flow

/*
 * Локальна база даних Room (розділ 6). DAO повертають Flow:
 * коли таблиця змінюється, Room сам повідомляє підписників, і екрани оновлюються.
 */

@Dao
interface CatalogDao {
    @Transaction
    @Query("SELECT * FROM products ORDER BY reviews_count DESC")
    fun observeProducts(): Flow<List<ProductWithOffers>>

    @Upsert suspend fun upsertStores(stores: List<StoreEntity>)
    @Upsert suspend fun upsertProducts(products: List<ProductEntity>)
    @Upsert suspend fun upsertOffers(offers: List<OfferEntity>)

    /** Видаляє лише пропозиції, яких більше немає: так позиції кошика, що посилаються на решту, не зникають каскадно. */
    @Query("DELETE FROM offers WHERE product_id IN (:productIds) AND id NOT IN (:keepOfferIds)")
    suspend fun deleteStaleOffers(productIds: List<Long>, keepOfferIds: List<Long>)

    @Query("DELETE FROM products WHERE id NOT IN (:keepIds)")
    suspend fun deleteProductsExcept(keepIds: List<Long>)

    /** Повне оновлення каталогу однією транзакцією: екран ніколи не побачить «половину» каталогу. */
    @Transaction
    suspend fun replaceCatalog(stores: List<StoreEntity>, products: List<ProductEntity>, offers: List<OfferEntity>) {
        upsertStores(stores)
        upsertProducts(products)
        val ids = products.map { it.id }
        deleteProductsExcept(ids)
        deleteStaleOffers(ids, offers.map { it.id })
        upsertOffers(offers)
    }

    /** Оновлення одного товару після відкриття його картки. */
    @Transaction
    suspend fun replaceProduct(stores: List<StoreEntity>, product: ProductEntity, offers: List<OfferEntity>, reviews: List<ReviewEntity>) {
        upsertStores(stores)
        upsertProducts(listOf(product))
        deleteStaleOffers(listOf(product.id), offers.map { it.id })
        upsertOffers(offers)
        deleteReviewsFor(product.id)
        upsertReviews(reviews)
    }

    @Query("SELECT * FROM reviews WHERE product_id = :productId ORDER BY id DESC")
    fun observeReviews(productId: Long): Flow<List<ReviewEntity>>

    @Upsert suspend fun upsertReviews(reviews: List<ReviewEntity>)

    @Query("DELETE FROM reviews WHERE product_id = :productId")
    suspend fun deleteReviewsFor(productId: Long)
}

@Dao
interface CartDao {
    @Query("SELECT * FROM cart_items ORDER BY added_at")
    fun observe(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM cart_items WHERE offer_id = :offerId")
    suspend fun find(offerId: Long): CartItemEntity?

    @Upsert suspend fun upsert(item: CartItemEntity)

    @Query("UPDATE cart_items SET quantity = :quantity WHERE offer_id = :offerId")
    suspend fun setQuantity(offerId: Long, quantity: Int)

    @Query("DELETE FROM cart_items WHERE offer_id = :offerId")
    suspend fun delete(offerId: Long)

    @Query("DELETE FROM cart_items")
    suspend fun clear()
}

@Dao
interface WishlistDao {
    @Query("SELECT * FROM wishlist ORDER BY added_at DESC")
    fun observe(): Flow<List<WishlistItemEntity>>

    @Upsert suspend fun upsert(item: WishlistItemEntity)

    @Query("DELETE FROM wishlist WHERE product_id = :productId")
    suspend fun delete(productId: Long)
}

@Dao
interface OrderDao {
    @Transaction
    @Query("SELECT * FROM orders ORDER BY id DESC")
    fun observe(): Flow<List<OrderWithItems>>

    @Upsert suspend fun upsertOrders(orders: List<OrderEntity>)
    @Upsert suspend fun upsertItems(items: List<OrderItemEntity>)

    @Query("DELETE FROM orders")
    suspend fun clear()

    /** Історія з сервера повністю замінює локальну копію. */
    @Transaction
    suspend fun replaceAll(orders: List<OrderEntity>, items: List<OrderItemEntity>) {
        clear()
        upsertOrders(orders)
        upsertItems(items)
    }
}

@Dao
interface CouponDao {
    @Query("SELECT * FROM coupons")
    fun observe(): Flow<List<CouponEntity>>

    @Query("DELETE FROM coupons")
    suspend fun clear()

    @Upsert suspend fun upsert(coupons: List<CouponEntity>)

    @Transaction
    suspend fun replaceAll(coupons: List<CouponEntity>) {
        clear()
        upsert(coupons)
    }
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users LIMIT 1")
    fun observe(): Flow<UserEntity?>

    @Upsert suspend fun upsert(user: UserEntity)

    @Query("DELETE FROM users")
    suspend fun clear()
}

@Database(
    entities = [
        ProductEntity::class, StoreEntity::class, OfferEntity::class, ReviewEntity::class, CouponEntity::class,
        CartItemEntity::class, WishlistItemEntity::class, OrderEntity::class, OrderItemEntity::class, UserEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao
    abstract fun cartDao(): CartDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun orderDao(): OrderDao
    abstract fun couponDao(): CouponDao
    abstract fun userDao(): UserDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "shopmate.db").build()
    }
}
