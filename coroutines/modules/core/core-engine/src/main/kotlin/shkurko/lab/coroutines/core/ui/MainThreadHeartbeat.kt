package shkurko.lab.coroutines.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.designsystem.theme.LabTheme

/**
 * «Пульс» главного потока. Анимация рисуется на main-потоке:
 * крутится — main свободен; замерла — main заблокирован (так пользователь видит «фриз», а потом ANR).
 */
@Composable
fun MainThreadHeartbeat(modifier: Modifier = Modifier) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
        Text("main", style = LabTheme.codeTypography.log, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
