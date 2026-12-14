package com.goldovskyi.shopmate.data.repository

import com.goldovskyi.shopmate.data.local.AppDatabase
import com.goldovskyi.shopmate.data.local.entity.CartItemEntity
import com.goldovskyi.shopmate.data.local.entity.OrderWithItems
import com.goldovskyi.shopmate.data.local.entity.WishlistItemEntity
import com.goldovskyi.shopmate.data.local.entity.toDomain
import com.goldovskyi.shopmate.data.model.CartItem
import com.goldovskyi.shopmate.data.model.Coupon
import com.goldovskyi.shopmate.data.model.DeliveryMethod
import com.goldovskyi.shopmate.data.model.Order
import com.goldovskyi.shopmate.data.model.PaymentMethod
import com.goldovskyi.shopmate.data.model.Product
import com.goldovskyi.shopmate.data.model.Review
import com.goldovskyi.shopmate.data.model.User
import com.goldovskyi.shopmate.data.remote.LoginRequest
import com.goldovskyi.shopmate.data.remote.NewReviewRequest
import com.goldovskyi.shopmate.data.remote.OrderItemRequest
import com.goldovskyi.shopmate.data.remote.OrderRequest
import com.goldovskyi.shopmate.data.remote.RegisterRequest
import com.goldovskyi.shopmate.data.remote.SessionStore
import com.goldovskyi.shopmate.data.remote.ShopApi
import com.goldovskyi.shopmate.data.remote.itemEntities
import com.goldovskyi.shopmate.data.remote.storeEntity
import com.goldovskyi.shopmate.data.remote.toEntity
import com.goldovskyi.shopmate.data.remote.userMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Репозиторій «спершу локально» (offline-first).
 * Екрани завжди читають дані з Room, тому працюють і без мережі.
 * Сервер лише оновлює локальну базу: при старті, потягуванні вниз і відкритті картки товару.
 */
