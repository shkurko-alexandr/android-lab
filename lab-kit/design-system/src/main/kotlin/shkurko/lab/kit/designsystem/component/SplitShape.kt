package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.dp

private val square = CornerSize(0.dp)

/** Верхний блок карточки с разрезом: снизу края прямые. Между блоками — `LabTheme.spacing.xs`. */
fun CornerBasedShape.topBlock(): CornerBasedShape = copy(bottomStart = square, bottomEnd = square)

/** Нижний блок карточки с разрезом: сверху края прямые. */
fun CornerBasedShape.bottomBlock(): CornerBasedShape = copy(topStart = square, topEnd = square)
