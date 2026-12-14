package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.ProductCard
import com.goldovskyi.shopmate.ui.components.SectionHeader
import com.goldovskyi.shopmate.ui.components.SyncErrorBanner
import com.goldovskyi.shopmate.ui.components.colors
import com.goldovskyi.shopmate.ui.components.icon
import com.goldovskyi.shopmate.ui.theme.Blue
import com.goldovskyi.shopmate.ui.theme.BlueSubtle
import com.goldovskyi.shopmate.ui.theme.Border
import com.goldovskyi.shopmate.ui.theme.TextSubtle

/** Головна: пошук, банер з купоном, категорії, найбільші знижки і популярні товари. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ShopViewModel,
    onProduct: (Long) -> Unit,
    onCategory: (Category?) -> Unit,
    onSearch: () -> Unit,
    onCoupons: () -> Unit,
) {
    val deals by viewModel.deals.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    val popular = products.sortedByDescending { it.reviewsCount }.take(6)

    Column {
        TopAppBar(title = { Text("ShopMate", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Blue) })
        HorizontalDivider(color = Border)
        // Потягнути список вниз — оновити каталог з сервера (розділ 5)
        PullToRefreshBox(isRefreshing = sync.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                sync.error?.let { error ->
                    item { SyncErrorBanner(error, viewModel::refresh, Modifier.padding(horizontal = 16.dp)) }
                }
                item {
                    // Поле-кнопка пошуку: веде в каталог, де і відбувається пошук
                    Surface(
                        onClick = { viewModel.setCategory(null); onSearch() },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, Border),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Пошук товарів і брендів", color = TextSubtle, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item { PromoBanner(onCoupons) }
                item { SectionHeader("Категорії") }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(Category.entries) { c -> CategoryTile(c) { onCategory(c) } }
                    }
                }
                item { SectionHeader("Найбільші знижки", action = "Усі", onAction = { viewModel.setCategory(null); onSearch() }) }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(deals, key = { it.id }) { p ->
                            ProductCard(
                                p, isFavorite = p.id in wishlist,
                                onClick = { onProduct(p.id) },
                                onFavorite = { viewModel.toggleWishlist(p.id) },
                                onAddToCart = { viewModel.addBestToCart(p) },
                                modifier = Modifier.width(168.dp),
                            )
                        }
                    }
                }
                item { SectionHeader("Популярне") }
                // Сітка у 2 колонки всередині LazyColumn: рядки по два товари
                items(popular.chunked(2)) { pair ->
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { p ->
                            ProductCard(
                                p, isFavorite = p.id in wishlist,
                                onClick = { onProduct(p.id) },
                                onFavorite = { viewModel.toggleWishlist(p.id) },
                                onAddToCart = { viewModel.addBestToCart(p) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Банер у стилі «section message» Atlassian: світлий фон, синя смуга зліва, іконка. */
@Composable
private fun PromoBanner(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(MaterialTheme.shapes.small)
            .background(BlueSubtle)
            .clickable(onClick = onClick),
    ) {
        Box(Modifier.width(4.dp).height(76.dp).background(Blue))
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.LocalOffer, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("−10% на перше замовлення", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text("Промокод WELCOME10 · порівнюйте ціни в 4 магазинах", style = MaterialTheme.typography.bodySmall, color = TextSubtle)
            }
        }
    }
}

@Composable
private fun CategoryTile(category: Category, onClick: () -> Unit) {
    val (bg, fg) = category.colors()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(76.dp).clip(MaterialTheme.shapes.small).clickable(onClick = onClick).padding(vertical = 4.dp),
    ) {
        Box(
            Modifier.size(48.dp).clip(MaterialTheme.shapes.small).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(category.icon(), contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(category.title, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = TextAlign.Center)
    }
}
