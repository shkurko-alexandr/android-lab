package shkurko.lab.coroutines.core.engine.ui

import shkurko.lab.kit.designsystem.component.SectionIntro

/**
 * Раздел, в котором стоит тема, — модуль урока. [path] — крошка в шапке («Модуль 1»): ведёт к списку тем раздела.
 * [intro] — только у первой темы раздела: блок раздела над стартовым экраном, чтобы начало модуля было заметно.
 */
class TopicSection(val path: String, val intro: SectionIntro? = null)
