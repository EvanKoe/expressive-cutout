package com.ekoehler.expressivecutout.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.data.BehaviourMode
import com.ekoehler.expressivecutout.data.BehaviourSettings
import com.ekoehler.expressivecutout.data.HorizontalCutoutMode
import com.ekoehler.expressivecutout.data.PinNotificationsMode
import com.ekoehler.expressivecutout.data.SatellitePosition
import com.ekoehler.expressivecutout.ui.AppViewModel
import com.ekoehler.expressivecutout.ui.components.OptionSelectionCard
import com.ekoehler.expressivecutout.ui.components.PageTitle
import com.ekoehler.expressivecutout.ui.components.SelectableOption
import kotlin.math.roundToInt

/** Grouped-list item shape: large outer corners at the group ends, small between items. */
private fun groupedShape(isFirst: Boolean, isLast: Boolean) = RoundedCornerShape(
    topStart = if (isFirst) 32.dp else 4.dp,
    topEnd = if (isFirst) 32.dp else 4.dp,
    bottomStart = if (isLast) 32.dp else 4.dp,
    bottomEnd = if (isLast) 32.dp else 4.dp,
)

/** Label shown for each landscape cutout mode in the options card. */
private val HorizontalCutoutMode.titleRes: Int
    get() = when (this) {
        HorizontalCutoutMode.HIDDEN -> R.string.horizontal_cutout_hidden
        HorizontalCutoutMode.NORMAL_ONLY -> R.string.horizontal_cutout_normal_only
        HorizontalCutoutMode.STICK_TO_CAMERA -> R.string.horizontal_cutout_stick_to_camera
        HorizontalCutoutMode.CENTER -> R.string.horizontal_cutout_center
    }

/** One-line explanation shown under each landscape cutout mode. */
private val HorizontalCutoutMode.descriptionRes: Int
    get() = when (this) {
        HorizontalCutoutMode.HIDDEN -> R.string.horizontal_cutout_hidden_desc
        HorizontalCutoutMode.NORMAL_ONLY -> R.string.horizontal_cutout_normal_only_desc
        HorizontalCutoutMode.STICK_TO_CAMERA -> R.string.horizontal_cutout_stick_to_camera_desc
        HorizontalCutoutMode.CENTER -> R.string.horizontal_cutout_center_desc
    }

/** Label shown for each pin mode in the options card. */
private val PinNotificationsMode.titleRes: Int
    get() = when (this) {
        PinNotificationsMode.NONE -> R.string.behaviour_pin_notifications_none
        PinNotificationsMode.NOTIFICATIONS -> R.string.behaviour_pin_notifications_notifications
        PinNotificationsMode.SYSTEM_EVENTS -> R.string.behaviour_pin_notifications_system_events
        PinNotificationsMode.BOTH -> R.string.behaviour_pin_notifications_both
    }

/** One-line explanation shown under each pin mode. */
private val PinNotificationsMode.descriptionRes: Int
    get() = when (this) {
        PinNotificationsMode.NONE -> R.string.behaviour_pin_notifications_none_desc
        PinNotificationsMode.NOTIFICATIONS -> R.string.behaviour_pin_notifications_notifications_desc
        PinNotificationsMode.SYSTEM_EVENTS -> R.string.behaviour_pin_notifications_system_events_desc
        PinNotificationsMode.BOTH -> R.string.behaviour_pin_notifications_both_desc
    }

/**
 * Level-1 Behaviour menu: two mutually exclusive primary options:
 * 1. Original settings ([BehaviourMode.LEGACY]) -> enters [LegacyBehaviourScreen] (Level 2)
 * 2. Apple Dynamic Island ([BehaviourMode.APPLE_DYNAMIC_ISLAND]) -> enters [AppleBehaviourScreen] (Level 2)
 *
 * Selecting either option automatically disables the other engine; Appearance stays untouched.
 */
