plugins {
    id("lab.spotless") // ktlint для всех библиотек: ./gradlew spotlessApply / spotlessCheck
}

// Координаты shkurko.lab:<модуль> — по ним курсы подключают библиотеки (composite build).
subprojects {
    group = "shkurko.lab"
}
