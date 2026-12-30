package com.ekoehler.expressivecutout.swe.widgets

import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SignalCellularAlt1Bar
import androidx.compose.material.icons.rounded.SignalCellularAlt2Bar
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.data.CutoutColor
import com.ekoehler.expressivecutout.data.InfoSide
import com.ekoehler.expressivecutout.overlay.badgeIconSizeFor
import com.ekoehler.expressivecutout.overlay.resolve
import com.ekoehler.expressivecutout.swe.DEFAULT_BADGE_CORNER_PERCENT
import com.ekoehler.expressivecutout.swe.DEFAULT_BADGE_WIDTH_PERCENT
import com.ekoehler.expressivecutout.swe.MAX_BADGE_CORNER_PERCENT
import com.ekoehler.expressivecutout.swe.MAX_BADGE_WIDTH_PERCENT
import com.ekoehler.expressivecutout.swe.MIN_BADGE_WIDTH_PERCENT
import com.ekoehler.expressivecutout.swe.PERCENT
import com.ekoehler.expressivecutout.swe.SweBackground
import com.ekoehler.expressivecutout.swe.SweData
import com.ekoehler.expressivecutout.swe.SweIconBadgeControls
import com.ekoehler.expressivecutout.swe.SweWidget
import com.ekoehler.expressivecutout.swe.SweWidgetType
import com.ekoehler.expressivecutout.swe.SweWidgets
import com.ekoehler.expressivecutout.swe.color
import com.ekoehler.expressivecutout.swe.enum
import com.ekoehler.expressivecutout.swe.inkOn
import com.ekoehler.expressivecutout.swe.measureDp
import com.ekoehler.expressivecutout.swe.putColor
import com.ekoehler.expressivecutout.swe.robotoFlexScaleX
import com.ekoehler.expressivecutout.swe.sweIconBadgeWidthDp
import com.ekoehler.expressivecutout.ui.components.GroupGap
import com.ekoehler.expressivecutout.ui.components.InfoSegmentCard
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_DEFAULT_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MAX_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MIN_WIDTH
import com.ekoehler.expressivecutout.ui.components.groupedShape
import com.ekoehler.expressivecutout.ui.components.rememberRobotoFlexFamily
import com.ekoehler.expressivecutout.ui.screen.AdjustableSlider
import com.ekoehler.expressivecutout.ui.screen.SettingsToggleCard
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * The mobile signal strength as bars plus a short network label (5G, 4G, ...), on an optional
 * rounded background. Hidden while there is no mobile service, and optionally while on Wi-Fi.
 */
