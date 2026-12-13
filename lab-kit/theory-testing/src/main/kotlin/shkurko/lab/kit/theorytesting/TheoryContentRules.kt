package shkurko.lab.kit.theorytesting

import kotlin.math.roundToInt
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import shkurko.lab.kit.designsystem.component.compactIndent
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard

/**
 * Правила содержимого теории для всех курсов (текстом — docs/product/content/CARDS.md). Курс подключает их одним тестом:
 * ```
 * class TheoryContentTest : TheoryContentRules() {
 *     override val theory = coroutinesTheory
 *     override val lastLesson = 45
 * }
 * ```
 * Главное правило — каждая карточка влезает в один экран телефона без прокрутки.
 * Высоту карточки оцениваем: сколько строк займёт каждый блок на телефоне 393 × 873 dp (1080 × 2400, 440 dpi).
 * Высоты блоков — из темы и `TheoryCardView`, знаков в строке — по замеру на эмуляторе с `wm density 440`.
 * Если тест упал — раздели карточку на две, а не сжимай (CARDS.md).
 */
abstract class TheoryContentRules {

    /** Вся теория курса. */
    abstract val theory: Theory

    /** Номер последнего урока по плану курса: ссылки на уроки дальше него — ошибка. */
    abstract val lastLesson: Int

    /** Код раздела «Каверзные вопросы»: только там у карточек есть `question`. */
    open val questionsPartId: String = "tricky"

    /** В уроках аналогия — одна на утверждение, а не на карточку: там правило «у каждой» выключено. */
    open val analogyOnEveryCard: Boolean = true

    /** Известный долг: id карточек выше экрана. Новых не добавлять; карточка стала влезать — убрать отсюда. */
    open val knownTallCards: Set<String> = emptySet()

    /** Стартовые экраны, которые видит ученик: у теории — её темы, у уроков — свои. */
    open val startPages: List<StartPageText> get() = theory.startPages()

    private val cards get() = theory.topics.flatMap { it.cards }

