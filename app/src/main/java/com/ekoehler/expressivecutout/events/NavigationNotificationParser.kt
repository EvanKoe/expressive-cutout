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
import com.ekoehler.expressivecutout.core.ActiveNavigation
import com.ekoehler.expressivecutout.core.CutoutSignal
import com.ekoehler.expressivecutout.core.NavigationMode
import com.ekoehler.expressivecutout.overlay.loadImageBitmapOrNull
import com.ekoehler.expressivecutout.overlay.toImageBitmap

/**
 * Recognises and parses live turn-by-turn navigation notifications — with dedicated support for
 * Amap / 高德地图 (`com.autonavi.minimap`) driving, walking, and cycling modes on Samsung One UI,
 * while also handling standard Android `CATEGORY_NAVIGATION` notifications.
 *
 * Amap frequently publishes ongoing foreground-service notifications whose text/turn arrow live
 * either in standard notification extras (`EXTRA_TITLE` / `EXTRA_TEXT` / `largeIcon`) or inside a
 * custom [RemoteViews] layout (`contentView` / `bigContentView`). Both are parsed defensively here
 * using only the notification object delivered to NotificationListenerService (never scraping UI).
 */
object NavigationNotificationParser {

    const val AMAP_PACKAGE = "com.autonavi.minimap"

    /** Known navigation packages whose ongoing route notifications are eligible for parsing. */
    private val KNOWN_NAV_PACKAGES = setOf(
        AMAP_PACKAGE,
        "com.baidu.BaiduMap",
        "com.tencent.map",
        "com.google.android.apps.maps",
    )

    private val NAV_KEYWORDS = listOf(
        "导航", "驾车", "步行", "骑行", "左转", "右转", "直行", "掉头", "环岛",
        "出口", "进入", "前方", "剩余", "预计", "到达", "路线", "车道", "高架",
        "靠左", "靠右", "调头", "目的地", "米后", "公里后",
        "turn left", "turn right", "head ", "continue", "exit", "arriving", "eta",
    )

    private val NON_NAV_AMAP_KEYWORDS = listOf(
        "离线地图", "下载完成", "正在下载", "版本更新", "安装包", "优惠券", "活动",
    )

    private val DISTANCE_REGEX = Regex(
        """(\d+(?:\.\d+)?)\s*(公里|千米|米|km(?![a-zA-Z])|m(?![a-zA-Z]))""",
        RegexOption.IGNORE_CASE,
    )

    private val TIME_LEFT_REGEX = Regex(
        """(?:剩余|剩|约)?\s*(\d+)\s*(小时|分钟|分|min|h)""",
        RegexOption.IGNORE_CASE,
    )

    private val TURN_SHORT_KEYWORDS = listOf(
        "左转", "右转", "掉头", "调头", "直行", "靠左", "靠右", "环岛", "出口", "到达",
    )

    /**
     * Returns true when [sbn] represents an active turn-by-turn navigation notification.
     */
    fun isNavigation(sbn: StatusBarNotification, context: Context? = null): Boolean {
        val notification = sbn.notification ?: return false
        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 || !sbn.isClearable
        val isNavCategory = notification.category == Notification.CATEGORY_NAVIGATION

        if (isNavCategory && isOngoing) return true
        if (!isOngoing) return false

        val pkg = sbn.packageName
        if (pkg !in KNOWN_NAV_PACKAGES) return false

        val texts = collectNotificationTexts(notification, context)
        val actions = notification.actions.orEmpty().mapNotNull { it.title?.toString() }
        return looksLikeNavigation(
            packageName = pkg,
            category = notification.category,
            texts = texts,
            actionTitles = actions,
        )
    }

    /** Pure-Kotlin classification helper (unit-tested without Android framework mocks). */
    internal fun looksLikeNavigation(
        packageName: String,
        category: String?,
        texts: List<String>,
        actionTitles: List<String>,
    ): Boolean {
        if (category == Notification.CATEGORY_NAVIGATION) return true
        val combined = (texts + actionTitles).joinToString(" ").trim()
        if (combined.isEmpty()) {
            // Amap sometimes posts a minimal custom-view ongoing notification during active nav
            // before text inflates; only accept empty text if category hints transport/service.
            return packageName == AMAP_PACKAGE &&
                (category == Notification.CATEGORY_TRANSPORT || category == Notification.CATEGORY_SERVICE)
        }
        if (NON_NAV_AMAP_KEYWORDS.any { combined.contains(it, ignoreCase = true) } &&
            !combined.contains("导航中") && !combined.contains("结束导航")
        ) {
            return false
        }
        if (actionTitles.any { it.contains("结束导航") || it.contains("退出导航") || it.contains("停止导航") }) {
            return true
        }
        return NAV_KEYWORDS.any { combined.contains(it, ignoreCase = true) }
    }

