package com.ekoehler.expressivecutout.ui.screen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import android.widget.Space
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults.colors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.ui.AppViewModel
import com.ekoehler.expressivecutout.ui.components.PageTitle
import com.ekoehler.expressivecutout.ui.components.groupedShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.time.temporal.IsoFields

/** An installed app the user can allow or mute. Icons are loaded per row, not held here. */
internal data class InstalledApp(
    val packageName: String,
    val label: String,
)

/**
 * Lists every launchable app on the device with a switch per app. Turning an app off mutes it on
 * the cutout entirely: neither its notifications nor its media reach the island. Enabled is the
 * default, so only the opt-outs are stored (see [com.ekoehler.expressivecutout.data.AppPreferences]).
 *
 * The list is read off the main thread once; each row loads its own launcher icon lazily, so
 * scrolling a few hundred apps never holds every icon bitmap in memory at once.
 */
@Composable
internal fun AppsScreen(
    viewModel: AppViewModel,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val disabled by viewModel.disabledApps.collectAsStateWithLifecycle()
    val normalOnly by viewModel.normalOnlyApps.collectAsStateWithLifecycle()
    val apps by produceState<List<InstalledApp>?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) { loadLaunchableApps(context) }
    }
    var query by rememberSaveable { mutableStateOf("") }
    // Only one row's options are open at a time, so the list never turns into a wall of controls.
    var expandedPackage by rememberSaveable { mutableStateOf<String?>(null) }

    val loaded = apps
    if (loaded == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val filtered: List<InstalledApp> = remember(loaded, query) {
        val needle = query.trim()
        if (needle.isEmpty()) {
            loaded
        } else {
            loaded.filter {
                it.label.contains(needle, ignoreCase = true) ||
                    it.packageName.contains(needle, ignoreCase = true)
            }
        }
    }

    val listState = rememberLazyListState()
    val allSelected = filtered.isNotEmpty() && filtered.none { it.packageName in disabled }
    var sweepAnchor by remember { mutableIntStateOf(0) }

    val onSelectAllChange: (Boolean) -> Unit = { enabled ->
        sweepAnchor = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
        viewModel.setAppsEnabled(filtered.map(InstalledApp::packageName), enabled)
    }

    val lastIndex = filtered.lastIndex

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "header") {
            Column {
                PageTitle(text = stringResource(R.string.apps_title))
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.apps_screen_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Search bar
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = groupedShape(isFirst = true),
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(stringResource(R.string.apps_search_hint)) },
                    colors = colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))

                // Select all
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = groupedShape(isLast = true),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAllChange(!allSelected) }
                            .padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                if (allSelected) R.string.deselect_all else R.string.select_all
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )

                        Switch(checked = allSelected, onCheckedChange = { onSelectAllChange(!allSelected) })
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }
        }


        if (filtered.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(R.string.apps_none_found),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                        .fillMaxWidth(),
                )
            }
        }

        itemsIndexed(filtered, key = { _, app -> app.packageName }) { index, app ->
            AppCard(
                app = app,
                shape = appGroupShape(index = index, lastIndex = lastIndex),
                enabled = app.packageName !in disabled,
                switchDelayMillis = sweepDelayMillis(index - sweepAnchor),
                normalOnly = app.packageName in normalOnly,
                expanded = expandedPackage == app.packageName,
                onExpandToggle = {
                    expandedPackage = if (expandedPackage == app.packageName) null else app.packageName
                },
                onEnabledChange = { viewModel.setAppEnabled(app.packageName, it) },
                onNormalOnlyChange = { viewModel.setAppNormalOnly(app.packageName, it) },
            )
        }
    }
}

/**
 * Grouped-list corners: the group's outer corners (first top, last bottom) are 32dp, rest 4dp.
 * Hoisted to constants rather than built per item — with a few hundred rows the allocation churn
 * during a fling is pure waste.
 */
private val GROUP_SHAPE_FIRST = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val GROUP_SHAPE_MIDDLE = RoundedCornerShape(4.dp)
private val GROUP_SHAPE_LAST = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 32.dp, bottomEnd = 32.dp)
private val GROUP_SHAPE_ONLY = RoundedCornerShape(32.dp)

/**
 * The shape one row takes in a grouped list: fully round when alone, rounded on the outer edge at
 * either end, and squared off in the middle.
 */
private fun appGroupShape(index: Int, lastIndex: Int): Shape = when {
    index == 0 && index == lastIndex -> GROUP_SHAPE_ONLY
    index == 0 -> GROUP_SHAPE_FIRST
    index == lastIndex -> GROUP_SHAPE_LAST
    else -> GROUP_SHAPE_MIDDLE
}

/**
 * The per-row stagger of a select-all sweep, and how many rows it keeps accumulating over. A
 * screenful is about nine rows, so the cap only bites on rows below the fold, which would otherwise
 * sit on a stale state for seconds.
 */
private const val SWEEP_STEP_MS = 35
private const val SWEEP_MAX_STEPS = 12

