package shkurko.lab.coroutines.core.engine.progress

import shkurko.lab.coroutines.core.engine.model.TopicPage

/**
 * Прогресс одной темы — снимок для экрана: полоса шагов, счётчик, кнопка стартового экрана, список тем, главный.
 * Все производные числа — отсюда, чтобы процент в шапке и галочки не разошлись. [ids] — шаги темы по порядку:
 * в «Опытах» это опыты, в уроке — опыты и карточки; [stepWord] — как шаг назвать на кнопке «Продолжить».
 */
class TopicProgress(
    private val topic: Int,
    private val ids: List<String>,
    private val progress: Progress,
    private val stepWord: String = "опыт",
) {
    val count: Int = ids.size

    private fun key(index: Int) = ExperimentKey(topic, ids[index])

    fun isRan(index: Int): Boolean = progress.isRan(key(index))

    fun isStarted(index: Int): Boolean = progress.isStarted(key(index))

    /** Сколько шагов темы пройдено — одно число для шапки темы, списка тем и главного экрана. */
    val ranCount: Int = ids.indices.count(::isRan)

    val allRan: Boolean get() = ranCount == count

    /** В теме есть пройденный или начатый шаг — сбрасывать есть что. */
    val anyStarted: Boolean get() = ids.indices.any { isRan(it) || isStarted(it) }

    val fraction: Float get() = if (count == 0) 0f else ranCount.toFloat() / count

    /** «2 / 3 · 66 %» — в шапке темы и в списке тем, как в теории. */
    val label: String get() = label(ranCount)

    /** Самое длинное значение [label] — счётчик держит под него место (`CounterText`). */
    val widestLabel: String get() = label(count)

    private fun label(n: Int) = "$n / $count · ${if (count == 0) 0 else n * 100 / count} %"

    private val firstNotRun: Int? get() = ids.indices.firstOrNull { !isRan(it) }

    /** Кнопка стартового экрана: «Начать», «Продолжить: опыт N» или «Повторить» (всё пройдено). */
    val startLabel: String
        get() = when (val next = firstNotRun) {
            null -> "Повторить"
            0 -> "Начать"
            else -> "Продолжить: $stepWord ${next + 1}"
        }

    /** Куда ведёт эта кнопка: первый непройденный шаг, а если пройдены все — первый. */
    val startStep: Int get() = firstNotRun ?: 0
}

/** Сколько опытов всех тем пройдено, % — для финала опытов. */
fun List<TopicProgress>.percent(): Int {
    val total = sumOf { it.count }
    return if (total == 0) 0 else sumOf { it.ranCount } * 100 / total
}

/**
 * Ключи прогресса шагов по порядку: у опыта — его `id` ([experimentIds]), у карточки — `card:<id>` ([cardIds]),
 * чтобы не совпасть с опытами. Одно место для экрана темы и списка уроков.
 */
fun stepIds(steps: List<TopicPage>, experimentIds: List<String>, cardIds: List<String>): List<String> =
    steps.map { step ->
        when (step) {
            is TopicPage.Experiment -> experimentIds[step.index]
            is TopicPage.Card -> "card:${cardIds[step.index]}"
            TopicPage.Intro -> error("стартовый экран — не шаг")
        }
    }
