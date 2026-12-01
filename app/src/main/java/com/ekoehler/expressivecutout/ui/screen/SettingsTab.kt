package com.ekoehler.expressivecutout.ui.screen

import android.app.Application
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ekoehler.expressivecutout.ExpressiveCutoutApp
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.core.DynamicTile
import com.ekoehler.expressivecutout.core.SystemEventType
import com.ekoehler.expressivecutout.core.IslandPreviewBus
import com.ekoehler.expressivecutout.permissions.Permissions
import com.ekoehler.expressivecutout.ui.AppViewModel
import com.ekoehler.expressivecutout.ui.components.PageTitle
import com.ekoehler.expressivecutout.ui.pageTransition
import com.ekoehler.expressivecutout.ui.screen.tiles.TileSettingsScreen

/**
 * TESTING ONLY — flip to true to force both "needs a restart" cards visible even when the grants
 * are healthy, so the layout and copy can be eyeballed without breaking a real binding. Must be
 * false in anything shipped.
 */
private const val FORCE_STALLED_CARDS_FOR_TESTING = false

/**
 * "Settings" destination. A lightweight list that navigates to focused sub-screens — so the
 * heavy live preview (and the pinned overlay) only exist while the "Size & position" screen
 * is open, never on the list or the icons screen.
 *
 * The individual sub-screens live in the SettingScreens/ folder (same package).
 */
@Composable
fun SettingsTab(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
    route: SettingsRoute,
    selectedTile: DynamicTile?,
    selectedEvent: SystemEventType?,
    onOpenSizePosition: () -> Unit,
    onOpenDynamicTiles: () -> Unit,
    onOpenTile: (DynamicTile) -> Unit,
    onOpenApps: () -> Unit,
    onOpenBehaviour: () -> Unit,
    onOpenBehaviourLegacy: () -> Unit,
    onOpenBehaviourApple: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenShowsWhenEmpty: () -> Unit,
    onOpenAnimation: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenContentColors: () -> Unit,
    onOpenActionButtons: () -> Unit,
    onOpenDismissWindow: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenPermissionDot: () -> Unit,
    onOpenSystemEvents: () -> Unit,
    onOpenEvent: (SystemEventType) -> Unit,
) {
    val appearance by viewModel.appearance.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPreviewRoute = route == SettingsRoute.SizePosition ||
        route == SettingsRoute.Appearance ||
        route == SettingsRoute.Background

    DisposableEffect(lifecycleOwner, isPreviewRoute) {
        fun refresh() {
            if (isPreviewRoute) {
                IslandPreviewBus.setActive(Permissions.isAccessibilityGranted(context))
            } else {
                IslandPreviewBus.setActive(false)
                IslandPreviewBus.setExpandedPreview(false)
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> refresh()
                Lifecycle.Event.ON_PAUSE -> IslandPreviewBus.setActive(false)
                else -> Unit
            }
        }
        refresh()
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (isPreviewRoute) {
                IslandPreviewBus.setActive(false)
                IslandPreviewBus.setExpandedPreview(false)
            }
        }
    }

    // Routing (and back navigation, via the bottom bar) is owned by MainScreen.
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            val forward = targetState.depth >= initialState.depth
            val dir = if (forward) 1 else -1
            pageTransition(appearance.pageTransitionStyle, dir)
        },
        label = "settingsRoute",
    ) { current ->
        when (current) {
            SettingsRoute.List -> {
                val behaviour by viewModel.behaviour.collectAsStateWithLifecycle()
                SettingsList(
                    contentPadding = contentPadding,
                    cutoutEnabled = behaviour.cutoutEnabled,
                    onCutoutEnabledChange = viewModel::setCutoutEnabled,
                    onOpenSizePosition = onOpenSizePosition,
                    onOpenDynamicTiles = onOpenDynamicTiles,
                    onOpenApps = onOpenApps,
                    onOpenBehaviour = onOpenBehaviour,
                    onOpenGestures = onOpenGestures,
                    onOpenAnimation = onOpenAnimation,
                    onOpenAppearance = onOpenAppearance,
                    onOpenShizuku = onOpenShizuku,
                    onOpenSystemEvents = onOpenSystemEvents,
                )
            }

            SettingsRoute.SizePosition -> SizePositionScreen(viewModel, contentPadding)
            SettingsRoute.DynamicTiles -> DynamicTilesScreen(viewModel, contentPadding, onOpenTile)
            SettingsRoute.Apps -> AppsScreen(viewModel, contentPadding)
            SettingsRoute.DynamicTileDetail ->
                selectedTile?.let { TileSettingsScreen(it, viewModel, contentPadding) }
            SettingsRoute.Behaviour -> BehaviourScreen(
                viewModel = viewModel,
                contentPadding = contentPadding,
                onOpenLegacy = onOpenBehaviourLegacy,
                onOpenApple = onOpenBehaviourApple,
            )
            SettingsRoute.BehaviourLegacy -> LegacyBehaviourScreen(viewModel, contentPadding, onOpenShowsWhenEmpty)
            SettingsRoute.BehaviourApple -> AppleBehaviourScreen(viewModel, contentPadding)
            SettingsRoute.Gestures -> GestureScreen(viewModel, contentPadding)
            SettingsRoute.ShowsWhenEmpty -> ShowsWhenEmptyScreen(viewModel, contentPadding)
            SettingsRoute.Animation -> AnimationScreen(viewModel, contentPadding)
            SettingsRoute.Appearance ->
                AppearanceScreen(
                    viewModel,
                    contentPadding,
                    onOpenBackground,
                    onOpenContentColors,
                    onOpenActionButtons,
                    onOpenDismissWindow,
                )
            SettingsRoute.Background -> BackgroundScreen(viewModel, contentPadding)
            SettingsRoute.ContentColors -> ContentColorScreen(viewModel, contentPadding)
            SettingsRoute.ActionButtons -> ButtonScreen(viewModel, contentPadding)
            SettingsRoute.DismissWindow -> DismissWindowScreen(viewModel, contentPadding)
            SettingsRoute.Shizuku -> ShizukuScreen(viewModel, contentPadding, onOpenPermissionDot)
            SettingsRoute.PermissionDot -> PermissionDotScreen(viewModel, contentPadding)
            SettingsRoute.SystemEvents -> SystemEventsScreen(viewModel, contentPadding, onOpenEvent)
            SettingsRoute.EventDetail ->
                selectedEvent?.let { EventDetailScreen(it, viewModel, contentPadding) }
        }
    }
}

