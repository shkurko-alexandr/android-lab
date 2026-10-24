package shkurko.lab.coroutines.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import java.util.Locale
import kotlinx.coroutines.delay
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * «Пульс» главного потока над таймлайном. Точка бегает, пока main рисует кадры; пока main заблокирован,
 * она стоит на месте — так пользователь видит «фриз». Во время фриза ничего нарисовать нельзя (рисует тоже main),
 * поэтому после него плашка несколько секунд показывает, на сколько завис поток: это разрыв между кадрами.
 */
@Composable
fun MainThreadHeartbeat(modifier: Modifier = Modifier) {
    var freezeMs by remember { mutableStateOf<Long?>(null) }
    var shownAt by remember { mutableLongStateOf(0L) }
    // свёрнутое приложение не рисует кадры — этот разрыв не фриз: считаем заново после каждого возврата
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val resumed = lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(resumed) {
        if (!resumed) return@LaunchedEffect
        var last = withFrameMillis { it }
        while (true) {
            val now = withFrameMillis { it }
            if (now - last > FREEZE_MS) {
                freezeMs = now - last
                shownAt = now
            }
            last = now
        }
    }
    LaunchedEffect(shownAt) {
        delay(SHOW_FREEZE_MS)
        freezeMs = null
    }

    val frozen = freezeMs
    val color = if (frozen != null) LabTheme.colors.blocked else LabTheme.colors.running
    val label = frozen?.let { "main завис на %.1f с".format(Locale.getDefault(), it / 1000f) } ?: "main свободен"
    val x by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot",
    )
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = CircleShape,
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Row(
            Modifier.padding(horizontal = LabTheme.spacing.m, vertical = LabTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // дорожка с точкой: бежит — поток рисует кадры
            Box(Modifier.width(TRACK).size(TRACK, DOT)) {
                Box(Modifier.fillMaxHeight().width(TRACK).background(color.copy(alpha = 0.24f), CircleShape))
                Box(Modifier.offset(x = (TRACK - DOT) * x).size(DOT).background(color, CircleShape))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
    }
}

private val TRACK = 28.dp
private val DOT = 10.dp

/** Кадр позже этого — main был занят. Обычный кадр — 16 мс, но debug-сборка на эмуляторе иногда тормозит на 0,3 с. */
private const val FREEZE_MS = 700L
private const val SHOW_FREEZE_MS = 4000L
