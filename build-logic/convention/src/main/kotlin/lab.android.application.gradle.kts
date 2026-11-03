import java.util.Properties

// Android-приложение курса: SDK, Compose, BuildConfig, адрес отзывов, релизная подпись из local.properties
// и общие зависимости (каркас shkurko.lab:shell). В app/build.gradle.kts остаются namespace, applicationId,
// версия (labVersion) и зависимости курса.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("lab.quality")
}

// Секреты — в local.properties курса (не в git). providers.fileContents — чтобы configuration cache замечал изменения.
val localProperties: Properties = providers.fileContents(rootProject.layout.projectDirectory.file("local.properties"))
    .asText
    .map { text -> Properties().apply { load(text.reader()) } }
    .getOrElse(Properties())

android {
    compileSdk {
        version = release(LabConfig.COMPILE_SDK)
    }
    defaultConfig {
        minSdk = LabConfig.MIN_SDK
        targetSdk = LabConfig.TARGET_SDK
        // Адрес таблицы для отзывов: feedback.url=https://script.google.com/…/exec.
        // Нет адреса — отзывы только сохраняются и выгружаются файлом. Настройка — docs/FEEDBACK.md.
        buildConfigField("String", "FEEDBACK_URL", "\"${localProperties.getProperty("feedback.url", "")}\"")
        // Конфиг курса на Диске (docs/DEPLOY.md): id папки с config.json — config.folder. В конфиге — откуда
        // брать обновления; update.folder — запасная папка, если конфига нет. Нет обоих — обновления выключены.
        buildConfigField("String", "CONFIG_FOLDER", "\"${localProperties.getProperty("config.folder", "")}\"")
        buildConfigField("String", "UPDATE_FOLDER", "\"${localProperties.getProperty("update.folder", "")}\"")
        // Время сборки, секунды: передают deploy.py и install.sh (-Plab.buildTime=…), из IDE — 0.
        // Не считаем его в Gradle: значение застряло бы в configuration cache.
        buildConfigField("long", "BUILD_TIME", "${providers.gradleProperty("lab.buildTime").getOrElse("0")}L")
        // Номер сборки — число коммитов (git rev-list --count HEAD), его показывает главный экран; из IDE — 0.
        buildConfigField("int", "BUILD_NUMBER", providers.gradleProperty("lab.buildNumber").getOrElse("0"))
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
        sourceCompatibility = LabConfig.JAVA
        targetCompatibility = LabConfig.JAVA
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.VERSION_NAME — версия на главном экране
    }
}


val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
dependencies {
    "implementation"("shkurko.lab:shell") // навигация, экраны теории, отзывы — ../lab-kit
    "implementation"(libs.findLibrary("androidx-activity-compose").get())
    "implementation"(libs.findLibrary("androidx-core-ktx").get())
    "debugImplementation"(libs.findLibrary("androidx-compose-ui-tooling").get())
}

// Android Lint — ворота, как detekt: предупреждение — ошибка, без baseline. «Вышла новая версия» не проверяем:
// обновляемся осознанно, а проверка иначе падала бы сама по себе, когда выходит новая версия.
android {
    lint {
        warningsAsErrors = true
        abortOnError = true
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }
}
