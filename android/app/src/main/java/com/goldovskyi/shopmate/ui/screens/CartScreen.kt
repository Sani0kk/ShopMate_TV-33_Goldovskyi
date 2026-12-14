package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RemoveShoppingCart
import com.goldovskyi.shopmate.ui.components.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.CartItem
import com.goldovskyi.shopmate.ui.CartSummary
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.EmptyState
import com.goldovskyi.shopmate.ui.components.ProductImage
import com.goldovskyi.shopmate.ui.components.QuantityStepper
import com.goldovskyi.shopmate.ui.components.uah

/** Кошик: позиції по магазинах, купон і підсумок. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(viewModel: ShopViewModel, onProduct: (Long) -> Unit, onCheckout: () -> Unit, onCatalog: () -> Unit) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val message by viewModel.couponMessage.collectAsStateWithLifecycle()
    var code by remember { mutableStateOf("") }

    Column {
        TopAppBar(title = { Text(if (cart.count > 0) "Кошик · ${cart.count} тов." else "Кошик") })
        if (cart.items.isEmpty()) {
            EmptyState(Icons.Outlined.RemoveShoppingCart, "Кошик порожній", "Додайте товари з каталогу", action = "До каталогу", onAction = onCatalog)
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cart.items, key = { it.offer.id }) { item ->
                    CartRow(item, onClick = { onProduct(item.product.id) }, onQuantity = { viewModel.changeQuantity(item.offer.id, it) }, onRemove = { viewModel.removeFromCart(item.offer.id) })
                }
                item {
                    Text("Промокод", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (cart.coupon == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, placeholder = { Text("Напр. WELCOME10") }, singleLine = true, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { viewModel.applyCoupon(code) }, enabled = code.isNotBlank()) { Text("Застосувати") }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${cart.coupon!!.code} — ${cart.coupon!!.title}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.weight(1f))
                            TextButton(onClick = viewModel::removeCoupon) { Text("Скасувати") }
                        }
                    }
                    if (message != null && cart.coupon == null) {
                        Text(message!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            SummaryCard(cart, onCheckout)
        }
    }
}

@Composable
private fun CartRow(item: CartItem, onClick: () -> Unit, onQuantity: (Int) -> Unit, onRemove: () -> Unit) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            ProductImage(item.product, Modifier.size(72.dp), iconSize = 32.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.product.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(item.offer.store.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuantityStepper(item.quantity, onQuantity)
                    Spacer(Modifier.weight(1f))
                    Text(item.total.uah(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onRemove) { Icon(Icons.Outlined.Delete, contentDescription = "Видалити") }
        }
    }
}

@Composable
private fun SummaryCard(cart: CartSummary, onCheckout: () -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large.copy(bottomStart = androidx.compose.foundation.shape.CornerSize(0.dp), bottomEnd = androidx.compose.foundation.shape.CornerSize(0.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(6.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            SummaryLine("Товари", cart.subtotal.uah())
            if (cart.discount > 0) SummaryLine("Знижка за промокодом", "−${cart.discount.uah()}", MaterialTheme.colorScheme.tertiary)
            if (cart.savedByComparison > 0) SummaryLine("Зекономлено порівнянням цін", cart.savedByComparison.uah(), MaterialTheme.colorScheme.tertiary)
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("До сплати", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(cart.total.uah(), style = MaterialTheme.typography.headlineSmall)
                }
                Button(onClick = onCheckout) { Text("Оформити") }
            }
        }
    }
}

@Composable
fun SummaryLine(title: String, value: String, color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}
