package shkurko.lab.kit.shell

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.CounterText
import shkurko.lab.kit.designsystem.component.LabScaffold
import shkurko.lab.kit.designsystem.paging.NextKind
import shkurko.lab.kit.designsystem.paging.NextPageButton
import shkurko.lab.kit.designsystem.paging.PageBarRow
import shkurko.lab.kit.designsystem.paging.PageMove
import shkurko.lab.kit.designsystem.paging.PreviousPageButton
import shkurko.lab.kit.designsystem.paging.StepsBar
import shkurko.lab.kit.designsystem.paging.isForwardTap
import shkurko.lab.kit.designsystem.paging.pageMove
import shkurko.lab.kit.designsystem.paging.pagePadding
import shkurko.lab.kit.designsystem.paging.pageSpacing
import shkurko.lab.kit.designsystem.paging.rememberEdgeSwipe
import shkurko.lab.kit.designsystem.paging.rememberTapHaptic
import shkurko.lab.kit.designsystem.theme.LabTheme
import shkurko.lab.kit.theory.ExperimentCatalog
import shkurko.lab.kit.theory.Guide
import shkurko.lab.kit.theory.TheoryCardView

/**
 * Обучалка: листается теми же жестами, что и курс, — «как листать» можно попробовать на месте. За краем соседней
 * темы нет, поэтому жест за край закрывает её ([onClose]).
 */
@Composable
internal fun GuideScreen(
    guide: Guide,
    experiments: ExperimentCatalog,
    onOpenLesson: (number: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pager = rememberPagerState { guide.cards.size }
    val scope = rememberCoroutineScope()
    val turn by rememberUpdatedState { forward: Boolean ->
        when (pageMove(forward, pager.currentPage, guide.cards.lastIndex)) {
            PageMove.PreviousPage -> scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
            PageMove.NextPage -> scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            PageMove.PreviousTopic, PageMove.NextTopic -> onClose()
        }
    }
    val edgeSwipe = rememberEdgeSwipe { forward -> turn(forward) }
    val haptic = rememberTapHaptic()
    val onTap by rememberUpdatedState { x: Float ->
        haptic()
        turn(isForwardTap(x))
    }
    LabScaffold(title = "О приложении", modifier = modifier, onBack = onClose) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            GuideSteps(pager.currentPage, guide.cards.size)
            HorizontalPager(
                state = pager,
                contentPadding = pagePadding,
                pageSpacing = pageSpacing,
                modifier = Modifier.weight(1f).nestedScroll(edgeSwipe).pointerInput(Unit) {
                    detectTapGestures { tap -> onTap(tap.x / size.width) }
                },
            ) { page ->
                TheoryCardView(
                    guide.cards[page],
                    onShowAnswer = {},
                    experiments = experiments,
                    onOpenExperiments = onOpenLesson,
                )
            }
            PageBarRow {
                PreviousPageButton(onClick = { turn(false) })
                Spacer(Modifier.weight(1f))
                if (pager.currentPage == guide.cards.lastIndex) {
                    TextButton(onClick = onClose) { Text("Готово") }
                } else {
                    NextPageButton(onClick = { turn(true) }, NextKind.NextPage)
                }
            }
        }
    }
}

/** Полоса шагов и «2 / 6»: пройденные карточки зелёные, как в курсе, но нигде не хранятся. */
@Composable
private fun GuideSteps(page: Int, total: Int) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LabTheme.spacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepsBar(
            current = page,
            total = total,
            isDone = { it < page },
            done = false,
            modifier = Modifier.weight(1f),
        )
        CounterText(
            "${page + 1} / $total",
            widest = "$total / $total",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = LabTheme.spacing.s),
        )
    }
}
