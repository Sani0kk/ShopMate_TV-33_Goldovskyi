package com.goldovskyi.shopmate.data.repository

import com.goldovskyi.shopmate.data.model.CartItem
import com.goldovskyi.shopmate.data.model.Coupon
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.OrderItem
import com.goldovskyi.shopmate.data.model.OrderStatus
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.model.Review
import com.goldovskyi.shopmate.data.model.User
import com.goldovskyi.shopmate.data.sample.SampleData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Стан синхронізації з сервером: для індикатора оновлення і повідомлення про помилку. */
data class SyncState(
    val refreshing: Boolean = false,
    val error: String? = null,
    val lastSync: Long? = null,
)

/**
 * Єдина точка доступу до даних для ViewModel.
 * Екрани не знають, звідки беруться дані: з пам'яті, Room чи сервера.
 */
interface ShopRepository {
    val products: StateFlow<List<Product>>
    val cart: StateFlow<List<CartItem>>
    val wishlist: StateFlow<Set<Long>>
    val orders: StateFlow<List<Order>>
    val user: StateFlow<User?>
    val coupons: List<Coupon>
    val sync: StateFlow<SyncState>

    fun product(id: Long): Product?
    fun reviews(productId: Long): Flow<List<Review>>

    suspend fun refresh()
    suspend fun refreshProduct(id: Long)
    suspend fun findByBarcode(code: String): Result<Long>

    fun addToCart(productId: Long, offerId: Long)
    fun changeQuantity(offerId: Long, quantity: Int)
    fun removeFromCart(offerId: Long)
    fun toggleWishlist(productId: Long)
    fun findCoupon(code: String): Coupon?
    suspend fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String, coupon: Coupon?): Result<Order>
    /** Новий відгук про товар (лише для користувача, що увійшов). */
    suspend fun addReview(productId: Long, rating: Int, text: String): Result<Review>
    suspend fun signIn(email: String, password: String): Result<User>
    suspend fun register(name: String, email: String, password: String): Result<User>
    fun signOut()
}

/** Реалізація в пам'яті на тестових даних: для тестів верстки і роботи без сервера. */
class InMemoryShopRepository : ShopRepository {
    private val _products = MutableStateFlow(SampleData.products)
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    private val _wishlist = MutableStateFlow(setOf(2L, 7L))
    private val _orders = MutableStateFlow(SampleData.orders)
    private val _user = MutableStateFlow<User?>(SampleData.user)

    override val products = _products.asStateFlow()
    override val cart = _cart.asStateFlow()
    override val wishlist = _wishlist.asStateFlow()
    override val orders = _orders.asStateFlow()
    override val user = _user.asStateFlow()
    override val coupons = SampleData.coupons
    override val sync: StateFlow<SyncState> = MutableStateFlow(SyncState())

    override fun product(id: Long) = _products.value.firstOrNull { it.id == id }
    private val _reviews = MutableStateFlow(SampleData.reviews)
    override fun reviews(productId: Long): Flow<List<Review>> = _reviews.map { list -> list.filter { it.productId == productId } }

    override suspend fun refresh() = Unit
    override suspend fun refreshProduct(id: Long) = Unit
    override suspend fun findByBarcode(code: String): Result<Long> =
        _products.value.firstOrNull { it.barcode == code }?.let { Result.success(it.id) }
            ?: Result.failure(IllegalStateException("Товар зі штрих-кодом $code не знайдено"))

    override fun addToCart(productId: Long, offerId: Long) {
        val product = product(productId) ?: return
        val offer = product.offers.firstOrNull { it.id == offerId } ?: return
        _cart.update { items ->
            val existing = items.firstOrNull { it.offer.id == offerId }
            if (existing != null) items.map { if (it.offer.id == offerId) it.copy(quantity = it.quantity + 1) else it }
            else items + CartItem(product, offer, 1)
        }
    }

    override fun changeQuantity(offerId: Long, quantity: Int) {
        if (quantity <= 0) return removeFromCart(offerId)
        _cart.update { items -> items.map { if (it.offer.id == offerId) it.copy(quantity = quantity) else it } }
    }

    override fun removeFromCart(offerId: Long) {
        _cart.update { items -> items.filterNot { it.offer.id == offerId } }
    }

    override fun toggleWishlist(productId: Long) {
        _wishlist.update { if (productId in it) it - productId else it + productId }
    }

    override fun findCoupon(code: String) = coupons.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }

    override suspend fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String, coupon: Coupon?): Result<Order> {
        val items = _cart.value
        val subtotal = items.sumOf { it.total }
        val order = Order(
            id = (_orders.value.maxOfOrNull { it.id } ?: 1000L) + 1,
            date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),
            items = items.map { OrderItem(it.product.id, it.product.title, it.offer.store.name, it.offer.price, it.quantity) },
            subtotal = subtotal,
            discount = coupon?.discountFor(subtotal) ?: 0.0,
            deliveryPrice = delivery.price,
            status = if (payment == PaymentMethod.CASH_ON_DELIVERY) OrderStatus.NEW else OrderStatus.PAID,
            delivery = delivery, payment = payment, address = address, couponCode = coupon?.code,
        )
        _orders.update { listOf(order) + it }
        _cart.value = emptyList()
        return Result.success(order)
    }

    override suspend fun addReview(productId: Long, rating: Int, text: String): Result<Review> {
        val author = _user.value?.name ?: return Result.failure(IllegalStateException("Щоб написати відгук, увійдіть в акаунт"))
        val review = Review(System.currentTimeMillis(), productId, author, rating, text, "14.12.2026")
        _reviews.update { listOf(review) + it }
        return Result.success(review)
    }

    override suspend fun signIn(email: String, password: String): Result<User> {
        val u = SampleData.user.copy(email = email)
        _user.value = u
        return Result.success(u)
    }

    override suspend fun register(name: String, email: String, password: String): Result<User> {
        val u = SampleData.user.copy(email = email, name = name)
        _user.value = u
        return Result.success(u)
    }

    override fun signOut() {
        _user.value = null
    }
}
