package com.goldovskyi.shopmate.server.service

import com.goldovskyi.shopmate.server.db.Sessions
import com.goldovskyi.shopmate.server.db.Users
import com.goldovskyi.shopmate.server.db.dbQuery
import com.goldovskyi.shopmate.server.model.AuthResponse
import com.goldovskyi.shopmate.server.model.CouponDto
import com.goldovskyi.shopmate.server.model.OrderDto
import com.goldovskyi.shopmate.server.model.OrderRequest
import com.goldovskyi.shopmate.server.model.UserDto
import com.goldovskyi.shopmate.server.repository.CouponRepository
import com.goldovskyi.shopmate.server.repository.OrderRepository
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import java.security.SecureRandom
import java.util.HexFormat
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Помилка, яку бачить клієнт: код HTTP і зрозуміле повідомлення. */
class ApiException(val status: Int, message: String) : RuntimeException(message)

/** Реєстрація, вхід і перевірка токена. */
class AuthService {
    private val random = SecureRandom()
    private val hex = HexFormat.of()

    /** PBKDF2 з 120 000 ітерацій: навіть при витоку бази паролі неможливо швидко підібрати. */
    fun hash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return hex.formatHex(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
    }

    private fun userOf(r: ResultRow) = UserDto(r[Users.id], r[Users.name], r[Users.email], r[Users.phone], r[Users.address])

    private fun newToken(): String = ByteArray(32).also(random::nextBytes).let(hex::formatHex)

    suspend fun register(name: String, email: String, password: String): AuthResponse {
        val mail = email.trim().lowercase()
        if (name.isBlank()) throw ApiException(400, "Вкажіть ім'я")
        if (!EMAIL.matches(mail)) throw ApiException(400, "Некоректний email")
        if (password.length < 6) throw ApiException(400, "Пароль має містити щонайменше 6 символів")
        return dbQuery {
            if (Users.selectAll().where { Users.email eq mail }.any()) throw ApiException(409, "Користувач з таким email уже існує")
            val salt = ByteArray(16).also(random::nextBytes)
            val id = Users.insert {
                it[Users.name] = name.trim(); it[Users.email] = mail
                it[passwordHash] = hash(password, salt); it[Users.salt] = hex.formatHex(salt)
                it[createdAt] = System.currentTimeMillis()
            }[Users.id]
            val token = newToken()
            Sessions.insert { it[Sessions.token] = token; it[userId] = id; it[createdAt] = System.currentTimeMillis() }
            AuthResponse(token, UserDto(id, name.trim(), mail, "", ""))
        }
    }

    suspend fun login(email: String, password: String): AuthResponse = dbQuery {
        val row = Users.selectAll().where { Users.email eq email.trim().lowercase() }.singleOrNull()
            ?: throw ApiException(401, "Невірний email або пароль")
        if (hash(password, hex.parseHex(row[Users.salt])) != row[Users.passwordHash]) throw ApiException(401, "Невірний email або пароль")
        val token = newToken()
        Sessions.insert { it[Sessions.token] = token; it[userId] = row[Users.id]; it[createdAt] = System.currentTimeMillis() }
        AuthResponse(token, userOf(row))
    }

    suspend fun userByToken(token: String): UserDto? = dbQuery {
        val userId = Sessions.selectAll().where { Sessions.token eq token }.singleOrNull()?.get(Sessions.userId) ?: return@dbQuery null
        Users.selectAll().where { Users.id eq userId }.singleOrNull()?.let(::userOf)
    }

    companion object {
        private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}

/** Оформлення замовлення: ціни, наявність і купон перевіряє сервер, а не додаток. */
class OrderService(private val orders: OrderRepository, private val coupons: CouponRepository) {

    fun discountFor(coupon: CouponDto, subtotal: Double): Double = when {
        subtotal < coupon.minOrder -> 0.0
        coupon.discountPercent != null -> Math.round(subtotal * coupon.discountPercent / 100.0 * 100) / 100.0
        coupon.discountAmount != null -> minOf(coupon.discountAmount, subtotal)
        else -> 0.0
    }

    suspend fun place(userId: Long, req: OrderRequest): OrderDto {
        if (req.items.isEmpty()) throw ApiException(400, "Кошик порожній")
        if (req.items.any { it.quantity !in 1..99 }) throw ApiException(400, "Некоректна кількість товару")
        val delivery = DELIVERY[req.delivery] ?: throw ApiException(400, "Невідомий спосіб доставки")
        if (req.payment !in PAYMENTS) throw ApiException(400, "Невідомий спосіб оплати")
        if (req.delivery != "PICKUP" && req.address.isBlank()) throw ApiException(400, "Вкажіть адресу доставки")

        val wanted = req.items.groupBy { it.offerId }.mapValues { (_, v) -> v.sumOf { it.quantity } }
        val priced = orders.priceItems(wanted)
        if (priced.size != wanted.size) throw ApiException(404, "Деяких пропозицій більше немає, оновіть каталог")
        priced.firstOrNull { !it.inStock }?.let { throw ApiException(409, "Товару «${it.title}» немає в наявності в ${it.storeName}") }

        val subtotal = priced.sumOf { it.price * it.quantity }
        val coupon = req.couponCode?.takeIf { it.isNotBlank() }?.let { coupons.find(it) ?: throw ApiException(400, "Купон не знайдено") }
        val discount = coupon?.let { discountFor(it, subtotal) } ?: 0.0
        if (coupon != null && discount == 0.0) throw ApiException(400, "Купон діє від ${coupon.minOrder.toInt()} ₴")
        val status = if (req.payment == "CASH_ON_DELIVERY") "NEW" else "PAID"

        val id = orders.create(userId, priced, subtotal, discount, delivery, status, req.delivery, req.payment, req.address, coupon?.code)
        return orders.forUser(userId).first { it.id == id }
    }

    companion object {
        val DELIVERY = mapOf("NOVA_POSHTA" to 70.0, "COURIER" to 120.0, "PICKUP" to 0.0)
        val PAYMENTS = setOf("CARD", "GOOGLE_PAY", "CASH_ON_DELIVERY")
    }
}
