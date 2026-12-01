package com.ekoehler.expressivecutout.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

/** Pure solid black fill matching Samsung Galaxy S27 / One UI Now Bar compact pill. */
internal val SAMSUNG_PILL_BACKGROUND = Color.Black

/** Subtle translucent light-gray/white hairline stroke separating the black pill from dark status bars. */
internal const val SAMSUNG_PILL_STROKE_WIDTH_DP = 1.25f
internal val SAMSUNG_PILL_STROKE_COLOR = Color.White.copy(alpha = 0.34f)

/** Recessed stacked-card concentric side arcs: dark translucent fill + slightly softer hairline rim. */
internal val SAMSUNG_ARC_FILL_COLOR = Color(0xD9000000)
internal const val SAMSUNG_ARC_STROKE_WIDTH_DP = 1.0f
internal val SAMSUNG_ARC_STROKE_COLOR = Color.White.copy(alpha = 0.28f)

/** Signature One UI Clock / Timer squircle accent seen in the Galaxy S27 Now Bar reference. */
internal val SAMSUNG_TIMER_BADGE_COLOR = Color(0xFF6B66F0)

/**
 * Compact badge proportions measured directly from the Galaxy S27 Now Bar reference image:
 * icon height = 85.5% of pill height, with uniform 7.25% black padding on top, bottom, and left
 * (`(1.0 - 0.855) / 2 = 0.0725`).
 */
internal const val SAMSUNG_BADGE_SIZE_FRACTION = 0.855f
internal const val SAMSUNG_BADGE_INSET_FRACTION = 0.0725f
internal const val SAMSUNG_BADGE_ICON_FRACTION = 0.50f
internal const val SAMSUNG_TRAILING_INSET_FRACTION = 0.24f

/**
 * Sub-pixel fitted cubic Bezier parameters for the Samsung Now Bar main pill's squircle endcaps
 * (fitted to the Galaxy S27 Now Bar closeup at RMSE = 0.27 px, vs 0.77 px for circular corners).
 *
 * Each endcap spans `capW = R * SAMSUNG_PILL_CAP_WIDTH_FACTOR` horizontally (`R = height / 2`),
 * with control points at `(capW * CX, 0)` and `(0, R * CY)` relative to each bounding corner.
 * Unlike semicircular ends, this creates the fuller, flatter-sided One UI squircle silhouette
 * parallel to the squircle icon inside the pill.
 */
internal const val SAMSUNG_PILL_CAP_WIDTH_FACTOR = 0.96f
internal const val SAMSUNG_PILL_BEZIER_CX = 0.40f
internal const val SAMSUNG_PILL_BEZIER_CY = 0.18f

/** Fitted One UI squircle icon corner handle factor (relative to full icon box width; RMSE = 0.26 px). */
internal const val ONE_UI_ICON_SQUIRCLE_C = 0.135f

/**
 * Starting Bezier parameter `t` on the top/bottom quarter endcap (`t = 0` at top/bottom horizontal
 * join, `t = 1` at the vertical midline) for the concentric side arcs. `t = 0.75` yields a ~68%
 * vertical span matching the SamMobile One UI 9.5 video frames.
 */
internal const val SAMSUNG_SIDE_ARC_T_START = 0.75f

/**
 * Samsung One UI icon squircle (continuous superellipse) mask fitted to the reference image.
 */
object OneUiSquircleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(oneUiSquirclePath(left = 0f, top = 0f, width = size.width, height = size.height))
}

/**
 * Main compact pill silhouette for Samsung Galaxy S27 / One UI Now Bar: flat top and bottom edges
 * joined smoothly into One UI squircle endcaps (NOT semicircular `RoundedCornerShape(50%)`), so the
 * outer rim runs strictly parallel to the One UI Squircle icon inside it.
 */
object SamsungNowBarPillShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(samsungNowBarPillPath(left = 0f, top = 0f, width = size.width, height = size.height))
}

