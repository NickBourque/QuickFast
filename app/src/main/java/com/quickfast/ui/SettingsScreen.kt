@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.quickfast.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quickfast.FastingSchedule
import com.quickfast.Fmt
import com.quickfast.Notifier
import com.quickfast.NotifyMode
import com.quickfast.Phase
import com.quickfast.Prefs
import com.quickfast.QuickFastSync
import com.quickfast.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.roundToInt

private val PRESET_FASTING_HOURS = listOf(12, 14, 16, 18, 20, 23)

@Composable
fun SettingsScreen(
    isWidgetConfig: Boolean,
    resumeTick: Int,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    var schedule by remember { mutableStateOf(Prefs.schedule(context)) }
    var notifyOn by remember { mutableStateOf(Prefs.notificationsEnabled(context)) }
    var mode by remember { mutableStateOf(Prefs.notifyMode(context)) }
    LaunchedEffect(resumeTick) { notifyOn = Prefs.notificationsEnabled(context) }

    var clock by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000 - System.currentTimeMillis() % 1_000)
            clock = System.currentTimeMillis()
        }
    }

    fun commit(next: FastingSchedule) {
        schedule = next
        Prefs.saveSchedule(context, next)
        QuickFastSync.refresh(context, fromAlarm = false)
    }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            Prefs.setNotificationsEnabled(context, false)
            notifyOn = false
            scope.launch { snackbar.showSnackbar(context.getString(R.string.notif_permission_denied)) }
        }
    }

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                subtitle = { Text(stringResource(R.string.tagline)) },
                scrollBehavior = scroll,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (isWidgetConfig) {
                Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                    Button(onClick = onDone, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.done))
                    }
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            StatusCard(schedule, clock)

            Section(stringResource(R.string.section_ratio)) {
                RatioPicker(
                    fastingHours = schedule.fastMinutes / 60,
                    onChange = { schedule = schedule.withFastingHours(it) },
                    onCommit = { commit(schedule.withFastingHours(it)) },
                )
            }

            Section(stringResource(R.string.section_window), stringResource(R.string.window_hint)) {
                WindowPicker(
                    schedule = schedule,
                    onDrag = { schedule = it },
                    onCommit = ::commit,
                )
            }

            Section(stringResource(R.string.section_notifications)) {
                NotificationSettings(
                    enabled = notifyOn,
                    mode = mode,
                    onEnabledChange = { on ->
                        Prefs.setNotificationsEnabled(context, on)
                        notifyOn = on
                        if (on && !Notifier.hasPermission(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onModeChange = { m ->
                        Prefs.setNotifyMode(context, m)
                        mode = m
                    },
                    onTest = {
                        if (!Notifier.notifyPhase(context, QuickFastSync.snapshot(context))) {
                            scope.launch { snackbar.showSnackbar(context.getString(R.string.notif_blocked)) }
                        }
                    },
                )
            }
            Spacer(Modifier.size(8.dp))
        }
    }
}

@Composable
private fun Section(
    title: String,
    supporting: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (supporting != null) {
                    Text(
                        supporting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content()
            }
        }
    }
}

