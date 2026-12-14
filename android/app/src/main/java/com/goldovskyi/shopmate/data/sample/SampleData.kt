package com.goldovskyi.shopmate.data.sample

import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.data.model.Coupon
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.OrderItem
import com.goldovskyi.shopmate.data.model.OrderStatus
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.model.Review
import com.goldovskyi.shopmate.data.model.Store
import com.goldovskyi.shopmate.data.model.StoreOffer
import com.goldovskyi.shopmate.data.model.User

/**
 * Тестові дані для розробки інтерфейсу (розділи 2–4).
 * Магазини вигадані. У розділі 5 дані почнуть надходити з сервера та API.
 */
object SampleData {

    val stores = listOf(
        Store(1, "МегаМаркет", 4.6),
        Store(2, "ТехноДім", 4.4),
        Store(3, "Shopik", 4.2),
        Store(4, "Bazar UA", 4.0),
    )

    private fun s(id: Long) = stores.first { it.id == id }

    private var offerId = 1L

    /** Створює пропозиції магазинів: (магазин, ціна, стара ціна, днів доставки, наявність). */
    private fun offers(productId: Long, vararg o: Offer) = o.map {
        StoreOffer(offerId++, productId, s(it.store), it.price, it.oldPrice, it.inStock, it.days)
    }

    private data class Offer(val store: Long, val price: Double, val oldPrice: Double? = null, val days: Int = 2, val inStock: Boolean = true)

