package shkurko.lab.compose.theory

import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.TheoryCard

/** Обучалка Compose Lab: своё — о курсе и версиях, остальное — общее ([Guide]). */
val composeGuide = Guide(
    about = TheoryCard(
        id = "guide-course",
        title = "Compose Lab",
        subtitle = "Jetpack Compose на практике",
        definition =
            "Jetpack Compose — UI-toolkit Android от Google: экран пишут Kotlin-функциями, а не XML и View.\n" +
                "Курс — это карточки, на каждой одна мысль:\n" +
                "• как Compose рисует экран и когда перерисовывает;\n" +
                "• как хранить состояние и не терять его;\n" +
                "• частые ошибки, тесты и производительность.\n" +
                "Начни с раздела \"Основы\". \"Каверзные вопросы\" в конце — по желанию: ответ открывается по кнопке.",
    ),
    libraries = listOf(
        Guide.Library("Kotlin", "2.4"),
        Guide.Library("Compose BOM", "2026.02"),
        Guide.Library("Navigation 3:", "1.2"),
        Guide.Library("Lifecycle", "2.11"),
    ),
)
