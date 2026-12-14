package shkurko.lab.kit.designsystem.paging

/** Вид шага на полосе ([StepsBar]). */
internal enum class StepState { Current, Done, Started, Ahead }

/**
 * Состояние шага [step], когда открыт [current]. Открытый остаётся [StepState.Current], даже если он пройден: по нему
 * видно, где ты. Тема закончена ([finished]) — все шаги как открытый: его цвет переходит в зелёный, и вспыхивает
 * вся полоса.
 */
internal fun stepState(
    step: Int,
    current: Int,
    finished: Boolean,
    isDone: (Int) -> Boolean,
    isStarted: (Int) -> Boolean,
): StepState = when {
    finished || step == current -> StepState.Current
    isDone(step) -> StepState.Done
    isStarted(step) -> StepState.Started
    else -> StepState.Ahead
}

/** Больше шагов — отрезки слишком узкие: вместо них сплошная полоса с долей пройденного ([doneShare]). */
internal const val MAX_SEGMENTS = 20

internal fun doneShare(total: Int, finished: Boolean, isDone: (Int) -> Boolean): Float =
    if (finished) 1f else (0 until total).count(isDone).toFloat() / total
