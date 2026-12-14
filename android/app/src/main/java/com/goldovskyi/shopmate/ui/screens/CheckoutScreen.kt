package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import com.goldovskyi.shopmate.ui.components.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.uah

/** Оформлення замовлення: контакти, доставка, оплата, підсумок. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(viewModel: ShopViewModel, onBack: () -> Unit, onDone: () -> Unit, onLogin: () -> Unit) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf(user?.name.orEmpty()) }
    var phone by remember { mutableStateOf(user?.phone.orEmpty()) }
    var address by remember { mutableStateOf(user?.address.orEmpty()) }
    var delivery by remember { mutableStateOf(DeliveryMethod.NOVA_POSHTA) }
    var payment by remember { mutableStateOf(PaymentMethod.CARD) }
    var placed by remember { mutableStateOf<Order?>(null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val valid = name.isNotBlank() && phone.length >= 10 && (delivery == DeliveryMethod.PICKUP || address.isNotBlank())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Оформлення замовлення") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") } },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (user == null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Замовлення оформлюється в акаунті, щоб воно збереглося в історії", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = onLogin) { Text("Увійти") }
                        }
                    }
                }
            }
            item { Text("Контактні дані", style = MaterialTheme.typography.titleMedium) }
            item { OutlinedTextField(name, { name = it }, label = { Text("Ім'я та прізвище") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = it }, label = { Text("Телефон") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }

            item { Text("Доставка", style = MaterialTheme.typography.titleMedium) }
            item {
                OptionsCard(DeliveryMethod.entries, delivery, { delivery = it }) { d ->
                    Text(d.title, modifier = Modifier.weight(1f))
                    Text(if (d.price == 0.0) "безкоштовно" else d.price.uah(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (delivery != DeliveryMethod.PICKUP) {
                item {
                    OutlinedTextField(
                        address, { address = it },
                        label = { Text(if (delivery == DeliveryMethod.COURIER) "Адреса" else "Місто і номер відділення") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item { Text("Оплата", style = MaterialTheme.typography.titleMedium) }
            item { OptionsCard(PaymentMethod.entries, payment, { payment = it }) { p -> Text(p.title) } }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        SummaryLine("Товари (${cart.count})", cart.subtotal.uah())
                        if (cart.discount > 0) SummaryLine("Знижка ${cart.coupon?.code}", "−${cart.discount.uah()}", MaterialTheme.colorScheme.tertiary)
                        SummaryLine("Доставка", if (delivery.price == 0.0) "0 ₴" else delivery.price.uah())
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Разом", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text((cart.total + delivery.price).uah(), style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }
            }
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) } }
            item {
                Button(
                    onClick = {
                        sending = true
                        error = null
                        viewModel.placeOrder(delivery, payment, if (delivery == DeliveryMethod.PICKUP) "Самовивіз" else address) { result ->
                            sending = false
                            result.onSuccess { placed = it }.onFailure { error = it.message }
                        }
                    },
                    enabled = valid && cart.items.isNotEmpty() && user != null && !sending,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (sending) "Надсилаємо замовлення…" else "Підтвердити замовлення") }
            }
        }
    }

    placed?.let { order ->
        AlertDialog(
            onDismissRequest = { placed = null; onDone() },
            icon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
            title = { Text("Замовлення № ${order.id} оформлено") },
            text = { Text("Сума ${order.total.uah()}. Статус: ${order.status.title}. Замовлення збережено в історії покупок.") },
            confirmButton = { TextButton(onClick = { placed = null; onDone() }) { Text("До моїх замовлень") } },
        )
    }
}

/** Картка з варіантами вибору (радіокнопки). */
@Composable
private fun <T> OptionsCard(options: List<T>, selected: T, onSelect: (T) -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.(T) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        options.forEach { o ->
            Row(
                Modifier.fillMaxWidth().selectable(selected = o == selected, onClick = { onSelect(o) }, role = Role.RadioButton).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = o == selected, onClick = null)
                androidx.compose.foundation.layout.Spacer(Modifier.padding(4.dp))
                content(o)
            }
        }
    }
}
