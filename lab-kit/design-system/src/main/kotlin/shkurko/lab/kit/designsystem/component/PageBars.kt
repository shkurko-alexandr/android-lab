package shkurko.lab.kit.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import shkurko.lab.kit.designsystem.theme.LabTheme

// Нижний ряд листалки — один для темы теории и для урока: стрелки по краям, звезда отзыва посередине.

/** Куда ведёт стрелка «вперёд»: › — на соседнюю страницу, » — уже из темы. */
enum class NextKind(val description: String) {
    NextPage("Далее"),
    NextTopic("Следующая тема"),
    TopicList("К темам"),
    ;

    companion object {
        fun of(last: Boolean, hasNextTopic: Boolean) = when {
            !last -> NextPage
            hasNextTopic -> NextTopic
            else -> TopicList
        }
    }
}

/**
 * Низ стартового экрана темы: выход к списку ([backLabel]), звезда отзыва ([feedback])
 * и кнопка «Начать» / «Продолжить» / «Повторить» ([startLabel]).
 */
@Composable
fun StartPageBar(
    backLabel: String,
    startLabel: String,
    onBack: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    feedback: @Composable () -> Unit,
) {
    PageBarRow(modifier) {
        TextButton(onClick = onBack) { Text(backLabel) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { feedback() }
        Button(onClick = onStart, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
            Text(startLabel)
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Icon(LabIcons.ChevronRight, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        }
    }
}

/** Низ карточки: ‹ звезда отзыва ([feedback]) ›. Карточку только читают — больших кнопок нет. */
@Composable
fun CardPageBar(
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    nextKind: NextKind,
    modifier: Modifier = Modifier,
    feedback: @Composable () -> Unit,
) {
    PageBarRow(modifier) {
        PreviousPageButton(onPrevious)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { feedback() }
        NextPageButton(onNext, nextKind)
    }
}

@Composable
fun PreviousPageButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(LabIcons.ChevronLeft, contentDescription = "Предыдущая страница")
    }
}

@Composable
fun NextPageButton(onClick: () -> Unit, kind: NextKind, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            if (kind == NextKind.NextPage) LabIcons.ChevronRight else LabIcons.DoubleChevronRight,
            contentDescription = kind.description,
        )
    }
}

/**
 * Поля страницы листалки. Снизу меньше, чем сверху: у кнопок ряда под ней есть свой воздух — зона нажатия 48 dp
 * вокруг значка 24 dp.
 */
val pagePadding = PaddingValues(
    start = LabTheme.spacing.screen,
    top = LabTheme.spacing.m,
    end = LabTheme.spacing.screen,
    bottom = LabTheme.spacing.s,
)

/** Промежуток между страницами листалки: не меньше бокового поля, иначе сбоку выглядывает край соседней. */
val pageSpacing = LabTheme.spacing.screen

/** Ряд без полей по вертикали: высоту держит зона нажатия кнопок, остальное место — карточке. */
@Composable
fun PageBarRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
