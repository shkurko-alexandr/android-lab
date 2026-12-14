package shkurko.lab.kit.theory

import androidx.compose.runtime.Immutable
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Одинаковое в шапке экранов раздела и темы: домик [onHome] — сразу на главный, в «⋮» — ночная тема
 * ([nightPalette] — текущая; пункт виден только в тёмной теме).
 */
@Immutable
class ScreenMenu(
    val onHome: () -> Unit,
    val nightPalette: NightPalette,
    val onNightPalette: (NightPalette) -> Unit,
)
