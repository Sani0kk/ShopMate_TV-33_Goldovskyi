package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Savings
import com.goldovskyi.shopmate.ui.components.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.goldovskyi.shopmate.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.model.StoreOffer
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.DiscountBadge
import com.goldovskyi.shopmate.ui.components.ProductImage
import com.goldovskyi.shopmate.ui.components.RatingRow
import com.goldovskyi.shopmate.ui.components.StarsInput
import com.goldovskyi.shopmate.ui.components.uah
import kotlinx.coroutines.launch

/** Картка товару: порівняння цін у магазинах, характеристики та відгуки. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductScreen(viewModel: ShopViewModel, productId: Long, onBack: () -> Unit, onCart: () -> Unit) {
    // Картка спершу показує кешований товар, а потім оновлюється з сервера разом з відгуками
    LaunchedEffect(productId) { viewModel.refreshProduct(productId) }
    val products by viewModel.products.collectAsStateWithLifecycle()
    val product = products.firstOrNull { it.id == productId } ?: return
    val reviews by remember(productId) { viewModel.reviews(productId) }.collectAsStateWithLifecycle(emptyList())
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val isFavorite = product.id in wishlist
    val user by viewModel.user.collectAsStateWithLifecycle()
    var writing by remember { mutableStateOf(false) }

    fun add(offer: StoreOffer) {
        viewModel.addToCart(product.id, offer.id)
        scope.launch { snackbar.showSnackbar("Додано в кошик: ${offer.store.name}, ${offer.price.uah()}") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product.brand) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") } },
                actions = {
                    IconButton(onClick = { viewModel.toggleWishlist(product.id) }) {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Обране",
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = onCart) { Icon(Icons.Outlined.ShoppingCart, contentDescription = "Кошик") }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (writing) {
            ReviewDialog(
                onDismiss = { writing = false },
                onSend = { rating, text, onError ->
                    viewModel.addReview(product.id, rating, text) { result ->
                        result.onSuccess {
                            writing = false
                            scope.launch { snackbar.showSnackbar("Дякуємо! Відгук опубліковано") }
                        }.onFailure { onError(it.message ?: "Не вдалося надіслати відгук") }
                    }
                },
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box {
                    ProductImage(product, Modifier.fillMaxWidth().height(240.dp), iconSize = 88.dp)
                    if (product.maxDiscount > 0) DiscountBadge(product.maxDiscount, Modifier.padding(10.dp))
                }
            }
            item {
                Text(product.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingRow(product.rating, product.reviewsCount)
                    Spacer(Modifier.width(12.dp))
                    Text(product.category.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item { PriceComparison(product, onAdd = ::add) }
            item {
                Text("Опис", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(product.description, style = MaterialTheme.typography.bodyMedium)
            }
            if (product.specs.isNotEmpty()) {
                item {
                    Text("Характеристики", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    product.specs.forEach { (k, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(v, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Відгуки (${reviews.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        if (user == null) scope.launch { snackbar.showSnackbar("Щоб написати відгук, увійдіть в акаунт у розділі «Профіль»") }
                        else writing = true
                    }) { Text("Написати відгук") }
                }
            }
            if (reviews.isEmpty()) {
                item { Text("Відгуків ще немає", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(reviews, key = { it.id }) { r ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(r.author, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(r.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StarsInput(r.rating)
                        Spacer(Modifier.height(4.dp))
                        Text(r.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

/** Діалог нового відгуку: оцінка зірками і текст. Надсилання — на сервер, тому результат асинхронний. */
@Composable
private fun ReviewDialog(onDismiss: () -> Unit, onSend: (rating: Int, text: String, onError: (String) -> Unit) -> Unit) {
    var rating by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ваш відгук") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Оцінка", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    (1..5).forEach { i ->
                        IconButton(onClick = { rating = i }) {
                            Icon(
                                if (i <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$i з 5",
                                tint = if (i <= rating) Color(0xFFE2B203) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = text, onValueChange = { text = it.take(500) },
                    label = { Text("Що сподобалось або ні?") },
                    minLines = 3, modifier = Modifier.fillMaxWidth(),
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    sending = true; error = null
                    onSend(rating, text) { message -> sending = false; error = message }
                },
                enabled = rating > 0 && text.isNotBlank() && !sending,
            ) { Text(if (sending) "Надсилання…" else "Надіслати") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}

/** Порівняння цін: пропозиції всіх магазинів від найдешевшої до найдорожчої. */
@Composable
private fun PriceComparison(product: Product, onAdd: (StoreOffer) -> Unit) {
    val sorted = product.offers.sortedWith(compareBy({ !it.inStock }, { it.price }))
    val best = product.bestOffer
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("Порівняння цін · ${product.offers.size} маг.", style = MaterialTheme.typography.titleMedium)
            val saving = product.maxPrice - product.minPrice
            if (saving > 0) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Outlined.Savings, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(end = 6.dp))
                    Text("Економія до ${saving.uah()} порівняно з найдорожчим магазином", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            sorted.forEach { offer ->
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                OfferRow(offer, isBest = offer.id == best?.id, onAdd = { onAdd(offer) })
            }
        }
    }
}

@Composable
private fun OfferRow(offer: StoreOffer, isBest: Boolean, onAdd: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(offer.store.name, style = MaterialTheme.typography.titleSmall)
                if (isBest) {
                    Spacer(Modifier.width(6.dp))
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
                        Text("Найкраща ціна", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Text(
                if (offer.inStock) "Доставка ${offer.deliveryDays} ${daysWord(offer.deliveryDays)} · рейтинг ${offer.store.rating}" else "Немає в наявності",
                style = MaterialTheme.typography.bodySmall,
                color = if (offer.inStock) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(horizontal = 8.dp)) {
            if (offer.oldPrice != null) {
                Text(offer.oldPrice.uah(), style = MaterialTheme.typography.bodySmall, textDecoration = TextDecoration.LineThrough, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(offer.price.uah(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (isBest) {
            Button(onClick = onAdd, enabled = offer.inStock, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Купити") }
        } else {
            OutlinedButton(onClick = onAdd, enabled = offer.inStock, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("Купити") }
        }
    }
}

fun daysWord(n: Int) = when {
    n % 10 == 1 && n % 100 != 11 -> "день"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "дні"
    else -> "днів"
}
