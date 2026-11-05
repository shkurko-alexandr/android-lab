package shkurko.lab.coroutines.lessons.model

import shkurko.lab.kit.theory.TheoryCard

/*
 * Справочник собирается из уроков, своих текстов у него нет: понятие ведёт в урок, который его вводит, опыт — в урок,
 * где он стоит. Поэтому понятие или опыт без урока в справочник не попадут.
 */

/**
 * Понятие в указателе: его вводит [lesson], объясняет карточка на шаге [step] ленты (с нуля; null — карточки нет,
 * откроется стартовый экран урока); [hint] — подзаголовок этой карточки («ручка запущенной корутины»), если понятие
 * стоит в её заголовке и подзаголовок не повторяет понятие.
 */
class ConceptEntry(val concept: Concept, val lesson: Lesson, val step: Int?, val hint: String?) {
    /** Русский термин — с большой буквы («Главный поток»), имя API — как в коде («async», «callbackFlow»). */
    val title: String get() = concept.title.replaceFirstChar { first ->
        if (first.isCyrillic()) first.uppercaseChar() else first
    }
}

private fun Char.isCyrillic(): Boolean = this in 'а'..'я' || this == 'ё'

/** Все понятия уроков по алфавиту: латиница, потом кириллица. */
fun conceptIndex(lessons: List<Lesson>): List<ConceptEntry> =
    lessons.flatMap { lesson -> lesson.introduces.map { lesson.entryOf(it) } }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.concept.title })

/** Строки указателя, где [query] есть в названии понятия или уроке; пустой запрос — все. */
fun List<ConceptEntry>.matching(query: String): List<ConceptEntry> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter { it.concept.title.contains(q, ignoreCase = true) || it.lesson.title.contains(q, ignoreCase = true) }
}

/**
 * Шаг, где понятие объясняют: первая карточка-объяснение урока (не ситуация и не «проверь себя») с меткой понятия
 * в заголовке или подзаголовке, иначе — в тексте или коде; иначе — любая карточка урока, где оно есть (гонку урок 6
 * показывает в «проверь себя»).
 */
private fun Lesson.entryOf(concept: Concept): ConceptEntry {
    val cards = steps.withIndex().mapNotNull { (index, step) -> (step as? LessonStep.Own)?.let { index to it.card } }
    val explanations = cards.filter { (_, card) -> card.question == null && card.subtitle != SITUATION }
    fun mentions(text: String?) = text != null &&
        (text.contains(concept.title, ignoreCase = true) || concept.markers.any { it.containsMatchIn(text) })
    fun TheoryCard.mentions() = listOf(definition, code, question, bad, good).any { mentions(it) }
    val byTitle = explanations.firstOrNull { (_, card) -> mentions(card.title) || mentions(card.subtitle) }
    val found = byTitle
        ?: explanations.firstOrNull { (_, card) -> card.mentions() }
        ?: cards.firstOrNull { (_, card) -> mentions(card.title) || card.mentions() }
    val hint = byTitle?.second?.subtitle?.takeUnless { it.equals(concept.title, ignoreCase = true) }
    return ConceptEntry(concept, this, found?.first, hint)
}

/** Подзаголовок карточки-ситуации, с которой начинается урок. */
private const val SITUATION = "ситуация"

/** Опыт в справочнике: [title] — заголовок опыта, [step] — его шаг в ленте [lesson] (с нуля). */
class ExperimentEntry(val lesson: Lesson, val title: String, val step: Int)

/** Опыты урока в порядке ленты. */
fun Lesson.experimentEntries(): List<ExperimentEntry> {
    val stepIndexes = steps.indices.filter { steps[it] is LessonStep.Experiment }
    return stepIndexes.zip(topic.experimentTitles) { step, title -> ExperimentEntry(this, title, step) }
}
