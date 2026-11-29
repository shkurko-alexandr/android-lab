package shkurko.lab.coroutines.experiments.l15_hot_flows

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

// Урок 15: что изучаем. Эту логику проверяют тесты (src/test/.../l15_hot_flows), опыты экрана — в HotFlowsExperiments.kt.

/**
 * Состояние наружу только для чтения: MutableStateFlow
 * внутри, StateFlow снаружи — менять можно лишь через методы.
 */
class CounterModel {
    private val _count = MutableStateFlow(0)
    val count = _count.asStateFlow()

    fun set(value: Int) {
        _count.value = value
    }

    fun increment() {
        _count.update { it + 1 }
    }
}
