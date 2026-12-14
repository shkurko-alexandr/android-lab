package shkurko.lab.coroutines.theory

import shkurko.lab.kit.theorytesting.GuideContentRules

class GuideContentTest : GuideContentRules() {
    override val guide = coroutinesGuide
    override val lastLesson = 45
    override val catalogKeys = mapOf(
        "Kotlin" to "kotlin",
        "kotlinx.coroutines" to "coroutines",
        "Lifecycle" to "lifecycle",
        "WorkManager" to "work",
        "Turbine" to "turbine",
    )
}