    val products: List<Product> = listOf(
        Product(
            1, "Бездротові навушники AirTone Pro", "AirTone", Category.ELECTRONICS,
            "Навушники з активним шумозаглушенням, до 30 годин роботи з кейсом і швидким заряджанням USB-C.",
            4.7, 128,
            offers(1, Offer(1, 2899.0, 3499.0, 1), Offer(2, 3099.0, days = 2), Offer(3, 2999.0, days = 3), Offer(4, 3199.0, days = 4)),
            mapOf("Тип" to "TWS, внутрішньоканальні", "Шумозаглушення" to "ANC", "Автономність" to "8 год / 30 год з кейсом", "Bluetooth" to "5.3"),
        ),
        Product(
            2, "Смартфон Nova X 128 ГБ", "Nova", Category.ELECTRONICS,
            "6,5-дюймовий AMOLED-екран 120 Гц, потрійна камера 50 Мп і акумулятор 5000 мА·год.",
            4.5, 342,
            offers(2, Offer(1, 11999.0, 12999.0, 1), Offer(2, 11799.0, days = 2), Offer(4, 12299.0, days = 3)),
            mapOf("Екран" to "6,5\", AMOLED, 120 Гц", "Пам'ять" to "8 / 128 ГБ", "Камера" to "50 + 8 + 2 Мп", "Акумулятор" to "5000 мА·год"),
        ),
        Product(
            3, "Розумний годинник Pulse 3", "Pulse", Category.ELECTRONICS,
            "Пульсометр, SpO2, GPS і понад 100 спортивних режимів. Захист від води 5 ATM.",
            4.3, 87,
            offers(3, Offer(2, 3499.0, days = 2), Offer(3, 3299.0, 3999.0, 2), Offer(4, 3399.0, days = 5, inStock = false)),
            mapOf("Екран" to "1,43\" AMOLED", "Захист" to "5 ATM", "GPS" to "так", "Автономність" to "до 12 днів"),
        ),
        Product(
            4, "Павербанк Volt 20000 мА·год", "Volt", Category.ELECTRONICS,
            "Швидке заряджання 22,5 Вт, два виходи USB-A і один USB-C.",
            4.6, 214,
            offers(4, Offer(1, 899.0, days = 1), Offer(3, 849.0, 999.0, 2), Offer(4, 879.0, days = 3)),
            mapOf("Ємність" to "20000 мА·год", "Потужність" to "22,5 Вт", "Порти" to "2×USB-A, 1×USB-C"),
        ),
        Product(
            5, "Кавоварка ріжкова Barista Mini", "Barista", Category.HOME,
            "Тиск 15 бар, капучинатор і знімний резервуар для води на 1,2 л.",
            4.4, 63,
            offers(5, Offer(1, 4599.0, 5299.0, 2), Offer(2, 4799.0, days = 2), Offer(4, 4499.0, days = 4)),
            mapOf("Тиск" to "15 бар", "Резервуар" to "1,2 л", "Потужність" to "1100 Вт"),
        ),
        Product(
            6, "Набір сковорідок Chef 3 шт.", "Chef", Category.HOME,
            "Антипригарне покриття, підходять для індукційних плит. Діаметри 20, 24 і 28 см.",
            4.8, 156,
            offers(6, Offer(1, 1899.0, days = 1), Offer(3, 1749.0, 2199.0, 3)),
            mapOf("Матеріал" to "алюміній", "Покриття" to "антипригарне", "Індукція" to "так"),
        ),
        Product(
            7, "Робот-пилосос CleanBot S5", "CleanBot", Category.HOME,
            "Лазерна навігація, вологе прибирання і керування зі смартфона.",
            4.2, 98,
            offers(7, Offer(2, 8999.0, 10499.0, 2), Offer(1, 9299.0, days = 1), Offer(4, 8899.0, days = 6, inStock = false)),
            mapOf("Навігація" to "LiDAR", "Сила всмоктування" to "4000 Па", "Ємність пилозбірника" to "450 мл"),
        ),
        Product(
            8, "Кросівки бігові Stride Run", "Stride", Category.FASHION,
            "Легкі кросівки з амортизуючою підошвою для бігу на довгі дистанції.",
            4.6, 201,
            offers(8, Offer(3, 2399.0, 2999.0, 2), Offer(4, 2499.0, days = 3)),
            mapOf("Призначення" to "біг", "Верх" to "текстиль", "Вага" to "240 г"),
        ),
        Product(
            9, "Куртка демісезонна Urban", "Urban", Category.FASHION,
            "Водовідштовхувальна тканина, утеплювач 100 г, капюшон знімається.",
            4.1, 45,
            offers(9, Offer(1, 2199.0, days = 2), Offer(3, 1999.0, 2599.0, 3), Offer(4, 2099.0, days = 4)),
            mapOf("Сезон" to "весна–осінь", "Утеплювач" to "100 г", "Капюшон" to "знімний"),
        ),
        Product(
            10, "Крем зволожувальний Aqua Balance", "Derma", Category.BEAUTY,
            "Легкий крем з гіалуроновою кислотою для щоденного догляду, 50 мл.",
            4.5, 312,
            offers(10, Offer(1, 389.0, days = 1), Offer(2, 359.0, 429.0, 2), Offer(3, 375.0, days = 2)),
            mapOf("Об'єм" to "50 мл", "Тип шкіри" to "усі типи"),
        ),
        Product(
            11, "Фен Breeze 2000 Вт", "Breeze", Category.BEAUTY,
            "Іонізація, три температурні режими і насадка-концентратор.",
            4.3, 77,
            offers(11, Offer(2, 1299.0, days = 2), Offer(4, 1199.0, 1499.0, 3)),
            mapOf("Потужність" to "2000 Вт", "Режими" to "3 температури, 2 швидкості", "Іонізація" to "так"),
        ),
        Product(
            12, "Килимок для йоги Flex 6 мм", "Flex", Category.SPORTS,
            "Неслизька поверхня, ремінь для перенесення в комплекті.",
            4.7, 189,
            offers(12, Offer(1, 649.0, days = 1), Offer(3, 599.0, 749.0, 2), Offer(4, 629.0, days = 3)),
            mapOf("Товщина" to "6 мм", "Розмір" to "183 × 61 см", "Матеріал" to "TPE"),
        ),
        Product(
            13, "Гантелі розбірні 2 × 10 кг", "PowerFit", Category.SPORTS,
            "Набір з двох гантелей з дисками та замками, зберігаються в кейсі.",
            4.4, 54,
            offers(13, Offer(2, 1899.0, days = 3), Offer(4, 1799.0, 2099.0, 5)),
            mapOf("Вага" to "2 × 10 кг", "Гриф" to "хромований"),
        ),
        Product(
            14, "Конструктор «Місто» 520 деталей", "BrickCity", Category.KIDS,
            "Набір для дітей від 6 років: поліцейська дільниця, авто та 5 фігурок.",
            4.9, 266,
            offers(14, Offer(1, 1499.0, 1799.0, 1), Offer(2, 1549.0, days = 2), Offer(3, 1529.0, days = 2)),
            mapOf("Вік" to "6+", "Кількість деталей" to "520", "Фігурки" to "5"),
        ),
    )

