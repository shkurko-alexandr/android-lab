// Движок визуализации: Tracer (запись событий корутин), модель урока, LessonRunner,
// таймлайн, лог и общий экран урока. Для изучения корутин не обязателен — это «лабораторное оборудование».
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "shkurko.lab.coroutines.core.engine"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // api: уроки используют и тему, и корутины напрямую
    api(project(":core-design-system"))
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.runtime.compose)

    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.kotlinx.coroutines.test)
}

// JUnit 5: запускать тесты через JUnit Platform
tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