/** The screens reachable from the Settings tab. Hoisted to MainScreen so the bottom bar can
 *  switch to a back pill on the detail screens. */
enum class SettingsRoute { List, SizePosition, DynamicTiles, DynamicTileDetail, Apps, Behaviour, BehaviourLegacy, BehaviourApple, Gestures, ShowsWhenEmpty, Animation, Appearance, Background, ContentColors, ActionButtons, DismissWindow, Shizuku, PermissionDot, SystemEvents, EventDetail }

/**
 * The screen that back navigation returns to. Most detail screens go straight back to the list,
 * but Background, ContentColors and ActionButtons are reached from Appearance, so they step back there first.
 */
val SettingsRoute.parent: SettingsRoute
    get() = when (this) {
        SettingsRoute.Background, SettingsRoute.ContentColors, SettingsRoute.ActionButtons,
        SettingsRoute.DismissWindow ->
            SettingsRoute.Appearance
        SettingsRoute.DynamicTileDetail -> SettingsRoute.DynamicTiles
        SettingsRoute.BehaviourLegacy, SettingsRoute.BehaviourApple -> SettingsRoute.Behaviour
        SettingsRoute.ShowsWhenEmpty -> SettingsRoute.BehaviourLegacy
        SettingsRoute.PermissionDot -> SettingsRoute.Shizuku
        SettingsRoute.EventDetail -> SettingsRoute.SystemEvents
        else -> SettingsRoute.List
    }

/** How far down the navigation stack a route sits, used to pick the slide direction. */
val SettingsRoute.depth: Int
    get() = when (this) {
        SettingsRoute.List -> 0
        SettingsRoute.ShowsWhenEmpty -> 3
        SettingsRoute.Background, SettingsRoute.ContentColors, SettingsRoute.ActionButtons,
        SettingsRoute.DismissWindow,
        SettingsRoute.DynamicTileDetail, SettingsRoute.BehaviourLegacy, SettingsRoute.BehaviourApple,
        SettingsRoute.PermissionDot, SettingsRoute.EventDetail -> 2
        else -> 1
    }

