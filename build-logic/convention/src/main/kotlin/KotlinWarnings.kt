import org.gradle.api.Project
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/** Предупреждение компилятора Kotlin — ошибка сборки: устаревший API и лишнее не копятся (docs/code/KOTLIN.md). */
fun Project.kotlinWarningsAsErrors() {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}

/** Тестам модуля разрешён экспериментальный API тестов корутин (runCurrent, advanceUntilIdle…) — он нужен им весь. */
fun Project.coroutinesTestOptIn() {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        if ("Test" in name) compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
    }
}
