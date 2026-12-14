# ShopMate — додаток для покупок

Курсова робота з дисципліни «Розробка програмного забезпечення мобільних пристроїв».
Тема 13 «Додаток для покупок». Виконав: Голдовський Олександр Васильович, група ТВ-33,
КПІ ім. Ігоря Сікорського, кафедра інженерії програмного забезпечення в енергетиці.

ShopMate допомагає знаходити товари в кількох онлайн-магазинах, порівнювати ціни,
читати відгуки, застосовувати купони, вести список бажань та історію покупок.

## Структура репозиторію

| Тека | Вміст |
|---|---|
| `android/` | Android-додаток (Kotlin, Jetpack Compose, MVVM, Room) |
| `docs/diagrams/` | Діаграми (PlantUML / Graphviz) і їх зображення |
| `server/` | Сервер на Ktor + PostgreSQL: REST API, імпорт каталогу з DummyJSON, курс НБУ |

## Як запустити

1. **Сервер.** Потрібен PostgreSQL на `localhost:5432` (користувач `postgres`). Пароль у репозиторії не зберігається:
   задайте його змінною середовища (`set DB_PASSWORD=...`). Адресу бази можна змінити змінною `DB_URL`.
   Запуск: `cd server && gradlew run` (Windows: `gradlew.bat run`) або запускний пакет:
   `gradlew installDist`, потім `build/install/shopmate-server/bin/shopmate-server`.
   База `shopmate` і таблиці створюються автоматично, при першому запуску сервер імпортує каталог з DummyJSON.
   Перевірка: http://localhost:8080/api/status
2. **Додаток.** Відкрити теку `android` в Android Studio, дочекатися синхронізації Gradle, вибрати емулятор і натиснути Run ▶.
   Емулятор звертається до сервера за адресою `http://10.0.2.2:8080`. Інша адреса задається при збірці:
   `gradlew assembleDebug -PserverUrl=http://192.168.0.10:8080/`.
3. **Тести.** `cd server && gradlew test` (8 тестів, база H2 у пам'яті) і `cd android && gradlew testDebugUnitTest`
   (18 тестів: логіка, контрактні тести репозиторію, скріншот-тести). PostgreSQL, емулятор та інтернет не потрібні.
4. **Docker.** У теці `server` створіть файл `.env` з рядком `DB_PASSWORD=...` і виконайте `docker compose up -d`.

Вимоги: Android Studio з Android SDK 36, JDK 17+ (входить до Android Studio), Android 8.0+ (API 26) на пристрої.

## Стан робіт

- [x] Розділи 1–4: діаграми, структура меню, інтерфейс, моделі даних (CW_1-4)
- [x] Розділи 5–8: отримання даних, база даних, сторонні сервіси, архітектура сервера (CW_5-8)
- [x] Розділи 9–10: обробка запитів на сервері, тестування і розгортання (CW_Ok)

## Технології

Додаток: Kotlin 2.2 · Jetpack Compose (Material 3) · Navigation Compose · ViewModel + StateFlow · Room · Retrofit · Coil · Google Code Scanner

Сервер: Ktor 3 · Exposed · PostgreSQL · HikariCP · Docker

Тести: JUnit · Robolectric · Roborazzi · MockWebServer · Ktor Test Host + H2

Сторонні сервіси: DummyJSON (каталог, фото, відгуки), API НБУ (курс долара)
