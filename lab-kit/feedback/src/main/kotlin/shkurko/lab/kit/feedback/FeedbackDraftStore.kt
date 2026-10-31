package shkurko.lab.kit.feedback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Черновик отзыва: шторка его сохраняет, а отправляется он, когда читатель уходит с карточки. */
data class FeedbackDraft(val parts: PartRatings = PartRatings(), val comment: String = "") {
    val isEmpty: Boolean get() = parts.isEmpty && comment.isBlank()
}

/**
 * Черновики отзывов по id карточки — правила без Compose (FeedbackDraftStoreTest):
 * шторка открывается с черновиком или с прошлыми оценками, закрытие сохраняет набранное,
 * а забирает черновик на отправку уход с карточки ([take]) или уход приложения в фон ([takeAll]).
 * Живут в памяти: процесс могут выгрузить, поэтому при уходе в фон отправляется всё.
 */
class FeedbackDraftStore {
    private val _drafts = MutableStateFlow<Map<String, FeedbackDraft>>(emptyMap())
    val drafts: StateFlow<Map<String, FeedbackDraft>> = _drafts.asStateFlow()

    /** С чем открыть шторку: черновик, а если его нет — прошлые оценки без прошлого комментария. */
    fun initialFor(cardId: String, history: List<Feedback>): FeedbackDraft = _drafts.value[cardId]
        ?: FeedbackDraft(history.lastOrNull { it.key == cardId }?.parts ?: PartRatings())

    /**
     * Шторку закрыли с [draft], а открыли с [initial]. Ничего не поменяли — черновик не нужен
     * (иначе прошлые оценки ушли бы ещё раз); всё стёрли — черновик удаляется.
     */
    fun close(cardId: String, initial: FeedbackDraft, draft: FeedbackDraft) {
        when {
            draft == initial -> Unit
            draft.isEmpty -> _drafts.update { it - cardId }
            else -> _drafts.update { it + (cardId to draft) }
        }
    }

    /** Забрать черновик карточки на отправку; нет его — null. */
    fun take(cardId: String): FeedbackDraft? {
        val draft = _drafts.value[cardId]
        _drafts.update { it - cardId }
        return draft
    }

    /** Удалить черновики вида [kind] темы [topic] (null — всех тем) — при сбросе прогресса. Теорию так не удалить: её ключ — код карточки. */
    fun forget(kind: FeedbackKind, topic: String?) {
        require(kind != FeedbackKind.Theory)
        val prefix = if (topic == null) "${kind.id}:" else Feedback.key(kind, topic, "")
        _drafts.update { all -> all.filterKeys { !it.startsWith(prefix) } }
    }

    /** Забрать все черновики — при уходе приложения в фон. */
    fun takeAll(): Map<String, FeedbackDraft> {
        val all = _drafts.value
        _drafts.value = emptyMap()
        return all
    }
}
