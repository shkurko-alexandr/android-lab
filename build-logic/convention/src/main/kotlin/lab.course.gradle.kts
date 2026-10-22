// Корневой build.gradle.kts курса: ktlint для модулей курса, а общие библиотеки (../lab-kit)
// проверяются вместе с курсом — spotlessCheck и testDebugUnitTest запускаются и там.
plugins {
    id("lab.spotless")
}

val labKit = gradle.includedBuild("lab-kit")
listOf("spotlessApply", "spotlessCheck").forEach { name ->
    tasks.named(name) { dependsOn(labKit.task(":$name")) }
}
tasks.register("testDebugUnitTest") {
    description = "Тесты общих библиотек lab-kit; тесты модулей курса Gradle запускает сам по имени задачи."
    // новый модуль lab-kit — добавь сюда, иначе его тесты молча не запускаются
    listOf("design-system", "theory", "feedback", "shell", "updater").forEach {
        dependsOn(labKit.task(":$it:testDebugUnitTest"))
    }
}
