package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

// Урок 15: что изучаем. Эту логику проверяют тесты (src/test/.../l15_hot_flows), опыты экрана — в HotFlowsExperiments.kt.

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
