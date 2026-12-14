package com.goldovskyi.shopmate.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingBag
import com.goldovskyi.shopmate.ui.components.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.OrderStatus
import com.goldovskyi.shopmate.ui.ShopViewModel
import com.goldovskyi.shopmate.ui.components.MenuRow
import com.goldovskyi.shopmate.ui.components.uah

/** Профіль: дані користувача і вхід у другорядні розділи меню. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: ShopViewModel, onOrders: () -> Unit, onCoupons: () -> Unit, onWishlist: () -> Unit, onLogin: () -> Unit) {
    val user by viewModel.user.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlist.collectAsStateWithLifecycle()
    var notifications by remember { mutableStateOf(true) }

    Column(Modifier.verticalScroll(rememberScrollState())) {
        TopAppBar(title = { Text("Профіль") })
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                    Text(
                        user?.name?.split(" ")?.mapNotNull { it.firstOrNull() }?.take(2)?.joinToString("") ?: "?",
                        color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge,
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(user?.name ?: "Гість", style = MaterialTheme.typography.titleMedium)
                    Text(user?.email ?: "Увійдіть, щоб зберігати замовлення", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        MenuRow(Icons.AutoMirrored.Outlined.ReceiptLong, "Мої замовлення", "Історія покупок: ${orders.size}", onClick = onOrders)
        MenuRow(Icons.Outlined.FavoriteBorder, "Список бажань", "Товарів: ${wishlist.size}", onClick = onWishlist)
        MenuRow(Icons.Outlined.ConfirmationNumber, "Купони та промокоди", "Доступно: ${viewModel.coupons.size}", onClick = onCoupons)
        MenuRow(Icons.Outlined.LocationOn, "Адреса доставки", user?.address ?: "Не вказано", onClick = {})
        MenuRow(Icons.Outlined.Notifications, "Сповіщення про зниження цін", onClick = { notifications = !notifications }) {
            Switch(checked = notifications, onCheckedChange = { notifications = it })
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        if (user != null) {
            MenuRow(Icons.AutoMirrored.Outlined.Logout, "Вийти", onClick = viewModel::signOut)
        } else {
            MenuRow(Icons.AutoMirrored.Outlined.Login, "Увійти або зареєструватися", onClick = onLogin)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад") } },
    )
}

/** Історія покупок. */
@Composable
fun OrdersScreen(viewModel: ShopViewModel, onBack: () -> Unit) {
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    Column {
        BackBar("Мої замовлення", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(orders, key = { it.id }) { OrderCard(it) }
        }
    }
}

@Composable
private fun OrderCard(order: Order) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.ShoppingBag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Замовлення № ${order.id}", style = MaterialTheme.typography.titleSmall)
                    Text(order.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusChip(order.status)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            order.items.forEach {
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("${it.productTitle} × ${it.quantity}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text((it.price * it.quantity).uah(), style = MaterialTheme.typography.bodyMedium)
                }
                Text(it.storeName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text("${order.delivery.title} · ${order.payment.title}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (order.couponCode != null) Text("Промокод ${order.couponCode}: −${order.discount.uah()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
            Row(Modifier.padding(top = 4.dp)) {
                Text("Разом", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(order.total.uah(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatusChip(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
        OrderStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        OrderStatus.SHIPPED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    }
    Surface(color = bg, shape = MaterialTheme.shapes.small) {
        Text(status.title, color = fg, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

/** Купони: можна скопіювати код і перейти в кошик. */
@Composable
fun CouponsScreen(viewModel: ShopViewModel, onBack: () -> Unit, onUse: () -> Unit) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    Column {
        BackBar("Купони та промокоди", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(viewModel.coupons, key = { it.code }) { c ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                        Text("Діє до ${c.validUntil}" + if (c.minOrder > 0) " · від ${c.minOrder.uah()}" else "", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.small) {
                                Text(c.code, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                            IconButton(onClick = { clipboard.setText(AnnotatedString(c.code)) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Копіювати код")
                            }
                            Spacer(Modifier.weight(1f))
                            Button(onClick = { viewModel.applyCoupon(c.code); onUse() }) { Text("Застосувати") }
                        }
                    }
                }
            }
        }
    }
}

/** Вхід і реєстрація через сервер: пароль перевіряє сервер, у додатку зберігається лише токен сесії. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(viewModel: ShopViewModel, onBack: () -> Unit) {
    var mode by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val emailOk = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    val valid = emailOk && password.length >= 6 && (mode == 0 || name.isNotBlank())

    Column(Modifier.fillMaxSize()) {
        BackBar(if (mode == 0) "Вхід" else "Реєстрація", onBack)
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Вхід", "Реєстрація").forEachIndexed { i, t ->
                    SegmentedButton(selected = mode == i, onClick = { mode = i }, shape = SegmentedButtonDefaults.itemShape(i, 2, MaterialTheme.shapes.small)) { Text(t) }
                }
            }
            if (mode == 1) OutlinedTextField(name, { name = it }, label = { Text("Ім'я") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                email, { email = it.trim() }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                isError = email.isNotEmpty() && !emailOk,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            OutlinedTextField(
                password, { password = it }, label = { Text("Пароль (мін. 6 символів)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    sending = true
                    error = null
                    val done: (Result<*>) -> Unit = { r -> sending = false; r.onSuccess { onBack() }.onFailure { error = it.message } }
                    if (mode == 0) viewModel.signIn(email, password, done) else viewModel.register(name, email, password, done)
                },
                enabled = valid && !sending,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (sending) "Зачекайте…" else if (mode == 0) "Увійти" else "Створити акаунт")
            }
        }
    }
}
