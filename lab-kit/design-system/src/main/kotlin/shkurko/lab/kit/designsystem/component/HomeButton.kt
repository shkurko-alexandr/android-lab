package shkurko.lab.kit.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable

/** Домик «на главный» в верхней панели: нужен часто, поэтому на виду, а не в меню «⋮». */
@Composable
fun HomeButton(onHome: () -> Unit) {
    IconButton(onClick = onHome) {
        Icon(LabIcons.Home, contentDescription = "На главный")
    }
}
