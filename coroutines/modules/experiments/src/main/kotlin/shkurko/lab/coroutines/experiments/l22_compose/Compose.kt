package shkurko.lab.coroutines.experiments.l22_compose

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

// Урок 22: что изучаем. Эту логику проверяют тесты (src/test/.../l22_compose), опыты экрана — в ComposeExperiments.kt.
// Это модель: так эффекты Compose устроены внутри — на обычных корутинах. Настоящие LaunchedEffect и
// rememberCoroutineScope — в Compose Lab, раздел «Побочные эффекты».

/**
 * Модель композиции: экран на экране — у него свой scope; ушёл с экрана — scope отменён вместе со всем,
 * что в нём запущено. rememberCoroutineScope() отдаёт именно такой scope.
 */
class CompositionModel(parent: CoroutineScope) {
    private val context = parent.coroutineContext
    val scope = CoroutineScope(
        context + Job(context[Job]),
    )

    fun leave() {
        scope.cancel()
    }
}

/**
 * Модель LaunchedEffect(key) { … }: вошли в композицию — блок запущен в её scope; рекомпозиция с другим
 * ключом — старый отменён, новый запущен; с тем же ключом — блок работает дальше; ушли — отменён.
 */
class LaunchedEffectModel(
    private val composition: CompositionModel,
    private val block: suspend (key: String) -> Unit,
) {
    private var key: String? = null
    private var job: Job? = null

    fun enter(key: String) {
        restart(key)
    }

    fun recompose(key: String) {
        if (key != this.key) restart(key)
    }

    private fun restart(key: String) {
        job?.cancel()
        this.key = key
        job = composition.scope.launch {
            block(key)
        }
    }
}
