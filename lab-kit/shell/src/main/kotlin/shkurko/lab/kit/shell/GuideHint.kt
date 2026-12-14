package shkurko.lab.kit.shell

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Плашка «Впервые здесь?»: видна, пока не открыли обучалку или не закрыли саму плашку; [saveSeen] помнит это навсегда. */
internal class GuideHint(seen: Boolean, private val saveSeen: () -> Unit) {
    val visible: StateFlow<Boolean>
        field = MutableStateFlow(!seen)

    fun hide() {
        if (!visible.value) return
        visible.value = false
        saveSeen()
    }

    companion object {
        private const val SEEN = "hint_seen"

        fun of(context: Context): GuideHint {
            val prefs = context.getSharedPreferences("guide", Context.MODE_PRIVATE)
            return GuideHint(seen = prefs.getBoolean(SEEN, false)) { prefs.edit { putBoolean(SEEN, true) } }
        }
    }
}

/** Открыть обучалку с главного: плашка своё дело сделала, откуда бы ни открыли. */
internal fun LabShellScope.openGuide() {
    services.guideHint.hide()
    nav.open(Route.Guide)
}

@Composable
internal fun GuideHintCard(onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(onClick = onOpen)
                    .padding(start = LabTheme.spacing.l)
                    .padding(vertical = LabTheme.spacing.m),
                horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(LabIcons.Info, contentDescription = null)
                Column {
                    Text("Впервые здесь?", style = MaterialTheme.typography.titleMedium)
                    Text("Как листать, искать и оценивать", style = MaterialTheme.typography.bodyMedium)
                }
            }
            IconButton(onClick = onDismiss) { Icon(LabIcons.Close, contentDescription = "Скрыть подсказку") }
        }
    }
}