@Composable
internal fun BehaviourScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onOpenLegacy: () -> Unit,
    onOpenApple: () -> Unit,
) {
    val behaviour by viewModel.behaviour.collectAsStateWithLifecycle()
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PageTitle(text = stringResource(R.string.behaviour_title))

        Text(
            text = stringResource(R.string.behaviour_mode_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )

        // Option 1: Legacy original settings (mutually exclusive with Apple mode)
        BehaviourModeCard(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.behaviour_mode_legacy_title),
            description = stringResource(R.string.behaviour_mode_legacy_desc),
            enterLabel = stringResource(R.string.behaviour_mode_legacy_enter),
            selected = behaviour.behaviourMode == BehaviourMode.LEGACY,
            onSelect = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setBehaviourMode(BehaviourMode.LEGACY)
            },
            onOpenDetail = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenLegacy()
            },
        )

        // Option 2: Apple Dynamic Island behaviour (mutually exclusive with Legacy mode)
        BehaviourModeCard(
            icon = Icons.Rounded.AutoAwesome,
            title = stringResource(R.string.behaviour_mode_apple_title),
            description = stringResource(R.string.behaviour_mode_apple_desc),
            enterLabel = stringResource(R.string.behaviour_mode_apple_enter),
            selected = behaviour.behaviourMode == BehaviourMode.APPLE_DYNAMIC_ISLAND,
            onSelect = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.setBehaviourMode(BehaviourMode.APPLE_DYNAMIC_ISLAND)
            },
            onOpenDetail = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenApple()
            },
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Shared Amap Navigation quick toggle so users can see/control Amap right from Level 1 too.
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.behaviour_amap_summary_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.behaviour_amap_summary_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BehaviourModeCard(
    icon: ImageVector,
    title: String,
    description: String,
    enterLabel: String,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val containerColor = if (selected) scheme.secondaryContainer else scheme.surface
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top section: mutually exclusive radio selection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelect)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(
                    selected = selected,
                    onClick = onSelect,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
                        )
                        if (selected) {
                            Text(
                                text = stringResource(R.string.behaviour_mode_active_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) scheme.onSecondaryContainer.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(
                color = scheme.outlineVariant.copy(alpha = 0.45f),
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            // Bottom action row: open Level-2 submenu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenDetail)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = enterLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = scheme.primary,
                )
            }
        }
    }
}

/**
 * Level-2 menu for Apple Dynamic Island behaviour (DYNAMIC_ISLAND_SPEC) + Amap navigation tuning.
 */