/** Builds the Samsung Now Bar squircle-ended pill [Path] inside `(left, top, left+width, top+height)`. */
internal fun samsungNowBarPillPath(left: Float, top: Float, width: Float, height: Float): Path {
    val r = height / 2f
    val capW = (r * SAMSUNG_PILL_CAP_WIDTH_FACTOR).coerceAtMost(width / 2f)
    val cx = SAMSUNG_PILL_BEZIER_CX
    val cy = SAMSUNG_PILL_BEZIER_CY
    val x0 = left
    val y0 = top
    val x1 = left + width
    val y1 = top + height
    val ym = top + r
    return Path().apply {
        moveTo(x0 + capW, y0)
        lineTo(x1 - capW, y0)
        // Top-right squircle quarter
        cubicTo(
            x1 - capW * cx, y0,
            x1, y0 + r * cy,
            x1, ym,
        )
        // Bottom-right squircle quarter
        cubicTo(
            x1, y1 - r * cy,
            x1 - capW * cx, y1,
            x1 - capW, y1,
        )
        lineTo(x0 + capW, y1)
        // Bottom-left squircle quarter
        cubicTo(
            x0 + capW * cx, y1,
            x0, y1 - r * cy,
            x0, ym,
        )
        // Top-left squircle quarter
        cubicTo(
            x0, y0 + r * cy,
            x0 + capW * cx, y0,
            x0 + capW, y0,
        )
        close()
    }
}

/** Builds the Samsung One UI squircle [Path] inside the rectangle `(left, top, left+width, top+height)`. */
internal fun oneUiSquirclePath(left: Float, top: Float, width: Float, height: Float): Path {
    val c = ONE_UI_ICON_SQUIRCLE_C
    val x0 = left
    val y0 = top
    val w = width
    val h = height
    return Path().apply {
        moveTo(x0 + w * 0.5f, y0)
        cubicTo(
            x0 + w * (1f - c), y0,
            x0 + w, y0 + h * c,
            x0 + w, y0 + h * 0.5f,
        )
        cubicTo(
            x0 + w, y0 + h * (1f - c),
            x0 + w * (1f - c), y0 + h,
            x0 + w * 0.5f, y0 + h,
        )
        cubicTo(
            x0 + w * c, y0 + h,
            x0, y0 + h * (1f - c),
            x0, y0 + h * 0.5f,
        )
        cubicTo(
            x0, y0 + h * c,
            x0 + w * c, y0,
            x0 + w * 0.5f, y0,
        )
        close()
    }
}

/** Pure-math side arc dimensions derived from the main pill height. */
internal data class SamsungSideArcGeometry(
    val pillRadiusPx: Float,
    val gapPx: Float,
    val thicknessPx: Float,
    val innerRadiusPx: Float,
    val outerRadiusPx: Float,
    val tStart: Float,
) {
    /** Total horizontal protrusion past the pill's outer left/right edge. */
    val overhangPx: Float get() = gapPx + thicknessPx
}

/** Computes 1:1 parallel side arc dimensions in px for a pill [pillHeightPx] tall. */
internal fun samsungSideArcGeometry(
    pillHeightPx: Float,
    density: Float,
): SamsungSideArcGeometry {
    val pillRadius = pillHeightPx / 2f
    val gap = (pillHeightPx * 0.072f).coerceIn(2.0f * density, 3.6f * density)
    val thickness = (pillHeightPx * 0.102f).coerceIn(2.8f * density, 4.4f * density)
    val inner = pillRadius + gap
    val outer = inner + thickness
    return SamsungSideArcGeometry(
        pillRadiusPx = pillRadius,
        gapPx = gap,
        thicknessPx = thickness,
        innerRadiusPx = inner,
        outerRadiusPx = outer,
        tStart = SAMSUNG_SIDE_ARC_T_START,
    )
}

/**
 * Resolves which side arcs to render `(showLeft, showRight)`.
 *
 * When multiple live activities exist ([hasLeftSibling] or [hasRightSibling]), strictly mirrors
 * Samsung's dynamic stack position so the arcs accurately indicate swipeable directions. When only
 * a single activity is active, shows decorative arcs on both sides iff [alwaysShowForSingle] is on.
 */
internal fun samsungSideArcVisibility(
    hasLeftSibling: Boolean,
    hasRightSibling: Boolean,
    alwaysShowForSingle: Boolean,
): Pair<Boolean, Boolean> = when {
    hasLeftSibling || hasRightSibling -> hasLeftSibling to hasRightSibling
    alwaysShowForSingle -> true to true
    else -> false to false
}

/**
 * Total horizontal overhang (dp, per side) needed outside the pill to draw a parallel side arc
 * plus its hairline stroke without clipping. Shared by [IslandOverlayController] and [DynamicIsland].
 */
internal fun samsungSideArcOverhangDp(pillHeightDp: Int): Float {
    val gap = (pillHeightDp * 0.072f).coerceIn(2.0f, 3.6f)
    val thickness = (pillHeightDp * 0.102f).coerceIn(2.8f, 4.4f)
    return gap + thickness + SAMSUNG_ARC_STROKE_WIDTH_DP + 1f
}

