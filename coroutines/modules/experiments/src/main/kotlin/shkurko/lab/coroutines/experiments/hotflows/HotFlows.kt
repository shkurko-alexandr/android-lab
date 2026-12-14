package shkurko.lab.coroutines.experiments.hotflows

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

// Что изучаем. Эту логику проверяют тесты (src/test/.../hotflows), опыты экрана — в HotFlowsExperiments.kt.

/**
 * Состояние наружу только для чтения: MutableStateFlow
 * внутри, StateFlow снаружи — менять можно лишь через методы.
 */
class CounterModel {
    val count: StateFlow<Int>
        field = MutableStateFlow(0)

    fun set(value: Int) {
        count.value = value
    }

    fun increment() {
        count.update { it + 1 }
    }
}
