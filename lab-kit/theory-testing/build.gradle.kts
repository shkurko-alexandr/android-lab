// Правила содержимого теории (TheoryContentRules) — курс подключает их в testImplementation.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.kit.theory.testing"
}

dependencies {
    api(project(":theory"))
    api(platform(libs.junit.bom))
    api(libs.junit.jupiter)
}
