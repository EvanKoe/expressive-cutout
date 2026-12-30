package com.ekoehler.expressivecutout.events

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.core.ActiveNavigation
import com.ekoehler.expressivecutout.core.CutoutSignal
import com.ekoehler.expressivecutout.core.NavigationMode
import com.ekoehler.expressivecutout.overlay.loadImageBitmapOrNull
import com.ekoehler.expressivecutout.overlay.toImageBitmap

/**
 * Locale-specific navigation keywords, unit labels, and fallback templates loaded from Android
 * string resources (`values/strings.xml` and locale qualifiers) so [NavigationNotificationParser]
 * keeps all language vocabulary out of Kotlin code.
 */
internal data class NavigationLocaleStrings(
    val navKeywords: List<String>,
    val nonNavKeywords: List<String>,
    val activeOverrideKeywords: List<String>,
    val stopActionKeywords: List<String>,
    val turnShortKeywords: List<String>,
    val kmUnits: List<String>,
    val meterUnits: List<String>,
    val hourUnits: List<String>,
    val minuteUnits: List<String>,
    val timePrefixes: List<String>,
    val titlePrefixesToStrip: List<String>,
    val walkingModeKeywords: List<String>,
    val cyclingModeKeywords: List<String>,
    val drivingModeKeywords: List<String>,
    val compactTimeHoursTemplate: String,
    val compactTimeMinutesTemplate: String,
    val compactFallback: String,
    val defaultTitleAmap: String,
    val defaultTitleGeneric: String,
) {
    /** Builds the distance-matching pattern from the configured kilometre and metre unit tokens. */
    val distanceRegex: Regex by lazy {
        val units = (kmUnits + meterUnits)
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .joinToString("|") { unit ->
                val escaped = Regex.escape(unit)
                if (unit.all { it in 'a'..'z' || it in 'A'..'Z' }) "$escaped(?![a-zA-Z])" else escaped
            }
        Regex("""(\d+(?:\.\d+)?)\s*($units)""", RegexOption.IGNORE_CASE)
    }

    /** Builds the remaining-time pattern from the configured prefixes and hour/minute unit tokens. */
    val timeLeftRegex: Regex by lazy {
        val prefixes = timePrefixes
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        val units = (hourUnits + minuteUnits)
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .joinToString("|") { unit ->
                val escaped = Regex.escape(unit)
                if (unit.all { it in 'a'..'z' || it in 'A'..'Z' }) "$escaped(?![a-zA-Z])" else escaped
            }
        val prefixPart = if (prefixes.isNotEmpty()) "(?:$prefixes)?\\s*" else ""
        Regex("""$prefixPart(\d+)\s*($units)""", RegexOption.IGNORE_CASE)
    }

    /** Builds the leading-prefix strip pattern used before falling back to a raw title snippet. */
    val titlePrefixRegex: Regex? by lazy {
        val prefixes = titlePrefixesToStrip
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        if (prefixes.isEmpty()) null else Regex("""^(?:$prefixes)[:：\s-]*""", RegexOption.IGNORE_CASE)
    }

    companion object {
        /** Loads all navigation parser strings for the active locale of [context]. */
        fun fromContext(context: Context): NavigationLocaleStrings {
            val res = context.resources
            return NavigationLocaleStrings(
                navKeywords = res.getStringArray(R.array.nav_keywords).toList(),
                nonNavKeywords = res.getStringArray(R.array.nav_non_nav_keywords).toList(),
                activeOverrideKeywords = res.getStringArray(R.array.nav_active_override_keywords).toList(),
                stopActionKeywords = res.getStringArray(R.array.nav_stop_action_keywords).toList(),
                turnShortKeywords = res.getStringArray(R.array.nav_turn_short_keywords).toList(),
                kmUnits = res.getStringArray(R.array.nav_km_units).toList(),
                meterUnits = res.getStringArray(R.array.nav_meter_units).toList(),
                hourUnits = res.getStringArray(R.array.nav_hour_units).toList(),
                minuteUnits = res.getStringArray(R.array.nav_minute_units).toList(),
                timePrefixes = res.getStringArray(R.array.nav_time_prefixes).toList(),
                titlePrefixesToStrip = res.getStringArray(R.array.nav_title_prefixes_to_strip).toList(),
                walkingModeKeywords = res.getStringArray(R.array.nav_mode_walking_keywords).toList(),
                cyclingModeKeywords = res.getStringArray(R.array.nav_mode_cycling_keywords).toList(),
                drivingModeKeywords = res.getStringArray(R.array.nav_mode_driving_keywords).toList(),
                compactTimeHoursTemplate = res.getString(R.string.nav_compact_time_hours),
                compactTimeMinutesTemplate = res.getString(R.string.nav_compact_time_minutes),
                compactFallback = res.getString(R.string.nav_compact_fallback),
                defaultTitleAmap = res.getString(R.string.nav_default_title_amap),
                defaultTitleGeneric = res.getString(R.string.nav_default_title_generic),
            )
        }
    }
}

