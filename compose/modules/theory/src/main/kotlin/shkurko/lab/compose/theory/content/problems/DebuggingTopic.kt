package shkurko.lab.compose.theory.content.problems

import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.TheoryTopic

/*
 * Порядок: где лишние recomposition → почему функция не пропускается → на что ушёл кадр →
 * где вообще мерить.
 */
val debuggingTopic = TheoryTopic(
    id = "debugging",
    title = "Отладка",
    subtitle = "найти лишние recomposition и медленные кадры",
    about = "Чем искать лишние recomposition и медленные кадры и как не обмануться замерами.",
    cards = listOf(
        TheoryCard(
            id = "layout-inspector-counts",
            title = "Счётчики рекомпозиций",
            subtitle = "Layout Inspector",
            definition = "Layout Inspector в Android Studio показывает у каждого узла, " +
                "сколько раз он перезапустился и сколько раз его пропустили.\n" +
                "Прокрути список или запусти анимацию и ищи узлы, где счётчик растёт, хотя не должен. " +
                "Работает на debug-сборке, запущенной из студии.",
            analogy = "Счётчик воды: видно, где течёт, даже если все краны кажутся закрытыми.",
        ),
        TheoryCard(
            id = "compiler-reports",
            title = "Compiler Reports",
            subtitle = "что нестабильно и почему",
            definition = "Compose Compiler пишет отчёты: какие классы стабильны и какие функции можно пропустить.\n" +
                "Включаются блоком `composeCompiler` в `build.gradle.kts`. " +
                "Ищи `unstable` у параметров функций, которые часто перезапускаются.",
            analogy = "Медкарта: врач сразу видит, где проблемы.",
            code = """
                val out = layout.buildDirectory
                    .dir("compose")
                composeCompiler {
                    reportsDestination = out
                    metricsDestination = out
                }
            """.trimIndent(),
        ),
        TheoryCard(
            id = "composition-tracing",
            title = "Composition Tracing",
            subtitle = "имена функций в трассировке",
            definition = "System Trace в профайлере показывает, на что ушёл кадр. " +
                "С библиотекой `runtime-tracing` в трассе видны имена composable-функций: " +
                "какая заняла 10 мс из 16.\n" +
                "Пригодится, когда счётчики в норме, а кадры всё равно пропускаются.",
            analogy = "Чек из магазина по позициям вместо одной итоговой суммы.",
        ),
        TheoryCard(
            id = "debug-build-slow",
            title = "Debug медленнее",
            subtitle = "скорость меряй в release",
            definition = "В debug-сборке Compose заметно медленнее: нет R8 и Baseline Profile, включены проверки. " +
                "Подтормаживание в debug — ещё не повод оптимизировать.\n" +
                "Скорость оценивай на release-сборке и на реальном телефоне.",
            analogy = "Засекать время бегуна, пока он в зимней куртке.",
            code = """
                // app/build.gradle.kts
                buildTypes {
                    release { isMinifyEnabled = true }
                }
            """.trimIndent(),
        ),
    ),
)
