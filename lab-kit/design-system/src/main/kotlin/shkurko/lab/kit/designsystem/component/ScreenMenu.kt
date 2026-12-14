package shkurko.lab.kit.designsystem.component

import androidx.compose.runtime.Immutable
import shkurko.lab.kit.designsystem.theme.NightPalette

/**
 * Одинаковое в шапке экранов раздела, темы и урока: домик [onHome] — сразу на главный, в «⋮» — ночная тема
 * ([nightPalette] — текущая; пункт виден только в тёмной теме).
 */
@Immutable
class ScreenMenu(
    val onHome: () -> Unit,
    val nightPalette: NightPalette,
    val onNightPalette: (NightPalette) -> Unit,
)
