package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * «Пульс» главного потока над таймлайном: точка бегает по дорожке, пока main рисует кадры.
 * Анимацию тоже рисует main, поэтому пока он заблокирован (`Thread.sleep`, `runBlocking`), точка стоит —
 * так фриз видно глазами, без замеров.
 */
@Composable
internal fun MainThreadHeartbeat(modifier: Modifier = Modifier) {
    // читается только при раскладке (offset { }) — кадр пульса не перекомпоновывает экран
    val x by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot",
    )
    val color = LabTheme.colors.running
    Row(
        modifier.semantics { contentDescription = "Пульс главного потока" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "main",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(end = LabTheme.spacing.s),
        )
        Box(Modifier.size(TRACK, DOT).background(color.copy(alpha = 0.2f), CircleShape)) {
            Box(
                Modifier.offset {
                    IntOffset(((TRACK - DOT) * x).roundToPx(), 0)
                }.size(DOT).background(color, CircleShape),
            )
        }
    }
}

private val TRACK = 96.dp
private val DOT = 18.dp
