package shkurko.lab.kit.theory

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие карточки теории прочитаны (открыты) и на какой карточке каждой темы остановился.
 * Наружу отдаётся как StateFlow: экраны подписываются и сами перерисовываются при изменении.
 *
 * Один экземпляр на приложение (создаётся в LabServices), экраны получают его параметром.
 * Все вызовы идут с главного потока, поэтому гонок здесь нет.
 * Хранилище — [ProgressStore]: в приложении SharedPreferences, в тестах — память (ReadProgressTest).
 */
class ReadProgress(private val store: ProgressStore) {
    val readIds: StateFlow<Set<String>>
        field = MutableStateFlow(store.getStringSet(KEY))

    /** Код темы, которую открывали последней (хотя бы её стартовый экран), — для «Продолжить» на главном ([resumePlace]). */
    val lastTopicId: StateFlow<String?>
        field = MutableStateFlow(store.getString(LAST_TOPIC))

    fun markRead(card: TheoryCard) {
        if (card.id in readIds.value) return
        readIds.update { it + card.id }
        save()
    }

    /** Последняя открытая карточка темы: «Продолжить» ведёт на неё. Не путать с «прочитано» — это прогресс. */
    fun lastCard(topic: TheoryTopic): String? = store.getString(LAST_CARD + topic.id)

    fun setLastCard(topic: TheoryTopic, card: TheoryCard) {
        store.putString(LAST_CARD + topic.id, card.id)
        setLastTopic(topic)
    }

    fun setLastTopic(topic: TheoryTopic) {
        if (topic.id == lastTopicId.value) return
        store.putString(LAST_TOPIC, topic.id)
        lastTopicId.value = topic.id
    }

    /** Сброс раздела со списка его тем: тема, где остановился, тоже забыта. */
    fun reset(part: TheoryPart) {
        forget(part.topics)
        if (part.topics.any { it.id == lastTopicId.value }) {
            store.remove(LAST_TOPIC)
            lastTopicId.value = null
        }
    }

    /** Сброс темы с её стартового экрана: человек на нём и остался — это и есть место для «Продолжить». */
    fun restart(topic: TheoryTopic) {
        forget(listOf(topic))
        setLastTopic(topic)
    }

    private fun forget(topics: List<TheoryTopic>) {
        readIds.update { ids -> ids - topics.flatMap { it.cards }.map { it.id }.toSet() }
        save()
        topics.forEach { store.remove(LAST_CARD + it.id) }
    }

    fun resetAll() {
        readIds.value = emptySet()
        lastTopicId.value = null
        store.clear()
    }

    private fun save() = store.putStringSet(KEY, readIds.value)

    companion object {
        private const val KEY = "read_card_ids"
        private const val LAST_CARD = "last_card_"
        private const val LAST_TOPIC = "last_topic"

        /** Прогресс, сохранённый на телефоне. */
        fun of(context: Context): ReadProgress =
            ReadProgress(SharedPreferencesStore(context.getSharedPreferences("theory_progress", Context.MODE_PRIVATE)))
    }
}

/** Первая непройденная тема раздела. */
internal fun TheoryPart.firstUnreadTopic(
    readIds: Set<String>,
): TheoryTopic? = topics.firstOrNull { !it.isDone(readIds) }

/** Следующая непройденная тема после [current] — по порядку всей теории и по кругу, без самой [current]. */
internal fun Theory.nextUnreadTopic(current: TheoryTopic, readIds: Set<String>): TheoryTopic? =
    topics.after(current).firstOrNull { !it.isDone(readIds) }

/** Следующий раздел, где есть непрочитанное, — после [current] и по кругу. */
internal fun Theory.nextUnreadPart(current: TheoryPart, readIds: Set<String>): TheoryPart? =
    parts.after(current).firstOrNull { it.firstUnreadTopic(readIds) != null }

/** Элементы после [item], затем с начала списка — без самого [item]. */
private fun <T> List<T>.after(item: T): List<T> {
    val i = indexOf(item)
    return drop(i + 1) + take(i)
}

/** Где [ReadProgress] хранит данные — ровно то, что ему нужно от SharedPreferences. */
interface ProgressStore {
    fun getStringSet(key: String): Set<String>

    fun putStringSet(key: String, value: Set<String>)

    fun getString(key: String): String?

    fun putString(key: String, value: String)

    fun remove(key: String)

    fun clear()
}

/** SharedPreferences.apply() пишет на диск в фоне и main не блокирует. */
private class SharedPreferencesStore(private val prefs: SharedPreferences) : ProgressStore {
    override fun getStringSet(key: String): Set<String> = prefs.getStringSet(key, null).orEmpty().toSet()

    override fun putStringSet(key: String, value: Set<String>) = prefs.edit { putStringSet(key, value) }

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) = prefs.edit { putString(key, value) }

    override fun remove(key: String) = prefs.edit { remove(key) }

    override fun clear() = prefs.edit { clear() }
}
