package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Название экрана и рядом тем же шрифтом, но приглушённо — сколько пройдено: «Компоновка  40 %». */
@Composable
fun ProgressTitle(title: String, percent: Int?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (percent != null) {
            Text(
                "$percent %",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(start = LabTheme.spacing.s),
            )
        }
    }
}
