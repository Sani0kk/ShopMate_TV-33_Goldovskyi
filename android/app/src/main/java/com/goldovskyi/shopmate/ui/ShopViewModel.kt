package com.goldovskyi.shopmate.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.goldovskyi.shopmate.data.model.CartItem
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.data.model.Coupon
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.repository.InMemoryShopRepository
import com.goldovskyi.shopmate.data.repository.ShopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class SortOrder(val title: String) {
    POPULAR("Популярні"),
    PRICE_ASC("Спочатку дешевші"),
    PRICE_DESC("Спочатку дорожчі"),
    RATING("За рейтингом"),
    DISCOUNT("Найбільша знижка"),
}

/** Стан фільтрів каталогу. */
data class CatalogFilter(
    val query: String = "",
    val category: Category? = null,
    val sort: SortOrder = SortOrder.POPULAR,
    val onlyDiscounts: Boolean = false,
)

/** Підсумок кошика з урахуванням купона. */
data class CartSummary(
    val items: List<CartItem> = emptyList(),
    val coupon: Coupon? = null,
) {
    val count: Int get() = items.sumOf { it.quantity }
    val subtotal: Double get() = items.sumOf { it.total }
    val discount: Double get() = coupon?.discountFor(subtotal) ?: 0.0
    val total: Double get() = subtotal - discount
    /** Скільки можна було б переплатити, купивши кожен товар у найдорожчому магазині. */
    val savedByComparison: Double get() = items.sumOf { (it.product.maxPrice - it.offer.price) * it.quantity }
}

/**
 * Спільна ViewModel для всіх екранів: каталог, кошик, обране і профіль
 * мають бачити ті самі дані, тому стан живе тут, а не в окремих екранах.
 */
class ShopViewModel(
    private val repository: ShopRepository = InMemoryShopRepository(),
) : ViewModel() {

    private val _filter = MutableStateFlow(CatalogFilter())
    val filter: StateFlow<CatalogFilter> = _filter.asStateFlow()

    private val _coupon = MutableStateFlow<Coupon?>(null)
    private val _couponMessage = MutableStateFlow<String?>(null)
    val couponMessage: StateFlow<String?> = _couponMessage.asStateFlow()

    val products = repository.products
    val wishlist = repository.wishlist
    val orders = repository.orders
    val user = repository.user
    val coupons: List<Coupon> get() = repository.coupons

    /** Каталог після пошуку, фільтрації та сортування. */
    val catalog: StateFlow<List<Product>> = combine(repository.products, _filter) { list, f ->
        list.asSequence()
            .filter { f.category == null || it.category == f.category }
            .filter { f.query.isBlank() || it.title.contains(f.query, true) || it.brand.contains(f.query, true) }
            .filter { !f.onlyDiscounts || it.maxDiscount > 0 }
            .let { seq ->
                when (f.sort) {
                    SortOrder.POPULAR -> seq.sortedByDescending { it.reviewsCount }
                    SortOrder.PRICE_ASC -> seq.sortedBy { it.minPrice }
                    SortOrder.PRICE_DESC -> seq.sortedByDescending { it.minPrice }
                    SortOrder.RATING -> seq.sortedByDescending { it.rating }
                    SortOrder.DISCOUNT -> seq.sortedByDescending { it.maxDiscount }
                }
            }
            .toList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cart: StateFlow<CartSummary> = combine(repository.cart, _coupon) { items, coupon ->
        CartSummary(items, coupon)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CartSummary())

    val wishlistProducts: StateFlow<List<Product>> = combine(repository.products, repository.wishlist) { list, ids ->
        list.filter { it.id in ids }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val deals: StateFlow<List<Product>> = repository.products
        .map { list -> list.filter { it.maxDiscount > 0 }.sortedByDescending { it.maxDiscount } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun product(id: Long) = repository.product(id)
    fun reviews(productId: Long) = repository.reviews(productId)

    fun setQuery(q: String) = _filter.update { it.copy(query = q) }
    fun setCategory(c: Category?) = _filter.update { it.copy(category = c) }
    fun setSort(s: SortOrder) = _filter.update { it.copy(sort = s) }
    fun setOnlyDiscounts(v: Boolean) = _filter.update { it.copy(onlyDiscounts = v) }

    fun addToCart(productId: Long, offerId: Long) = repository.addToCart(productId, offerId)
    fun addBestToCart(product: Product) {
        product.bestOffer?.let { repository.addToCart(product.id, it.id) }
    }
    fun changeQuantity(offerId: Long, quantity: Int) = repository.changeQuantity(offerId, quantity)
    fun removeFromCart(offerId: Long) = repository.removeFromCart(offerId)
    fun toggleWishlist(productId: Long) = repository.toggleWishlist(productId)

    fun applyCoupon(code: String) {
        val coupon = repository.findCoupon(code)
        // Рахуємо від сховища напряму: StateFlow cart оновлюється асинхронно
        val subtotal = repository.cart.value.sumOf { it.total }
        when {
            coupon == null -> _couponMessage.value = "Купон «$code» не знайдено"
            subtotal < coupon.minOrder -> _couponMessage.value = "Купон діє від ${coupon.minOrder.toInt()} ₴"
            else -> {
                _coupon.value = coupon
                _couponMessage.value = "Застосовано: ${coupon.title}"
            }
        }
    }

    fun removeCoupon() {
        _coupon.value = null
        _couponMessage.value = null
    }

    fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String): Order {
        val order = repository.placeOrder(delivery, payment, address, _coupon.value)
        removeCoupon()
        return order
    }

    fun signIn(email: String, name: String) = repository.signIn(email, name)
    fun signOut() = repository.signOut()
}