/** One sampled point + outward unit normal on the squircle pill's left or right endcap. */
private data class EndcapSample(
    val x: Float,
    val y: Float,
    val nx: Float,
    val ny: Float,
)

/**
 * Evaluates the top-left squircle quarter Bezier at `t` in `[0, 1]` (`0` = top join, `1` = left
 * midline) in local coordinates relative to `(pillLeft, pillTop)`.
 */
private fun evalTopLeftQuarter(t: Float, capW: Float, r: Float): EndcapSample {
    val mt = 1f - t
    val p1x = capW * SAMSUNG_PILL_BEZIER_CX
    val p2y = r * SAMSUNG_PILL_BEZIER_CY
    val x = mt * mt * mt * capW + 3f * mt * mt * t * p1x
    val y = 3f * mt * t * t * p2y + t * t * t * r
    val dx = -3f * mt * mt * capW + 3f * (mt * mt - 2f * mt * t) * p1x
    val dy = 3f * (2f * mt * t - t * t) * p2y + 3f * t * t * r
    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1e-5f)
    // Tangent goes left-and-down (dx < 0, dy > 0), so outward normal pointing left-and-up is (-dy, dx).
    return EndcapSample(x = x, y = y, nx = -dy / len, ny = dx / len)
}

/**
 * Builds a G1-continuous closed side-arc [Path] computed as the exact parallel normal offset of
 * [SamsungNowBarPillShape]'s squircle endcap, so the gap between the squircle pill and the side arc
 * stays strictly uniform from top tip to middle to bottom tip.
 */
internal fun samsungSquircleSideArcPath(
    pillLeft: Float,
    pillTop: Float,
    pillWidth: Float,
    pillHeight: Float,
    gapPx: Float,
    thicknessPx: Float,
    isLeft: Boolean,
    tStart: Float = SAMSUNG_SIDE_ARC_T_START,
    halfSteps: Int = 12,
): Path {
    val r = pillHeight / 2f
    val capW = (r * SAMSUNG_PILL_CAP_WIDTH_FACTOR).coerceAtMost(pillWidth / 2f)
    val outerOffset = gapPx + thicknessPx
    val midOffset = gapPx + thicknessPx / 2f
    val capRadius = (thicknessPx / 2f).coerceAtLeast(0.5f)

    // Sample the left endcap clockwise: bottom shoulder (tStart) -> left midline (1.0) -> top shoulder (tStart).
    val samples = ArrayList<EndcapSample>(halfSteps * 2 + 1)
    // Bottom half: t from tStart -> 1.0 (excluding 1.0 to avoid duplicate midpoint)
    for (i in 0 until halfSteps) {
        val t = tStart + (1f - tStart) * (i.toFloat() / halfSteps)
        val top = evalTopLeftQuarter(t, capW, r)
        samples.add(EndcapSample(x = top.x, y = pillHeight - top.y, nx = top.nx, ny = -top.ny))
    }
    // Midline point at t = 1.0
    samples.add(EndcapSample(x = 0f, y = r, nx = -1f, ny = 0f))
    // Top half: t from 1.0 -> tStart (excluding 1.0)
    for (i in 1..halfSteps) {
        val t = 1f - (1f - tStart) * (i.toFloat() / halfSteps)
        samples.add(evalTopLeftQuarter(t, capW, r))
    }

    // For right side, mirror horizontally and reverse order so the contour still runs clockwise
    // (top-right shoulder -> right midline -> bottom-right shoulder).
    val ordered = if (isLeft) {
        samples.map { s ->
            EndcapSample(x = pillLeft + s.x, y = pillTop + s.y, nx = s.nx, ny = s.ny)
        }
    } else {
        samples.asReversed().map { s ->
            EndcapSample(x = pillLeft + pillWidth - s.x, y = pillTop + s.y, nx = -s.nx, ny = s.ny)
        }
    }

    val first = ordered.first()
    val last = ordered.last()

    fun angleDeg(nx: Float, ny: Float): Float = (atan2(ny.toDouble(), nx.toDouble()) * 180.0 / PI).toFloat()

    val endCapCenterX = last.x + last.nx * midOffset
    val endCapCenterY = last.y + last.ny * midOffset
    val endCapRect = Rect(
        left = endCapCenterX - capRadius,
        top = endCapCenterY - capRadius,
        right = endCapCenterX + capRadius,
        bottom = endCapCenterY + capRadius,
    )

    val startCapCenterX = first.x + first.nx * midOffset
    val startCapCenterY = first.y + first.ny * midOffset
    val startCapRect = Rect(
        left = startCapCenterX - capRadius,
        top = startCapCenterY - capRadius,
        right = startCapCenterX + capRadius,
        bottom = startCapCenterY + capRadius,
    )

    return Path().apply {
        // Outer offset curve clockwise (first -> last)
        moveTo(first.x + first.nx * outerOffset, first.y + first.ny * outerOffset)
        for (i in 1 until ordered.size) {
            val s = ordered[i]
            lineTo(s.x + s.nx * outerOffset, s.y + s.ny * outerOffset)
        }
        // Semicircular end cap at `last` (outer -> inner, +180° clockwise)
        arcTo(endCapRect, angleDeg(last.nx, last.ny), 180f, forceMoveTo = false)
        // Inner offset curve counter-clockwise (last -> first)
        for (i in ordered.lastIndex - 1 downTo 0) {
            val s = ordered[i]
            lineTo(s.x + s.nx * gapPx, s.y + s.ny * gapPx)
        }
        // Semicircular start cap at `first` (inner -> outer, +180° clockwise)
        arcTo(startCapRect, angleDeg(-first.nx, -first.ny), 180f, forceMoveTo = false)
        close()
    }
}

