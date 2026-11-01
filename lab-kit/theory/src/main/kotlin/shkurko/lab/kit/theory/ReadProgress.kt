package shkurko.lab.kit.theory

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    constructor(context: Context) : this(SharedPreferencesStore(context.getSharedPreferences("theory_progress", 0)))

    private val _readIds = MutableStateFlow(store.getStringSet(KEY))
    val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    fun markRead(card: TheoryCard) {
        if (card.id in _readIds.value) return
        _readIds.update { it + card.id }
        save()
    }

    /** Последняя открытая карточка темы: «Продолжить» ведёт на неё. Не путать с «прочитано» — это прогресс. */
    fun lastCard(topic: TheoryTopic): String? = store.getString(LAST_CARD + topic.id)

    fun setLastCard(topic: TheoryTopic, card: TheoryCard): Unit = store.putString(LAST_CARD + topic.id, card.id)

    fun reset(topic: TheoryTopic): Unit = reset(listOf(topic))

    fun reset(part: TheoryPart): Unit = reset(part.topics)

    private fun reset(topics: List<TheoryTopic>) {
        _readIds.update { ids -> ids - topics.flatMap { it.cards }.map { it.id }.toSet() }
        save()
        topics.forEach { store.remove(LAST_CARD + it.id) }
    }

    fun resetAll() {
        _readIds.value = emptySet()
        store.clear()
    }

    private fun save() = store.putStringSet(KEY, _readIds.value)

    private companion object {
        const val KEY = "read_card_ids"
        const val LAST_CARD = "last_card_"
    }
}

fun TheoryTopic.readCount(readIds: Set<String>): Int = cards.count { it.id in readIds }

fun TheoryPart.readCount(readIds: Set<String>): Int = topics.sumOf { it.readCount(readIds) }

/** Сколько всей теории прочитано, % — одно число для заголовка списка разделов и финала курса. */
fun Theory.percent(readIds: Set<String>): Int = parts.sumOf { it.readCount(readIds) } * 100 / cardCount.coerceAtLeast(1)

fun TheoryTopic.isDone(readIds: Set<String>): Boolean = readCount(readIds) == cards.size

/** Первая непройденная тема раздела. */
fun TheoryPart.firstUnreadTopic(readIds: Set<String>): TheoryTopic? = topics.firstOrNull { !it.isDone(readIds) }

/** Следующая непройденная тема после [current] — по порядку всей теории и по кругу, без самой [current]. */
fun Theory.nextUnreadTopic(current: TheoryTopic, readIds: Set<String>): TheoryTopic? =
    topics.after(current).firstOrNull { !it.isDone(readIds) }

/** Следующий раздел, где есть непрочитанное, — после [current] и по кругу. */
fun Theory.nextUnreadPart(current: TheoryPart, readIds: Set<String>): TheoryPart? =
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
