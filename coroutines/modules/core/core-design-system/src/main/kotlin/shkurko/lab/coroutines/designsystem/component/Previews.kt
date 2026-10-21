package shkurko.lab.coroutines.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import shkurko.lab.coroutines.designsystem.theme.CoroutineLabTheme
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/* Превью компонентов: открой файл в Android Studio → режим Split / Design. */

@Preview(name = "Светлая", showBackground = true)
@Preview(name = "Тёмная", showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ComponentsPreview() {
    CoroutineLabTheme {
        LabScaffold(title = "1. suspend и Continuation", onBack = {}) { padding ->
            Column(
                Modifier.padding(padding).padding(horizontal = LabTheme.spacing.screen),
                verticalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
            ) {
                SectionHeader("Раздел")
                Row(horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s)) {
                    NumberBadge(1)
                    Button(onClick = {}, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
                        Icon(LabIcons.Play, null, Modifier.padding(end = ButtonDefaults.IconSpacing))
                        Text("Запустить")
                    }
                    OutlinedButton(onClick = {}) { Text("Отменить") }
                }
                CodeBlock("GlobalScope.launch { load() }", label = "Плохо", tone = CodeTone.Bad)
                CodeBlock("viewModelScope.launch { load() }", label = "Хорошо", tone = CodeTone.Good)
            }
        }
    }
}
