package com.ekoehler.expressivecutout.swe.widgets

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.data.CutoutColor
import com.ekoehler.expressivecutout.overlay.resolve
import com.ekoehler.expressivecutout.ui.components.ColorPickerCard
import com.ekoehler.expressivecutout.ui.components.GroupGap
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_DEFAULT_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MAX_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MIN_WIDTH
import com.ekoehler.expressivecutout.ui.components.groupedShape
import com.ekoehler.expressivecutout.ui.components.rememberRobotoFlexFamily
import com.ekoehler.expressivecutout.ui.screen.AdjustableSlider
import com.ekoehler.expressivecutout.swe.MAX_BADGE_CORNER_PERCENT
import com.ekoehler.expressivecutout.swe.SweBackground
import com.ekoehler.expressivecutout.swe.SweData
import com.ekoehler.expressivecutout.swe.SweWidget
import com.ekoehler.expressivecutout.swe.SweWidgetType
import com.ekoehler.expressivecutout.swe.SweWidgets
import com.ekoehler.expressivecutout.swe.color
import com.ekoehler.expressivecutout.swe.inkOn
import com.ekoehler.expressivecutout.swe.measureDp
import com.ekoehler.expressivecutout.swe.PERCENT
import com.ekoehler.expressivecutout.swe.putColor
import com.ekoehler.expressivecutout.swe.robotoFlexScaleX
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * The combined upload + download speed in Roboto Flex at the chosen width, weight, size and
 * colour, on an optional rounded background. Visible only while the device has a working
 * connection; the value itself is pulled from [SweData.totalBps], which
 * [com.ekoehler.expressivecutout.events.SpeedBus] refreshes once a second.
 *
 * Null colour = default ink; null background = none.
 */
