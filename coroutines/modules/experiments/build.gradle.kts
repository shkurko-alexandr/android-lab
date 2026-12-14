// Опыты: в каждой папке lNN_* — что изучаем (Xxx.kt), опыты (XxxExperiments.kt), подставки (XxxSupport.kt) и README;
// тесты — в src/test.
plugins {
    id("lab.android.library") // SDK, Compose, JUnit 5 — ../build-logic
}

android {
    namespace = "shkurko.lab.coroutines.experiments"
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Вкладка «Код»: код каждого опыта вырезается из *Experiments.kt при сборке (:code-extractor) и кладётся
// в assets готовым — в приложении нет ни исходников уроков, ни разбора Kotlin.
val codeExtractorDeps = configurations.dependencyScope("codeExtractor")
val codeExtractorClasspath = configurations.resolvable("codeExtractorClasspath") {
    extendsFrom(codeExtractorDeps.get())
    attributes { attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME)) }
}

abstract class ExtractExperimentCode : JavaExec() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: DirectoryProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    override fun exec() {
        args(sources.get().asFile.path, assets.get().asFile.path)
        super.exec()
    }
}

val extractExperimentCode = tasks.register<ExtractExperimentCode>("extractExperimentCode") {
    group = "build"
    description = "Код опытов для вкладки «Код» — в assets code/<тема>/<id>.kt"
    classpath = codeExtractorClasspath.get()
    mainClass.set("shkurko.lab.coroutines.core.codeextractor.MainKt")
    sources.set(layout.projectDirectory.dir("src/main/kotlin"))
    assets.set(layout.buildDirectory.dir("generated/experiment-code"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(extractExperimentCode, ExtractExperimentCode::assets)
    }
}

coroutinesTestOptIn() // runTest, runCurrent — экспериментальный API тестов корутин

dependencies {
    api(project(":core-engine"))
    "codeExtractor"(project(":code-extractor"))
    testImplementation(project(":code-extractor"))
    // тема work: CoroutineWorker
    implementation(libs.androidx.work.runtime.ktx)
    // тема testing: опыты запускают runTest и Turbine прямо в приложении — тесты здесь те же
    implementation(libs.kotlinx.coroutines.test)
    implementation(libs.turbine)
}
