package shkurko.lab.coroutines.app.lessons

/** Модули уроков — в порядке изучения, как разделы теории; план курса — docs/LESSONS_PLAN.md. */
val lessonModules: List<LessonModule> by lazy {
    listOf(asyncWhyModule, firstCoroutineModule, launchAndWaitModule, contextModule, dispatchersModule)
}

/** Готовые уроки всех модулей — в порядке изучения. */
val lessons: List<Lesson> by lazy { lessonModules.flatMap { it.lessons } }

/** Модуль урока. */
fun moduleOf(lesson: Lesson): LessonModule = lessonModules.first { lesson in it.lessons }
