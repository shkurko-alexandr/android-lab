package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Заголовок раздела списка (M3 «list subheader»): акцентный цвет, отступ сверху. */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = LabTheme.spacing.xl, bottom = LabTheme.spacing.s),
    )
}
