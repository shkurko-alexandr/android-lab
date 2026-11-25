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
        // Нет адреса — отзывы только копятся в телефоне (достать — `run-as`). Настройка — docs/setup/FEEDBACK.md.
        buildConfigField("String", "FEEDBACK_URL", "\"${localProperties.getProperty("feedback.url", "")}\"")
        // Конфиг курса на Диске (docs/setup/DEPLOY.md): id папки с config.json — config.folder. В конфиге — откуда
        // брать обновления; нет config.folder — обновления выключены.
        buildConfigField("String", "CONFIG_FOLDER", "\"${localProperties.getProperty("config.folder", "")}\"")
        // Время сборки, секунды: передают deploy.py и install.sh (-Plab.buildTime=…), из IDE — 0.
        // Не считаем его в Gradle: значение застряло бы в configuration cache.
        buildConfigField("long", "BUILD_TIME", "${providers.gradleProperty("lab.buildTime").getOrElse("0")}L")
        // Номер сборки — число коммитов (git rev-list --count HEAD), его показывает главный экран; из IDE — 0.
        buildConfigField("int", "BUILD_NUMBER", providers.gradleProperty("lab.buildNumber").getOrElse("0"))
    }

    // Релизная подпись для тестовой раздачи (docs/setup/DEPLOY.md): ключ лежит вне репозитория,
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

// detekt разбирает код с типами, а BuildConfig — Java, которую генерирует сборка: плагин detekt кладёт в classpath
// только Kotlin-классы, и ссылки на BuildConfig для него «unresolved» — анализ таких файлов неточный.
// Явный from() заменяет classpath плагина (convention), поэтому собираем его целиком: Kotlin, библиотеки и javac.
// android.enableBuildConfigAsBytecode не подходит: в AGP 9.4 экспериментальный, с предупреждением в каждой сборке,
// и BuildConfig всё равно остаётся .java.
tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    val variant = name.removePrefix("detekt")
    val javac = "compile${variant}JavaWithJavac"
    if (javac in tasks.names) {
        val kotlin = tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>("compile${variant}Kotlin")
        classpath.from(
            kotlin.flatMap { it.destinationDirectory },
            kotlin.map { it.libraries },
            tasks.named<JavaCompile>(javac).flatMap { it.destinationDirectory },
        )
    }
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
