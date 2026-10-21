import org.gradle.api.JavaVersion

/** Общие числа для всех модулей всех курсов: поменял здесь — поменялось везде. */
object LabConfig {
    const val COMPILE_SDK = 37
    const val TARGET_SDK = 37
    const val MIN_SDK = 26
    val JAVA = JavaVersion.VERSION_17
}
