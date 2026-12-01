package com.ekoehler.expressivecutout.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.data.IslandStyle
import com.ekoehler.expressivecutout.overlay.SAMSUNG_ARC_FILL_COLOR
import com.ekoehler.expressivecutout.overlay.SAMSUNG_ARC_STROKE_COLOR
import com.ekoehler.expressivecutout.overlay.SAMSUNG_BADGE_INSET_FRACTION
import com.ekoehler.expressivecutout.overlay.SAMSUNG_BADGE_SIZE_FRACTION
import com.ekoehler.expressivecutout.overlay.SAMSUNG_PILL_BACKGROUND
import com.ekoehler.expressivecutout.overlay.SAMSUNG_PILL_STROKE_COLOR
import com.ekoehler.expressivecutout.overlay.SAMSUNG_TIMER_BADGE_COLOR
import com.ekoehler.expressivecutout.overlay.drawSamsungSquircleSideArc
import com.ekoehler.expressivecutout.overlay.oneUiSquirclePath
import com.ekoehler.expressivecutout.overlay.samsungNowBarPillPath

/**
 * Side-by-side visual picker for the collapsed island appearance: the app's customisable standard
 * cutout vs. the 1:1 Samsung Galaxy S27 / One UI Now Bar preset.
 */
@Composable
fun IslandStylePicker(
    selected: IslandStyle,
    onSelect: (IslandStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StyleOption(
            style = IslandStyle.STANDARD,
            label = stringResource(R.string.appearance_island_style_standard),
            selected = selected == IslandStyle.STANDARD,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
        StyleOption(
            style = IslandStyle.SAMSUNG_NOW_BAR,
            label = stringResource(R.string.appearance_island_style_samsung),
            selected = selected == IslandStyle.SAMSUNG_NOW_BAR,
            onSelect = onSelect,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StyleOption(
    style: IslandStyle,
    label: String,
    selected: Boolean,
    onSelect: (IslandStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val cardBg = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHigh
    val accent = scheme.primary
    val statusBarBg = Color(0xFF14171A)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(style) })
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2.35f),
        ) {
            // Miniature dark status bar backdrop so both pill silhouette and hairline strokes read clearly.
            val bgCorner = size.height * 0.28f
            drawRoundRect(
                color = statusBarBg,
                size = size,
                cornerRadius = CornerRadius(bgCorner, bgCorner),
            )
            if (style == IslandStyle.STANDARD) {
                drawStandardPreview(accent)
            } else {
                drawSamsungNowBarPreview()
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) scheme.primary else scheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

private fun DrawScope.drawStandardPreview(accent: Color) {
    val pillH = size.height * 0.44f
    val pillW = size.width * 0.62f
    val left = (size.width - pillW) / 2f
    val top = (size.height - pillH) / 2f
    val radius = pillH / 2f

    drawRoundRect(
        color = Color(0xFF0A0A0A),
        topLeft = Offset(left, top),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(radius, radius),
    )
    // Circular badge (standard look)
    val badgeD = pillH * 0.72f
    val badgeCenter = Offset(left + pillH * 0.16f + badgeD / 2f, top + pillH / 2f)
    drawCircle(color = accent.copy(alpha = 0.24f), radius = badgeD / 2f, center = badgeCenter)
    drawCircle(color = accent, radius = badgeD * 0.24f, center = badgeCenter)

    // Simple trailing pill bar
    val barW = pillW * 0.20f
    val barH = pillH * 0.22f
    drawRoundRect(
        color = Color.White.copy(alpha = 0.85f),
        topLeft = Offset(left + pillW - pillH * 0.24f - barW, top + (pillH - barH) / 2f),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barH / 2f, barH / 2f),
    )
}

private fun DrawScope.drawSamsungNowBarPreview() {
    val pillH = size.height * 0.48f
    val pillW = size.width * 0.62f
    val left = (size.width - pillW) / 2f
    val top = (size.height - pillH) / 2f
    val centerY = top + pillH / 2f

    // Parallel squircle stacked-card side arcs (left & right) matching the video reference
    val gap = pillH * 0.08f
    val thickness = pillH * 0.105f
    val arcStroke = (pillH * 0.042f).coerceAtLeast(1f)
    drawSamsungSquircleSideArc(
        pillLeft = left,
        pillTop = top,
        pillWidth = pillW,
        pillHeight = pillH,
        gapPx = gap,
        thicknessPx = thickness,
        isLeft = true,
        alpha = 1f,
        strokeWidthPx = arcStroke,
        fillColor = SAMSUNG_ARC_FILL_COLOR,
        strokeColor = SAMSUNG_ARC_STROKE_COLOR,
    )
    drawSamsungSquircleSideArc(
        pillLeft = left,
        pillTop = top,
        pillWidth = pillW,
        pillHeight = pillH,
        gapPx = gap,
        thicknessPx = thickness,
        isLeft = false,
        alpha = 1f,
        strokeWidthPx = arcStroke,
        fillColor = SAMSUNG_ARC_FILL_COLOR,
        strokeColor = SAMSUNG_ARC_STROKE_COLOR,
    )

    // Pure black squircle-ended main capsule + crisp translucent hairline stroke
    val pillStroke = (pillH * 0.052f).coerceAtLeast(1.2f)
    val pillPath = samsungNowBarPillPath(left = left, top = top, width = pillW, height = pillH)
    drawPath(path = pillPath, color = SAMSUNG_PILL_BACKGROUND)
    drawPath(path = pillPath, color = SAMSUNG_PILL_STROKE_COLOR, style = Stroke(width = pillStroke))

    // Fitted 85.5% One UI Squircle icon badge with uniform 7.25% black padding
    val badgeSize = pillH * SAMSUNG_BADGE_SIZE_FRACTION
    val badgeLeft = left + pillH * SAMSUNG_BADGE_INSET_FRACTION
    val badgeTop = top + (pillH - badgeSize) / 2f
    drawPath(
        path = oneUiSquirclePath(badgeLeft, badgeTop, badgeSize, badgeSize),
        color = SAMSUNG_TIMER_BADGE_COLOR,
    )
    // Miniature white hourglass glyph inside the squircle
    val gx = badgeLeft + badgeSize / 2f
    val gy = badgeTop + badgeSize / 2f
    val gw = badgeSize * 0.21f
    val gh = badgeSize * 0.25f
    val hourglass = Path().apply {
        moveTo(gx - gw, gy - gh)
        lineTo(gx + gw, gy - gh)
        lineTo(gx, gy)
        lineTo(gx + gw, gy + gh)
        lineTo(gx - gw, gy + gh)
        lineTo(gx, gy)
        close()
    }
    drawPath(
        path = hourglass,
        color = Color.White,
        style = Stroke(
            width = (badgeSize * 0.105f).coerceAtLeast(1.2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )

    // Clean white trailing label indicator
    val barW = pillW * 0.22f
    val barH = pillH * 0.20f
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(left + pillW - pillH * 0.26f - barW, centerY - barH / 2f),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barH / 2f, barH / 2f),
    )
}
