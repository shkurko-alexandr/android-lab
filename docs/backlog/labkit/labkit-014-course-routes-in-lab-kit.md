# Маршруты экранов курса — не в закрытом Route lab-kit

- Дата: 2026-11-04
- Источник: /tech-review arch coroutines app
- Область: lab-kit/shell
- Версия: CRL 0.42.2
- Влияние: 2 — новый экран курса — правки в lab-kit (оценка Claude)
- Уверенность: 3 (оценка Claude)
- Сложность: L
- Группа: Техдолг

## Детали
`Route` в lab-kit — закрытый sealed-интерфейс: маршруты опытов и уроков CRL (`ExperimentTopics`, `Lessons`,
`LessonModule`, `Lesson`) объявлены в библиотеке, и новый экран курса — три правки в lab-kit (`Route.kt`,
`TheoryRoutes.kt:95`, `TopicSlide.kt:50`) плюс ветка `when` в каждом курсе. Пока экраны уроков и опытов похожи
у обоих курсов, это терпимо. Вариант: маршруты курса — свой `@Serializable` подтип с регистрацией в
`SerializersModule` Navigation 3.