    /**
     * Parses [sbn] into an [ActiveNavigation] snapshot carrying primary instruction, route subtitle,
     * ultra-concise compact pill cue, optional turn-arrow bitmap, travel mode, and real actions.
     */
    fun parse(sbn: StatusBarNotification, context: Context): ActiveNavigation {
        val notification = sbn.notification
        val extras = notification.extras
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
            bigText?.let { if (it != standardText) add(it) }
            standardSub?.let(::add)
            remoteResult?.texts.orEmpty().forEach { line ->
                if (none { it.equals(line, ignoreCase = true) }) add(line)
            }
        }

        val title = allLines.firstOrNull() ?: defaultTitleFor(sbn.packageName)
        val subtitle = allLines.drop(1)
            .filter { it.isNotBlank() && it != title }
            .take(2)
            .joinToString(" · ")
            .takeIf { it.isNotBlank() }

        val compactCue = extractCompactCue(title = title, subtitle = subtitle, allLines = allLines)
        val mode = detectMode(allLines)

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
     * Distills Amap's full turn-by-turn text into a concise right-side pill cue (similar to iPhone
     * Dynamic Island navigation), e.g. "200米", "1.2公里", "左转", "剩15分", or "导航中".
     */
    internal fun extractCompactCue(
        title: String,
        subtitle: String? = null,
        allLines: List<String> = listOfNotNull(title, subtitle),
    ): String {
        val primary = title.trim()
        val combined = allLines.joinToString(" ")

        // 1. Prefer immediate next-maneuver distance from the primary line (e.g. "前方200米左转" -> "200米").
        DISTANCE_REGEX.find(primary)?.let { match ->
            val formatted = formatDistance(match.groupValues[1], match.groupValues[2])
            if (formatted.length <= 6) return formatted
        }

        // 2. Otherwise check short turn keyword in primary line (e.g. "进入环岛", "前方左转").
        TURN_SHORT_KEYWORDS.firstOrNull { primary.contains(it) }?.let { return it }

        // 3. Check distance anywhere in combined text (e.g. when RemoteViews puts distance in a separate TextView).
        DISTANCE_REGEX.find(combined)?.let { match ->
            val formatted = formatDistance(match.groupValues[1], match.groupValues[2])
            if (formatted.length <= 6) return formatted
        }

        // 4. Remaining time (e.g. "剩余15分钟" -> "剩15分").
        TIME_LEFT_REGEX.find(combined)?.let { match ->
            val num = match.groupValues[1]
            val unit = match.groupValues[2].lowercase()
            return when {
                unit.startsWith("小") || unit == "h" -> "剩${num}时"
                else -> "剩${num}分"
            }
        }

        // 5. Fallback concise snippet.
        val cleaned = primary.replace(Regex("""^(高德地图|正在导航|导航中)[:：\s-]*"""), "").trim()
        return when {
            cleaned.isNotEmpty() && cleaned.length <= 6 -> cleaned
            cleaned.isNotEmpty() -> cleaned.take(5)
            else -> "导航中"
        }
    }

    internal fun detectMode(lines: List<String>): NavigationMode {
        val text = lines.joinToString(" ")
        return when {
            text.contains("步行") -> NavigationMode.WALKING
            text.contains("骑行") || text.contains("自行车") || text.contains("电动车") -> NavigationMode.CYCLING
            text.contains("驾车") || text.contains("车道") || text.contains("高速") || text.contains("高架") -> NavigationMode.DRIVING
            else -> NavigationMode.DRIVING
        }
    }

    private fun formatDistance(number: String, rawUnit: String): String {
        val unit = rawUnit.lowercase()
        return when {
            unit == "公里" || unit == "千米" || unit == "km" -> "${number}km"
            else -> "${number}m"
        }
    }

    private fun defaultTitleFor(packageName: String): String =
        if (packageName == AMAP_PACKAGE) "高德导航中" else "正在导航"

    private fun collectNotificationTexts(notification: Notification, context: Context?): List<String> {
        val extras = notification.extras
        val list = mutableListOf<String>()
        extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        notification.tickerText?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(list::add)
        if (list.isEmpty() && context != null) {
            extractFromRemoteViews(notification, context)?.texts?.let(list::addAll)
        }
        return list
    }

    private data class RemoteViewsExtracted(
        val texts: List<String>,
        val iconBitmap: ImageBitmap?,
    )

    /**
     * Safely inflates the notification's own [RemoteViews] (`bigContentView` / `contentView`) in an
     * offscreen container to extract text and turn-arrow bitmaps when Amap uses custom notification
     * layouts on Samsung One UI. Fails softly on OEM/resource errors.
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
                if (candidateIcon == null) candidateIcon = bitmap
            }
            RemoteViewsExtracted(texts = texts, iconBitmap = candidateIcon)
        }.getOrNull()
    }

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
                    } else if (drawable != null && drawable.intrinsicWidth in 24..256 && drawable.intrinsicHeight in 24..256) {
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

    private fun isLikelyTurnIcon(bitmap: Bitmap): Boolean {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 20 || h < 20 || w > 512 || h > 512) return false
        val ratio = w.toFloat() / h.toFloat()
        return ratio in 0.65f..1.55f
    }
}
