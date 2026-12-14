package com.goldovskyi.shopmate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.navigation.ShopApp
import com.goldovskyi.shopmate.ui.theme.ShopMateTheme

/** Єдина Activity: усі екрани — це Compose-маршрути всередині ShopApp. */
class MainActivity : ComponentActivity() {
    private val viewModel: ShopViewModel by viewModels { ShopViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShopMateTheme {
                ShopApp(viewModel)
            }
        }
    }
}
