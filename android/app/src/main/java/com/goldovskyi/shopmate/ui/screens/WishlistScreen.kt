package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.EmptyState
import com.goldovskyi.shopmate.ui.components.ProductCard

/** Список бажань: товари, відкладені на потім. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(viewModel: ShopViewModel, onProduct: (Long) -> Unit, onCatalog: () -> Unit) {
    val products by viewModel.wishlistProducts.collectAsStateWithLifecycle()

    Column {
        TopAppBar(title = { Text("Обране") })
        if (products.isEmpty()) {
            EmptyState(Icons.Outlined.FavoriteBorder, "Список бажань порожній", "Натискайте ♡ на товарах, щоб зберегти їх", action = "До каталогу", onAction = onCatalog)
        } else {
            Text(
                "Ми покажемо найкращу ціну серед магазинів для кожного товару",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(products, key = { it.id }) { p ->
                    ProductCard(
                        p, isFavorite = true,
                        onClick = { onProduct(p.id) },
                        onFavorite = { viewModel.toggleWishlist(p.id) },
                        onAddToCart = { viewModel.addBestToCart(p) },
                    )
                }
            }
        }
    }
}
