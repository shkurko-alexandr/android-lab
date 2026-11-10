// Дизайн-система: тема Material 3 (цвета, шрифты, формы) и общие компоненты.
// Уроки про корутины не зависят от неё по смыслу — это только «внешний вид».
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.kit.designsystem"
}

dependencies {
    // api: модули, подключившие дизайн-систему, сразу получают Material 3 и Compose UI
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.ui.tooling.preview)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.kotlinx.coroutines.test)
}
