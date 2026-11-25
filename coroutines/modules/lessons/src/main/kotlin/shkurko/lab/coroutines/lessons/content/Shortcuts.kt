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
        "measure(\"1000 корутин\") { … }",
        "сколько шёл блок и сколько потоков занял",
        "measureTimeMillis { … }\n// потоки — в профайлере",
        6,
    ),
    Shortcut(
        "newScreenScope(scope)",
        "scope «экрана» — его можно отменить целиком",
        "viewModelScope\nlifecycleScope",
        9,
    ),
    Shortcut(
        "createHandler(\"editor\")",
        "обработчик ошибок: пишет их в лог",
        "CoroutineExceptionHandler { _, e ->\n  Log.e(TAG, \"ошибка\", e)\n}",
        20,
    ),
    Shortcut("logError(\"…\")", "красная строка лога — ошибка", "Log.e(TAG, \"…\")", 20),
    Shortcut(
        "workers(Dispatchers.Default) { … }",
        "четыре корутины с одной работой",
        "List(4) {\n  scope.launch(Dispatchers.Default) { … }\n}",
        24,
    ),
    Shortcut(
        "logTotal(jobs, 4_000_000) { count }",
        "дождаться всех и записать итог",
        "jobs.joinAll()\nLog.d(TAG, \"получили \$count\")",
        24,
    ),
    Shortcut("crunch(50)", "вычисления без проверки отмены", "своя тяжёлая функция без ensureActive()", 34),
    Shortcut(
        "likers(scope) { … }",
        "четыре корутины, каждая 10 раз ставит лайк",
        "List(4) {\n  scope.launch(Dispatchers.Default) {\n    repeat(10) { … }\n  }\n}",
        34,
    ),
    Shortcut(
        "report(scope, jobs) { … }",
        "дождаться всех и записать итог",
        "jobs.joinAll()\nLog.d(TAG, \"получили …\")",
        34,
    ),
    Shortcut("cancelAfter(scope, 2000, job)", "отменить через 2 секунды", "delay(2000)\njob.cancel()", 34),
    Shortcut(
        "timed(scope, test) { … }",
        "запустить и записать, сколько шло на самом деле",
        "measureTimeMillis { … }",
        45,
    ),
)
