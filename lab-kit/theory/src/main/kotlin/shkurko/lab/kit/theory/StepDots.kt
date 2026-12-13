package shkurko.lab.kit.theory

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Где ты в ряду (темы раздела, разделы теории): точка на каждый шаг. Пройденные — зелёные, текущий — кольцом,
 * остальные — серые. Видно, сколько осталось. [description] — для TalkBack: «Тема 3 из 5».
 */
@Composable
internal fun StepDots(
    count: Int,
    current: Int,
    isDone: (Int) -> Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val primary = MaterialTheme.colorScheme.primary
        repeat(count) { i ->
            Box(
                Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .then(
                        when {
                            i == current -> Modifier.border(2.dp, primary, CircleShape)
                            isDone(i) -> Modifier.background(LabTheme.colors.done)
                            else -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        },
                    ),
            )
        }
    }
}

/** Точки разделов теории: где [part] среди разделов курса. */
@Composable
internal fun PartDots(theory: Theory, part: TheoryPart, readIds: Set<String>, modifier: Modifier = Modifier) {
    val number = theory.parts.indexOf(part)
    StepDots(
        count = theory.parts.size,
        current = number,
        isDone = { theory.parts[it].let { p -> p.readCount(readIds) == p.cardCount } },
        description = "Раздел " + (number + 1) + " из " + theory.parts.size,
        modifier = modifier,
    )
}
