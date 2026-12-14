package shkurko.lab.kit.shell

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.lerp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import shkurko.lab.kit.designsystem.component.LabIcons
import shkurko.lab.kit.designsystem.menu.NightThemeButton
import shkurko.lab.kit.designsystem.theme.LabTheme

/** Название курса на главном — плашкой: по её цвету курсы различают с первого взгляда. */
@Immutable
data class HomeTitle(val text: String, val color: Color, val contentColor: Color)

/**
 * Шапка главного. Развёрнута: слева название со значком обучалки и под ним плашка версии, справа плитка ночной темы на их высоту.
 * Свёрнута: строка высотой с панель Material — название и значок луны. Между ними — плавно по
 * [TopAppBarState.collapsedFraction]: версия бледнеет и складывается, название уменьшается,
 * плитка теряет фон и подпись. Версия — плашкой: сразу видно, обновилось ли приложение,
 * и понятно, что её можно нажать — проверить обновления (если сервер задан).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LabShellScope.HomeTopBar(state: TopAppBarState, title: HomeTitle, onResetAll: () -> Unit) {
    val night by services.themeSettings.night.collectAsStateWithLifecycle()
    val fraction = state.collapsedFraction
    val colors = MaterialTheme.colorScheme
    Surface(color = lerp(colors.surface, colors.surfaceContainer, fraction)) {
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .height(IntrinsicSize.Min)
                // справа: развёрнута — плитка по краю экрана, свёрнута — луна там же, где «⋮» на экранах теории
                .padding(
                    start = LabTheme.spacing.screen,
                    end = lerp(LabTheme.spacing.screen, LabTheme.spacing.xs, fraction),
                ),
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            Column(Modifier.weight(1f)) {
                // строка названия — всегда высотой со свёрнутую панель; меняется только шрифт
                Row(Modifier.height(COLLAPSED_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f, fill = false).fillMaxHeight().holdToReset(onResetAll),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TitleBadge(
                            title,
                            lerp(MaterialTheme.typography.headlineSmall, MaterialTheme.typography.titleLarge, fraction),
                        )
                    }
                    IconButton(onClick = ::openGuide) {
                        Icon(LabIcons.Info, contentDescription = "О приложении", tint = colors.onSurfaceVariant)
                    }
                }
                Box(Modifier.collapseWith(state).padding(bottom = LabTheme.spacing.l)) { BuildPlaques() }
            }
            // днём выбирать нечего: палитры только у тёмной темы
            if (isSystemInDarkTheme()) {
                NightThemeButton(
                    current = night,
                    onSelect = services.themeSettings::setNight,
                    collapse = fraction,
                    // развёрнута — вровень с названием и версией, свёрнута — 48 dp, как кнопка-значок
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(vertical = lerp(LabTheme.spacing.l, LabTheme.spacing.s, fraction)),
                )
            }
        }
    }
}

/**
 * Скрытый сброс прогресса — по удержанию, с отсчётом в тосте. Без ряби и подписи: о нём знает владелец, результат видно
 * по плиткам.
 */
@Composable
private fun Modifier.holdToReset(onReset: () -> Unit): Modifier {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val toast = remember { SingleToast() }
    val reset by rememberUpdatedState(onReset)
    return pointerInput(Unit) {
        detectTapGestures(
            onPress = {
                val hold = scope.launch {
                    holdToConfirm(
                        RESET_HOLD_SECONDS,
                        onTick = { toast.show(context, "Удерживайте для сброса прогресса: $it") },
                    ) {
                        toast.show(context, "Прогресс сброшен")
                        reset()
                    }
                }
                tryAwaitRelease()
                if (hold.isActive) {
                    hold.cancel()
                    toast.cancel()
                }
            },
        )
    }
}

/** Название курса — плашкой цвета курса. */
@Composable
private fun TitleBadge(title: HomeTitle, style: TextStyle) {
    Surface(shape = MaterialTheme.shapes.small, color = title.color, contentColor = title.contentColor) {
        Text(title.text, style = style, modifier = Modifier.padding(horizontal = LabTheme.spacing.s))
    }
}

/**
 * Часть шапки, которая складывается при прокрутке: её высота — то, на сколько шапка сворачивается. Бледнеет быстрее,
 * чем едет: к середине прокрутки её уже не видно.
 */
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.collapseWith(state: TopAppBarState): Modifier = this
    .clipToBounds()
    .layout { measurable, constraints ->
        // полная высота, без предела от ряда: ряд уже учёл свёрнутую часть, и с пределом
        // граница сворачивания уменьшалась бы вслед за шапкой — прокрутка не доходила до списка
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        state.heightOffsetLimit = -placeable.height.toFloat()
        val height = (placeable.height + state.heightOffset).roundToInt().coerceAtLeast(0)
        layout(placeable.width, height) { placeable.place(0, 0) }
    }
    .graphicsLayer { alpha = (1 - 2 * state.collapsedFraction).coerceIn(0f, 1f) }

/** Версия (тап — проверить обновления) и в debug — сборка (тап — когда собрана). */
@Composable
private fun LabShellScope.BuildPlaques() {
    val context = LocalContext.current
    val toast = remember { SingleToast() }
    // без невидимого запаса до 48 dp: иначе блок выше видимой плашки
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LabTheme.spacing.s),
        ) {
            Plaque(
                services.buildInfo.versionName,
                enabled = services.updater.enabled,
                // в scope приложения: проверка переживёт поворот экрана
                onClick = { services.appScope.launch { services.updater.check(manual = true) } },
            )
            buildLabel(services.buildInfo)?.let { build ->
                val built = buildTimeLabel(services.buildInfo.buildTime)
                Plaque(build, enabled = built != null, onClick = { toast.show(context, built.orEmpty()) })
            }
        }
    }
}

/** Плашка шапки: версия или сборка. */
@Composable
private fun Plaque(text: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = LabTheme.spacing.s, vertical = LabTheme.spacing.xs),
        )
    }
}

/** «сборка 158» — только в debug: тестировщикам на release номер не нужен; у сборки из IDE номера нет. */
internal fun buildLabel(info: LabBuildInfo): String? =
    if (info.debug && info.buildNumber > 0) "сборка ${info.buildNumber}" else null

/** Тост, который заменяет прошлый: частые нажатия не копят очередь тостов. */
private class SingleToast {
    private var shown: Toast? = null

    fun show(context: Context, text: String) {
        shown?.cancel()
        shown = Toast.makeText(context, text, Toast.LENGTH_SHORT).apply { show() }
    }

    fun cancel() {
        shown?.cancel()
        shown = null
    }
}

/** Сколько держать палец на названии, чтобы сбросить весь прогресс: случайное касание не должно его стереть. */
private const val RESET_HOLD_SECONDS = 6

/** «2026.11.23 20:12» — по часам телефона; у сборки из IDE времени нет. */
internal fun buildTimeLabel(buildTime: Long, zone: ZoneId = ZoneId.systemDefault()): String? =
    if (buildTime > 0) {
        BUILD_TIME_FORMAT.format(Instant.ofEpochSecond(buildTime).atZone(zone))
    } else {
        null
    }

private val BUILD_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")

/** Высота свёрнутой шапки — как у верхней панели Material. */
private val COLLAPSED_HEIGHT = 64.dp
