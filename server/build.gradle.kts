plugins {
    kotlin("jvm") version "2.2.21"
    kotlin("plugin.serialization") version "2.2.21"
    application
}

group = "com.goldovskyi.shopmate"
version = "1.0"

application {
    mainClass.set("io.ktor.server.netty.EngineMain")
    // Кирилиця в журналі сервера у вікні Windows
    applicationDefaultJvmArgs = listOf("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8")
}

repositories {
    mavenCentral()
}

val ktor = "3.3.1"
val exposed = "0.61.0"

dependencies {
    // Сервер Ktor
    implementation("io.ktor:ktor-server-core-jvm:$ktor")
    implementation("io.ktor:ktor-server-netty-jvm:$ktor")
    implementation("io.ktor:ktor-server-content-negotiation-jvm:$ktor")
    implementation("io.ktor:ktor-serialization-kotlinx-json-jvm:$ktor")
    implementation("io.ktor:ktor-server-status-pages-jvm:$ktor")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktor")
    implementation("io.ktor:ktor-server-auth-jvm:$ktor")
    // HTTP-клієнт для сторонніх API (DummyJSON, НБУ)
    implementation("io.ktor:ktor-client-core-jvm:$ktor")
    implementation("io.ktor:ktor-client-cio-jvm:$ktor")
    implementation("io.ktor:ktor-client-content-negotiation-jvm:$ktor")
    // База даних: Exposed + пул з'єднань + драйвер PostgreSQL
    implementation("org.jetbrains.exposed:exposed-core:$exposed")
    implementation("org.jetbrains.exposed:exposed-jdbc:$exposed")
    implementation("com.zaxxer:HikariCP:6.3.0")
    implementation("org.postgresql:postgresql:42.7.7")
    implementation("ch.qos.logback:logback-classic:1.5.18")

    // Тести: сервер у пам'яті + база H2 замість PostgreSQL
    testImplementation("io.ktor:ktor-server-test-host-jvm:$ktor")
    testImplementation("io.ktor:ktor-client-content-negotiation-jvm:$ktor")
    testImplementation("io.ktor:ktor-client-mock-jvm:$ktor")
    testImplementation("com.h2database:h2:2.3.232")
    testImplementation(kotlin("test-junit"))
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Windows обмежує довжину командного рядка 8191 символом, а 59 бібліотек з повними шляхами
// його перевищують ("The input line is too long"). Тому у скрипті запуску для Windows
// замість переліку всіх jar-файлів використовується шаблон lib\*.
tasks.named<CreateStartScripts>("startScripts") {
    doLast {
        windowsScript.writeText(
            windowsScript.readText().replace(Regex("set CLASSPATH=.*")) { "set CLASSPATH=%APP_HOME%\\lib\\*" }
        )
    }
}
