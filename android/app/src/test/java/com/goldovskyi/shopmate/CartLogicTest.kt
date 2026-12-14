package com.goldovskyi.shopmate

import com.goldovskyi.shopmate.data.model.CartItem
import com.goldovskyi.shopmate.data.sample.SampleData
import com.goldovskyi.shopmate.ui.CartSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Модульні тести бізнес-логіки кошика: виконуються на JVM без емулятора за долі секунди. */
class CartLogicTest {
    private val welcome = SampleData.coupons.first { it.code == "WELCOME10" }
    private val save200 = SampleData.coupons.first { it.code == "SAVE200" }

    @Test
    fun percentCouponWorksFromMinimalSum() {
        assertEquals(0.0, welcome.discountFor(499.0), 0.001)
        assertEquals(50.0, welcome.discountFor(500.0), 0.001)
    }

    @Test
    fun fixedCouponNeverExceedsSum() {
        assertEquals(200.0, save200.discountFor(2500.0), 0.001)
        assertEquals(0.0, save200.discountFor(1999.0), 0.001)
    }

    @Test
    fun bestOfferIsCheapestInStock() {
        SampleData.products.forEach { p ->
            val best = p.bestOffer!!
            if (p.offers.any { it.inStock }) {
                assertTrue(best.inStock)
                assertTrue(p.offers.filter { it.inStock }.all { it.price >= best.price })
            }
        }
    }

    @Test
    fun cartSummaryCountsTotalDiscountAndSaving() {
        val product = SampleData.products.first { it.offers.size >= 2 }
        val offer = product.bestOffer!!
        val summary = CartSummary(listOf(CartItem(product, offer, 2)), welcome)
        assertEquals(2, summary.count)
        assertEquals(offer.price * 2, summary.subtotal, 0.001)
        assertEquals(summary.subtotal * 0.9, summary.total, 0.001)
        assertEquals((product.maxPrice - offer.price) * 2, summary.savedByComparison, 0.001)
    }
}
