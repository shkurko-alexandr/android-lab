# Темы опытов Coroutines Lab

Генерирует `ExperimentTopicsDocTest` из уроков и папок `:experiments` — руками не править.
Обновить: `UPDATE_DOCS=1 ./gradlew :lessons:testDebugUnitTest --tests '*ExperimentTopicsDocTest*' --rerun`.
Порядок — по первому уроку, где встречается опыт темы.

| Папка | О чём | Уроки | Опытов в уроках |
|---|---|---|---|
| `threads` | Потоки без корутин | 1, 2, 3 | 5 из 5 |
| `suspension` | suspend и Continuation | 4, 6, 11, 21, 22 | 7 из 11 |
| `builders` | Coroutine builders | 5, 7, 8 | 4 из 7 |
| `structured` | Structured concurrency и Job | 7, 9, 17, 18 | 5 из 9 |
| `lifecycle` | ViewModel и жизненный цикл | 9, 41 | 3 из 3 |
| `context` | CoroutineContext | 10 | 2 из 6 |
| `dispatchers` | Dispatchers и потоки | 11, 12, 13, 23 | 6 из 9 |
| `parallel` | Параллельные задачи и лимиты | 13 | 1 из 4 |
| `cancellation` | Отмена: все нюансы | 14, 15, 16 | 6 из 9 |
| `exceptions` | Исключения и supervisor | 18, 19, 20 | 5 из 7 |
| `shared` | Общее состояние: Mutex, atomic | 24, 25, 26 | 6 из 7 |
| `coldflow` | Flow: холодные потоки | 27, 28, 29 | 6 из 6 |
| `backpressure` | Flow: backpressure | 30, 31 | 4 из 4 |
| `combining` | Flow: комбинирование | 32 | 2 из 3 |
| `flowerrors` | Flow: ошибки и retry | 33 | 2 из 4 |
| `hotflows` | StateFlow и SharedFlow | 34, 35, 36 | 6 из 6 |
| `bridges` | callbackFlow и channelFlow | 37, 40 | 3 из 3 |
| `channels` | Channels и select | 38, 39, 40 | 5 из 7 |
| `work` | WorkManager: CoroutineWorker | 42 | 2 из 2 |
| `testing` | Тестирование корутин и Flow | 43, 44, 45 | 6 из 6 |
| `nothreads` | Корутины без многопоточности | — | 0 из 4 |