/** How long the row [stepsFromAnchor] positions into a select-all sweep waits before it follows. */
private fun sweepDelayMillis(stepsFromAnchor: Int): Int =
    stepsFromAnchor.coerceIn(0, SWEEP_MAX_STEPS) * SWEEP_STEP_MS

/**
 * One app: identity and the allow switch on the collapsed row, with the per-app options revealed
 * underneath when the row is tapped. The chevron rotates to advertise that there is more here —
 * without it the extra settings would be invisible.
 *
 * @param switchDelayMillis how long the switch waits before catching up with [enabled] when the
 *   change came from elsewhere, which is what turns a select-all into a cascade down the list. A
 *   tap on this row's own switch is never delayed.
 */
@Composable
private fun AppCard(
    app: InstalledApp,
    shape: Shape,
    enabled: Boolean,
    normalOnly: Boolean,
    expanded: Boolean,
    switchDelayMillis: Int,
    onExpandToggle: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onNormalOnlyChange: (Boolean) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "appChevron",
    )
    // Tracking the switch locally is also what makes a direct tap feel instant: it flips here first,
    // so by the time the store echoes the change back there is nothing left to wait for.
    var switchChecked by remember { mutableStateOf(enabled) }
    LaunchedEffect(enabled) {
        if (switchChecked != enabled) {
            delay(switchDelayMillis.toLong())
            switchChecked = enabled
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onExpandToggle)
                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(packageName = app.packageName)
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        // Surface the override on the collapsed row, so a configured app is
                        // recognisable without opening it.
                        text = if (enabled && normalOnly) {
                            stringResource(R.string.apps_normal_only_title)
                        } else {
                            app.packageName
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled && normalOnly) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRotation),
                )
                Spacer(Modifier.width(12.dp))
                // Thin divider between the (tappable) row and the switch, as on the tiles screen.
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = switchChecked,
                    onCheckedChange = {
                        switchChecked = it
                        onEnabledChange(it)
                    },
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.apps_normal_only_title),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(R.string.apps_normal_only_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        // Meaningless for a muted app — nothing of theirs reaches the cutout at all.
                        Switch(
                            checked = normalOnly,
                            onCheckedChange = onNormalOnlyChange,
                            enabled = switchChecked,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The app's launcher icon, served from [iconCache] when we already have it and rasterised off the
 * main thread otherwise. A neutral placeholder stands in while it loads, or for good if the icon
 * can't be read.
 */
@Composable
internal fun AppIcon(packageName: String) {
    val context = LocalContext.current
    // Seeding from the cache means a row scrolled back into view paints its icon on the very first
    // frame — no null pass, no second composition, no package-manager round trip.
    val icon by produceState(initialValue = iconCache.get(packageName), packageName) {
        if (value != null) {
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            iconLoadLimit.withPermit { loadAppIcon(context, packageName) }
        }
        if (loaded != null) {
            iconCache.put(packageName, loaded)
        }
        value = loaded
    }
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(30.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Android,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * Every app with a launcher entry, minus this one, sorted by name. Resolving the launcher intent
 * (rather than asking for every installed package) keeps the list to apps the user recognises and
 * avoids the restricted QUERY_ALL_PACKAGES permission — the manifest's <queries> element is what
 * makes these visible on Android 11+.
 */
internal fun loadLaunchableApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }.getOrDefault(emptyList())

    return resolved.asSequence()
        .map { it.activityInfo.applicationInfo }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        .toList()
}

/** The app's launcher icon at list size, or null if the package went away while we scrolled. */
private fun loadAppIcon(context: Context, packageName: String): ImageBitmap? = runCatching {
    context.packageManager.getApplicationIcon(packageName).toListIconBitmap()
}.getOrNull()

/**
 * Rasterises a launcher icon at a fixed small size. Adaptive icons report an intrinsic size well
 * above what a 44dp badge needs, so drawing them at their natural size would waste several
 * megabytes across a long list.
 */
private fun Drawable.toListIconBitmap(): ImageBitmap {
    val bitmap = createBitmap(ICON_PX, ICON_PX)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, ICON_PX, ICON_PX)
    draw(canvas)
    return bitmap.asImageBitmap()
}

/**
 * Pixel size app icons are decoded at for the list, small enough that a long app list doesn't hold
 * full-resolution bitmaps.
 */
private const val ICON_PX = 96

/**
 * Decoded launcher icons, held across scrolls and across visits to the screen. Without this every
 * row that came back into view re-hit the package manager and re-rasterised its adaptive icon,
 * which is what made a fling stutter. At 96px an entry is ~36 KB, so the cap is a few MB.
 */
private val iconCache = LruCache<String, ImageBitmap>(128)

/**
 * Caps how many icons decode at once. A fast fling composes rows faster than they load, and
 * Dispatchers.IO would happily run dozens of package-manager binder calls in parallel — which
 * contend with each other and starve the main thread instead of finishing sooner.
 */
private val iconLoadLimit = Semaphore(4)
