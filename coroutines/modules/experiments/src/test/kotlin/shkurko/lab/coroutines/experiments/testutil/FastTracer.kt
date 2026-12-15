package shkurko.lab.coroutines.experiments.testutil

import shkurko.lab.coroutines.core.engine.trace.Tracer

/**
 * Во сколько раз быстрее идут опыты в тесте по настоящим часам: длительности рассчитаны на человека у экрана, а тест
 * платит за них настоящими секундами. Не быстрее: паузы станут сравнимы с задержкой планировщика, и порядок событий
 * на настоящих потоках поплывёт.
 */
const val TEST_TIME_SCALE = 0.1

/** Трейсер для прогона опытов по настоящим часам: работа опытов ускорена в 1 / [TEST_TIME_SCALE] раз. */
fun fastTracer(): Tracer = Tracer(timeScale = TEST_TIME_SCALE)