    val reviews: List<Review> = listOf(
        Review(1, 1, "Ірина К.", 5, "Шумозаглушення справді працює, в метро тихо. Кейс компактний.", "02.12.2026"),
        Review(2, 1, "Андрій", 4, "Звук хороший, але сенсорне керування інколи спрацьовує випадково.", "27.11.2026"),
        Review(3, 1, "Марта", 5, "Порівняла ціни в додатку і взяла в МегаМаркеті зі знижкою. Задоволена.", "19.11.2026"),
        Review(4, 2, "Олег", 5, "Екран дуже плавний, батареї вистачає на два дні.", "30.11.2026"),
        Review(5, 2, "Світлана", 4, "Камера вдень відмінна, вночі середня.", "15.11.2026"),
        Review(6, 3, "Денис", 4, "Зручний для бігу, GPS ловить швидко.", "21.11.2026"),
        Review(7, 5, "Наталія", 5, "Кава як у кав'ярні, капучинатор працює добре.", "10.11.2026"),
        Review(8, 8, "Максим", 5, "Дуже легкі, після 10 км ноги не втомлюються.", "05.12.2026"),
        Review(9, 14, "Юлія", 5, "Син у захваті, збирали весь вечір.", "01.12.2026"),
    )

    val coupons: List<Coupon> = listOf(
        Coupon("WELCOME10", "−10% на перше замовлення", discountPercent = 10, minOrder = 500.0, validUntil = "31.12.2026"),
        Coupon("SAVE200", "−200 ₴ при замовленні від 2000 ₴", discountAmount = 200.0, minOrder = 2000.0, validUntil = "15.01.2027"),
        Coupon("SPORT15", "−15% на спорттовари від 1000 ₴", discountPercent = 15, minOrder = 1000.0, validUntil = "28.02.2027"),
    )

    val user = User(1, "Олександр Голдовський", "o.goldovskyi@example.com", "+380 67 000 00 00", "м. Київ, вул. Політехнічна, 1")

    val orders: List<Order> = listOf(
        Order(
            1002, "08.12.2026",
            listOf(OrderItem(4, "Павербанк Volt 20000 мА·год", "Shopik", 849.0, 1), OrderItem(12, "Килимок для йоги Flex 6 мм", "Shopik", 599.0, 1)),
            subtotal = 1448.0, discount = 0.0, deliveryPrice = 70.0, status = OrderStatus.SHIPPED,
            delivery = DeliveryMethod.NOVA_POSHTA, payment = PaymentMethod.CARD, address = "Київ, відділення № 25",
        ),
        Order(
            1001, "21.11.2026",
            listOf(OrderItem(10, "Крем зволожувальний Aqua Balance", "ТехноДім", 359.0, 2)),
            subtotal = 718.0, discount = 71.8, deliveryPrice = 0.0, status = OrderStatus.DELIVERED,
            delivery = DeliveryMethod.PICKUP, payment = PaymentMethod.GOOGLE_PAY, address = "Самовивіз: ТехноДім, Київ", couponCode = "WELCOME10",
        ),
    )
}
