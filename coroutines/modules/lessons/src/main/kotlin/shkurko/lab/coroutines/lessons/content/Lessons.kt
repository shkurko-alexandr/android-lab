package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Lesson
import shkurko.lab.coroutines.lessons.model.LessonModule

/** Модули уроков — в порядке изучения, как разделы теории; план курса — docs/LESSONS_PLAN.md. */
val lessonModules: List<LessonModule> by lazy {
    listOf(
        asyncWhyModule,
        firstCoroutineModule,
        launchAndWaitModule,
        contextModule,
        dispatchersModule,
        cancellationModule,
        errorsModule,
        insideModule,
        sharedDataModule,
        flowModule,
        hotFlowsModule,
        channelsModule,
        androidModule,
        backgroundAndComposeModule,
        testingModule,
    )
}

/** Готовые уроки всех модулей — в порядке изучения. */
val lessons: List<Lesson> by lazy { lessonModules.flatMap { it.lessons } }

/** Модуль урока. */
fun moduleOf(lesson: Lesson): LessonModule = lessonModules.first { lesson in it.lessons }
