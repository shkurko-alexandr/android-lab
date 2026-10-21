// Теория курса: тексты карточек (content/) и список разделов (CoroutinesTheory.kt).
// Экраны, поиск и прогресс — в ../lab-kit/theory.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.theory"
}

dependencies {
    api("shkurko.lab:theory")

    testImplementation("shkurko.lab:theory-testing")
}
