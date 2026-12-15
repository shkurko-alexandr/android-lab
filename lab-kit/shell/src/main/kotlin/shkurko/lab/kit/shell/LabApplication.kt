package shkurko.lab.kit.shell

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.LessonDirectory
import shkurko.lab.kit.theory.Theory

/**
 * Параметры сборки курса — из его BuildConfig (поля задаёт плагин lab.android.application).
 * [course] — код курса: по нему имена файлов на сервере обновлений (`compose-lab-latest.update`).
 * [feedbackUrl] пустой — отзывы только копятся. [configFolder] — папка конфига курса на Диске (в нём — откуда
 * брать обновления); пустая — автообновление выключено.
 * [buildNumber] — число коммитов, его показывает главный экран; 0 — сборка из IDE.
 */
data class LabBuildInfo(
    val course: String,
    val versionName: String,
    val feedbackUrl: String = "",
    val configFolder: String = "",
    val buildTime: Long = 0,
    val buildNumber: Int = 0,
    val debug: Boolean = false,
)

/** Application курса: создаёт [LabServices] по [buildInfo] и досылает отзывы, не ушедшие в прошлый раз. */
abstract class LabApplication : Application() {
    abstract val buildInfo: LabBuildInfo

    val services: LabServices by lazy { LabServices(this, buildInfo) }

    override fun onCreate() {
        super.onCreate()
        services.start()
    }
}

/**
 * Содержимое Activity курса: экран от края до края и [LabShell] с сервисами из [LabApplication].
 * Курс даёт теорию, обучалку ([guide]), уроки для ссылок с карточек ([lessonDirectory]), где искать с главного ([search]) и свои экраны
 * ([screens]: главный, уроки).
 */
fun ComponentActivity.setLabContent(
    theory: Theory,
    guide: Guide,
    lessonDirectory: LessonDirectory = LessonDirectory.None,
    search: List<SearchSection> = listOf(theory.searchSection()),
    screens: @Composable LabShellScope.(route: Route.OfCourse) -> Unit,
) {
    enableEdgeToEdge()
    val services = (application as LabApplication).services
    setContent { LabShell(theory, guide, services, lessonDirectory, search, screens) }
}
