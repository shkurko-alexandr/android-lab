package shkurko.lab.kit.theory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import shkurko.lab.kit.designsystem.theme.LabTheme

/**
 * Текст карточки: каждая строка — отдельный абзац.
 * Строки «• …» и «1. …» — пункты списка: маркер стоит отдельно, текст пункта — колонкой справа от него.
 * Иначе выравнивание по ширине растягивает и пробел после маркера.
 */
@Composable
internal fun Paragraphs(text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        text.lines().forEach { line ->
            val marker = listMarker.find(line)?.value
            if (marker == null) {
                ParagraphText(line)
            } else {
                Row {
                    Text(
                        marker.trimEnd(),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.width(markerWidth),
                    )
                    ParagraphText(line.removePrefix(marker), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun ParagraphText(text: String, modifier: Modifier = Modifier) {
    Text(
        withCode(text),
        // по ширине + переносы слов: без переносов между словами остаются дыры
        style = MaterialTheme.typography.bodyLarge.copy(
            hyphens = Hyphens.Auto,
            localeList = LocaleList("ru"), // русские правила переносов при любом языке телефона
            lineBreak = LineBreak.Paragraph,
        ),
        textAlign = TextAlign.Justify,
        modifier = modifier,
    )
}

private val listMarker = Regex("""^(• |\d+\. )""")
private val markerWidth = 18.dp

/**
 * Разметка текста карточки, сами знаки не видны:
 * - `обратные кавычки` — код: моноширинный шрифт акцентного цвета;
 * - **двойные звёздочки** — главная мысль жирным (редко, чтобы не перегружать).
 */
@Composable
private fun withCode(text: String): AnnotatedString {
    val code = SpanStyle(
        fontFamily = LabTheme.codeTypography.code.fontFamily,
        color = MaterialTheme.colorScheme.primary,
    )
    val bold = SpanStyle(fontWeight = FontWeight.SemiBold)
    return buildAnnotatedString {
        text.split("**").forEachIndexed { b, chunk ->
            if (b % 2 == 1) pushStyle(bold)
            chunk.split('`').forEachIndexed { i, part ->
                if (i % 2 == 1) withStyle(code) { append(unbreakable(part)) } else append(part)
            }
            if (b % 2 == 1) pop()
        }
    }
}

/**
 * [code] без мест для переноса: Compose рвёт строку и внутри кода — после `+`, на пробеле (`count+` / `+`,
 * `val` / `config`). Word Joiner (U+2060) между знаками запрещает разрыв, пробел — неразрывный; на экране их не видно.
 * Длинный код в текст карточки не пускает тест курса (не длиннее 20 знаков), так что строку он не растянет.
 */
internal fun unbreakable(code: String): String =
    code.replace(' ', '\u00A0').toList().joinToString(WORD_JOINER)

private const val WORD_JOINER = "\u2060"
