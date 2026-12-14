package com.goldovskyi.shopmate.server

import com.goldovskyi.shopmate.server.db.DatabaseFactory
import com.goldovskyi.shopmate.server.external.DummyJsonClient
import com.goldovskyi.shopmate.server.external.NbuClient
import com.goldovskyi.shopmate.server.external.externalHttpClient
import com.goldovskyi.shopmate.server.model.ErrorDto
import com.goldovskyi.shopmate.server.model.UserDto
import com.goldovskyi.shopmate.server.repository.CouponRepository
import com.goldovskyi.shopmate.server.repository.OrderRepository
import com.goldovskyi.shopmate.server.repository.ProductRepository
import com.goldovskyi.shopmate.server.repository.StatusRepository
import com.goldovskyi.shopmate.server.routes.authRoutes
import com.goldovskyi.shopmate.server.routes.catalogRoutes
import com.goldovskyi.shopmate.server.routes.orderRoutes
import com.goldovskyi.shopmate.server.routes.serviceRoutes
import com.goldovskyi.shopmate.server.service.ApiException
import com.goldovskyi.shopmate.server.service.AuthService
import com.goldovskyi.shopmate.server.service.CatalogService
import com.goldovskyi.shopmate.server.service.OrderService
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.bearer
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.server.routing.routing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.slf4j.event.Level
import kotlin.time.Duration.Companion.hours

/** Користувач, визначений за токеном із заголовка Authorization: Bearer <токен>. */
data class UserPrincipal(val user: UserDto)

/** Усі залежності сервера в одному місці (ручне впровадження залежностей). */
class Services(val catalog: CatalogService) {
    val products = ProductRepository()
    val coupons = CouponRepository()
    val orderRepo = OrderRepository()
    val status = StatusRepository()
    val auth = AuthService()
    val orders = OrderService(orderRepo, coupons)
}

/** Точка входу модуля Ktor (вказана в application.conf). */
fun Application.module() {
    val cfg = environment.config
    DatabaseFactory.init(
        url = cfg.property("db.url").getString(),
        user = cfg.property("db.user").getString(),
        password = cfg.property("db.password").getString(),
    )
    val http = externalHttpClient()
    val catalog = CatalogService(
        DummyJsonClient(http, cfg.property("catalog.dummyJsonUrl").getString()),
        NbuClient(http, cfg.property("catalog.nbuUrl").getString()),
    )
    val services = Services(catalog)

    runBlocking {
        catalog.seedReferenceData()
        if (cfg.property("catalog.importOnStart").getString().toBoolean() && catalog.productCount() == 0L) {
            try {
                catalog.importCatalog()
            } catch (e: Exception) {
                log.error("Не вдалося імпортувати каталог з DummyJSON: {}", e.message)
            }
        }
    }

    // Механізм оновлення даних: раз на 6 годин ціни перераховуються за свіжим курсом НБУ
    if (cfg.property("catalog.importOnStart").getString().toBoolean()) {
        launch {
            while (true) {
                delay(6.hours)
                runCatching { catalog.refreshPrices() }.onFailure { log.warn("Оновлення цін не вдалося: {}", it.message) }
            }
        }
    }

    configurePlugins(services)
    routing {
        serviceRoutes(services)
        catalogRoutes(services)
        authRoutes(services)
        orderRoutes(services)
    }
}

fun Application.configurePlugins(services: Services) {
    install(ContentNegotiation) {
        json(Json { prettyPrint = false; ignoreUnknownKeys = true; explicitNulls = false })
    }
    install(CallLogging) {
        level = Level.INFO
        format { call -> "${call.request.httpMethod.value} ${call.request.path()} -> ${call.response.status()?.value}" }
    }
    install(StatusPages) {
        exception<ApiException> { call, e -> call.respond(HttpStatusCode.fromValue(e.status), ErrorDto(e.message ?: "Помилка")) }
        exception<BadRequestException> { call, _ -> call.respond(HttpStatusCode.BadRequest, ErrorDto("Некоректний запит")) }
        exception<Throwable> { call, e ->
            call.application.log.error("Необроблена помилка", e)
            call.respond(HttpStatusCode.InternalServerError, ErrorDto("Внутрішня помилка сервера"))
        }
        status(HttpStatusCode.Unauthorized) { call, _ -> call.respond(HttpStatusCode.Unauthorized, ErrorDto("Потрібно увійти в акаунт")) }
    }
    install(Authentication) {
        bearer("auth") {
            authenticate { credential -> services.auth.userByToken(credential.token)?.let(::UserPrincipal) }
        }
    }
}
