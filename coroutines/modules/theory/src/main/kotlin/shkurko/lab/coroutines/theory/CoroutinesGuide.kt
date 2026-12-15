package shkurko.lab.coroutines.theory

import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.lessonLink

/** Обучалка Coroutines Lab: своё — о курсе, опыте и версиях, остальное — общее ([Guide]). */
val coroutinesGuide = Guide(
    about = TheoryCard(
        id = "guide-course",
        title = "Coroutines Lab",
        subtitle = "уроки, практика и справочник",
        definition = "Курс по Kotlin Coroutines и Flow для Android-разработчика. В нём три раздела:\n" +
            "• Уроки — путь от потоков до тестов. Начни с них: в уроке карточки чередуются с опытами.\n" +
            "• На практике — как применять корутины в проекте, чинить ошибки и переходить со старого кода.\n" +
            "• Справочник — все понятия и опыты со ссылкой на урок.",
    ),
    experiment = TheoryCard(
        id = "guide-experiment",
        title = "Как устроен опыт",
        subtitle = "код, таймлайн и лог",
        definition = "Опыт запускает настоящие корутины. Внизу у него три вкладки:\n" +
            "• Код — что запускается и на что смотреть;\n" +
            "• Таймлайн — полоса на каждую корутину: когда работала, ждала, отменилась;\n" +
            "• Лог — события по порядку.\n" +
            "Кнопка посередине запускает шаг. В опытах про главный поток над таймлайном бежит точка. " +
            "Она останавливается, когда поток занят.",
        experiments = listOf(lessonLink(4, "запусти опыт и посмотри все три вкладки")),
    ),
    hasLessons = true,
    libraries = listOf(
        Guide.Library("Kotlin", "2.4"),
        Guide.Library("kotlinx.coroutines", "1.11"),
        Guide.Library("Lifecycle", "2.11"),
        Guide.Library("WorkManager", "2.11"),
        Guide.Library("Turbine", "1.2"),
    ),
)
