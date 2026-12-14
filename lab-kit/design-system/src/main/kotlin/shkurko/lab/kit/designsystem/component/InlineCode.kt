package shkurko.lab.kit.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Код внутри текста: моноширинный шрифт акцентного цвета. */
@Composable
fun inlineCodeStyle(): SpanStyle = SpanStyle(
    fontFamily = LabTheme.codeTypography.code.fontFamily,
    color = MaterialTheme.colorScheme.primary,
)

/**
 * Текст, где `код в обратных кавычках` выделен стилем [code], а сами кавычки не видны.
 * [plain] оформляет остальной текст — например, меняет символы на значки.
 */
fun withInlineCode(
    text: String,
    code: SpanStyle,
    plain: (String) -> AnnotatedString = { AnnotatedString(it) },
): AnnotatedString = buildAnnotatedString {
    text.split('`').forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(code) { append(unbreakable(part)) } else append(plain(part))
    }
}

/**
 * [code] без мест для переноса: Compose рвёт строку и внутри кода — после `+`, на пробеле (`count+` / `+`,
 * `val` / `config`). Word Joiner (U+2060) между знаками запрещает разрыв, пробел — неразрывный; на экране их не видно.
 * Строку код не растянет: в карточке он не длиннее 20 знаков (тест курса), в описании опыта шрифт мельче.
 */
internal fun unbreakable(code: String): String =
    code.replace(' ', '\u00A0').toList().joinToString(WORD_JOINER)

private const val WORD_JOINER = "\u2060"
