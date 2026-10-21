import java.util.Properties

// Версия приложения — semver 0.MINOR.PATCH, история изменений — CHANGELOG.md.
// MINOR — новая возможность или крупная переделка, PATCH — мелкие правки и исправления.
val appVersion = "0.13.0"

// Секреты — в local.properties (не в git). providers.fileContents — чтобы configuration cache замечал изменения.
val localProperties: Properties = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .map { text -> Properties().apply { load(text.reader()) } }
    .getOrElse(Properties())

// Адрес таблицы для отзывов: feedback.url=https://script.google.com/…/exec.
// Нет адреса — отзывы только сохраняются и выгружаются файлом. Настройка — docs/FEEDBACK.md.
val feedbackUrl: String = localProperties.getProperty("feedback.url", "")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "shkurko.lab.coroutines"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "shkurko.lab.coroutines"
        minSdk = 26
        targetSdk = 37
        // versionCode растёт вместе с версией: 0.10.2 → 1002
        versionCode = appVersion.split(".").map(String::toInt).let { (major, minor, patch) ->
            major * 10_000 + minor * 100 + patch
        }
        versionName = appVersion
        buildConfigField("String", "FEEDBACK_URL", "\"$feedbackUrl\"")
    }

    // Релизная подпись для тестовой раздачи (docs/DEPLOY.md): ключ лежит вне репозитория,
    // путь и пароли — release.* в local.properties. Нет их — release-сборка без подписи.
    val releaseStore = localProperties.getProperty("release.storeFile")
    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = file(releaseStore)
                storePassword = localProperties.getProperty("release.storePassword")
                keyAlias = localProperties.getProperty("release.keyAlias")
                keyPassword = localProperties.getProperty("release.keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false // учебный проект: без R8, чтобы стеки в логах оставались читаемыми
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.VERSION_NAME — версия на главном экране
    }
}

dependencies {
    implementation(project(":core-design-system")) // тема Material 3 + Compose (через api)
    implementation(project(":core-engine")) // экран урока
    implementation(project(":lessons"))
    implementation(project(":theory"))
    implementation(project(":feedback"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
