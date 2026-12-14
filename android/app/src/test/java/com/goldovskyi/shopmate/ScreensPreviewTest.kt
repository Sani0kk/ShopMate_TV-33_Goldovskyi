package com.goldovskyi.shopmate

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import com.github.takahirom.roborazzi.captureRoboImage
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.navigation.Routes
import com.goldovskyi.shopmate.ui.navigation.ShopApp
import com.goldovskyi.shopmate.ui.theme.ShopMateTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Знімки екранів для перевірки верстки (Robolectric + Roborazzi). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensPreviewTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String, setup: (ShopViewModel) -> Unit = {}, route: String? = null) {
        val vm = ShopViewModel()
        setup(vm)
        lateinit var nav: NavHostController
        rule.setContent {
            nav = rememberNavController()
            ShopMateTheme { ShopApp(vm, nav) }
        }
        if (route != null) rule.runOnIdle { nav.navigate(route) }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/shots/$name.png")
    }

    private fun fillCart(vm: ShopViewModel) {
        vm.addToCart(1, vm.product(1)!!.bestOffer!!.id)
        vm.addToCart(12, vm.product(12)!!.bestOffer!!.id)
        vm.changeQuantity(vm.product(12)!!.bestOffer!!.id, 2)
        vm.addToCart(5, vm.product(5)!!.bestOffer!!.id)
    }

    @Test fun home() = shot("01_home")
    @Test fun catalog() = shot("02_catalog", route = Routes.CATALOG)
    @Test fun product() = shot("03_product", route = Routes.product(1))
    @Test fun cart() = shot("04_cart", setup = { fillCart(it); it.applyCoupon("WELCOME10") }, route = Routes.CART)
    @Test fun checkout() = shot("05_checkout", setup = ::fillCart, route = Routes.CHECKOUT)
    @Test fun wishlist() = shot("06_wishlist", route = Routes.WISHLIST)
    @Test fun profile() = shot("07_profile", route = Routes.PROFILE)
    @Test fun orders() = shot("08_orders", route = Routes.ORDERS)
    @Test fun coupons() = shot("09_coupons", route = Routes.COUPONS)
    @Test fun login() = shot("10_login", route = Routes.LOGIN)
}
