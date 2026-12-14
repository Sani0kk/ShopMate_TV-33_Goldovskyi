package com.goldovskyi.shopmate.server.routes

import com.goldovskyi.shopmate.server.Services
import com.goldovskyi.shopmate.server.UserPrincipal
import com.goldovskyi.shopmate.server.model.LoginRequest
import com.goldovskyi.shopmate.server.model.NewReviewRequest
import com.goldovskyi.shopmate.server.model.OrderRequest
import com.goldovskyi.shopmate.server.model.RegisterRequest
import com.goldovskyi.shopmate.server.service.ApiException
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.principal
import io.ktor.server.plugins.origin
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.application.ApplicationCall
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route

/*
 * REST API сервера ShopMate. Усі відповіді — JSON.
 *   GET  /api/status                      — стан сервера і каталогу
 *   GET  /api/products?q=&category=       — список товарів з пропозиціями магазинів
 *   GET  /api/products/{id}               — товар з відгуками
 *   GET  /api/products/barcode/{code}     — пошук товару за штрих-кодом
 *   POST /api/products/{id}/reviews       — новий відгук (потрібен вхід)
 *   GET  /api/categories                  — кількість товарів у категоріях
 *   GET  /api/coupons                     — доступні купони
 *   POST /api/auth/register, /api/auth/login, GET /api/me
 *   GET  /api/orders, POST /api/orders    — історія і нове замовлення (потрібен вхід)
 */

private fun ApplicationCall.user() = principal<UserPrincipal>()!!.user
private fun ApplicationCall.idParam(): Long = parameters["id"]?.toLongOrNull() ?: throw ApiException(400, "Некоректний ідентифікатор")

fun Route.serviceRoutes(s: Services) {
    get("/api/status") { call.respond(s.status.status()) }
    // Ручне оновлення цін — лише з того ж комп'ютера, на якому працює сервер
    post("/api/admin/refresh-prices") {
        val host = call.request.origin.remoteHost
        if (host !in setOf("127.0.0.1", "localhost", "0:0:0:0:0:0:0:1")) throw ApiException(403, "Доступ заборонено")
        call.respond(mapOf("usdRate" to s.catalog.refreshPrices()))
    }
}

fun Route.catalogRoutes(s: Services) {
    route("/api/products") {
        get {
            val p = call.request.queryParameters
            val limit = (p["limit"]?.toIntOrNull() ?: 500).coerceIn(1, 500)
            val offset = (p["offset"]?.toLongOrNull() ?: 0L).coerceAtLeast(0)
            call.respond(s.products.list(p["q"], p["category"], limit, offset))
        }
        get("/{id}") {
            call.respond(s.products.details(call.idParam()) ?: throw ApiException(404, "Товар не знайдено"))
        }
        get("/barcode/{code}") {
            val code = call.parameters["code"].orEmpty()
            call.respond(s.products.byBarcode(code) ?: throw ApiException(404, "Товар зі штрих-кодом $code не знайдено"))
        }
        authenticate("auth") {
            post("/{id}/reviews") {
                val id = call.idParam()
                val req = call.receive<NewReviewRequest>()
                if (req.rating !in 1..5) throw ApiException(400, "Оцінка має бути від 1 до 5")
                if (req.text.isBlank()) throw ApiException(400, "Напишіть текст відгуку")
                if (!s.products.exists(id)) throw ApiException(404, "Товар не знайдено")
                val user = call.user()
                call.respond(HttpStatusCode.Created, s.products.addReview(id, user.id, user.name, req.rating, req.text.trim()))
            }
        }
    }
    get("/api/categories") { call.respond(s.products.categories()) }
    get("/api/coupons") { call.respond(s.coupons.all()) }
}

fun Route.authRoutes(s: Services) {
    post("/api/auth/register") {
        val req = call.receive<RegisterRequest>()
        call.respond(HttpStatusCode.Created, s.auth.register(req.name, req.email, req.password))
    }
    post("/api/auth/login") {
        val req = call.receive<LoginRequest>()
        call.respond(s.auth.login(req.email, req.password))
    }
    authenticate("auth") {
        get("/api/me") { call.respond(call.user()) }
    }
}

fun Route.orderRoutes(s: Services) {
    authenticate("auth") {
        get("/api/orders") { call.respond(s.orderRepo.forUser(call.user().id)) }
        post("/api/orders") {
            val req = call.receive<OrderRequest>()
            call.respond(HttpStatusCode.Created, s.orders.place(call.user().id, req))
        }
    }
}
