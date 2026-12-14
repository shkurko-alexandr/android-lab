package shkurko.lab.kit.designsystem.menu

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.component.LabIcons

/** Домик «на главный» в верхней панели: нужен часто, поэтому на виду, а не в меню «⋮». */
@Composable
fun HomeButton(onHome: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onHome, modifier = modifier) {
        Icon(LabIcons.Home, contentDescription = "На главный")
    }
}
