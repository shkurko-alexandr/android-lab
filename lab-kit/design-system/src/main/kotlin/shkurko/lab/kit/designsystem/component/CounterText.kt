package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle

/**
 * Счётчик рядом с полосой («5 / 19 · 40 %»): занимает ширину самого длинного своего значения [widest],
 * поэтому полоса не дёргается, когда число становится на разряд длиннее (99 % → 100 %, 9 / 12 → 10 / 12).
 * Текст прижат к левому краю этого места: начало «8 / 8» стоит на месте, а лишний разряд растёт вправо.
 * [widest] — тот же текст при максимальных числах; цифры в шрифте темы одной ширины.
 */
@Composable
fun CounterText(
    text: String,
    widest: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = LocalContentColor.current,
) {
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        Text(
            widest,
            style = style,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.alpha(0f).clearAndSetSemantics {
            },
        )
        Text(text, style = style, color = color, maxLines = 1, softWrap = false)
    }
}
