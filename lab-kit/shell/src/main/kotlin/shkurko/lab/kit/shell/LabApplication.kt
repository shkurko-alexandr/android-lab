package shkurko.lab.kit.shell

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import shkurko.lab.kit.theory.ExperimentCatalog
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
 * Activity курса: экран от края до края и [LabShell] с сервисами из [LabApplication].
 * Курс задаёт теорию, уроки и свои маршруты (главный экран, уроки).
 */
abstract class LabActivity : ComponentActivity() {
    abstract val theory: Theory
    open val experiments: ExperimentCatalog = ExperimentCatalog.None

    /** Куда ведут ссылки с карточек теории — по умолчанию в темы опытов. */
    open val theoryLinks: TheoryLinks = TheoryLinks.Experiments

    /** Где ищет поиск с главного — по умолчанию в теории. Лениво: [theory] задаёт наследник. */
    open val search: List<SearchSection> by lazy { listOf(theory.searchSection()) }

    @Composable
    abstract fun LabShellScope.Screen(route: Route)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val services = (application as LabApplication).services
        setContent {
            LabShell(theory, services, experiments, theoryLinks, search) { Screen(it) }
        }
    }
}