    @Test
    fun cardIdsAreUniqueLatinBecauseReadStatusAndFeedbackUseThem() {
        val duplicates = cards.groupBy { it.id }.filterValues { it.size > 1 }.keys
        val bad = cards.map { it.id }.filterNot { it.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*")) }
        assertTrue(duplicates.isEmpty() && bad.isEmpty(), "Повторяются: $duplicates, плохой формат: $bad")
    }

    @Test
    fun questionsOnlyInTrickyPartAndAllCardsThereAreQuestions() {
        val wrong = theory.parts.flatMap { part ->
            part.topics.flatMap { it.cards }.filter { (it.question != null) != (part.id == questionsPartId) }
                .map { "${part.id}: ${it.title}" }
        }
        assertTrue(wrong.isEmpty(), "Не там: $wrong")
    }

    @Test
    fun cardIdsAreEnglishNotTransliterated() {
        // проверка грубая: русские служебные слова и частые окончания транслита
        val translit =
            Regex("(^|-)(v|na|ne|bez|cherez|kak|pochemu|zachem|s|iz|po|i|ili|eto|dlya)(-|$)|(yy|iy|aya|oe)(-|$)")
        val bad = cards.map { it.id }.filter { translit.containsMatchIn(it) }
        assertTrue(bad.isEmpty(), "Похоже на транслит: $bad")
    }

    @Test
    fun partAndTopicIdsAreUniqueLatinBecauseFeedbackUsesThem() {
        // разделы и темы — разные колонки таблицы, поэтому уникальность проверяем внутри каждого списка
        val lists = listOf(theory.parts.map { it.id }, theory.topics.map { it.id })
        val problems = lists.flatMap { ids ->
            ids.filterNot { it.matches(Regex("[a-z]+(-[a-z]+)*")) } +
                ids.groupBy { it }.filterValues { it.size > 1 }.keys
        }
        assertTrue(problems.isEmpty(), "Плохие или повторяющиеся коды: $problems")
    }

    @Test
    fun partAndTopicTitlesFitHeader() {
        val long = theory.parts.map { it.title }.filter { it.length > 18 } +
            theory.topics.map { it.title }.filter { it.length > 16 }
        assertTrue(long.isEmpty(), "Слишком длинные названия (раздел ≤ 18, тема ≤ 16): $long")
    }

    @Test
    fun partAndTopicDescriptionsAreShort() {
        val long = (theory.parts.map { it.title to it.about } + theory.topics.map { it.title to it.about })
            .filter { (_, about) -> about != null && about.length > MAX_ABOUT_LENGTH }
            .map { it.first }
        assertTrue(long.isEmpty(), "Описание (about) длиннее $MAX_ABOUT_LENGTH символов: $long")
    }

    @Test
    fun cardFitsScreen() {
        val tooTall = cards.associate { it.id to estimatedHeightDp(it) }.filterValues { it > MAX_CARD_HEIGHT_DP }
        val new = tooTall - knownTallCards
        val paid = knownTallCards - tooTall.keys
        assertTrue(
            new.isEmpty() && paid.isEmpty(),
            "Выше $MAX_CARD_HEIGHT_DP dp: $new; уже влезают или удалены — убрать из knownTallCards: $paid",
        )
    }

    @Test
    fun startPageFitsScreen() {
        val tooTall = startPages.associate { it.name to it.estimatedHeightDp() }.filterValues { it > PAGE_HEIGHT_DP }
        assertTrue(tooTall.isEmpty(), "Стартовый экран выше $PAGE_HEIGHT_DP dp: $tooTall")
    }

    @Test
    fun codeFitsWidthExampleUpTo7LinesBadGoodUpTo5() {
        val problems = cards.flatMap { card ->
            val blocks = listOf(card.code to 7, card.bad to 5, card.good to 5)
            buildList {
                blocks.forEach { (code, maxLines) ->
                    val lines = code?.let(::compactIndent)?.lines().orEmpty()
                    if (lines.size > maxLines) add("${card.title}: ${lines.size} строк (можно $maxLines)")
                    lines.filter { it.length > MAX_CODE_WIDTH }.forEach { add("${card.title}: «$it» (${it.length})") }
                }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n", prefix = "\n"))
    }

    @Test
    fun answerOptionWithCodeFitsOneLine() {
        // варианты ответа «1. `код`» в вопросе сравнивают глазами: перенесённый на вторую строку разъезжается
        // с соседями. Вариант-предложение с кодом внутри и пояснительные списки переносятся как обычный текст.
        val long = cards.flatMap { card ->
            card.question.orEmpty().lines().filter { listItem.containsMatchIn(it) }
                .map { it to ListItemWidth.of(it) }
                .filter { (_, width) -> width.isCodeOption && width.total > MAX_LIST_ITEM_WIDTH }
                .map { (line, width) -> "${card.title}: «$line» (${width.total.roundToInt()})" }
        }
        assertTrue(
            long.isEmpty(),
            "Вариант ответа с кодом не влезает в строку (≤ $MAX_LIST_ITEM_WIDTH моноширинных знаков):\n" +
                long.joinToString("\n"),
        )
    }

    /**
     * Ширина пункта списка в моноширинных знаках шрифта текста: код в тексте — моноширинный того же размера (16 sp),
     * буква обычного текста — ~0,9 его ширины.
     */
    private class ListItemWidth(val code: Int, val text: Int, val startsWithCode: Boolean) {
        val total: Double get() = code + text * TEXT_TO_CODE_WIDTH

        /** Вариант — сам код (может, с короткой припиской), а не предложение, где код — одно из слов. */
        val isCodeOption: Boolean get() = startsWithCode

        companion object {
            fun of(line: String): ListItemWidth {
                val item = line.replaceFirst(listItem, "").replace("**", "")
                val parts = item.split('`')
                return ListItemWidth(
                    startsWithCode = item.startsWith('`'),
                    code = parts.filterIndexed { i, _ -> i % 2 == 1 }.sumOf { it.length },
                    text = parts.filterIndexed { i, _ -> i % 2 == 0 }.sumOf { it.length },
                )
            }
        }
    }

    @Test
    fun codeBackticksAreClosed() {
        val broken = cards.filter { card ->
            listOfNotNull(card.definition, card.question).any {
                it.count { c -> c == '`' } % 2 != 0 || it.split("**").size % 2 == 0
            }
        }.map { it.title }
        assertTrue(broken.isEmpty(), "Непарная ` или ** в тексте: $broken")
    }

    @Test
    fun timeIsWrittenWithLatinUnitWithoutSpace() {
        val broken = cards.filter { card ->
            listOfNotNull(
                card.title,
                card.subtitle,
                card.definition,
                card.analogy,
                card.code,
                card.bad,
                card.good,
                card.question,
            )
                .any { OLD_TIME_UNIT.containsMatchIn(it) }
        }.map { it.title }
        assertTrue(broken.isEmpty(), "Время — «2s», «800ms», а не «2 с», «800 мс» (CARDS.md): $broken")
    }

    @Test
    fun badAndGoodComeInPairs() {
        val broken = cards.filter { (it.bad == null) != (it.good == null) }.map { it.title }
        assertTrue(broken.isEmpty(), "Нет пары bad/good: $broken")
    }

    @Test
    fun analogyOnAllButMistakeAndQuestionCardsAndLinkedLessonsExist() {
        val problems = cards.flatMap { card ->
            buildList {
                // у карточек ошибок «Плохо / Так лучше» говорит само за себя; у вопроса аналогия необязательна:
                // в «проверь себя» уроков они повторяли аналогии самого урока
                val mistake = card.bad != null
                val needsAnalogy = analogyOnEveryCard && !mistake && card.question == null
                if (needsAnalogy && card.analogy.isBlank()) {
                    add("${card.title}: нет аналогии")
                }
                if (mistake && card.analogy.isNotBlank()) {
                    add("${card.title}: у карточки «Плохо / Так лучше» не нужна аналогия")
                }
                // список уроков живёт в приложении курса; здесь проверяем только, что номер из плана курса
                card.experiments.filter {
                    it.number !in 1..lastLesson
                }.forEach { add("${card.title}: нет урока ${it.number}") }
            }
        }
        assertTrue(problems.isEmpty(), problems.joinToString("\n", prefix = "\n"))
    }

    /** Абзацы и пункты списка: 24 dp на строку, 6 dp между абзацами; у пункта строка короче на колонку маркера. */
    private fun paragraphsHeightDp(text: String): Int {
        val paragraphs = text.replace("`", "").replace("**", "").lines()
        return paragraphs.sumOf { line ->
            val item = line.replaceFirst(listItem, "")
            lines(item, if (item == line) 35 else 33) * 24
        } + (paragraphs.size - 1) * 6
    }

    private fun codeHeightDp(code: String) = code.lines().size * 17 + 16

    private fun estimatedHeightDp(card: TheoryCard): Int {
        val blocks = buildList {
            add(lines(card.title, 25) * 32 + (card.subtitle?.let { lines(it, 35) * 24 } ?: 0))
            // у вопроса считаем раскрытую карточку: вопрос + разрез между блоками (поля 20 + 4 + 20) + ответ
            card.question?.let { question ->
                add(paragraphsHeightDp(question))
                add(20) // ещё 24 дают отступы вокруг блока
            }
            add(paragraphsHeightDp(card.definition))
            if (card.analogy.isNotBlank()) add(lines(card.analogy, 36) * 20 + 24)
            card.code?.let { add(codeHeightDp(it)) }
            // у «плохо» / «так лучше» есть ещё строка-подпись
            listOfNotNull(card.bad, card.good).forEach { add(codeHeightDp(it) + 16) }
            if (card.experiments.isNotEmpty()) {
                add(
                    card.experiments.sumOf { link ->
                        16 + lines("Опыты ${link.number} — ${link.focus}", 32) * 20
                    } + (card.experiments.size - 1) * 8,
                )
            }
        }
        return blocks.sum() + (blocks.size - 1) * 12
    }

    private companion object {
        /**
         * Место под страницу на телефоне владельца (393 × 873 dp): без панелей и полосы шагов. Строка состояния —
         * 40 dp, навигация кнопками — 47 dp; с жестами места на 23 dp больше.
         */
        const val PAGE_HEIGHT_DP = 625

        /** То же без полей карточки — место под её содержимое. */
        const val MAX_CARD_HEIGHT_DP = PAGE_HEIGHT_DP - 40

        /** Столько моноширинных символов помещается на телефоне ~393 dp (Xiaomi из отзывов). */
        const val MAX_CODE_WIDTH = 40

        /** Описание на стартовом экране темы — 1–2 коротких предложения. */
        const val MAX_ABOUT_LENGTH = 160

        /** Пункт списка, как его рисует карточка: «• » или «1. ». */
        val listItem = Regex("""^(• |\d+\. )""")

        /**
         * Строка пункта на телефоне 393 dp: экран минус поля (2 × 16), поля карточки (2 × 20) и маркер (18) — ~303 dp;
         * моноширинный знак 16 sp — ~9,6 dp, итого 31.
         */
        const val MAX_LIST_ITEM_WIDTH = 31

        const val TEXT_TO_CODE_WIDTH = 0.9
    }
}

/** Время по-старому — «2 с», «0,5 с», «800 мс», «$second с»: одинокая «с» после числа читается как предлог (CARDS.md). */
val OLD_TIME_UNIT = Regex("""(\d|\}|\$\w+) (мс|сек|с)(?![\p{L}\d_])""")
