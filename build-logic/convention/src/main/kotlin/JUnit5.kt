import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType

/** JUnit 5 для unit-тестов: зависимости из каталога и запуск через JUnit Platform. */
fun Project.junit5() {
    val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
    dependencies {
        "testImplementation"(platform(libs.findLibrary("junit-bom").get()))
        "testImplementation"(libs.findLibrary("junit-jupiter").get())
        "testRuntimeOnly"(libs.findLibrary("junit-platform-launcher").get())
    }
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        // Зависший или медленный тест падает сам с именем, а не держит весь прогон. Свой поток: цикл без точек прерывания
        // на interrupt не откликается. Тестам на настоящих потоках — явный @Timeout с причиной.
        systemProperty("junit.jupiter.execution.timeout.default", "3 s")
        systemProperty("junit.jupiter.execution.timeout.thread.mode.default", "SEPARATE_THREAD")
    }
}
