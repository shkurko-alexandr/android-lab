package shkurko.lab.kit.designsystem.component

import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Полоска «сколько пройдено» — одна на главный, разделы, темы и уроки: пройдено не всё — основным цветом,
 * всё ([complete]) — зелёным, как галочка рядом.
 */
@Composable
fun DoneBar(fraction: Float, complete: Boolean, modifier: Modifier = Modifier) {
    val color = if (complete) LabTheme.colors.done else MaterialTheme.colorScheme.primary
    LinearProgressIndicator(
        progress = { fraction },
        color = color,
        trackColor = color.copy(alpha = 0.16f),
        strokeCap = StrokeCap.Round,
        drawStopIndicator = {},
        modifier = modifier,
    )
}
