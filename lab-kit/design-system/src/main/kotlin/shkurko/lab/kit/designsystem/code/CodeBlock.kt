package shkurko.lab.kit.designsystem.code

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.theme.LabTheme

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
            text = remember(code, codeColors) { highlightKotlin(compactIndent(code), codeColors) },
            style = LabTheme.codeTypography.code,
            color = foreground,
            // без горизонтальной прокрутки: она спорила бы с листанием карточек.
            // Строки примеров ≤ 40 символов с отступом 2 (TheoryContentTest), а если не влезло — перенос.
        )
    }
}
