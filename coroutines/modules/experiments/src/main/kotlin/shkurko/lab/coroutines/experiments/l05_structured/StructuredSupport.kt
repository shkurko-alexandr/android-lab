package shkurko.lab.coroutines.experiments.l05_structured

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

// Урок 5: подставки для опытов. Смотреть не обязательно.

/**
 * Scope «экрана» для опыта «Закрыть экран»: отдельный от scope опыта, чтобы его можно было отменить целиком,
 * но с дочерним Job — сброс опыта остановит и его корутины.
 */
fun newScreenScope(experiment: CoroutineScope): CoroutineScope =
    CoroutineScope(experiment.coroutineContext + Job(experiment.coroutineContext[Job]))
