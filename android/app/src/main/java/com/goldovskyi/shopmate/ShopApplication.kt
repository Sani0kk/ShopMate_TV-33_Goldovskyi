package com.goldovskyi.shopmate

import android.app.Application
import com.goldovskyi.shopmate.data.local.AppDatabase
import com.goldovskyi.shopmate.data.remote.SessionStore
import com.goldovskyi.shopmate.data.remote.createApi
import com.goldovskyi.shopmate.data.repository.OfflineFirstShopRepository
import com.goldovskyi.shopmate.data.repository.ShopRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Клас застосунку: створює базу даних, мережевий клієнт і репозиторій один раз на весь час роботи
 * (ручне впровадження залежностей замість Hilt — для невеликого проєкту цього достатньо).
 */
class ShopApplication : Application() {
    /** Область корутин застосунку: записи в базу не обриваються, коли користувач іде з екрана. */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val repository: ShopRepository by lazy {
        val session = SessionStore(this)
        OfflineFirstShopRepository(AppDatabase.create(this), createApi(session), session, appScope)
    }
}
