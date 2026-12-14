import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") // версия — из ../build-logic (Kotlin Gradle Plugin уже на classpath)
    application
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
}

// Запуск из терминала: ./gradlew :playground:run -Pmain=playground.builders.BuildersKt
// Из Android Studio удобнее: зелёная стрелка рядом с fun main().
application {
    mainClass.set(providers.gradleProperty("main").orElse("playground.suspension.ContinuationKt"))
    applicationDefaultJvmArgs = listOf("-Dkotlinx.coroutines.debug") // имена корутин в именах потоков
}
