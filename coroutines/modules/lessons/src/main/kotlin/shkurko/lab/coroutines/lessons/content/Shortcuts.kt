package shkurko.lab.coroutines.lessons.content

import shkurko.lab.coroutines.lessons.model.Shortcut
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.Errors
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.FakeWork
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.LaunchAndResult
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.Measures
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.NamesAndLog
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.Screen
import shkurko.lab.coroutines.lessons.model.ShortcutGroup.Threads

/** Сокращения курса для раздела справочника — по группам; уроки, где встречаются, сверяет `ReferenceTest`. */
val shortcuts: List<Shortcut> = listOf(
    Shortcut("name(\"A\")", "имя корутины — в логе и на таймлайне", "CoroutineName(\"A\")", NamesAndLog, null),
    Shortcut(
        "name(\"upload\", i)",
        "имя с номером с единицы: «upload-1»",
        "CoroutineName(\"upload-\${i + 1}\")",
        NamesAndLog,
        listOf(4, 9, 12, 13, 24, 25, 34, 36),
        usage = Regex("""(?<![\w.])name\("[^"]*", """),
    ),
    Shortcut("log(\"готово\")", "строка лога: время, имя корутины, поток", "Log.d(TAG, \"готово\")", NamesAndLog, null),
    Shortcut("logError(\"…\")", "красная строка лога — ошибка", "Log.e(TAG, \"…\")", NamesAndLog, listOf(20)),
    Shortcut(
        "exceptionHandler()",
        "обработчик ошибок: пишет их в лог с именем корутины",
        "CoroutineExceptionHandler { _, e ->\n  Log.e(TAG, \"ошибка\", e)\n}",
        Errors,
        listOf(20),
    ),
    Shortcut(
        "worker",
        "диспетчер из одного потока с именем",
        "Executors\n  .newSingleThreadExecutor()\n  .asCoroutineDispatcher()",
        Threads,
        listOf(4),
        usage = Regex("""(?<![\w.])worker \+ name\("""),
    ),
    Shortcut(
        "named(\"cpu\")",
        "потоки пула с именами «cpu-1», «cpu-2»…",
        "ThreadFactory { Thread(it, \"cpu\") }",
        Threads,
        listOf(2),
    ),
    Shortcut(
        "api.upload()",
        "фейковый сервер: вместо сети — delay",
        "interface Api {\n  suspend fun upload()\n} // Retrofit",
        FakeWork,
        null,
        usage = Regex("""(?<![\w.])api\."""),
    ),
    Shortcut(
        "cloud.load(…)",
        "старый SDK облака с колбэками, отвечает со своего потока",
        "SDK с колбэками: onSuccess, onError",
        FakeWork,
        listOf(22),
        usage = Regex("""(?<![\w.])cloud\."""),
    ),
    Shortcut(
        "blur(500)",
        "вычисления 0.5s — «фильтр фото»",
        "своя тяжёлая функция: обработка фото, разбор JSON",
        FakeWork,
        listOf(1, 2, 11, 12, 14, 16, 21),
    ),
    Shortcut(
        "crunch(50)",
        "вычисления без проверки отмены",
        "своя тяжёлая функция без ensureActive()",
        FakeWork,
        listOf(35),
    ),
    Shortcut(
        "screen { \"…\" }",
        "экран: пять раз через 0.3s пишет в лог строку",
        "lifecycleScope.launch {\n  repeat(5) {\n    show(…)\n    delay(300)\n  }\n}",
        FakeWork,
        listOf(26),
        usage = Regex("""(?<![\w.])screen \{"""),
    ),
    Shortcut(
        "scope.launchMany(4, Dispatchers.Default) { … }",
        "четыре корутины «C-1…C-4» с одной работой",
        "List(4) {\n  scope.launch(Dispatchers.Default) { … }\n}",
        LaunchAndResult,
        listOf(24, 25, 26, 35),
        usage = Regex("""\.launchMany\("""),
    ),
    Shortcut(
        "jobs.logOnComplete { \"…\" }",
        "дождаться всех корутин и записать итог",
        "jobs.joinAll()\nLog.d(TAG, \"…\")",
        LaunchAndResult,
        listOf(24, 25, 26, 35),
        usage = Regex("""\.logOnComplete \{"""),
    ),
    Shortcut(
        "job.cancelAfter(2.seconds)",
        "отменить корутину через 2 секунды",
        "delay(2.seconds)\njob.cancel()",
        LaunchAndResult,
        listOf(34, 35, 36),
        usage = Regex("""\.cancelAfter\("""),
    ),
    Shortcut(
        "screen.onScreen(8.seconds) { … }",
        "работа экрана: после поворота запускается заново, внутри — lifecycleScope и lifecycle",
        "class MainActivity : AppCompatActivity() {\n  override fun onCreate(…) {\n    lifecycleScope.launch { … }\n  }\n}",
        Screen,
        listOf(9, 38, 41),
        usage = Regex("""screen\.onScreen\("""),
    ),
    Shortcut(
        "measureCost(\"1000 корутин\") { … }",
        "сколько потоков и памяти занял блок",
        "профайлер Android Studio",
        Measures,
        listOf(6),
    ),
    Shortcut(
        "scope.launchTimed(test) { … }",
        "запустить и записать, сколько шло на самом деле",
        "scope.launch(test) {\n  val ms = measureTimeMillis { … }\n  Log.d(TAG, \"\$ms ms\")\n}",
        Measures,
        listOf(45, 46),
        usage = Regex("""\.launchTimed\("""),
    ),
)
