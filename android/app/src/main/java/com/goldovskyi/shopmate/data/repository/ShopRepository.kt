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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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

    fun product(id: Long): Product?
    fun reviews(productId: Long): List<Review>

    fun addToCart(productId: Long, offerId: Long)
    fun changeQuantity(offerId: Long, quantity: Int)
    fun removeFromCart(offerId: Long)
    fun toggleWishlist(productId: Long)
    fun findCoupon(code: String): Coupon?
    fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String, coupon: Coupon?): Order
    fun signIn(email: String, name: String)
    fun signOut()
}

/** Реалізація в пам'яті на тестових даних. У розділах 5–6 її замінить реалізація з Room і сервером. */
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

    override fun product(id: Long) = _products.value.firstOrNull { it.id == id }
    override fun reviews(productId: Long) = SampleData.reviews.filter { it.productId == productId }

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

    override fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String, coupon: Coupon?): Order {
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
            delivery = delivery,
            payment = payment,
            address = address,
            couponCode = coupon?.code,
        )
        _orders.update { listOf(order) + it }
        _cart.value = emptyList()
        return order
    }

    override fun signIn(email: String, name: String) {
        _user.value = SampleData.user.copy(email = email, name = name.ifBlank { SampleData.user.name })
    }

    override fun signOut() {
        _user.value = null
    }
}
