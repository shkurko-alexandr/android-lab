package shkurko.lab.coroutines.theory

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Какие карточки теории прочитаны. Хранится в SharedPreferences, наружу отдаётся как StateFlow:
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

    fun reset(topic: TheoryTopic) = reset(topic.cards)

    fun reset(part: TheoryPart) = reset(part.topics.flatMap { it.cards })

    private fun reset(cards: List<TheoryCard>) {
        _readIds.update { ids -> ids - cards.map { it.id }.toSet() }
        save()
    }

    fun resetAll() {
        _readIds.value = emptySet()
        save()
    }

    private fun save() = prefs.edit { putStringSet(KEY, _readIds.value) }

    private companion object {
        const val KEY = "read_card_ids"
    }
}

fun TheoryTopic.readCount(readIds: Set<String>): Int = cards.count { it.id in readIds }

fun TheoryPart.readCount(readIds: Set<String>): Int = topics.sumOf { it.readCount(readIds) }
