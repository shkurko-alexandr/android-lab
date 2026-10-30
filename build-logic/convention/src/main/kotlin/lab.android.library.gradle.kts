// Android-библиотека с Compose и тестами на JUnit 5. В модуле остаются только namespace и зависимости.
plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("lab.quality")
}

android {
    compileSdk {
        version = release(LabConfig.COMPILE_SDK)
    }
    defaultConfig {
        minSdk = LabConfig.MIN_SDK
    }
    compileOptions {
        sourceCompatibility = LabConfig.JAVA
        targetCompatibility = LabConfig.JAVA
    }
    buildFeatures {
        compose = true
    }
}

junit5()
