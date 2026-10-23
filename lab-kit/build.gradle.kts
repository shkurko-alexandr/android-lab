plugins {
    id("lab.spotless") // ktlint для всех библиотек: ./gradlew spotlessApply / spotlessCheck
}

// Координаты shkurko.lab:<модуль> — по ним курсы подключают библиотеки (composite build).
subprojects {
    group = "shkurko.lab"
}

// Тесты всех библиотек одной задачей — её запускает testDebugUnitTest курса (плагин lab.course).
// Новый модуль попадает сюда сам.
tasks.register("testDebugUnitTest") {
    description = "Unit-тесты всех библиотек lab-kit."
    dependsOn(subprojects.map { "${it.path}:testDebugUnitTest" })
}
