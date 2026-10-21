plugins {
    id("lab.spotless") // ktlint для всех модулей: ./gradlew spotlessApply / spotlessCheck
}

// Общие библиотеки (../lab-kit) проверяются вместе с курсом: spotlessCheck и тесты запускаются и там.
val labKit = gradle.includedBuild("lab-kit")
listOf("spotlessApply", "spotlessCheck").forEach { name ->
    tasks.named(name) { dependsOn(labKit.task(":$name")) }
}
tasks.register("testDebugUnitTest") {
    description = "Тесты общих библиотек lab-kit; тесты модулей курса Gradle запускает сам по имени задачи."
    listOf("design-system", "theory", "feedback").forEach { dependsOn(labKit.task(":$it:testDebugUnitTest")) }
}
