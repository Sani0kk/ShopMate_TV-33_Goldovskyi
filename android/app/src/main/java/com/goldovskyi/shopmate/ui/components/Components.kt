package com.goldovskyi.shopmate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goldovskyi.shopmate.data.model.Category
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.ui.theme.BgNeutral
import com.goldovskyi.shopmate.ui.theme.Border
import com.goldovskyi.shopmate.ui.theme.Green
import com.goldovskyi.shopmate.ui.theme.RedSubtle
import com.goldovskyi.shopmate.ui.theme.Star
import com.goldovskyi.shopmate.ui.theme.TextSubtle
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/* ---------- Форматування ---------- */

private val priceFormat = DecimalFormat("#,##0.##", DecimalFormatSymbols().apply { groupingSeparator = ' '; decimalSeparator = ',' })

/** Ціна у форматі «2 899 ₴». */
fun Double.uah(): String = "${priceFormat.format(this)} ₴"

/* ---------- Кнопки з прямими кутами (у Material3 вони за замовчуванням «таблетки») ---------- */

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.Button(
    onClick = onClick, modifier = modifier, enabled = enabled,
    shape = MaterialTheme.shapes.small, contentPadding = contentPadding, content = content,
)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = androidx.compose.material3.OutlinedButton(
    onClick = onClick, modifier = modifier, enabled = enabled,
    shape = MaterialTheme.shapes.small, contentPadding = contentPadding,
    border = BorderStroke(1.dp, Border), content = content,
)

/* ---------- Категорії ---------- */

fun Category.icon(): ImageVector = when (this) {
    Category.ELECTRONICS -> Icons.Outlined.Devices
    Category.HOME -> Icons.Outlined.Kitchen
    Category.FASHION -> Icons.Outlined.Checkroom
    Category.BEAUTY -> Icons.Outlined.Spa
    Category.SPORTS -> Icons.Outlined.FitnessCenter
    Category.GROCERIES -> Icons.Outlined.LocalGroceryStore
}

/** Пара кольорів категорії: світлий фон і насичений колір іконки (акцентна палітра Atlassian). */
fun Category.colors(): Pair<Color, Color> = when (this) {
    Category.ELECTRONICS -> Color(0xFFE9F2FF) to Color(0xFF0C66E4)
    Category.HOME -> Color(0xFFE7F9FF) to Color(0xFF206A83)
    Category.FASHION -> Color(0xFFF3F0FF) to Color(0xFF5E4DB2)
    Category.BEAUTY -> Color(0xFFFFECF8) to Color(0xFF943D73)
    Category.SPORTS -> Color(0xFFDCFFF1) to Color(0xFF216E4E)
    Category.GROCERIES -> Color(0xFFFFF3EB) to Color(0xFFA54800)
}

/* ---------- Елементи товару ---------- */

/**
 * Зображення товару. Фото завантажує бібліотека Coil з CDN DummyJSON (розділ 7) і кешує на диску.
 * Поки фото вантажиться або якщо його немає, показується плашка категорії.
 */
@Composable
fun ProductImage(product: Product, modifier: Modifier = Modifier, iconSize: Dp = 40.dp) {
    val (bg, fg) = product.category.colors()
    Box(
        modifier = modifier.clip(MaterialTheme.shapes.small).background(if (product.imageUrl != null) BgNeutral else bg),
        contentAlignment = Alignment.Center,
    ) {
        if (product.imageUrl != null) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.title,
                contentScale = ContentScale.Fit,
                placeholder = ColorPainter(bg),
                modifier = Modifier.fillMaxSize().padding(6.dp),
            )
        } else {
            Icon(product.category.icon(), contentDescription = null, tint = fg, modifier = Modifier.size(iconSize))
        }
    }
}