@Composable
private fun SettingsList(
    contentPadding: PaddingValues,
    cutoutEnabled: Boolean,
    onCutoutEnabledChange: (Boolean) -> Unit,
    onOpenSizePosition: () -> Unit,
    onOpenDynamicTiles: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenBehaviour: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenAnimation: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenSystemEvents: () -> Unit,
) {
    val context = LocalContext.current
    // Re-reads on resume so returning from the system Accessibility settings updates immediately.
    val accessibilityAvailable = rememberAccessibilityGranted()
    // Granted is not the same as running: Android keeps the grant across an app update but often
    // leaves the service unbound, so the island is dead while the grant still reads green.
    val accessibilityRunning = rememberAccessibilityRunning()
    // The same stale-binding trap hits the notification listener, which feeds every dynamic tile
    // (music, phone, timer). MainActivity asks for a rebind on resume, but surface a card too in
    // case that best-effort request doesn't take on this OEM.
    val notificationsGranted = rememberNotificationAccessGranted()
    val notificationsRunning = rememberNotificationListenerRunning()
    val appName = context.applicationInfo.loadLabel(context.packageManager).toString()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageTitle(text = appName)

        // Accessibility access permission request if needed
        AnimatedVisibility(
            visible = !accessibilityAvailable,
            modifier = Modifier.clip(shape = RoundedCornerShape(24.dp))
        ) {
            SettingsListItem(
                icon = Icons.Rounded.ErrorOutline,
                subtitle = stringResource(R.string.settings_access_missing),
                title = stringResource(R.string.perm_accessibility_title),
                onClick = { Permissions.openAccessibilitySettings(context) },
                bgColor = MaterialTheme.colorScheme.primaryContainer,
                fgColor = MaterialTheme.colorScheme.onPrimaryContainer

            )
        }

        // Granted but not bound — the grant survived an update, the service did not. Distinct from
        // the card above: the fix is toggling the existing grant off and on, not granting it.
        AnimatedVisibility(
            visible = FORCE_STALLED_CARDS_FOR_TESTING || (accessibilityAvailable && !accessibilityRunning),
            modifier = Modifier.clip(shape = RoundedCornerShape(24.dp))
        ) {
            SettingsListItem(
                icon = Icons.Rounded.ErrorOutline,
                subtitle = stringResource(R.string.settings_access_stalled),
                title = stringResource(R.string.settings_access_stalled_title),
                onClick = { Permissions.openAccessibilitySettings(context) },
                bgColor = MaterialTheme.colorScheme.errorContainer,
                fgColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }

        // Notification access granted but the listener isn't bound — dynamic tiles are starved
        // even though the grant reads green. Same off-and-on fix as the accessibility card above.
        AnimatedVisibility(
            visible = FORCE_STALLED_CARDS_FOR_TESTING || (notificationsGranted && !notificationsRunning),
            modifier = Modifier.clip(shape = RoundedCornerShape(24.dp))
        ) {
            SettingsListItem(
                icon = Icons.Rounded.ErrorOutline,
                subtitle = stringResource(R.string.settings_notif_stalled),
                title = stringResource(R.string.settings_notif_stalled_title),
                onClick = { Permissions.openNotificationAccessSettings(context) },
                bgColor = MaterialTheme.colorScheme.errorContainer,
                fgColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }

        CutoutEnableCard(
            enabled = if (accessibilityAvailable) cutoutEnabled else false,
            onEnabledChange = onCutoutEnabledChange,
            canEdit = accessibilityAvailable
        )

        // Customization of the cutout
        Column(
            modifier = Modifier.clip(RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SettingsListItem(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.appearance_title),
                subtitle = stringResource(R.string.settings_size_subtitle),
                onClick = onOpenSizePosition,
            )
            SettingsListItem(
                icon = Icons.Rounded.ColorLens,
                title = stringResource(R.string.appearance_section_title),
                subtitle = stringResource(R.string.settings_appearance_subtitle),
                onClick = onOpenAppearance,
            )
            SettingsListItem(
                icon = Icons.Rounded.Timer,
                title = stringResource(R.string.behaviour_title),
                subtitle = stringResource(R.string.settings_behaviour_subtitle),
                onClick = onOpenBehaviour,
            )
            SettingsListItem(
                icon = Icons.Rounded.Gesture,
                title = stringResource(R.string.gestures_title),
                subtitle = stringResource(R.string.settings_gestures_subtitle),
                onClick = onOpenGestures,
            )
            SettingsListItem(
                icon = Icons.Rounded.Animation,
                title = stringResource(R.string.animation_title),
                subtitle = stringResource(R.string.settings_animation_subtitle),
                onClick = onOpenAnimation,
            )
            SettingsListItem(
                icon = Icons.Rounded.Terminal,
                title = stringResource(R.string.shizuku_options_title),
                subtitle = stringResource(R.string.settings_shizuku_subtitle),
                onClick = onOpenShizuku,
            )
        }

        // Dynamic tiles that trigger the cutout
        Column(
            modifier = Modifier.clip(shape = RoundedCornerShape(24.dp)),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SettingsListItem(
                icon = Icons.Rounded.GridView,
                title = stringResource(R.string.dynamic_tiles_title),
                subtitle = stringResource(R.string.settings_dynamic_tiles_subtitle),
                onClick = onOpenDynamicTiles,
            )
            SettingsListItem(
                icon = Icons.Rounded.Notifications,
                title = stringResource(R.string.integrations_system_events_title),
                subtitle = stringResource(R.string.settings_icons_subtitle),
                onClick = onOpenSystemEvents,
            )
            SettingsListItem(
                icon = Icons.Rounded.Apps,
                title = stringResource(R.string.apps_title),
                subtitle = stringResource(R.string.settings_apps_subtitle),
                onClick = onOpenApps,
            )
        }
    }
}

@Composable
private fun CutoutEnableCard(
    enabled: Boolean,
    canEdit: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cutout_enable_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.cutout_enable_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = onEnabledChange, enabled = canEdit)
        }
    }
}
