package shkurko.lab.kit.shell

import kotlinx.coroutines.delay

/**
 * Действие по долгому удержанию: каждую секунду [onTick] с числом оставшихся секунд ([seconds], …, 1), потом
 * [onDone]. Отпустил раньше — корутину отменяют, и [onDone] не будет: случайное касание ничего не сбросит.
 */
internal suspend fun holdToConfirm(seconds: Int, onTick: (left: Int) -> Unit, onDone: () -> Unit) {
    for (left in seconds downTo 1) {
        onTick(left)
        delay(1_000)
    }
    onDone()
}