/**
 * Recognises and parses live turn-by-turn navigation notifications — with dedicated support for
 * Amap (`com.autonavi.minimap`) driving, walking, and cycling modes on Samsung One UI, while also
 * handling standard Android `CATEGORY_NAVIGATION` notifications.
 *
 * Reads standard notification extras (`EXTRA_TITLE` / `EXTRA_TEXT` / `largeIcon`) and falls back
 * to inflating the notification's own [RemoteViews] layout (`contentView` / `bigContentView`)
 * delivered to the notification listener, without scraping any on-screen UI.
 */
object NavigationNotificationParser {

    /** Package name of Amap, handled with extra ongoing-notification heuristics. */
    const val AMAP_PACKAGE = "com.autonavi.minimap"

    /** Known navigation packages whose ongoing route notifications are eligible for parsing. */
    private val KNOWN_NAV_PACKAGES = setOf(
        AMAP_PACKAGE,
        "com.baidu.BaiduMap",
        "com.tencent.map",
        "com.google.android.apps.maps",
    )

    /** Maximum character count allowed for a compact trailing pill cue. */
    private const val MAX_COMPACT_CUE_LENGTH = 6

    /** Fallback character count when trimming a long primary instruction into a compact cue. */
    private const val FALLBACK_CUE_TRIM_LENGTH = 5

    /** Bounds for filtering candidate turn-arrow bitmaps extracted from notification [RemoteViews]. */
    private const val MIN_TURN_ICON_PX = 20
    private const val MAX_TURN_ICON_PX = 512
    private const val MIN_DRAWABLE_ICON_PX = 24
    private const val MAX_DRAWABLE_ICON_PX = 256
    private const val MIN_TURN_ICON_ASPECT = 0.65f
    private const val MAX_TURN_ICON_ASPECT = 1.55f

    /** Returns true when [sbn] represents an active turn-by-turn navigation notification. */
    fun isNavigation(sbn: StatusBarNotification, context: Context): Boolean {
        val notification = sbn.notification ?: return false
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 || !sbn.isClearable
        val isNavCategory = notification.category == Notification.CATEGORY_NAVIGATION

        if (isNavCategory && isOngoing) {
            return true
        }
        if (!isOngoing) {
            return false
        }

        val pkg = sbn.packageName
        if (pkg !in KNOWN_NAV_PACKAGES) {
            return false
        }

        val texts = collectNotificationTexts(notification, context)
        val actions = notification.actions.orEmpty().mapNotNull { it.title?.toString() }
        val strings = NavigationLocaleStrings.fromContext(context)
        return looksLikeNavigation(
            packageName = pkg,
            category = notification.category,
            texts = texts,
            actionTitles = actions,
            strings = strings,
        )
    }

    /** Returns true when [actionTitle] represents a stop/exit navigation button in the active locale. */
    fun isStopAction(actionTitle: String, context: Context): Boolean {
        val keywords = context.resources.getStringArray(R.array.nav_stop_action_keywords)
        return keywords.any { keyword -> keyword.isNotBlank() && actionTitle.contains(keyword, ignoreCase = true) }
    }

    /**
     * Pure-Kotlin classification helper for unit tests. Accepts empty text for Amap only when the
     * category hints transport or service, since Amap can post a custom-view notification before
     * its text inflates.
     */
    internal fun looksLikeNavigation(
        packageName: String,
        category: String?,
        texts: List<String>,
        actionTitles: List<String>,
        strings: NavigationLocaleStrings,
    ): Boolean {
        if (category == Notification.CATEGORY_NAVIGATION) {
            return true
        }
        val combined = (texts + actionTitles).joinToString(" ").trim()
        if (combined.isEmpty()) {
            return packageName == AMAP_PACKAGE &&
                (category == Notification.CATEGORY_TRANSPORT || category == Notification.CATEGORY_SERVICE)
        }
        val hasActiveOverride = strings.activeOverrideKeywords.any {
            it.isNotBlank() && combined.contains(it, ignoreCase = true)
        }
        if (strings.nonNavKeywords.any { it.isNotBlank() && combined.contains(it, ignoreCase = true) } &&
            !hasActiveOverride
        ) {
            return false
        }
        if (actionTitles.any { title ->
                strings.stopActionKeywords.any { kw -> kw.isNotBlank() && title.contains(kw, ignoreCase = true) }
            }
        ) {
            return true
        }
        return strings.navKeywords.any { it.isNotBlank() && combined.contains(it, ignoreCase = true) }
    }

