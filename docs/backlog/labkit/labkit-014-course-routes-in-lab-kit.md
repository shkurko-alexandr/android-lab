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
Маршруты уроков CRL (`Lessons`, `LessonModule`, `Lesson`) объявлены в lab-kit, в закрытом `Route`. С 2026-12-14 они
отделены типом `Route.OfCourse`: каркас их не перечисляет, кроме `TopicSlide.kt`, но новый экран курса с параметрами —
всё ещё правка `Route.kt`. Экраны без параметров идут через `Route.CourseScreen`. Вариант: маршруты курса — свой
`@Serializable` подтип с регистрацией в `SerializersModule` Navigation 3.
