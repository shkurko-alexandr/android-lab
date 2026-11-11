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
 * Шаг, где понятие объясняют: карточка-определение ([definingStep]), иначе — первая карточка-объяснение с понятием
 * в тексте или коде; иначе — любая карточка урока, где оно есть (гонку урок 6 показывает в «проверь себя»).
 */
private fun Lesson.entryOf(concept: Concept): ConceptEntry {
    val found = definingStep(concept)
        ?: explanations().firstOrNull { (_, card) -> card.mentions(concept) }
        ?: ownCards().firstOrNull { (_, card) -> concept.isIn(card.title) || card.mentions(concept) }
    val hint = titledStep(concept)?.value?.subtitle?.takeUnless { it.equals(concept.title, ignoreCase = true) }
    return ConceptEntry(concept, this, found?.index, hint)
}

/**
 * Карточка-определение понятия в уроке: карточка-объяснение с понятием в заголовке или подзаголовке.
 * У спутника ([Concept.companionOf]) своей карточки может не быть: его определяет карточка главного понятия, если
 * называет его.
 */
fun Lesson.definingStep(concept: Concept): IndexedValue<TheoryCard>? {
    val own = titledStep(concept)
    val main = concept.companionOf ?: return own
    return own ?: definingStep(main)?.takeIf { it.value.mentions(concept) }
}

private fun Lesson.titledStep(concept: Concept): IndexedValue<TheoryCard>? =
    explanations().firstOrNull { (_, card) -> concept.isIn(card.title) || concept.isIn(card.subtitle) }

/** Карточки-объяснения урока: свои, кроме ситуации и «проверь себя»; индекс — шаг ленты с нуля. */
private fun Lesson.explanations(): List<IndexedValue<TheoryCard>> =
    ownCards().filter { (_, card) -> card.question == null && card.subtitle != SITUATION }

private fun Lesson.ownCards(): List<IndexedValue<TheoryCard>> =
    steps.withIndex().mapNotNull { (index, step) -> (step as? LessonStep.Own)?.let { IndexedValue(index, it.card) } }

private fun TheoryCard.mentions(concept: Concept): Boolean =
    listOf(definition, code, question, bad, good).any { concept.isIn(it) }

private fun Concept.isIn(text: String?): Boolean =
    text != null && (text.contains(title, ignoreCase = true) || markers.any { it.containsMatchIn(text) })

/** Подзаголовок карточки-ситуации, с которой начинается урок. */
private const val SITUATION = "ситуация"

/** Опыт в справочнике: [title] — заголовок опыта, [step] — его шаг в ленте [lesson] (с нуля). */
class ExperimentEntry(val lesson: Lesson, val title: String, val step: Int)

/** Опыты урока в порядке ленты. */
fun Lesson.experimentEntries(): List<ExperimentEntry> {
    val stepIndexes = steps.indices.filter { steps[it] is LessonStep.Experiment }
    return stepIndexes.zip(topic.experimentTitles) { step, title -> ExperimentEntry(this, title, step) }
}
