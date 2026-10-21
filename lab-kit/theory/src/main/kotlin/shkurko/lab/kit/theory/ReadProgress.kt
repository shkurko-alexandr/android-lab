package shkurko.lab.kit.theory

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие карточки теории прочитаны (открыты) и на какой карточке каждой темы остановился. Хранится в SharedPreferences, наружу отдаётся как StateFlow:
 * экраны подписываются и сами перерисовываются при изменении (StateFlow — урок 15).
 *
 * Один экземпляр на приложение (создаётся в CoroutineLabApp), экраны получают его параметром.
 * Все вызовы идут с главного потока, поэтому гонок здесь нет.
 * SharedPreferences.apply() пишет на диск в фоне и main не блокирует.
 */
class ReadProgress(context: Context) {
    private val prefs = context.getSharedPreferences("theory_progress", Context.MODE_PRIVATE)

    private val _readIds = MutableStateFlow(prefs.getStringSet(KEY, null).orEmpty().toSet())
    val readIds: StateFlow<Set<String>> = _readIds.asStateFlow()

    fun markRead(card: TheoryCard) {
        if (card.id in _readIds.value) return
        _readIds.update { it + card.id }
        save()
    }

    /** Последняя открытая карточка темы: «Продолжить» ведёт на неё. Не путать с «прочитано» — это прогресс. */
    fun lastCard(topic: TheoryTopic): String? = prefs.getString(LAST_CARD + topic.id, null)

    fun setLastCard(topic: TheoryTopic, card: TheoryCard) = prefs.edit { putString(LAST_CARD + topic.id, card.id) }

    fun reset(topic: TheoryTopic) = reset(listOf(topic))

    fun reset(part: TheoryPart) = reset(part.topics)

    private fun reset(topics: List<TheoryTopic>) {
        _readIds.update { ids -> ids - topics.flatMap { it.cards }.map { it.id }.toSet() }
        save()
        prefs.edit { topics.forEach { remove(LAST_CARD + it.id) } }
    }

    fun resetAll() {
        _readIds.value = emptySet()
        prefs.edit { clear() }
    }

    private fun save() = prefs.edit { putStringSet(KEY, _readIds.value) }

    private companion object {
        const val KEY = "read_card_ids"
        const val LAST_CARD = "last_card_"
    }
}

fun TheoryTopic.readCount(readIds: Set<String>): Int = cards.count { it.id in readIds }

fun TheoryPart.readCount(readIds: Set<String>): Int = topics.sumOf { it.readCount(readIds) }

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