@Composable
private fun StatusCard(schedule: FastingSchedule, clock: Long) {
    val context = LocalContext.current
    val status = LocalStatusColors.current
    val now = remember(clock) { ZonedDateTime.now() }
    val state = schedule.stateAt(now.toLocalDateTime())
    val remaining = Duration.between(now, state.endsAt.atZone(now.zone)).toMillis()
    val eating = state.phase == Phase.EATING

    val container by animateColorAsState(
        if (eating) status.eating else status.fasting,
        MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "statusContainer",
    )
    val onContainer = if (eating) status.onEating else status.onFasting

    Surface(
        color = container,
        contentColor = onContainer,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(76.dp)
                    .clip(MaterialShapes.Cookie9Sided.toShape())
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(eating, label = "statusIcon") { e ->
                    Image(
                        painterResource(if (e) R.drawable.ic_broccoli else R.drawable.ic_stop),
                        contentDescription = stringResource(if (e) R.string.cd_eating else R.string.cd_fasting),
                        modifier = Modifier.size(50.dp),
                    )
                }
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    stringResource(if (eating) R.string.widget_eat else R.string.widget_fast),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    Fmt.countdown(remaining),
                    style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    if (eating) {
                        context.getString(R.string.widget_eat_subtitle, Fmt.clock(context, schedule.eatEndMinute))
                    } else {
                        context.getString(R.string.widget_fast_subtitle, Fmt.clock(context, schedule.eatStartMinute))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = onContainer.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun RatioPicker(
    fastingHours: Int,
    onChange: (Int) -> Unit,
    onCommit: (Int) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (hours in PRESET_FASTING_HOURS) {
            ToggleButton(
                checked = fastingHours == hours,
                colors = onCardToggleColors(),
                onCheckedChange = { onCommit(hours) },
            ) {
                Text("$hours:${24 - hours}")
            }
        }
    }
    Text(
        stringResource(R.string.custom_ratio_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    var dragging by remember { mutableStateOf<Int?>(null) }
    val sliderState = remember { SliderState(value = fastingHours.toFloat(), steps = 21, trackRange = 1f..23f) }
    // Follow preset taps, but don't fight the user's finger mid-drag.
    LaunchedEffect(fastingHours) {
        if (dragging == null) sliderState.value = fastingHours.toFloat()
    }
    Slider(
        state = sliderState,
        onValueChange = {
            sliderState.value = it
            val h = it.roundToInt()
            dragging = h
            onChange(h)
        },
        onValueChangeFinished = {
            dragging?.let(onCommit)
            dragging = null
        },
    )
    Text(
        stringResource(
            R.string.ratio_label,
            Fmt.hoursMinutes(fastingHours * 60),
            Fmt.hoursMinutes((24 - fastingHours) * 60),
        ),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun WindowPicker(
    schedule: FastingSchedule,
    onDrag: (FastingSchedule) -> Unit,
    onCommit: (FastingSchedule) -> Unit,
) {
    val context = LocalContext.current
    DayTimeline(schedule = schedule, onDrag = onDrag, onCommit = onCommit)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        FilledTonalIconButton(
            onClick = { onCommit(schedule.shiftedBy(-SNAP_MINUTES)) },
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.shift_earlier))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                context.getString(
                    R.string.window_label,
                    Fmt.clock(context, schedule.eatStartMinute),
                    Fmt.clock(context, schedule.eatEndMinute),
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            AnimatedVisibility(schedule.wrapsMidnight) {
                Text(
                    stringResource(R.string.wrap_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalIconButton(
            onClick = { onCommit(schedule.shiftedBy(SNAP_MINUTES)) },
            shapes = IconButtonDefaults.shapes(),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.shift_later))
        }
    }
}

private data class ModeOption(val mode: NotifyMode, val label: Int, val icon: ImageVector)

private val MODE_OPTIONS = listOf(
    ModeOption(NotifyMode.SOUND, R.string.mode_sound, Icons.AutoMirrored.Rounded.VolumeUp),
    ModeOption(NotifyMode.VIBRATE, R.string.mode_vibrate, Icons.Rounded.Vibration),
    ModeOption(NotifyMode.SILENT, R.string.mode_silent, Icons.Rounded.NotificationsPaused),
)

@Composable
private fun NotificationSettings(
    enabled: Boolean,
    mode: NotifyMode,
    onEnabledChange: (Boolean) -> Unit,
    onModeChange: (NotifyMode) -> Unit,
    onTest: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(stringResource(R.string.notify_switch), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.notify_switch_detail),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = enabled, onCheckedChange = onEnabledChange)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier.fillMaxWidth(),
    ) {
        MODE_OPTIONS.forEachIndexed { i, option ->
            ToggleButton(
                checked = option.mode == mode,
                colors = onCardToggleColors(),
                onCheckedChange = { onModeChange(option.mode) },
                enabled = enabled,
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    MODE_OPTIONS.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
            ) {
                Icon(option.icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(option.label), maxLines = 1)
            }
        }
    }
    Text(
        stringResource(
            when (mode) {
                NotifyMode.SOUND -> R.string.mode_sound_detail
                NotifyMode.VIBRATE -> R.string.mode_vibrate_detail
                NotifyMode.SILENT -> R.string.mode_silent_detail
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    TextButton(onClick = onTest, enabled = enabled, shapes = ButtonDefaults.shapes()) {
        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.preview_notification))
    }
}

/** Unchecked toggle buttons need a tone that stands out from the surfaceContainer card behind them. */
@Composable
private fun onCardToggleColors() =
    ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