/** Draws one parallel squircle side arc with Samsung's translucent dark fill and hairline outline. */
internal fun DrawScope.drawSamsungSquircleSideArc(
    pillLeft: Float,
    pillTop: Float,
    pillWidth: Float,
    pillHeight: Float,
    gapPx: Float,
    thicknessPx: Float,
    isLeft: Boolean,
    alpha: Float,
    strokeWidthPx: Float,
    fillColor: Color = SAMSUNG_ARC_FILL_COLOR,
    strokeColor: Color = SAMSUNG_ARC_STROKE_COLOR,
) {
    if (alpha <= 0.01f) return
    val path = samsungSquircleSideArcPath(
        pillLeft = pillLeft,
        pillTop = pillTop,
        pillWidth = pillWidth,
        pillHeight = pillHeight,
        gapPx = gapPx,
        thicknessPx = thicknessPx,
        isLeft = isLeft,
    )
    drawPath(path = path, color = fillColor.copy(alpha = fillColor.alpha * alpha))
    drawPath(
        path = path,
        color = strokeColor.copy(alpha = strokeColor.alpha * alpha),
        style = Stroke(width = strokeWidthPx),
    )
}

/**
 * Draws the parallel stacked-card side arcs peeking out beside the collapsed Samsung Now Bar pill.
 * Sized to `pillWidth + 2 * overhang` by `pillHeight` and centred on the pill so the arcs remain
 * strictly parallel to the pill's squircle endcaps as it animates.
 */
@Composable
internal fun SamsungSideArcs(
    pillWidth: Dp,
    pillHeight: Dp,
    overhang: Dp,
    leftProgress: Float,
    rightProgress: Float,
    modifier: Modifier = Modifier,
) {
    val totalWidth = pillWidth + overhang * 2
    Canvas(modifier = modifier.size(totalWidth, pillHeight)) {
        val pillH = size.height
        if (pillH <= 0f) return@Canvas
        val geom = samsungSideArcGeometry(pillHeightPx = pillH, density = density)
        val strokePx = SAMSUNG_ARC_STROKE_WIDTH_DP.dp.toPx()
        val overhangPx = overhang.toPx()
        val pillW = (size.width - overhangPx * 2f).coerceAtLeast(pillH)
        val tuckMaxPx = geom.overhangPx * 0.75f

        if (leftProgress > 0.01f) {
            val tuckX = tuckMaxPx * (1f - leftProgress)
            withTransform({ translate(left = tuckX) }) {
                drawSamsungSquircleSideArc(
                    pillLeft = overhangPx,
                    pillTop = 0f,
                    pillWidth = pillW,
                    pillHeight = pillH,
                    gapPx = geom.gapPx,
                    thicknessPx = geom.thicknessPx,
                    isLeft = true,
                    alpha = leftProgress,
                    strokeWidthPx = strokePx,
                )
            }
        }
        if (rightProgress > 0.01f) {
            val tuckX = -tuckMaxPx * (1f - rightProgress)
            withTransform({ translate(left = tuckX) }) {
                drawSamsungSquircleSideArc(
                    pillLeft = overhangPx,
                    pillTop = 0f,
                    pillWidth = pillW,
                    pillHeight = pillH,
                    gapPx = geom.gapPx,
                    thicknessPx = geom.thicknessPx,
                    isLeft = false,
                    alpha = rightProgress,
                    strokeWidthPx = strokePx,
                )
            }
        }
    }
}
