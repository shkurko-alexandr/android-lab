package shkurko.lab.coroutines.core.engine.ui

/**
 * Раздел, в котором стоит тема, — модуль урока. [path] — крошка в шапке («Модуль 1»): ведёт к списку тем раздела.
 * [intro] — только у первой темы раздела: блок раздела над стартовым экраном, чтобы начало модуля было заметно.
 */
class TopicSection(val path: String, val intro: SectionIntro? = null)

/** Блок раздела над стартовым экраном: [label] — «Модуль 1», [title] — название, [subtitle] — о чём он. */
class SectionIntro(val label: String, val title: String, val subtitle: String)