data class NetworkWidget(
    override val id: String = SweWidgets.newId(),
    val iconColor: CutoutColor? = null,
    val backgroundColor: CutoutColor? = null,
    val backgroundWidthPercent: Int = DEFAULT_BADGE_WIDTH_PERCENT,
    val backgroundCornerPercent: Int = DEFAULT_BADGE_CORNER_PERCENT,
    val hideOnWifi: Boolean = false,
    val labelWidth: Float = ROBOTO_FLEX_DEFAULT_WIDTH,
    val labelWeight: Int = ClockWidget.DEFAULT_WEIGHT,
    val labelSizePercent: Int = ClockWidget.DEFAULT_SIZE_PERCENT,
    val labelSide: InfoSide = InfoSide.LEFT,
) : SweWidget {
    override val type: SweWidgetType get() = Companion

    override fun toJson(): JSONObject = JSONObject().apply {
        put("type", TAG)
        put("id", id)
        putColor("iconColor", iconColor)
        putColor("backgroundColor", backgroundColor)
        put("backgroundWidthPercent", backgroundWidthPercent)
        put("backgroundCornerPercent", backgroundCornerPercent)
        put("hideOnWifi", hideOnWifi)
        put("labelWidth", labelWidth.toDouble())
        put("labelWeight", labelWeight)
        put("labelSizePercent", labelSizePercent)
        put("labelSide", labelSide.name)
    }

    override fun isVisible(data: SweData): Boolean = data.cell != null && !(hideOnWifi && data.wifi != null)

    override val hasBackground: Boolean get() = backgroundColor != null

    /** Sized to the label actually shown, so the pill only resizes when the network type changes. */
    override fun widthDp(heightDp: Int, density: Float, data: SweData): Float =
        widthFor(data.cell?.label, heightDp, density)

    /** The label and the bars for the current signal, in [labelSide] order; keeps the last level and label while fading out. */
    @Composable
    override fun Content(data: SweData, heightDp: Int) {
        val density = LocalDensity.current
        val currentLevel = data.cell?.level
        var lastLevel by remember { mutableIntStateOf(currentLevel ?: 0) }
        var lastLabel by remember { mutableStateOf(data.cell?.label) }
        LaunchedEffect(data.cell) {
            data.cell?.let {
                lastLevel = it.level
                lastLabel = it.label
            }
        }
        val barsIndex = barsIndexFor((currentLevel ?: lastLevel))
        val label = if (data.cell != null) data.cell.label else lastLabel

        val family = rememberRobotoFlexFamily(labelWidth, labelWeight)
        val fill = backgroundColor?.resolve()
        val tint = iconColor?.resolve() ?: fill?.let { inkOn(it) } ?: LocalContentColor.current
        val totalDp = remember(this, label, heightDp, density.density) { widthFor(label, heightDp, density.density) }

        SweBackground(
            fill = fill,
            width = totalDp.dp,
            heightDp = heightDp,
            cornerPercent = backgroundCornerPercent,
        ) {
            @Composable
            fun NetworkLabel(text: String) = Text(
                text = text,
                modifier = Modifier.width(labelDp(text, heightDp, density.density).dp),
                color = tint,
                fontSize = with(density) { fontDp(heightDp).dp.toSp() },
                fontFamily = family,
                fontWeight = FontWeight(labelWeight),
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )

            @Composable
            fun SignalBars() = Box(contentAlignment = Alignment.Center) {
                // All bars, dimmed, so the unlit ones stay visible behind the current level
                Icon(
                    imageVector = Icons.Rounded.SignalCellularAlt,
                    contentDescription = null,
                    tint = tint.copy(alpha = tint.alpha * EMPTY_BARS_ALPHA),
                    modifier = Modifier.size(badgeIconSizeFor(heightDp)),
                )

                // Lit bars
                AnimatedContent(
                    targetState = barsIndex,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "networkIcon",
                ) { target ->
                    Icon(
                        imageVector = BARS_ICONS[target],
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(badgeIconSizeFor(heightDp)),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (label.isNullOrEmpty()) {
                    // Bars only
                    SignalBars()
                } else if (labelSide == InfoSide.LEFT) {
                    // Label, then bars
                    NetworkLabel(label)
                    Spacer(Modifier.width(gapDp(heightDp).dp))
                    SignalBars()
                } else {
                    // Bars, then label
                    SignalBars()
                    Spacer(Modifier.width(gapDp(heightDp).dp))
                    NetworkLabel(label)
                }
            }
        }
    }

    /** The shared icon and background pickers, the hide-on-Wi-Fi switch, the label side, then label width, weight and size sliders. */
    @Composable
    override fun Controls(onChange: (SweWidget) -> Unit) {
        var widthValue by remember(labelWidth) { mutableFloatStateOf(labelWidth) }
        var weightValue by remember(labelWeight) { mutableFloatStateOf(labelWeight.toFloat()) }
        var sizeValue by remember(labelSizePercent) { mutableFloatStateOf(labelSizePercent.toFloat()) }

        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            // Icon and background settings
            SweIconBadgeControls(
                iconColor = iconColor,
                backgroundColor = backgroundColor,
                backgroundWidthPercent = backgroundWidthPercent,
                backgroundCornerPercent = backgroundCornerPercent,
                onIconColor = { onChange(copy(iconColor = it)) },
                onBackgroundColor = { onChange(copy(backgroundColor = it)) },
                onWidth = { onChange(copy(backgroundWidthPercent = it)) },
                onCorner = { onChange(copy(backgroundCornerPercent = it)) },
            )

            // Hide on Wi-Fi
            SettingsToggleCard(
                shape = groupedShape(),
                title = stringResource(R.string.widgets_network_hide_on_wifi),
                description = stringResource(R.string.widgets_network_hide_on_wifi_desc),
                checked = hideOnWifi,
                onCheckedChange = { onChange(copy(hideOnWifi = it)) },
            )

            // Label side
            InfoSegmentCard(
                title = stringResource(R.string.widgets_network_label_side),
                options = listOf(
                    stringResource(R.string.empty_info_side_left),
                    stringResource(R.string.empty_info_side_right),
                ),
                selectedIndex = labelSide.ordinal,
                onSelect = { onChange(copy(labelSide = InfoSide.entries[it])) },
                shape = groupedShape(),
            )

            // Label font sliders
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedShape(isLast = true),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Title
                    Text(
                        text = stringResource(R.string.widgets_network_text),
                        style = MaterialTheme.typography.titleMedium,
                    )

                    // Font width
                    AdjustableSlider(
                        label = stringResource(R.string.width),
                        valueText = "${widthValue.roundToInt()}",
                        value = widthValue,
                        valueRange = ROBOTO_FLEX_MIN_WIDTH..ROBOTO_FLEX_MAX_WIDTH,
                        step = 1f,
                        onValueChange = { widthValue = it },
                        onCommit = { onChange(copy(labelWidth = widthValue)) },
                    )

                    // Font weight
                    AdjustableSlider(
                        label = stringResource(R.string.weight),
                        valueText = "${weightValue.roundToInt()}",
                        value = weightValue,
                        valueRange = ClockWidget.MIN_WEIGHT.toFloat()..ClockWidget.MAX_WEIGHT.toFloat(),
                        step = 100f,
                        onValueChange = { weightValue = it },
                        onCommit = { onChange(copy(labelWeight = weightValue.roundToInt())) },
                    )

                    // Font size
                    AdjustableSlider(
                        label = stringResource(R.string.size),
                        valueText = "${sizeValue.roundToInt()}%",
                        value = sizeValue,
                        valueRange = ClockWidget.MIN_SIZE_PERCENT.toFloat()..ClockWidget.MAX_SIZE_PERCENT.toFloat(),
                        step = 5f,
                        onValueChange = { sizeValue = it },
                        onCommit = { onChange(copy(labelSizePercent = sizeValue.roundToInt())) },
                    )
                }
            }
        }
    }

    @Composable
    override fun summary(): String = stringResource(
        if (backgroundColor != null) R.string.widgets_soundMode_background_color else R.string.label_default,
    )

    /** The label's font size in dp: its share of the pill height, scaled by the size setting. */
    private fun fontDp(heightDp: Int): Float = heightDp * TEXT_FRACTION * labelSizePercent / PERCENT

    /**
     * The widget's width for [label]: the label and its gap (none without a label) plus the bars.
     * With a background, padded on both ends and never narrower than the background width setting.
     */
    private fun widthFor(label: String?, heightDp: Int, density: Float): Float {
        val labelRoom = if (label.isNullOrEmpty()) 0f else labelDp(label, heightDp, density) + gapDp(heightDp)
        val content = labelRoom + badgeIconSizeFor(heightDp).value
        if (backgroundColor == null) {
            return content
        }
        return maxOf(
            content + 2 * heightDp * BACKGROUND_PADDING_FRACTION,
            sweIconBadgeWidthDp(true, backgroundWidthPercent, heightDp),
        )
    }

    /** The width of [text] at the label's font settings. */
    private fun labelDp(text: String, heightDp: Int, density: Float): Float {
        val typeface = Typeface.create(Typeface.DEFAULT, labelWeight, false)
        return measureDp(text, fontDp(heightDp), density, typeface, robotoFlexScaleX(labelWidth))
    }

    /** The gap between the label and the bars. */
    private fun gapDp(heightDp: Int): Float = heightDp * GAP_FRACTION

    /** The network kind: its registry entry, defaults and JSON reader. */
    companion object : SweWidgetType {
        /** Stored in user settings and backups; never change it once shipped. */
        private const val TAG = "network"

        /** Label font size, label-to-bars gap and background end padding, as fractions of the pill height. */
        private const val TEXT_FRACTION = 0.5f
        private const val GAP_FRACTION = 0.08f
        private const val BACKGROUND_PADDING_FRACTION = 0.12f

        /** The unlit bars' opacity relative to the tint: Material's standard "disabled" alpha. */
        private const val EMPTY_BARS_ALPHA = 0.38f

        /** The three bar icons, indexed by [barsIndexFor]. */
        private val BARS_ICONS: List<ImageVector> = listOf(
            Icons.Rounded.SignalCellularAlt1Bar,
            Icons.Rounded.SignalCellularAlt2Bar,
            Icons.Rounded.SignalCellularAlt,
        )

        override val tag: String = TAG
        override val icon: ImageVector get() = Icons.Rounded.SignalCellularAlt
        override val titleRes: Int = R.string.widgets_network_title

        override fun create(): SweWidget = NetworkWidget()

        override fun fromJson(id: String, obj: JSONObject): SweWidget = NetworkWidget(
            id = id,
            iconColor = obj.color("iconColor"),
            backgroundColor = obj.color("backgroundColor"),
            backgroundWidthPercent = obj.optInt("backgroundWidthPercent", DEFAULT_BADGE_WIDTH_PERCENT)
                .coerceIn(MIN_BADGE_WIDTH_PERCENT, MAX_BADGE_WIDTH_PERCENT),
            backgroundCornerPercent = obj.optInt("backgroundCornerPercent", DEFAULT_BADGE_CORNER_PERCENT)
                .coerceIn(0, MAX_BADGE_CORNER_PERCENT),
            hideOnWifi = obj.optBoolean("hideOnWifi", false),
            labelWidth = obj.optDouble("labelWidth", ROBOTO_FLEX_DEFAULT_WIDTH.toDouble()).toFloat()
                .coerceIn(ROBOTO_FLEX_MIN_WIDTH, ROBOTO_FLEX_MAX_WIDTH),
            labelWeight = obj.optInt("labelWeight", ClockWidget.DEFAULT_WEIGHT)
                .coerceIn(ClockWidget.MIN_WEIGHT, ClockWidget.MAX_WEIGHT),
            labelSizePercent = obj.optInt("labelSizePercent", ClockWidget.DEFAULT_SIZE_PERCENT)
                .coerceIn(ClockWidget.MIN_SIZE_PERCENT, ClockWidget.MAX_SIZE_PERCENT),
            labelSide = obj.enum<InfoSide>("labelSide") ?: InfoSide.LEFT,
        )

        /** Maps a signal level 0..4 to an index into [BARS_ICONS]: 0-1 one bar, 2 two bars, 3-4 full. */
        private fun barsIndexFor(level: Int): Int = when {
            level <= 1 -> 0
            level == 2 -> 1
            else -> 2
        }
    }
}