/** Лозенж — маленька плоска мітка з великими літерами, як у Jira та Confluence. */
@Composable
fun Lozenge(text: String, background: Color, color: Color, modifier: Modifier = Modifier) {
    Surface(color = background, shape = MaterialTheme.shapes.small, modifier = modifier) {
        Text(
            text.uppercase(), color = color, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

@Composable
fun DiscountBadge(percent: Int, modifier: Modifier = Modifier) =
    Lozenge("−$percent%", background = Green, color = Color.White, modifier = modifier)

@Composable
fun RatingRow(rating: Double, reviews: Int? = null, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(Icons.Filled.Star, contentDescription = null, tint = Star, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(String.format("%.1f", rating).replace('.', ','), style = MaterialTheme.typography.labelMedium)
        if (reviews != null) {
            Text(" · $reviews відг.", style = MaterialTheme.typography.labelMedium, color = TextSubtle)
        }
    }
}

@Composable
fun StarsInput(rating: Int, modifier: Modifier = Modifier) {
    Row(modifier) {
        repeat(5) { i ->
            Icon(
                Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(14.dp),
                tint = if (i < rating) Star else Border,
            )
        }
    }
}

/** Ціна «від» з перекресленою старою ціною найвигіднішої пропозиції. */
@Composable
fun PriceBlock(product: Product, modifier: Modifier = Modifier) {
    val best = product.bestOffer
    Column(modifier) {
        if (best?.oldPrice != null && best.oldPrice > best.price) {
            Text(
                best.oldPrice.uah(), style = MaterialTheme.typography.bodySmall,
                color = TextSubtle, textDecoration = TextDecoration.LineThrough,
            )
        }
        Text(
            if (product.offers.size > 1) "від ${product.minPrice.uah()}" else product.minPrice.uah(),
            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
        )
    }
}

/** Плоска картка з тонкою рамкою замість тіні. */
@Composable
fun FlatCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    val border = BorderStroke(1.dp, Border)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, colors = colors, border = border) { content() }
    } else {
        Card(modifier = modifier, shape = MaterialTheme.shapes.medium, colors = colors, border = border) { content() }
    }
}

/** Картка товару для сіток каталогу, головної та обраного. */
@Composable
fun ProductCard(
    product: Product,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlatCard(modifier = modifier, onClick = onClick) {
        Column(Modifier.padding(8.dp)) {
            Box {
                ProductImage(product, Modifier.fillMaxWidth().height(104.dp))
                if (product.maxDiscount > 0) DiscountBadge(product.maxDiscount, Modifier.padding(6.dp))
                IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                    Icon(
                        if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Обране",
                        tint = if (isFavorite) MaterialTheme.colorScheme.secondary else TextSubtle,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(product.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp))
            Spacer(Modifier.height(2.dp))
            RatingRow(product.rating, product.reviewsCount)
            Text(
                "${product.offers.size} ${storesWord(product.offers.size)}",
                style = MaterialTheme.typography.bodySmall, color = TextSubtle,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                PriceBlock(product, Modifier.weight(1f))
                OutlinedIconButton(
                    onClick = onAddToCart, modifier = Modifier.size(32.dp),
                    shape = MaterialTheme.shapes.small, border = BorderStroke(1.dp, Border),
                ) {
                    Icon(Icons.Outlined.AddShoppingCart, contentDescription = "У кошик", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

fun storesWord(n: Int) = when {
    n % 10 == 1 && n % 100 != 11 -> "магазин"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "магазини"
    else -> "магазинів"
}

/** Перемикач кількості в кошику. */
@Composable
fun QuantityStepper(quantity: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.border(1.dp, Border, MaterialTheme.shapes.small),
    ) {
        IconButton(onClick = { onChange(quantity - 1) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.Remove, contentDescription = "Менше", modifier = Modifier.size(16.dp))
        }
        Text("$quantity", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 8.dp))
        IconButton(onClick = { onChange(quantity + 1) }, modifier = Modifier.size(30.dp)) {
            Icon(Icons.Outlined.Add, contentDescription = "Більше", modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (action != null) TextButton(onClick = onAction, shape = MaterialTheme.shapes.small) { Text(action) }
    }
}

/** Порожній стан: кошик чи обране без товарів. */
@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSubtle)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(action) }
        }
    }
}

/** Рядок меню профілю. */
@Composable
fun MenuRow(icon: ImageVector, title: String, subtitle: String? = null, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = TextSubtle, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSubtle)
        }
        trailing?.invoke()
    }
}

/** Повідомлення про помилку синхронізації в стилі Atlassian: червона смуга зліва і кнопка повтору. */
@Composable
fun SyncErrorBanner(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).background(RedSubtle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).height(56.dp).background(MaterialTheme.colorScheme.error))
        Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp))
        TextButton(onClick = onRetry, shape = MaterialTheme.shapes.small) { Text("Повторити") }
    }
}