data class SpeedWidget(
    override val id: String = SweWidgets.newId(),
    val color: CutoutColor? = null,
    val backgroundColor: CutoutColor? = null,
    val width: Float = ROBOTO_FLEX_DEFAULT_WIDTH,
    val weight: Int = DEFAULT_WEIGHT,
    val sizePercent: Int = DEFAULT_SIZE_PERCENT,
) : SweWidget {
    override val type: SweWidgetType get() = Companion

    override fun toJson(): JSONObject = JSONObject().apply {
        put("type", TAG)
        put("id", id)
        putColor("color", color)
        putColor("backgroundColor", backgroundColor)
        put("width", width.toDouble())
        put("weight", weight)
        put("sizePercent", sizePercent)
    }

    /**
     * Hidden (and taking no width) until there is a working connection: with nothing to report,
     * the speed has no meaning, and the resting pill stays as clean as the user set it up.
     */
    override fun isVisible(data: SweData): Boolean = data.hasInternet

    override val hasBackground: Boolean get() = backgroundColor != null

    /**
     * Sized for [WORST_CASE] at the chosen weight and font width, so a speed that gains a digit
     * (or crosses from KB/s into MB/s) never re-sizes the pill mid-update. Plus the background's
     * own padding when one is set.
     */
    override fun widthDp(heightDp: Int, density: Float, data: SweData): Float {
        val typeface = Typeface.create(Typeface.DEFAULT, weight, false)
        val textDp = measureDp(WORST_CASE, fontDp(heightDp), density, typeface, robotoFlexScaleX(width))
        val paddingDp = if (backgroundColor != null) 2 * heightDp * BACKGROUND_PADDING_FRACTION else 0f
        return textDp + paddingDp
    }

    @Composable
    override fun Content(data: SweData, heightDp: Int) {
        // The widget fades out when isVisible turns false; remember the last real reading so the
        // fade shows the speed it was showing, not a flicker of 0.0 KB/s as the bus clears it.
        var lastBps by remember { mutableStateOf(data.totalBps) }
        if (data.hasInternet) lastBps = data.totalBps

        val family = rememberRobotoFlexFamily(width, weight)
        val density = LocalDensity.current
        val widthDp = remember(this, heightDp, density.density) {
            widthDp(heightDp, density.density, data)
        }

        val fill = backgroundColor?.resolve()

        SweBackground(fill = fill, width = widthDp.dp, heightDp = heightDp) {
            Text(
                text = formatSpeed(lastBps),
                // Filling the widget and aligning to the end anchors the unit to the trailing
                // edge: "9.9 KB/s" and "10.0 KB/s" leave the "KB/s" in exactly the same place,
                // so only the digits move. Tabular figures (tnum) keep the digits themselves
                // steady across updates.
                modifier = Modifier.fillMaxWidth(),
                color = color?.resolve() ?: fill?.let { inkOn(it) } ?: LocalContentColor.current,
                fontSize = with(density) { fontDp(heightDp).dp.toSp() },
                fontFamily = family,
                fontWeight = FontWeight(weight),
                style = TextStyle(fontFeatureSettings = "tnum"),
                textAlign = TextAlign.End,
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    @Composable
    override fun Controls(onChange: (SweWidget) -> Unit) {
        var widthValue by remember(width) { mutableFloatStateOf(width) }
        var weightValue by remember(weight) { mutableFloatStateOf(weight.toFloat()) }
        var sizeValue by remember(sizePercent) { mutableFloatStateOf(sizePercent.toFloat()) }
        val previewFill = backgroundColor?.resolve()

        Column(verticalArrangement = Arrangement.spacedBy(GroupGap)) {
            // Text colour
            ColorPickerCard(
                label = stringResource(R.string.speed_widget_color),
                selected = color,
                onSelect = { onChange(copy(color = it)) },
                defaultLabel = stringResource(R.string.label_default),
                defaultColor = MaterialTheme.colorScheme.onSurface,
                shape = groupedShape(isFirst = true),
            )

            // Background colour
            ColorPickerCard(
                label = stringResource(R.string.appearance_background_color),
                selected = backgroundColor,
                onSelect = { onChange(copy(backgroundColor = it)) },
                defaultLabel = stringResource(R.string.empty_info_unread_shape_none),
                defaultColor = MaterialTheme.colorScheme.surfaceVariant,
                shape = groupedShape(),
            )

            // Width, weight, size and live preview
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = groupedShape(isLast = true),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Preview
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "12.3 MB/s",
                            modifier = if (previewFill != null) {
                                Modifier
                                    .background(previewFill, RoundedCornerShape(MAX_BADGE_CORNER_PERCENT))
                                    .padding(horizontal = 12.dp)
                            } else {
                                Modifier
                            },
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.headlineMedium,
                            fontSize = MaterialTheme.typography.headlineMedium.fontSize * (sizeValue / PERCENT),
                            fontFamily = rememberRobotoFlexFamily(widthValue, weightValue.roundToInt()),
                            fontWeight = FontWeight(weightValue.roundToInt()),
                            color = color?.resolve()
                                ?: previewFill?.let { inkOn(it) }
                                ?: MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    // Font width
                    AdjustableSlider(
                        label = stringResource(R.string.speed_widget_width),
                        valueText = "${widthValue.roundToInt()}",
                        value = widthValue,
                        valueRange = ROBOTO_FLEX_MIN_WIDTH..ROBOTO_FLEX_MAX_WIDTH,
                        step = 1f,
                        onValueChange = { widthValue = it },
                        onCommit = { onChange(copy(width = widthValue)) },
                    )

                    // Font weight
                    AdjustableSlider(
                        label = stringResource(R.string.speed_widget_weight),
                        valueText = "${weightValue.roundToInt()}",
                        value = weightValue,
                        valueRange = MIN_WEIGHT.toFloat()..MAX_WEIGHT.toFloat(),
                        step = 100f,
                        onValueChange = { weightValue = it },
                        onCommit = { onChange(copy(weight = weightValue.roundToInt())) },
                    )

                    // Font size
                    AdjustableSlider(
                        label = stringResource(R.string.speed_widget_size),
                        valueText = "${sizeValue.roundToInt()}%",
                        value = sizeValue,
                        valueRange = MIN_SIZE_PERCENT.toFloat()..MAX_SIZE_PERCENT.toFloat(),
                        step = 5f,
                        onValueChange = { sizeValue = it },
                        onCommit = { onChange(copy(sizePercent = sizeValue.roundToInt())) },
                    )
                }
            }
        }
    }

    @Composable
    override fun summary(): String = "$weight · $sizePercent%"

    /** The speed's font size in dp: its share of the pill height, scaled by the size setting. */
    private fun fontDp(heightDp: Int): Float = heightDp * TEXT_FRACTION * sizePercent / PERCENT

    companion object : SweWidgetType {
        const val DEFAULT_WEIGHT = 700
        const val DEFAULT_SIZE_PERCENT = 100
        const val MIN_WEIGHT = 100
        const val MAX_WEIGHT = 1000
        const val MIN_SIZE_PERCENT = 50
        const val MAX_SIZE_PERCENT = 150

        /**
         * The widest string this widget can show. Speed can reach "1024.0 KB/s" at the boundary
         * before the formatter switches to MB/s, and hypothetically "9999.9 MB/s" at 10 Gbps;
         * both are six numeric digits, so "9999.9 MB/s" covers the worst of the two without ever
         * clipping the text against the pill's edge.
         */
        private const val WORST_CASE = "9999.9 MB/s"
        private const val TEXT_FRACTION = 0.5f

        /** Horizontal padding per side when a background is set, as a fraction of the pill height. */
        private const val BACKGROUND_PADDING_FRACTION = 0.12f

        private const val TAG = "speed"

        override val tag: String = TAG
        override val icon: ImageVector = Icons.Rounded.Speed
        override val titleRes: Int = R.string.speed_widget_title

        override fun create(): SweWidget = SpeedWidget()

        override fun fromJson(id: String, obj: JSONObject): SweWidget = clamped(
            id = id,
            color = obj.color("color"),
            backgroundColor = obj.color("backgroundColor"),
            width = obj.optDouble("width", ROBOTO_FLEX_DEFAULT_WIDTH.toDouble()).toFloat(),
            weight = obj.optInt("weight", DEFAULT_WEIGHT),
            sizePercent = obj.optInt("sizePercent", DEFAULT_SIZE_PERCENT),
        )

        /** A speed widget with width, weight and size forced into their valid ranges. */
        fun clamped(
            id: String,
            color: CutoutColor?,
            width: Float,
            weight: Int,
            sizePercent: Int,
            backgroundColor: CutoutColor? = null,
        ): SpeedWidget =
            SpeedWidget(
                id = id,
                color = color,
                backgroundColor = backgroundColor,
                width = width.coerceIn(ROBOTO_FLEX_MIN_WIDTH, ROBOTO_FLEX_MAX_WIDTH),
                weight = weight.coerceIn(MIN_WEIGHT, MAX_WEIGHT),
                sizePercent = sizePercent.coerceIn(MIN_SIZE_PERCENT, MAX_SIZE_PERCENT),
            )
    }
}

/**
 * Formats a speed in bytes per second as KB/s or MB/s, switching to MB/s at 1024 KB (1 MB).
 * Tabular figures in the widget's own TextStyle keep the digits steady across updates; this
 * function only picks the unit and the number of decimals.
 */
private fun formatSpeed(bytesPerSecond: Long): String {
    if (bytesPerSecond <= 0L) return "0 KB/s"
    val kb = bytesPerSecond / 1024.0
    return if (kb >= 1024.0) {
        "%.1f MB/s".format(kb / 1024.0)
    } else {
        "%.1f KB/s".format(kb)
    }
}