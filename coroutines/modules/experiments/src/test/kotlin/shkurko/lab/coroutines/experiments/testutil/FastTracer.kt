package shkurko.lab.coroutines.experiments.testutil

import shkurko.lab.coroutines.core.engine.trace.Tracer

/**
 * Трейсер для прогона опытов в настоящем времени: длительности рассчитаны на человека у экрана, а тест платит
 * за них настоящими секундами — работа идёт в 10 раз быстрее. Не быстрее: паузы станут сравнимы с задержкой
 * планировщика, и порядок событий на настоящих потоках поплывёт.
 */
fun fastTracer(): Tracer = Tracer(timeScale = 0.1)
