package shkurko.lab.kit.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Лёгкая вибрация (haptic) на действие пальцем: листание тапом и запуск опыта. Один тип отклика на всё приложение.
 * Свайп без неё — движение страницы и так видно под пальцем. Выключена в настройках телефона — не вибрирует.
 */
@Composable
fun rememberTapHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { { haptic.performHapticFeedback(HapticFeedbackType.ContextClick) } }
}
