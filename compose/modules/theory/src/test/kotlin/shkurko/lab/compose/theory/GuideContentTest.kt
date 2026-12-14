package shkurko.lab.compose.theory

import shkurko.lab.kit.theorytesting.GuideContentRules

class GuideContentTest : GuideContentRules() {
    override val guide = composeGuide
    override val lastLesson = 0
    override val catalogKeys = mapOf(
        "Kotlin" to "kotlin",
        "Compose BOM" to "composeBom",
        "Navigation 3:" to "navigation3",
        "Lifecycle" to "lifecycle",
    )
}
