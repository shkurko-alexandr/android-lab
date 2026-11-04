package shkurko.lab.kit.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import kotlinx.coroutines.launch
import shkurko.lab.kit.feedback.FeedbackDraft
import shkurko.lab.kit.feedback.FeedbackDraftStore
import shkurko.lab.kit.feedback.FeedbackKind
import shkurko.lab.kit.feedback.FeedbackSheet
import shkurko.lab.kit.theory.Theory
import shkurko.lab.kit.theory.TheoryCard
import shkurko.lab.kit.theory.hasAnalogy
import shkurko.lab.kit.theory.hasCode

@Composable
internal fun rememberShellFeedback(theory: Theory, services: LabServices): ShellFeedback =
    remember(theory, services) { ShellFeedback(theory, services) }

/**
 * Отзывы в каркасе: черновики (правила — в [FeedbackDraftStore]), какая шторка открыта, отправка. Черновик уходит,
 * когда ушли с карточки или экрана курса и когда приложение ушло в фон: черновики живут в памяти.
 */
@Stable
internal class ShellFeedback(private val theory: Theory, private val services: LabServices) {
    private val drafts = FeedbackDraftStore()

    /** Экраны курса, о которых оставляли черновик: по ключу черновика строится строка таблицы. */
    private val subjects = mutableMapOf<String, FeedbackSubject>()

    /** Открыта шторка отзыва о карточке теории. */
    var card by mutableStateOf<TheoryCard?>(null)

    /** Открыта шторка отзыва об экране курса. */
    private var subject by mutableStateOf<FeedbackSubject?>(null)

    /** Ушли с карточки — её черновик отправляется (без тоста: отправку видно по кнопке «Оценка 4»). */
    fun leaveCard(card: TheoryCard) {
        drafts.take(card.id)?.let { send(card.id, it) }
    }

    fun sendAll() = drafts.takeAll().forEach { (key, draft) -> send(key, draft) }

    /** Сброс прогресса курса: забыть отзывы вида темы (null — всех тем) и их черновики. */
    fun forget(kind: FeedbackKind, topic: String?) {
        drafts.forget(kind, topic)
        services.appScope.launch { services.feedback.forget(kind, topic) }
    }

    /** Последний отзыв на каждую карточку — средняя по частям (0 — только комментарий), её показывает кнопка. */
    @Composable
    fun sentRatings(): Map<String, Double> {
        val history by services.feedback.history.collectAsStateWithLifecycle()
        return remember(history) { history.associate { it.key to (it.parts.average() ?: 0.0) } }
    }

    @Composable
    fun draftRatings(): Map<String, Double> {
        val map by drafts.drafts.collectAsStateWithLifecycle()
        return map.mapValues { it.value.parts.average() ?: 0.0 }
    }

    /** Кнопка отзыва об экране курса. Ушли с экрана (или опыт сменился) — черновик отправляется, как у карточки. */
    @Composable
    fun SubjectButton(about: FeedbackSubject) {
        DisposableEffect(about.key) {
            subjects[about.key] = about
            onDispose { drafts.take(about.key)?.let { send(about.key, it) } }
        }
        FeedbackIconButton(
            draft = draftRatings()[about.key],
            sent = sentRatings()[about.key],
            onClick = { subject = about },
        )
    }

    /** Открытая шторка отзыва — о карточке или об экране курса. */
    @Composable
    fun Sheets() {
        val history by services.feedback.history.collectAsStateWithLifecycle()
        card?.let { card ->
            val initial = drafts.initialFor(card.id, history)
            val intro = card.id.startsWith("intro:")
            val number = theory.cardNumber(card.id).orEmpty()
            FeedbackSheet(
                title = if (intro) "Оцените тему $number" else "Оцените карточку $number",
                subject = if (intro) "этой теме" else "этой карточке",
                hasCode = card.hasCode,
                hasAnalogy = card.hasAnalogy,
                initial = initial,
                onClose = { draft ->
                    drafts.close(card.id, initial, draft)
                    this.card = null
                },
            )
        }
        subject?.let { subject ->
            val initial = drafts.initialFor(subject.key, history)
            FeedbackSheet(
                title = subject.title,
                subject = subject.subject,
                hasCode = subject.hasCode,
                hasAnalogy = subject.hasAnalogy,
                textLabel = subject.textLabel,
                hasTrace = subject.hasTrace,
                initial = initial,
                onClose = { draft ->
                    drafts.close(subject.key, initial, draft)
                    this.subject = null
                },
            )
        }
    }

    private fun send(key: String, draft: FeedbackDraft) {
        val author = services.feedbackUser.author
        val version = services.buildInfo.versionName
        val now = Instant.now().toString()
        val feedback = subjects[key]?.feedback(draft, author, version, now)
            ?: theory.feedbackFor(key, draft, author, version, now)
        // в scope приложения: экран можно закрыть, отправка продолжится
        feedback?.let { services.appScope.launch { services.feedback.submit(it) } }
    }
}
