package shkurko.lab.kit.designsystem.component

/**
 * Прогресс раздела на плитке главного: строка, полоска и [percent] у неё. Всё пройдено — строка своя и короче
 * («Прочитаны все 102 карточки»: «Прочитано 102 из 102 карточек · 100 %» не влезало на телефоне), цвет — зелёный.
 */
class MenuProgress(val text: String, val percent: Int, val complete: Boolean) {
    companion object {
        fun of(done: Int, total: Int, percent: Int, words: ProgressWords): MenuProgress {
            val complete = total > 0 && done == total
            val text = if (complete) {
                "${words.complete} ${words.all(
                    total,
                )}"
            } else {
                "${words.partial} $done из ${words.of(total)}"
            }
            return MenuProgress(text, percent, complete)
        }
    }
}

/**
 * Слова строки прогресса: «[partial] 64 из [of]» — «Прочитано 64 из 102 карточек», «[complete] [all]» —
 * «Прочитаны все 102 карточки». После «из» и после «все» у слова разный падеж — поэтому две функции.
 */
class ProgressWords(
    val partial: String,
    val complete: String,
    val of: (Int) -> String,
    val all: (Int) -> String,
)
