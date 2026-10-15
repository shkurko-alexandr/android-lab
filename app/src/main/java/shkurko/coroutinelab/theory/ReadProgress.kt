package shkurko.coroutinelab.theory

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import shkurko.coroutinelab.CoroutineLabApp

/**
 * Какие карточки теории прочитаны. Хранится в SharedPreferences, наружу отдаётся как StateFlow:
 * экраны подписываются и сами перерисовываются при изменении (StateFlow — урок 15).
 *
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

    fun reset(topic: TheoryTopic) {
        _readIds.update { ids -> ids - topic.cards.map { it.id }.toSet() }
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

/** Доступ к [ReadProgress] из Compose. */
@Composable
fun readProgress(): ReadProgress = (LocalContext.current.applicationContext as CoroutineLabApp).readProgress

fun TheoryTopic.readCount(readIds: Set<String>): Int = cards.count { it.id in readIds }
