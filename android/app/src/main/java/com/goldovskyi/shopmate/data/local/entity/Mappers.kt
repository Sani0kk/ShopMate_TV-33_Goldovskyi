package com.goldovskyi.shopmate.data.local.entity

import com.goldovskyi.shopmate.data.model.Coupon
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.OrderItem
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.model.Review
import com.goldovskyi.shopmate.data.model.Store
import com.goldovskyi.shopmate.data.model.StoreOffer
import com.goldovskyi.shopmate.data.model.User

/** Перетворення між сутностями Room і доменними моделями в обидва боки. */

fun StoreEntity.toDomain() = Store(id, name, rating)
fun Store.toEntity() = StoreEntity(id, name, rating)

fun OfferWithStore.toDomain() = StoreOffer(
    id = offer.id,
    productId = offer.productId,
    store = store.toDomain(),
    price = offer.price,
    oldPrice = offer.oldPrice,
    inStock = offer.inStock,
    deliveryDays = offer.deliveryDays,
)

fun StoreOffer.toEntity() = OfferEntity(id, productId, store.id, price, oldPrice, inStock, deliveryDays)

fun ProductWithOffers.toDomain() = Product(
    id = product.id,
    title = product.title,
    brand = product.brand,
    category = product.category,
    description = product.description,
    rating = product.rating,
    reviewsCount = product.reviewsCount,
    offers = offers.map { it.toDomain() },
    specs = product.specs,
    imageUrl = product.imageUrl,
    barcode = product.barcode,
)

fun Product.toEntity() = ProductEntity(id, title, brand, category, description, rating, reviewsCount, specs, imageUrl, barcode)

fun ReviewEntity.toDomain() = Review(id, productId, author, rating, text, date)
fun Review.toEntity() = ReviewEntity(id, productId, author, rating, text, date)

fun CouponEntity.toDomain() = Coupon(code, title, discountPercent, discountAmount, minOrder, validUntil)
fun Coupon.toEntity() = CouponEntity(code, title, discountPercent, discountAmount, minOrder, validUntil)

fun OrderWithItems.toDomain() = Order(
    id = order.id,
    date = order.date,
    items = items.map { OrderItem(it.productId, it.productTitle, it.storeName, it.price, it.quantity) },
    subtotal = order.subtotal,
    discount = order.discount,
    deliveryPrice = order.deliveryPrice,
    status = order.status,
    delivery = order.delivery,
    payment = order.payment,
    address = order.address,
    couponCode = order.couponCode,
)

fun Order.toEntity() = OrderEntity(id, date, subtotal, discount, deliveryPrice, status, delivery, payment, address, couponCode)
fun Order.itemEntities() = items.map { OrderItemEntity(orderId = id, productId = it.productId, productTitle = it.productTitle, storeName = it.storeName, price = it.price, quantity = it.quantity) }

fun UserEntity.toDomain() = User(id, name, email, phone, address)
fun User.toEntity() = UserEntity(id, name, email, phone, address)
