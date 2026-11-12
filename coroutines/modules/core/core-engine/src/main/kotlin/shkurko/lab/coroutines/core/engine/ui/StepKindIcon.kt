package shkurko.lab.coroutines.core.engine.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import shkurko.lab.coroutines.core.engine.model.StepKind
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Название в шапке: у шага перед ним значок вида ([kind]), у стартового экрана значка нет. */
@Composable
internal fun StepTitle(title: String, kind: StepKind?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
    ) {
        if (kind != null) StepKindIcon(kind, Modifier.size(20.dp))
        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Значок вида шага — в кружке: ситуация — вопрос, теория — строки текста, опыт — запуск, «проверь себя» — карандаш. */
@Composable
internal fun StepKindIcon(kind: StepKind, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    val painter = when (kind) {
        StepKind.Situation -> LabIcons.StepSituation
        StepKind.Theory -> LabIcons.StepTheory
        StepKind.Experiment -> LabIcons.StepExperiment
        StepKind.Check -> LabIcons.StepCheck
    }
    Icon(painter, contentDescription = kind.label, tint = tint, modifier = modifier)
}
