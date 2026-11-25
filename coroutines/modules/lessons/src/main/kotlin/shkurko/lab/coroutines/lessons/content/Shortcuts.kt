package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Shortcut

/** Сокращения курса для раздела справочника: сначала общие, потом — по уроку, где появляются впервые. */
val shortcuts: List<Shortcut> = listOf(
    Shortcut("name(\"A\")", "имя корутины — в логе и на таймлайне", "CoroutineName(\"A\")"),
    Shortcut("name(\"upload\", i)", "имя с номером с единицы: «upload-1»", "CoroutineName(\"upload-\${i + 1}\")"),
    Shortcut("log(\"готово\")", "строка лога: время, имя корутины, поток", "Log.d(TAG, \"готово\")"),
    Shortcut(
        "api.upload()",
        "фейковый сервер: вместо сети — delay",
        "interface Api {\n  suspend fun upload()\n} // Retrofit",
    ),
    Shortcut("blur(500)", "вычисления 0.5s — «фильтр фото»", "своя тяжёлая функция: обработка фото, разбор JSON", 1),
    Shortcut(
        "measureThreads(\"1000 корутин\") { … }",
        "сколько шёл блок и сколько потоков занял",
        "measureTimeMillis { … }\n// потоки — в профайлере",
        6,
    ),
    Shortcut(
        "exceptionHandler()",
        "обработчик ошибок: пишет их в лог",
        "CoroutineExceptionHandler { _, e ->\n  Log.e(TAG, \"ошибка\", e)\n}",
        20,
    ),
    Shortcut("logError(\"…\")", "красная строка лога — ошибка", "Log.e(TAG, \"…\")", 20),
    Shortcut(
        "scope.launchMany(4, Dispatchers.Default) { … }",
        "четыре корутины «C-1…C-4» с одной работой",
        "List(4) {\n  scope.launch(Dispatchers.Default) { … }\n}",
        24,
    ),
    Shortcut(
        "jobs.logOnComplete { \"…\" }",
        "дождаться всех корутин и записать итог",
        "jobs.joinAll()\nLog.d(TAG, \"…\")",
        24,
        call = "logOnComplete",
    ),
    Shortcut("crunch(50)", "вычисления без проверки отмены", "своя тяжёлая функция без ensureActive()", 34),
    Shortcut(
        "job.cancelAfter(2.seconds)",
        "отменить корутину через 2 секунды",
        "delay(2.seconds)\njob.cancel()",
        34,
        call = "cancelAfter",
    ),
    Shortcut(
        "scope.launchTimed(test) { … }",
        "запустить и записать, сколько шло на самом деле",
        "scope.launch(test) {\n  val ms = measureTimeMillis { … }\n  Log.d(TAG, \"\$ms ms\")\n}",
        44,
    ),
)
