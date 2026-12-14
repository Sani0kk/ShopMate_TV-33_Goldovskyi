package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.SortOrder
import com.goldovskyi.shopmate.ui.components.EmptyState
import com.goldovskyi.shopmate.ui.components.ProductCard
import com.goldovskyi.shopmate.ui.components.SyncErrorBanner
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.goldovskyi.shopmate.ui.components.icon

/** Каталог: пошук, фільтр за категорією і знижками, сортування, сітка товарів. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(viewModel: ShopViewModel, onProduct: (Long) -> Unit) {
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val products by viewModel.catalog.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()
    val sync by viewModel.sync.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    /** Сканер штрих-кодів Google (ML Kit): інтерфейс камери надають сервіси Google Play, дозвіл на камеру не потрібен. */
    fun scan() {
        GmsBarcodeScanning.getClient(context).startScan()
            .addOnSuccessListener { barcode ->
                val code = barcode.rawValue ?: return@addOnSuccessListener
                viewModel.findByBarcode(code) { result ->
                    result.onSuccess { id -> scanMessage = null; onProduct(id) }
                        .onFailure { scanMessage = "Штрих-код $code: ${it.message}" }
                }
            }
            .addOnFailureListener { scanMessage = "Сканер недоступний: ${it.message}" }
    }

    Column {
        TopAppBar(
            title = { Text("Каталог") },
            actions = {
                IconButton(onClick = ::scan) { Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Сканувати штрих-код") }
            },
        )
        OutlinedTextField(
            value = filter.query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text("Назва або бренд") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.query.isNotEmpty()) IconButton(onClick = { viewModel.setQuery("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Очистити")
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(selected = filter.category == null, onClick = { viewModel.setCategory(null) }, label = { Text("Усі") })
            }
            items(Category.entries) { c ->
                FilterChip(
                    selected = filter.category == c,
                    onClick = { viewModel.setCategory(if (filter.category == c) null else c) },
                    label = { Text(c.title) },
                    leadingIcon = { Icon(c.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Знайдено: ${products.size}", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
            )
            FilterChip(selected = filter.onlyDiscounts, onClick = { viewModel.setOnlyDiscounts(!filter.onlyDiscounts) }, label = { Text("Зі знижкою") })
            Spacer(Modifier.width(4.dp))
            Box {
                TextButton(onClick = { sortMenu = true }) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(filter.sort.title)
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    SortOrder.entries.forEach { s ->
                        DropdownMenuItem(text = { Text(s.title) }, onClick = { viewModel.setSort(s); sortMenu = false })
                    }
                }
            }
        }
        scanMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp)) }
        sync.error?.let { SyncErrorBanner(it, viewModel::refresh, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) }
        PullToRefreshBox(isRefreshing = sync.refreshing, onRefresh = viewModel::refresh, modifier = Modifier.fillMaxSize()) {
            if (products.isEmpty()) {
                EmptyState(Icons.Outlined.SearchOff, "Нічого не знайдено", "Змініть запит або фільтри")
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(products, key = { it.id }) { p ->
                        ProductCard(
                            p, isFavorite = p.id in wishlist,
                            onClick = { onProduct(p.id) },
                            onFavorite = { viewModel.toggleWishlist(p.id) },
                            onAddToCart = { viewModel.addBestToCart(p) },
                        )
                    }
                }
            }
        }
    }
}