@Composable
internal fun AppleBehaviourScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val behaviour by viewModel.behaviour.collectAsStateWithLifecycle()
    var longPressMs by remember(behaviour.appleLongPressMs) {
        mutableStateOf(behaviour.appleLongPressMs.toFloat())
    }
    var debounceMs by remember(behaviour.applePrimaryDebounceMs) {
        mutableStateOf(behaviour.applePrimaryDebounceMs.toFloat())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PageTitle(text = stringResource(R.string.behaviour_mode_apple_title))

        // Quick enable switch when entering Level-2 while Legacy is active
        SettingsToggleCard(
            shape = groupedShape(isFirst = true, isLast = true),
            title = stringResource(R.string.behaviour_apple_enable_title),
            description = stringResource(R.string.behaviour_apple_enable_desc),
            checked = behaviour.behaviourMode == BehaviourMode.APPLE_DYNAMIC_ISLAND,
            onCheckedChange = { enabled ->
                viewModel.setBehaviourMode(
                    if (enabled) BehaviourMode.APPLE_DYNAMIC_ISLAND else BehaviourMode.LEGACY,
                )
            },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Spec summary card (priority order + Apple gestures)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.behaviour_apple_rules_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.behaviour_apple_rules_priority),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.behaviour_apple_rules_gestures),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Amap navigation toggles
        SettingsToggleCard(
            shape = groupedShape(isFirst = true, isLast = false),
            title = stringResource(R.string.behaviour_amap_nav_title),
            description = stringResource(R.string.behaviour_amap_nav_desc),
            checked = behaviour.amapNavigationEnabled,
            onCheckedChange = viewModel::setAmapNavigationEnabled,
        )

        AnimatedVisibility(visible = behaviour.amapNavigationEnabled) {
            SettingsToggleCard(
                shape = groupedShape(isFirst = false, isLast = false),
                title = stringResource(R.string.behaviour_amap_hide_fg_title),
                description = stringResource(R.string.behaviour_amap_hide_fg_desc),
                checked = behaviour.hideNavigationInForeground,
                onCheckedChange = viewModel::setHideNavigationInForeground,
            )
        }

        // Long-press expand threshold (default 400ms per DYNAMIC_ISLAND_SPEC Section 7)
        BehaviourSliderRow(
            shape = groupedShape(isFirst = false, isLast = false),
            label = stringResource(R.string.behaviour_apple_long_press_label),
            valueText = "${longPressMs.roundToInt()} ms",
            value = longPressMs,
            valueRange = BehaviourSettings.MIN_APPLE_LONG_PRESS_MS.toFloat()..
                BehaviourSettings.MAX_APPLE_LONG_PRESS_MS.toFloat(),
            step = 50f,
            onValueChange = { longPressMs = it },
            onCommit = { viewModel.setAppleLongPressMs(longPressMs.roundToInt()) },
        )

        // Primary island debounce (default 500ms per DYNAMIC_ISLAND_SPEC Section 6)
        BehaviourSliderRow(
            shape = groupedShape(isFirst = false, isLast = false),
            label = stringResource(R.string.behaviour_apple_debounce_label),
            valueText = "${debounceMs.roundToInt()} ms",
            value = debounceMs,
            valueRange = BehaviourSettings.MIN_APPLE_PRIMARY_DEBOUNCE_MS.toFloat()..
                BehaviourSettings.MAX_APPLE_PRIMARY_DEBOUNCE_MS.toFloat(),
            step = 100f,
            onValueChange = { debounceMs = it },
            onCommit = { viewModel.setApplePrimaryDebounceMs(debounceMs.roundToInt()) },
        )

        // Shared system visibility & haptics controls
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_hide_lockscreen),
            description = stringResource(R.string.behaviour_hide_lockscreen_desc),
            checked = behaviour.hideOnLockscreen,
            onCheckedChange = viewModel::setHideOnLockscreen,
        )
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_vibrateOnTap_title),
            description = stringResource(R.string.behaviour_vibrateOnTap_desc),
            checked = behaviour.vibrateOnTap,
            onCheckedChange = viewModel::setVibrateOnTap,
        )
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = true),
            title = stringResource(R.string.behaviour_displayWhileDnd_title),
            description = stringResource(R.string.behaviour_displayWhileDnd_desc),
            checked = behaviour.displayWhileDnd,
            onCheckedChange = viewModel::setDisplayWhileDnd,
        )

        Spacer(modifier = Modifier.height(6.dp))

        OptionSelectionCard(
            title = stringResource(R.string.behaviour_horizontal_cutout),
            description = stringResource(R.string.behaviour_horizontal_cutout_desc),
            options = HorizontalCutoutMode.entries.map { mode ->
                SelectableOption(
                    value = mode,
                    title = stringResource(mode.titleRes),
                    description = stringResource(mode.descriptionRes),
                )
            },
            selectedValue = behaviour.horizontalCutoutMode,
            onSelectionChange = viewModel::setHorizontalCutoutMode,
        )
    }
}

/**
 * Level-2 menu preserving every original Expressive Cutout behaviour setting intact.
 */
