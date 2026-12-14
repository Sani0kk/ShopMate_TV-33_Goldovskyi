package com.goldovskyi.shopmate.data.model

/**
 * Доменні моделі додатку. З ними працюють ViewModel та екрани.
 * Для збереження в Room вони перетворюються на сутності з пакета data.local.entity.
 */

/** Категорія товару. */
enum class Category(val title: String) {
    ELECTRONICS("Електроніка"),
    HOME("Дім і кухня"),
    FASHION("Одяг і взуття"),
    BEAUTY("Краса"),
    SPORTS("Спорт"),
    GROCERIES("Продукти"),
}

/** Онлайн-магазин, з якого береться пропозиція. */
data class Store(
    val id: Long,
    val name: String,
    val rating: Double,
)

/** Пропозиція конкретного магазину на товар: саме за нею порівнюються ціни. */
data class StoreOffer(
    val id: Long,
    val productId: Long,
    val store: Store,
    val price: Double,
    val oldPrice: Double? = null,
    val inStock: Boolean = true,
    val deliveryDays: Int,
) {
    /** Знижка у відсотках відносно старої ціни, якщо вона є. */
    val discountPercent: Int?
        get() = oldPrice?.takeIf { it > price }?.let { (((it - price) / it) * 100).toInt() }
}

/** Товар з усіма пропозиціями магазинів. */
data class Product(
    val id: Long,
    val title: String,
    val brand: String,
    val category: Category,
    val description: String,
    val rating: Double,
    val reviewsCount: Int,
    val offers: List<StoreOffer>,
    val specs: Map<String, String> = emptyMap(),
    val imageUrl: String? = null,
    val barcode: String? = null,
) {
    /** Найдешевша пропозиція серед тих, що є в наявності. */
    val bestOffer: StoreOffer?
        get() = offers.filter { it.inStock }.minByOrNull { it.price } ?: offers.minByOrNull { it.price }

    val minPrice: Double get() = offers.minOfOrNull { it.price } ?: 0.0
    val maxPrice: Double get() = offers.maxOfOrNull { it.price } ?: 0.0
    val maxDiscount: Int get() = offers.mapNotNull { it.discountPercent }.maxOrNull() ?: 0
}

/** Відгук покупця. */
data class Review(
    val id: Long,
    val productId: Long,
    val author: String,
    val rating: Int,
    val text: String,
    val date: String,
)

/** Купон на знижку: відсоток або фіксована сума, з мінімальною сумою замовлення. */
data class Coupon(
    val code: String,
    val title: String,
    val discountPercent: Int? = null,
    val discountAmount: Double? = null,
    val minOrder: Double = 0.0,
    val validUntil: String,
) {
    /** Розмір знижки для заданої суми кошика. */
    fun discountFor(subtotal: Double): Double = when {
        subtotal < minOrder -> 0.0
        discountPercent != null -> subtotal * discountPercent / 100.0
        discountAmount != null -> minOf(discountAmount, subtotal)
        else -> 0.0
    }
}

/** Позиція кошика: товар у конкретному магазині та кількість. */
data class CartItem(
    val product: Product,
    val offer: StoreOffer,
    val quantity: Int,
) {
    val total: Double get() = offer.price * quantity
}

enum class OrderStatus(val title: String) {
    NEW("Нове"),
    PAID("Оплачено"),
    SHIPPED("Відправлено"),
    DELIVERED("Доставлено"),
    CANCELLED("Скасовано"),
}

enum class DeliveryMethod(val title: String, val price: Double) {
    NOVA_POSHTA("Нова пошта, відділення", 70.0),
    COURIER("Кур'єр за адресою", 120.0),
    PICKUP("Самовивіз з магазину", 0.0),
}

enum class PaymentMethod(val title: String) {
    CARD("Картка онлайн"),
    GOOGLE_PAY("Google Pay"),
    CASH_ON_DELIVERY("Оплата при отриманні"),
}

/** Позиція замовлення зберігає ціну на момент покупки. */
data class OrderItem(
    val productId: Long,
    val productTitle: String,
    val storeName: String,
    val price: Double,
    val quantity: Int,
)

/** Замовлення: потрапляє в історію покупок користувача. */
data class Order(
    val id: Long,
    val date: String,
    val items: List<OrderItem>,
    val subtotal: Double,
    val discount: Double,
    val deliveryPrice: Double,
    val status: OrderStatus,
    val delivery: DeliveryMethod,
    val payment: PaymentMethod,
    val address: String,
    val couponCode: String? = null,
) {
    val total: Double get() = subtotal - discount + deliveryPrice
}

/** Користувач додатку. */
data class User(
    val id: Long,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
)