    /**
     * Parses [sbn] into an [ActiveNavigation] snapshot carrying primary instruction, route subtitle,
     * concise compact pill cue, optional turn-arrow bitmap, travel mode, and real actions.
     */
    fun parse(sbn: StatusBarNotification, context: Context): ActiveNavigation {
        val notification = sbn.notification
        val extras = notification.extras
        val strings = NavigationLocaleStrings.fromContext(context)
        val standardTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val standardText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val standardSub = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }

        val remoteResult = if (standardTitle == null || standardText == null || notification.getLargeIcon() == null) {
            extractFromRemoteViews(notification, context)
        } else {
            null
        }

        val allLines = buildList {
            standardTitle?.let(::add)
            standardText?.let(::add)
            bigText?.let {
                if (it != standardText) {
                    add(it)
                }
            }
            standardSub?.let(::add)
            remoteResult?.texts.orEmpty().forEach { line ->
                if (none { it.equals(line, ignoreCase = true) }) {
                    add(line)
                }
            }
        }

        val title = allLines.firstOrNull() ?: defaultTitleFor(sbn.packageName, strings)
        val subtitle = allLines.drop(1)
            .filter { it.isNotBlank() && it != title }
            .take(2)
            .joinToString(" · ")
            .takeIf { it.isNotBlank() }

        val compactCue = extractCompactCue(
            title = title,
            subtitle = subtitle,
            allLines = allLines,
            strings = strings,
        )
        val mode = detectMode(allLines, strings)

        val turnIcon = notification.getLargeIcon()?.loadImageBitmapOrNull(context)
            ?: remoteResult?.iconBitmap

        val actions = notification.actions.orEmpty().mapNotNull { action ->
            val label = action.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val intent = action.actionIntent ?: return@mapNotNull null
            CutoutSignal.Notification.Action(label, intent)
        }

