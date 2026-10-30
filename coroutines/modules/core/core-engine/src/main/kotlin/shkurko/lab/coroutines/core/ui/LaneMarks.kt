package shkurko.lab.coroutines.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import shkurko.lab.coroutines.core.trace.Lane
import shkurko.lab.coroutines.core.trace.LaneStatus
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Значок состояния корутины — одно семейство: кружок, внутри ✓, ✕ или !. Итог залит, «отменяется» — контуром
 * (ещё не кончилась), «идёт» — точка. [symbol] — как значок пишут в описаниях и логе: там он подменяется рисунком.
 */
internal enum class LaneMark(val symbol: String, val label: String) {
    RUNNING("●", "идёт"),
    COMPLETED("✓", "готово"),
    CANCELLING("⊘", "отменяется"),
    CANCELLED("✕", "отменена"),
    FAILED("💥", "ошибка"),
}

internal val MarkSize: Dp = 14.dp

internal fun laneMark(lane: Lane): LaneMark = when {
    lane.isCancelling -> LaneMark.CANCELLING
    lane.status == LaneStatus.ACTIVE -> LaneMark.RUNNING
    lane.status == LaneStatus.COMPLETED -> LaneMark.COMPLETED
    lane.status == LaneStatus.CANCELLED -> LaneMark.CANCELLED
    else -> LaneMark.FAILED
}

/**
 * Цвета значков из темы: заливка итога, нейтральный — для отмены, [ground] — знак на заливке и фон под контуром
 * (цвет того, на чём значок лежит: на полосе он закрывает пунктир).
 */
internal class MarkColors(val done: Color, val neutral: Color, val failed: Color, val ground: Color)

@Composable
@ReadOnlyComposable
internal fun markColors(ground: Color = MaterialTheme.colorScheme.surfaceContainerHighest) = MarkColors(
    done = LabTheme.colors.running,
    neutral = MaterialTheme.colorScheme.onSurfaceVariant,
    failed = LabTheme.colors.failed,
    ground = ground,
)

/**
 * Значок [mark] радиусом [r] с центром [center] — в подписи, в конце полосы, в легенде и в тексте рисуется только
 * здесь.
 */
internal fun DrawScope.drawLaneMark(mark: LaneMark, center: Offset, r: Float, colors: MarkColors) {
    val line = r * 0.23f
    val arm = r * 0.42f
    fun cross(color: Color) {
        drawLine(color, center + Offset(-arm, -arm), center + Offset(arm, arm), line, StrokeCap.Round)
        drawLine(color, center + Offset(arm, -arm), center + Offset(-arm, arm), line, StrokeCap.Round)
    }
    when (mark) {
        LaneMark.RUNNING -> drawCircle(colors.done, r * 0.57f, center)

        LaneMark.COMPLETED -> {
            drawCircle(colors.done, r, center)
            drawLine(
                colors.ground,
                center + Offset(-r * 0.43f, 0f),
                center + Offset(-r * 0.14f, r * 0.3f),
                line,
                StrokeCap.Round,
            )
            drawLine(
                colors.ground,
                center + Offset(-r * 0.14f, r * 0.3f),
                center + Offset(r * 0.43f, -r * 0.33f),
                line,
                StrokeCap.Round,
            )
        }

        LaneMark.CANCELLING -> {
            drawCircle(colors.ground, r, center)
            drawCircle(colors.neutral, r - line / 2, center, style = Stroke(line))
            cross(colors.neutral)
        }

        LaneMark.CANCELLED -> {
            drawCircle(colors.neutral, r, center)
            cross(colors.ground)
        }

        LaneMark.FAILED -> {
            drawCircle(colors.failed, r, center)
            drawLine(
                colors.ground,
                center + Offset(0f, -r * 0.48f),
                center + Offset(0f, r * 0.1f),
                line * 1.1f,
                StrokeCap.Round,
            )
            drawCircle(colors.ground, line * 0.7f, center + Offset(0f, r * 0.45f))
        }
    }
}

/** Значок в подписи и легенде таймлайна (фон — страница) или в тексте ([ground] — фон текста). */
@Composable
internal fun LaneMarkIcon(
    mark: LaneMark,
    modifier: Modifier = Modifier.size(MarkSize),
    ground: Color = MaterialTheme.colorScheme.background,
) {
    val colors = markColors(ground)
    Canvas(modifier) { drawLaneMark(mark, center, size.minDimension / 2, colors) }
}

private const val MARK_ID = "mark:"

/** Текст, где символы значков (● ✓ ✕ ⊘ 💥) заменены их рисунком: описание опыта и лог говорят тем же языком, что таймлайн. */
internal fun withLaneMarks(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        val mark = LaneMark.entries.firstOrNull { text.startsWith(it.symbol, i) }
        if (mark == null) {
            append(text[i])
            i++
        } else {
            appendInlineContent(MARK_ID + mark.name, mark.symbol)
            i += mark.symbol.length
        }
    }
}

/** Рисунки для [withLaneMarks]: значок в строку — размером с прописную букву; [ground] — фон текста. */
@Composable
internal fun rememberLaneMarkInlines(ground: Color): Map<String, InlineTextContent> = remember(ground) {
    LaneMark.entries.associate { mark ->
        MARK_ID + mark.name to InlineTextContent(Placeholder(1.1.em, 1.1.em, PlaceholderVerticalAlign.TextCenter)) {
            LaneMarkIcon(mark, Modifier.fillMaxSize(), ground)
        }
    }
}