@Composable
internal fun LegacyBehaviourScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    onOpenShowsWhenEmpty: () -> Unit,
) {
    val behaviour by viewModel.behaviour.collectAsStateWithLifecycle()
    val layout by viewModel.layout.collectAsStateWithLifecycle()
    val splitLockedByNotch = layout.collapsed.isNotch
    val splitIsland = behaviour.splitIslandEnabled && !splitLockedByNotch

    var normalSeconds by remember(behaviour.normalDurationSeconds) {
        mutableStateOf(behaviour.normalDurationSeconds.toFloat())
    }

    var seconds by remember(behaviour.expandedCollapseSeconds) {
        mutableStateOf(behaviour.expandedCollapseSeconds.toFloat())
    }

    val haptics = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PageTitle(text = stringResource(R.string.behaviour_mode_legacy_title))

        // Quick switch to activate original behaviour (automatically turns off Apple mode)
        SettingsToggleCard(
            shape = groupedShape(isFirst = true, isLast = true),
            title = stringResource(R.string.behaviour_legacy_enable_title),
            description = stringResource(R.string.behaviour_legacy_enable_desc),
            checked = behaviour.behaviourMode == BehaviourMode.LEGACY,
            onCheckedChange = { enabled ->
                viewModel.setBehaviourMode(
                    if (enabled) BehaviourMode.LEGACY else BehaviourMode.APPLE_DYNAMIC_ISLAND,
                )
            },
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Landscape cutout mode
        OptionSelectionCard(
            modifier = Modifier.padding(bottom = 8.dp),
            title = stringResource(R.string.behaviour_horizontal_cutout),
            description = stringResource(R.string.behaviour_horizontal_cutout_desc),
            options = HorizontalCutoutMode.entries.map { mode ->
                SelectableOption(
                    value = mode,
                    title = stringResource(mode.titleRes),
                    description = stringResource(mode.descriptionRes),
                )
            },
            selectedValue = behaviour.horizontalCutoutMode,
            onSelectionChange = viewModel::setHorizontalCutoutMode,
        )
        // Amap navigation support (also available in legacy mode)
        SettingsToggleCard(
            shape = groupedShape(isFirst = true, isLast = false),
            title = stringResource(R.string.behaviour_amap_nav_title),
            description = stringResource(R.string.behaviour_amap_nav_desc),
            checked = behaviour.amapNavigationEnabled,
            onCheckedChange = viewModel::setAmapNavigationEnabled,
        )
        AnimatedVisibility(visible = behaviour.amapNavigationEnabled) {
            SettingsToggleCard(
                shape = groupedShape(isFirst = false, isLast = false),
                title = stringResource(R.string.behaviour_amap_hide_fg_title),
                description = stringResource(R.string.behaviour_amap_hide_fg_desc),
                checked = behaviour.hideNavigationInForeground,
                onCheckedChange = viewModel::setHideNavigationInForeground,
            )
        }
        // Hide on lockscreen
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_hide_lockscreen),
            description = stringResource(R.string.behaviour_hide_lockscreen_desc),
            checked = behaviour.hideOnLockscreen,
            onCheckedChange = viewModel::setHideOnLockscreen,
        )
        // Normal cutout duration
        BehaviourSliderRow(
            shape = groupedShape(isFirst = false, isLast = false),
            label = stringResource(R.string.behaviour_normal_duration),
            valueText = "${normalSeconds.roundToInt()} s",
            value = normalSeconds,
            valueRange = BehaviourSettings.MIN_NORMAL_SECONDS.toFloat()..
                BehaviourSettings.MAX_NORMAL_SECONDS.toFloat(),
            onValueChange = { normalSeconds = it },
            onCommit = { viewModel.setNormalDurationSeconds(normalSeconds.roundToInt()) },
        )
        // Auto-collapse
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_auto_collapse),
            description = stringResource(R.string.behaviour_auto_collapse_desc),
            checked = behaviour.expandedAutoCollapse,
            onCheckedChange = viewModel::setExpandedAutoCollapse,
        )
        // Collapse delay, only while auto-collapse is on
        AnimatedVisibility(visible = behaviour.expandedAutoCollapse) {
            BehaviourSliderRow(
                shape = groupedShape(isFirst = false, isLast = false),
                label = stringResource(R.string.behaviour_collapse_delay),
                valueText = "${seconds.roundToInt()} s",
                value = seconds,
                valueRange = BehaviourSettings.MIN_COLLAPSE_SECONDS.toFloat()..
                    BehaviourSettings.MAX_COLLAPSE_SECONDS.toFloat(),
                onValueChange = { seconds = it },
                onCommit = { viewModel.setExpandedCollapseSeconds(seconds.roundToInt()) },
            )
        }
        // Disappear on shrink
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_disappear),
            description = stringResource(R.string.behaviour_disappear_desc),
            checked = behaviour.expandedDisappearOnShrink,
            onCheckedChange = viewModel::setExpandedDisappearOnShrink,
        )
        // Auto-expand notifications
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_notif_auto_expand),
            description = stringResource(R.string.behaviour_notif_auto_expand_desc),
            checked = behaviour.notificationsAutoExpand,
            onCheckedChange = viewModel::setNotificationsAutoExpand,
        )
        // Ignore silent notifications
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_ignore_silent_notif),
            description = stringResource(R.string.behaviour_ignore_silent_notif_desc),
            checked = behaviour.ignoreSilentNotifications,
            onCheckedChange = viewModel::setIgnoreSilentNotifications,
        )
        // Pin notifications mode
        OptionSelectionCard(
            title = stringResource(R.string.behaviour_pin_notifications),
            description = stringResource(R.string.behaviour_pin_notifications_desc),
            options = PinNotificationsMode.entries.map { mode ->
                SelectableOption(
                    value = mode,
                    title = stringResource(mode.titleRes),
                    description = stringResource(mode.descriptionRes),
                )
            },
            selectedValue = behaviour.pinNotificationsMode,
            onSelectionChange = viewModel::setPinNotificationsMode,
            isFirst = false,
            isLast = false,
        )
        // Action buttons
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_action_buttons),
            description = stringResource(R.string.behaviour_action_buttons_desc),
            checked = behaviour.showActionButtons,
            onCheckedChange = viewModel::setShowActionButtons,
        )
        // Vibrate on tap
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_vibrateOnTap_title),
            description = stringResource(R.string.behaviour_vibrateOnTap_desc),
            checked = behaviour.vibrateOnTap,
            onCheckedChange = viewModel::setVibrateOnTap,
        )
        // Haptics on pop
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = splitLockedByNotch),
            title = stringResource(R.string.behaviour_hapticsOnPop_title),
            description = stringResource(R.string.behaviour_hapticsOnPop_desc),
            checked = behaviour.hapticsOnPop,
            onCheckedChange = viewModel::setHapticsOnPop,
        )
        AnimatedVisibility(visible = splitLockedByNotch) {
            Text(
                text = stringResource(R.string.behaviour_split_island_notch),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        // Split island
        SettingsToggleCard(
            shape = groupedShape(isFirst = splitLockedByNotch, isLast = false),
            title = stringResource(R.string.behaviour_split_island),
            description = stringResource(R.string.behaviour_split_island_desc),
            checked = splitIsland,
            onCheckedChange = viewModel::setSplitIslandEnabled,
            enabled = !splitLockedByNotch,
        )
        AnimatedVisibility(visible = splitIsland) {
            SettingsSegmentedCard(
                shape = groupedShape(isFirst = false, isLast = false),
                label = stringResource(R.string.behaviour_satellite_position),
                options = listOf(
                    stringResource(R.string.satellite_position_left),
                    stringResource(R.string.satellite_position_right),
                ),
                selectedIndex = behaviour.satellitePosition.ordinal,
                onSelect = { viewModel.setSatellitePosition(SatellitePosition.entries[it]) },
            )
        }
        // Shows when empty
        SettingsToggleNavCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_empty_pill),
            description = stringResource(R.string.behaviour_empty_pill_desc),
            checked = behaviour.showsWhenEmpty,
            onCheckedChange = viewModel::setShowsWhenEmpty,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenShowsWhenEmpty()
            },
        )
        // Dismiss notifications
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_dismissNotifs_title),
            description = stringResource(R.string.behaviour_dismissNotifs_desc),
            checked = behaviour.dismissNotifications,
            onCheckedChange = viewModel::setDismissNotifications,
        )
        // Alert on notification
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = false),
            title = stringResource(R.string.behaviour_alertOnNotif_title),
            description = stringResource(R.string.behaviour_alertOnNotif_desc),
            checked = behaviour.alertOnNotification,
            onCheckedChange = viewModel::setAlertOnNotification,
        )
        // Display while Do Not Disturb
        SettingsToggleCard(
            shape = groupedShape(isFirst = false, isLast = true),
            title = stringResource(R.string.behaviour_displayWhileDnd_title),
            description = stringResource(R.string.behaviour_displayWhileDnd_desc),
            checked = behaviour.displayWhileDnd,
            onCheckedChange = viewModel::setDisplayWhileDnd,
        )
    }
}

@Composable
private fun BehaviourSliderRow(
    shape: Shape,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float = 1f,
    onValueChange: (Float) -> Unit,
    onCommit: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            AdjustableSlider(
                label = label,
                valueText = valueText,
                value = value,
                valueRange = valueRange,
                step = step,
                onValueChange = onValueChange,
                onCommit = onCommit,
            )
        }
    }
}
