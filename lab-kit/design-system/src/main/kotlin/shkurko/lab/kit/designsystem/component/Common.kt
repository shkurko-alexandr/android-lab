package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Заголовок раздела списка (M3 «list subheader»): акцентный цвет, отступ сверху. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = LabTheme.spacing.xl, bottom = LabTheme.spacing.s),
    )
}

/** Круглый значок с номером (номер урока в списке). */
@Composable
fun NumberBadge(
    number: Int,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier.size(size).background(container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(number.toString(), style = MaterialTheme.typography.titleMedium, color = content)
    }
}

enum class CodeTone { Neutral, Bad, Good }

/** Блок кода (Kotlin, с подсветкой) с подписью. Длинные строки не переносятся — прокручиваются по горизонтали. */
@Composable
fun CodeBlock(code: String, modifier: Modifier = Modifier, label: String? = null, tone: CodeTone = CodeTone.Neutral) {
    val (background, foreground) = when (tone) {
        CodeTone.Neutral -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
        CodeTone.Bad -> LabTheme.colors.badContainer to LabTheme.colors.onBadContainer
        CodeTone.Good -> LabTheme.colors.successContainer to LabTheme.colors.onSuccessContainer
    }
    Column(
        modifier
            .fillMaxWidth()
            .background(background, MaterialTheme.shapes.small)
            .padding(horizontal = LabTheme.spacing.m, vertical = LabTheme.spacing.s),
    ) {
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = foreground)
        }
        val codeColors = LabTheme.colors.code
        Text(
            text = remember(code, codeColors) { highlightKotlin(code, codeColors) },
            style = LabTheme.codeTypography.code,
            color = foreground,
            // без горизонтальной прокрутки: она спорила бы с листанием карточек.
            // Строки примеров ≤ 40 символов (TheoryContentTest), а если не влезло — перенос.
        )
    }
}