        return ActiveNavigation(
            packageName = sbn.packageName,
            notificationKey = sbn.key,
            title = title,
            subtitle = subtitle,
            compactCue = compactCue,
            turnIcon = turnIcon,
            mode = mode,
            contentIntent = notification.contentIntent,
            actions = actions,
            updatedElapsedMs = SystemClock.elapsedRealtime(),
        )
    }

    /**
     * Distills full turn-by-turn text into a concise trailing pill cue in preference order:
     * next-maneuver distance from [title], short turn keyword in [title], distance anywhere in
     * [allLines], remaining time, or a trimmed fallback snippet.
     */
    internal fun extractCompactCue(
        title: String,
        subtitle: String? = null,
        allLines: List<String> = listOfNotNull(title, subtitle),
        strings: NavigationLocaleStrings,
    ): String {
        val primary = title.trim()
        val combined = allLines.joinToString(" ")

        strings.distanceRegex.find(primary)?.let { match ->
            val formatted = formatDistance(match.groupValues[1], match.groupValues[2], strings)
            if (formatted.length <= MAX_COMPACT_CUE_LENGTH) {
                return formatted
            }
        }

        strings.turnShortKeywords.firstOrNull { it.isNotBlank() && primary.contains(it, ignoreCase = true) }
            ?.let { return it }

        strings.distanceRegex.find(combined)?.let { match ->
            val formatted = formatDistance(match.groupValues[1], match.groupValues[2], strings)
            if (formatted.length <= MAX_COMPACT_CUE_LENGTH) {
                return formatted
            }
        }

        strings.timeLeftRegex.find(combined)?.let { match ->
            val num = match.groupValues[1]
            val unit = match.groupValues[2]
            val isHour = strings.hourUnits.any { it.equals(unit, ignoreCase = true) }
            val template = if (isHour) strings.compactTimeHoursTemplate else strings.compactTimeMinutesTemplate
            return String.format(template, num)
        }

        val cleaned = strings.titlePrefixRegex?.let { primary.replace(it, "") }?.trim() ?: primary
        return when {
            cleaned.isNotEmpty() && cleaned.length <= MAX_COMPACT_CUE_LENGTH -> cleaned
            cleaned.isNotEmpty() -> cleaned.take(FALLBACK_CUE_TRIM_LENGTH)
            else -> strings.compactFallback
        }
    }

    /** Infers [NavigationMode] from [lines] using the locale's travel-mode keyword lists. */
    internal fun detectMode(lines: List<String>, strings: NavigationLocaleStrings): NavigationMode {
        val text = lines.joinToString(" ")
        return when {
            strings.walkingModeKeywords.any { it.isNotBlank() && text.contains(it, ignoreCase = true) } -> NavigationMode.WALKING
            strings.cyclingModeKeywords.any { it.isNotBlank() && text.contains(it, ignoreCase = true) } -> NavigationMode.CYCLING
            strings.drivingModeKeywords.any { it.isNotBlank() && text.contains(it, ignoreCase = true) } -> NavigationMode.DRIVING
            else -> NavigationMode.DRIVING
        }
    }

    /** Normalises a parsed distance value and unit token into a compact `km` or `m` string. */
    private fun formatDistance(number: String, rawUnit: String, strings: NavigationLocaleStrings): String {
        val isKm = strings.kmUnits.any { it.equals(rawUnit, ignoreCase = true) }
        return if (isKm) "${number}km" else "${number}m"
    }

    /** Returns the fallback title for [packageName] when the notification carries no text lines. */
    private fun defaultTitleFor(packageName: String, strings: NavigationLocaleStrings): String =
        if (packageName == AMAP_PACKAGE) strings.defaultTitleAmap else strings.defaultTitleGeneric

    /** Collects non-empty text lines from standard notification extras, falling back to [RemoteViews]. */
    private fun collectNotificationTexts(notification: Notification, context: Context): List<String> {
        val extras = notification.extras
        val list = mutableListOf<String>()
        extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        notification.tickerText?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        if (list.isEmpty()) {
            extractFromRemoteViews(notification, context)?.texts?.let(list::addAll)
        }
        return list
    }

    /** Text lines and optional turn-arrow bitmap extracted from an inflated notification [RemoteViews]. */
    private data class RemoteViewsExtracted(
        val texts: List<String>,
        val iconBitmap: ImageBitmap?,
    )

    /**
     * Safely inflates the notification's own [RemoteViews] (`bigContentView` / `contentView`) in an
     * offscreen container to extract text and turn-arrow bitmaps when navigation apps use custom
     * notification layouts. Fails softly on OEM/resource errors.
     */
    private fun extractFromRemoteViews(notification: Notification, context: Context): RemoteViewsExtracted? {
        @Suppress("DEPRECATION")
        val rv: RemoteViews = notification.bigContentView ?: notification.contentView ?: return null
        return runCatching {
            val container = FrameLayout(context)
            val root = rv.apply(context, container) ?: return@runCatching null
            val texts = mutableListOf<String>()
            var candidateIcon: ImageBitmap? = null
            traverseView(root, texts) { bitmap ->
                if (candidateIcon == null) {
                    candidateIcon = bitmap
                }
            }
            RemoteViewsExtracted(texts = texts, iconBitmap = candidateIcon)
        }.getOrNull()
    }

    /** Walks an inflated [RemoteViews] hierarchy collecting visible text labels and candidate turn icons. */
    private fun traverseView(
        view: View,
        texts: MutableList<String>,
        onIconBitmap: (ImageBitmap) -> Unit,
    ) {
        when (view) {
            is TextView -> {
                val t = view.text?.toString()?.trim()
                if (!t.isNullOrEmpty() && view.visibility == View.VISIBLE) {
                    texts.add(t)
                }
            }
            is ImageView -> {
                if (view.visibility == View.VISIBLE) {
                    val drawable = view.drawable
                    if (drawable is BitmapDrawable && drawable.bitmap != null) {
                        val bmp = drawable.bitmap
                        if (isLikelyTurnIcon(bmp)) {
                            onIconBitmap(bmp.asImageBitmap())
                        }
                    } else if (drawable != null &&
                        drawable.intrinsicWidth in MIN_DRAWABLE_ICON_PX..MAX_DRAWABLE_ICON_PX &&
                        drawable.intrinsicHeight in MIN_DRAWABLE_ICON_PX..MAX_DRAWABLE_ICON_PX
                    ) {
                        runCatching { onIconBitmap(drawable.toImageBitmap()) }
                    }
                }
            }
            is ViewGroup -> {
                for (i in 0 until view.childCount) {
                    traverseView(view.getChildAt(i), texts, onIconBitmap)
                }
            }
        }
    }

    /** Filters out banners and tiny badges so only square-ish maneuver icons are chosen. */
    private fun isLikelyTurnIcon(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w < MIN_TURN_ICON_PX || h < MIN_TURN_ICON_PX || w > MAX_TURN_ICON_PX || h > MAX_TURN_ICON_PX) {
            return false
        }
        val ratio = w.toFloat() / h.toFloat()
        return ratio in MIN_TURN_ICON_ASPECT..MAX_TURN_ICON_ASPECT
    }
}
