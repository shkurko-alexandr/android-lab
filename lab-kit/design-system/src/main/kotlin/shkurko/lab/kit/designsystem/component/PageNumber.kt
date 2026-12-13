package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Номер темы у номера страницы — на 30 % мельче: опознать страницу, не споря с её номером. */
private const val TOPIC_SCALE = 0.7f

/**
 * Крупный бледный номер страницы в правом нижнем углу: «3.7» — тема или урок 3, страница 7. [letter] — раздел курса
 * («Т», «П») в левом нижнем углу: номера тем и уроков могут совпасть, с буквой — нет. null — буквы нет.
 */
@Composable
fun PageNumber(number: String, modifier: Modifier = Modifier, letter: String? = null) {
    val style = MaterialTheme.typography.displayLarge
    val topicSize = style.fontSize * TOPIC_SCALE
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = LabTheme.spacing.m)
            .clearAndSetSemantics { contentDescription = "Номер " + listOfNotNull(letter, number).joinToString(".") },
    ) {
        Text(
            letter.orEmpty(),
            style = style.copy(fontSize = topicSize),
            fontWeight = FontWeight.Bold,
            color = pageNumberColor(),
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontSize = topicSize)) { append(number.substringBeforeLast('.') + ".") }
                append(number.substringAfterLast('.'))
            },
            style = style,
            fontWeight = FontWeight.Bold,
            color = pageNumberColor(),
            modifier = Modifier.alignByBaseline(),
        )
    }
}

@Composable
private fun pageNumberColor(): Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
