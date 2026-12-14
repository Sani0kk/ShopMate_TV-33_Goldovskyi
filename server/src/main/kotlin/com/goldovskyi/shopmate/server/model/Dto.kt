package com.goldovskyi.shopmate.server.model

import kotlinx.serialization.Serializable

/*
 * Об'єкти передачі даних (DTO): саме в такому вигляді сервер приймає і віддає JSON.
 * Ті самі поля має клієнт Android у файлі RemoteDto.kt.
 */

@Serializable
data class OfferDto(
    val id: Long,
    val productId: Long,
    val storeId: Long,
    val storeName: String,
    val storeRating: Double,
    val price: Double,
    val oldPrice: Double? = null,
    val inStock: Boolean,
    val deliveryDays: Int,
)

@Serializable
data class ProductDto(
    val id: Long,
    val title: String,
    val brand: String,
    val category: String,
    val description: String,
    val rating: Double,
    val reviewsCount: Int,
    val imageUrl: String? = null,
    val barcode: String? = null,
    val specs: Map<String, String> = emptyMap(),
    val offers: List<OfferDto> = emptyList(),
)

@Serializable
data class ReviewDto(
    val id: Long,
    val productId: Long,
    val author: String,
    val rating: Int,
    val text: String,
    val date: String,
)

@Serializable
data class ProductDetailsDto(val product: ProductDto, val reviews: List<ReviewDto>)

@Serializable
data class NewReviewRequest(val rating: Int, val text: String)

@Serializable
data class CouponDto(
    val code: String,
    val title: String,
    val discountPercent: Int? = null,
    val discountAmount: Double? = null,
    val minOrder: Double,
    val validUntil: String,
)

@Serializable
data class UserDto(val id: Long, val name: String, val email: String, val phone: String, val address: String)

@Serializable
data class RegisterRequest(val name: String, val email: String, val password: String)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class OrderItemRequest(val offerId: Long, val quantity: Int)

@Serializable
data class OrderRequest(
    val items: List<OrderItemRequest>,
    val delivery: String,
    val payment: String,
    val address: String,
    val couponCode: String? = null,
)

@Serializable
data class OrderItemDto(
    val productId: Long,
    val productTitle: String,
    val storeName: String,
    val price: Double,
    val quantity: Int,
)

@Serializable
data class OrderDto(
    val id: Long,
    val date: String,
    val items: List<OrderItemDto>,
    val subtotal: Double,
    val discount: Double,
    val deliveryPrice: Double,
    val status: String,
    val delivery: String,
    val payment: String,
    val address: String,
    val couponCode: String? = null,
)

@Serializable
data class StatusDto(val status: String, val products: Long, val offers: Long, val users: Long, val usdRate: Double?, val importedAt: String?)

@Serializable
data class ErrorDto(val error: String)
