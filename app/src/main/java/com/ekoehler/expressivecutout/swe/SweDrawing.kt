package com.ekoehler.expressivecutout.swe

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_DEFAULT_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MAX_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MIN_WIDTH

/** Ink on a light fill. Same value the rest of the overlay uses; the pill is colour-exempt. */
private val INK_DARK = Color(0xFF0A0A0A)

/** Ink on a dark fill. */
private val INK_LIGHT = Color(0xFFF5F5F5)

/** Divisor that turns a percentage setting into a fraction. */
internal const val PERCENT = 100f

/** Extra room on a measured string so layout rounding and the real font never clip it. */
private const val MEASURE_SAFETY = 1.06f

/** Measures [text] at [sizeDp] in [typeface], in dp, with [MEASURE_SAFETY] on top. */
internal fun measureDp(text: String, sizeDp: Float, density: Float, typeface: Typeface, scaleX: Float = 1f): Float {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sizeDp * density
        this.typeface = typeface
        textScaleX = scaleX
    }
    return paint.measureText(text) / density * MEASURE_SAFETY
}

/** How far a Roboto Flex label's rendered width swings from normal at the narrowest / widest `wdth`. */
private const val WIDTH_SWING = 0.3f

/** The Paint `textScaleX` that stands in for Roboto Flex at `wdth` [width] when calling [measureDp]. */
internal fun robotoFlexScaleX(width: Float): Float {
    val clamped = width.coerceIn(ROBOTO_FLEX_MIN_WIDTH, ROBOTO_FLEX_MAX_WIDTH)
    val span = if (clamped <= ROBOTO_FLEX_DEFAULT_WIDTH) ROBOTO_FLEX_DEFAULT_WIDTH - ROBOTO_FLEX_MIN_WIDTH
    else ROBOTO_FLEX_MAX_WIDTH - ROBOTO_FLEX_DEFAULT_WIDTH
    return 1f + (clamped - ROBOTO_FLEX_DEFAULT_WIDTH) / span * WIDTH_SWING
}

/** Corner radius between neighbouring backgrounds, as a fraction of the pill height. */
private const val GROUP_INNER_CORNER_FRACTION = 0.06f

/**
 * The background shape for a widget at [position] in a run of backgrounds: [single] when alone,
 * otherwise fully rounded on the outer ends of the run and small between neighbours.
 */
internal fun sweBackgroundShape(position: SweGroupPosition, heightDp: Int, single: RoundedCornerShape): RoundedCornerShape {
    if (position == SweGroupPosition.SINGLE) {
        return single
    }
    val outer = CornerSize(50)
    val inner = CornerSize((heightDp * GROUP_INNER_CORNER_FRACTION).dp)
    val start = if (position == SweGroupPosition.START) outer else inner
    val end = if (position == SweGroupPosition.END) outer else inner
    return RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start)
}

/** Dark ink on a light [fill], light ink on a dark one. */
internal fun inkOn(fill: Color): Color = if (fill.luminance() > 0.5f) INK_DARK else INK_LIGHT
