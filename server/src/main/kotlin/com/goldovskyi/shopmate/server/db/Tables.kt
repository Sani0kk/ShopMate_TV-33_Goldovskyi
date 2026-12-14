package com.goldovskyi.shopmate.server.db

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table

/**
 * Схема бази даних PostgreSQL (бібліотека Exposed).
 * Таблиці каталогу заповнюються імпортом з DummyJSON, решта — діями користувачів.
 */

object Stores : Table("stores") {
    val id = long("id")
    val name = varchar("name", 100)
    val rating = double("rating")
    override val primaryKey = PrimaryKey(id)
}

object Products : Table("products") {
    val id = long("id")
    val title = varchar("title", 200)
    val brand = varchar("brand", 100)
    val category = varchar("category", 30)
    val sourceCategory = varchar("source_category", 50)
    val description = text("description")
    val rating = double("rating")
    val imageUrl = varchar("image_url", 500).nullable()
    val barcode = varchar("barcode", 32).nullable().index()
    /** Характеристики у форматі JSON-об'єкта. */
    val specs = text("specs")
    val priceUsd = double("price_usd")
    val discountPercent = double("discount_percent")
    val stock = integer("stock")
    val updatedAt = long("updated_at")
    override val primaryKey = PrimaryKey(id)
}

object Offers : Table("offers") {
    val id = long("id")
    val productId = long("product_id").references(Products.id, onDelete = ReferenceOption.CASCADE).index()
    val storeId = long("store_id").references(Stores.id, onDelete = ReferenceOption.CASCADE)
    val price = double("price")
    val oldPrice = double("old_price").nullable()
    val inStock = bool("in_stock")
    val deliveryDays = integer("delivery_days")
    override val primaryKey = PrimaryKey(id)
}

object Users : Table("users") {
    val id = long("id").autoIncrement()
    val name = varchar("name", 100)
    val email = varchar("email", 150).uniqueIndex()
    /** Пароль не зберігається: лише сіль і хеш PBKDF2. */
    val passwordHash = varchar("password_hash", 128)
    val salt = varchar("salt", 64)
    val phone = varchar("phone", 30).default("")
    val address = varchar("address", 200).default("")
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(id)
}

object Reviews : Table("reviews") {
    val id = long("id").autoIncrement()
    val productId = long("product_id").references(Products.id, onDelete = ReferenceOption.CASCADE).index()
    val userId = long("user_id").references(Users.id, onDelete = ReferenceOption.SET_NULL).nullable()
    val author = varchar("author", 100)
    val rating = integer("rating")
    val text = text("text")
    val date = varchar("date", 10)
    override val primaryKey = PrimaryKey(id)
}

/** Сесії: токен, який додаток передає в заголовку Authorization. */
object Sessions : Table("sessions") {
    val token = varchar("token", 64)
    val userId = long("user_id").references(Users.id, onDelete = ReferenceOption.CASCADE)
    val createdAt = long("created_at")
    override val primaryKey = PrimaryKey(token)
}

object Coupons : Table("coupons") {
    val code = varchar("code", 30)
    val title = varchar("title", 150)
    val discountPercent = integer("discount_percent").nullable()
    val discountAmount = double("discount_amount").nullable()
    val minOrder = double("min_order")
    val validUntil = varchar("valid_until", 10)
    override val primaryKey = PrimaryKey(code)
}

object Orders : Table("orders") {
    val id = long("id").autoIncrement()
    val userId = long("user_id").references(Users.id, onDelete = ReferenceOption.CASCADE).index()
    val date = varchar("date", 10)
    val subtotal = double("subtotal")
    val discount = double("discount")
    val deliveryPrice = double("delivery_price")
    val status = varchar("status", 20)
    val delivery = varchar("delivery", 30)
    val payment = varchar("payment", 30)
    val address = varchar("address", 200)
    val couponCode = varchar("coupon_code", 30).nullable()
    override val primaryKey = PrimaryKey(id)
}

object OrderItems : Table("order_items") {
    val id = long("id").autoIncrement()
    val orderId = long("order_id").references(Orders.id, onDelete = ReferenceOption.CASCADE).index()
    val offerId = long("offer_id")
    val productId = long("product_id")
    val productTitle = varchar("product_title", 200)
    val storeName = varchar("store_name", 100)
    val price = double("price")
    val quantity = integer("quantity")
    override val primaryKey = PrimaryKey(id)
}

/** Службова таблиця: курс валют і час останнього імпорту. */
object Settings : Table("settings") {
    val key = varchar("key", 50)
    val value = varchar("value", 200)
    override val primaryKey = PrimaryKey(key)
}

val allTables = arrayOf(Stores, Products, Offers, Users, Reviews, Sessions, Coupons, Orders, OrderItems, Settings)
