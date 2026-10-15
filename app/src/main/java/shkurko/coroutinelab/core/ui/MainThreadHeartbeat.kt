package shkurko.coroutinelab.core.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * «Пульс» главного потока. Анимация рисуется на main-потоке:
 * крутится — main свободен; замерла — main заблокирован (так пользователь видит «фриз», а потом ANR).
 */
@Composable
fun MainThreadHeartbeat(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        Spacer(Modifier.width(6.dp))
        Text("main\nжив?", fontSize = 10.sp, lineHeight = 11.sp)
    }
}
