package com.goldovskyi.shopmate.server.db

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.TransactionManager
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory
import java.sql.DriverManager

/** Підключення до бази даних і створення таблиць. */
object DatabaseFactory {
    private val log = LoggerFactory.getLogger("Database")

    /** Поточна база. Запити явно вказують її, а не покладаються на «базу за замовчуванням» Exposed. */
    @Volatile lateinit var database: Database
        private set
    private var dataSource: HikariDataSource? = null

    fun init(url: String, user: String, password: String): Database {
        if (url.startsWith("jdbc:postgresql")) {
            // Пароль не зберігається в репозиторії: його передають змінною середовища DB_PASSWORD
            if (password.isEmpty()) error("Не задано пароль до PostgreSQL. Встановіть змінну середовища DB_PASSWORD")
            ensurePostgresDatabase(url, user, password)
        }
        val config = HikariConfig().apply {
            jdbcUrl = url
            username = user
            this.password = password
            maximumPoolSize = 5
            isAutoCommit = false
            transactionIsolation = "TRANSACTION_READ_COMMITTED"
        }
        dataSource?.close() // повторна ініціалізація (у тестах кожен тест має свою базу)
        val ds = HikariDataSource(config).also { dataSource = it }
        val db = Database.connect(ds)
        TransactionManager.defaultDatabase = db
        database = db
        transaction(db) { SchemaUtils.create(*allTables) }
        log.info("База даних готова: {}", url)
        return db
    }

    /** Створює базу shopmate, якщо її ще немає (PostgreSQL не створює базу сам при підключенні). */
    private fun ensurePostgresDatabase(url: String, user: String, password: String) {
        val dbName = url.substringAfterLast('/').substringBefore('?')
        val adminUrl = url.substringBeforeLast('/') + "/postgres"
        DriverManager.getConnection(adminUrl, user, password).use { c ->
            val exists = c.prepareStatement("SELECT 1 FROM pg_database WHERE datname = ?").use { st ->
                st.setString(1, dbName)
                st.executeQuery().use { it.next() }
            }
            if (!exists) {
                c.createStatement().use { it.execute("CREATE DATABASE \"$dbName\"") }
                log.info("Створено базу даних {}", dbName)
            }
        }
    }
}

/** Виконати запит до бази в окремому потоці введення-виведення, не блокуючи обробку інших запитів. */
suspend fun <T> dbQuery(block: suspend () -> T): T =
    newSuspendedTransaction(Dispatchers.IO, DatabaseFactory.database) { block() }