class OfflineFirstShopRepository(
    private val db: AppDatabase,
    private val api: ShopApi,
    private val session: SessionStore,
    private val scope: CoroutineScope,
) : ShopRepository {

    private val catalog = db.catalogDao()
    private val cartDao = db.cartDao()
    /** Зміни кошика виконуються по черзі: два швидкі натискання «У кошик» не загублять одне одне. */
    private val cartLock = Mutex()

    override val products: StateFlow<List<Product>> = catalog.observeProducts()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Позиція кошика зберігає лише id пропозиції, товар і ціну беремо з актуального каталогу. */
    override val cart: StateFlow<List<CartItem>> = combine(products, cartDao.observe()) { list, items ->
        val byOffer = list.flatMap { p -> p.offers.map { it.id to (p to it) } }.toMap()
        items.mapNotNull { e -> byOffer[e.offerId]?.let { (p, o) -> CartItem(p, o, e.quantity) } }
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val wishlist: StateFlow<Set<Long>> = db.wishlistDao().observe()
        .map { list -> list.map { it.productId }.toSet() }
        .stateIn(scope, SharingStarted.Eagerly, emptySet())

    override val orders: StateFlow<List<Order>> = db.orderDao().observe()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    override val user: StateFlow<User?> = db.userDao().observe()
        .map { it?.toDomain() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private val couponList: StateFlow<List<Coupon>> = db.couponDao().observe()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())
    override val coupons: List<Coupon> get() = couponList.value

    private val _sync = MutableStateFlow(SyncState())
    override val sync: StateFlow<SyncState> = _sync.asStateFlow()

    override fun product(id: Long) = products.value.firstOrNull { it.id == id }

    override fun reviews(productId: Long): Flow<List<Review>> =
        catalog.observeReviews(productId).map { list -> list.map { it.toDomain() } }

    /** Повна синхронізація: каталог, купони і (для авторизованого користувача) замовлення. */
    override suspend fun refresh() {
        _sync.update { it.copy(refreshing = true, error = null) }
        try {
            val remote = api.products()
            val offers = remote.flatMap { it.offers }
            catalog.replaceCatalog(
                stores = offers.map { it.storeEntity() }.distinctBy { it.id },
                products = remote.map { it.toEntity() },
                offers = offers.map { it.toEntity() },
            )
            db.couponDao().replaceAll(api.coupons().map { it.toEntity() })
            if (session.token != null) syncOrders()
            _sync.update { SyncState(refreshing = false, lastSync = System.currentTimeMillis()) }
        } catch (e: Exception) {
            _sync.update { it.copy(refreshing = false, error = e.userMessage()) }
        }
    }

    /** Оновлення однієї картки товару разом з відгуками. Помилка не заважає показати кешовані дані. */
    override suspend fun refreshProduct(id: Long) {
        runCatching { api.product(id) }.onSuccess { d ->
            catalog.replaceProduct(
                stores = d.product.offers.map { it.storeEntity() }.distinctBy { it.id },
                product = d.product.toEntity(),
                offers = d.product.offers.map { it.toEntity() },
                reviews = d.reviews.map { it.toEntity() },
            )
        }
    }

    override suspend fun findByBarcode(code: String): Result<Long> = runCatching {
        products.value.firstOrNull { it.barcode == code }?.id ?: api.byBarcode(code).id
    }.recoverCatching { throw IllegalStateException(it.userMessage()) }

    private suspend fun syncOrders() {
        val remote = api.orders()
        db.orderDao().replaceAll(remote.map { it.toEntity() }, remote.flatMap { it.itemEntities() })
    }

    override fun addToCart(productId: Long, offerId: Long) {
        scope.launch {
            cartLock.withLock {
                val existing = cartDao.find(offerId)
                if (existing != null) cartDao.setQuantity(offerId, existing.quantity + 1)
                else cartDao.upsert(CartItemEntity(offerId = offerId, quantity = 1))
            }
        }
    }

    override fun changeQuantity(offerId: Long, quantity: Int) {
        scope.launch { cartLock.withLock { if (quantity <= 0) cartDao.delete(offerId) else cartDao.setQuantity(offerId, quantity) } }
    }

    override fun removeFromCart(offerId: Long) {
        scope.launch { cartLock.withLock { cartDao.delete(offerId) } }
    }

    override fun toggleWishlist(productId: Long) {
        scope.launch {
            val dao = db.wishlistDao()
            if (productId in wishlist.value) dao.delete(productId)
            else dao.upsert(WishlistItemEntity(productId, product(productId)?.minPrice ?: 0.0))
        }
    }

    override fun findCoupon(code: String) = coupons.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }

    /** Замовлення оформлює сервер: він перевіряє ціни, наявність і купон, а додаток лише зберігає результат. */
    override suspend fun placeOrder(delivery: DeliveryMethod, payment: PaymentMethod, address: String, coupon: Coupon?): Result<Order> = runCatching {
        if (session.token == null) error("Щоб оформити замовлення, увійдіть в акаунт")
        val request = OrderRequest(
            items = cart.value.map { OrderItemRequest(it.offer.id, it.quantity) },
            delivery = delivery.name, payment = payment.name, address = address, couponCode = coupon?.code,
        )
        val dto = api.placeOrder(request)
        db.orderDao().upsertOrders(listOf(dto.toEntity()))
        db.orderDao().upsertItems(dto.itemEntities())
        cartDao.clear()
        OrderWithItems(dto.toEntity(), dto.itemEntities()).toDomain()
    }.recoverCatching { throw IllegalStateException(it.userMessage()) }

    /** Відгук надсилається на сервер, а збережений сервером відгук одразу записується в Room — картка товару оновиться сама. */
    override suspend fun addReview(productId: Long, rating: Int, text: String): Result<Review> = runCatching {
        if (session.token == null) error("Щоб написати відгук, увійдіть в акаунт")
        val dto = api.addReview(productId, NewReviewRequest(rating, text.trim()))
        catalog.upsertReviews(listOf(dto.toEntity()))
        dto.toEntity().toDomain()
    }.recoverCatching { throw IllegalStateException(it.userMessage()) }

    override suspend fun signIn(email: String, password: String): Result<User> = authenticate {
        api.login(LoginRequest(email.trim(), password))
    }

    override suspend fun register(name: String, email: String, password: String): Result<User> = authenticate {
        api.register(RegisterRequest(name.trim(), email.trim(), password))
    }

    private suspend fun authenticate(call: suspend () -> com.goldovskyi.shopmate.data.remote.AuthResponse): Result<User> = runCatching {
        val response = call()
        session.token = response.token
        db.userDao().clear()
        db.userDao().upsert(response.user.toEntity())
        runCatching { syncOrders() }
        response.user.toEntity().toDomain()
    }.recoverCatching { throw IllegalStateException(it.userMessage()) }

    override fun signOut() {
        session.token = null
        scope.launch {
            db.userDao().clear()
            db.orderDao().clear()
        }
    }
}
