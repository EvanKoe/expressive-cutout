package com.ekoehler.expressivecutout.overlay

import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.key
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.SimpleColorFilter
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieClipSpec
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.compose.rememberLottieDynamicProperties
import com.airbnb.lottie.compose.rememberLottieDynamicProperty
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import android.net.Uri
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.toUpperCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.ekoehler.expressivecutout.R
import com.ekoehler.expressivecutout.core.ActiveNavigationBus
import com.ekoehler.expressivecutout.core.CallAudioBus
import com.ekoehler.expressivecutout.core.MediaArtBus
import com.ekoehler.expressivecutout.core.MediaLike
import com.ekoehler.expressivecutout.core.MediaProgress
import com.ekoehler.expressivecutout.core.NowPlaying
import com.ekoehler.expressivecutout.core.NowPlayingBus
import com.ekoehler.expressivecutout.core.OnCall
import com.ekoehler.expressivecutout.core.OnCallBus
import com.ekoehler.expressivecutout.core.RunningTimerBus
import com.ekoehler.expressivecutout.core.TorchStateBus
import com.ekoehler.expressivecutout.data.ActionButtonAlignment
import com.ekoehler.expressivecutout.data.ActionButtonAnimation
import com.ekoehler.expressivecutout.data.ActionButtonStyle
import com.ekoehler.expressivecutout.data.SentAlignment
import com.ekoehler.expressivecutout.data.StatusDotSide
import com.ekoehler.expressivecutout.data.AnimationBounce
import com.ekoehler.expressivecutout.data.AnimationSpeed
import com.ekoehler.expressivecutout.data.AnimationStyle
import com.ekoehler.expressivecutout.data.AppearanceSettings
import com.ekoehler.expressivecutout.data.CenterShortcut
import com.ekoehler.expressivecutout.data.DEFAULT_CAMERA_RADIUS_DP
import com.ekoehler.expressivecutout.data.CutoutColor
import com.ekoehler.expressivecutout.data.EmptyPillInfoSettings
import com.ekoehler.expressivecutout.data.asEmptyInfoCutout
import com.ekoehler.expressivecutout.data.emptyInfoSideRoomDp
import com.ekoehler.expressivecutout.data.asHiddenEmptyCutout
import com.ekoehler.expressivecutout.data.BehaviourSettings
import com.ekoehler.expressivecutout.events.BatteryStatus
import com.ekoehler.expressivecutout.events.CellStatus
import com.ekoehler.expressivecutout.events.WifiStatus
import com.ekoehler.expressivecutout.data.GestureAction
import com.ekoehler.expressivecutout.data.IconSource
import com.ekoehler.expressivecutout.data.CALL_MAX_WIDTH_PERCENT
import com.ekoehler.expressivecutout.data.CALL_MIN_WIDTH_PERCENT
import com.ekoehler.expressivecutout.data.IslandDimensions
import com.ekoehler.expressivecutout.data.IslandLayout
import com.ekoehler.expressivecutout.data.IslandStyle
import com.ekoehler.expressivecutout.data.asCallCutout
import com.ekoehler.expressivecutout.data.asSplitCallCutout
import com.ekoehler.expressivecutout.data.asTinyCutout
import com.ekoehler.expressivecutout.data.MusicButtonStyle
import com.ekoehler.expressivecutout.data.MusicRightButtonAction
import com.ekoehler.expressivecutout.data.PermissionDotColors
import com.ekoehler.expressivecutout.data.PermissionDotPosition
import com.ekoehler.expressivecutout.data.SatellitePosition
import com.ekoehler.expressivecutout.data.ReplyInputStyle
import com.ekoehler.expressivecutout.service.ProgressData
import com.ekoehler.expressivecutout.system.HotspotState
import com.ekoehler.expressivecutout.system.PermissionUsage
import com.ekoehler.expressivecutout.service.UnreadCounts
import com.ekoehler.expressivecutout.swe.SweData
import com.ekoehler.expressivecutout.swe.inkOn
import com.ekoehler.expressivecutout.ui.components.groupedShape
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_DEFAULT_WIDTH
import com.ekoehler.expressivecutout.ui.components.ROBOTO_FLEX_MAX_WIDTH
import com.ekoehler.expressivecutout.ui.components.WavyProgressBar
import com.ekoehler.expressivecutout.ui.components.rememberRobotoFlexFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Text colours for a dark fill; on a light fill we swap in a dark text colour (see
 * contentColorFor).
 */
private val PILL_TEXT_COLOR = Color(0xFFF5F5F5)
private val PILL_TEXT_COLOR_DARK = Color(0xFF0A0A0A)

/** Fallback fill for a button asked to be [MusicButtonStyle.filled] before the user picks a colour. */
private val MUSIC_BUTTON_FILLED_DEFAULT = Color(0xFFE0E0E0)

/**
 * The expanded notification's progress bar: its thickness, and the gap holding it off the text
 * above.
 */
private const val PROGRESS_BAR_HEIGHT_DP = 8
private const val PROGRESS_BAR_TOP_GAP_DP = 6

/**
 * Vertical spacing added around the action row on top of the chip height itself. Must equal the
 * expanded column's own child spacing, or a notification with actions and one without end up with
 * their header rows at different heights.
 */
private const val ACTIONS_ROW_SPACING_DP = 12

/** How far the island must be dragged up or down before a vertical swipe fires its gesture action. */
private const val SWIPE_VERTICAL_THRESHOLD_DP = 24

/**
 * How far the expanded card may stretch downward under a swipe down. The overlay window keeps this
 * much extra height below the expanded card so the stretch is never clipped.
 */
internal const val PULL_STRETCH_MAX_DP = 16

/**
 * Drag distance, as a multiple of [PULL_STRETCH_MAX_DP], over which the stretch reaches about two
 * thirds of its maximum. Higher feels stiffer.
 */
private const val PULL_STRETCH_RESISTANCE = 3f

/** How far the island must be dragged sideways before releasing dismisses it. */
private const val SWIPE_DISMISS_THRESHOLD_DP = 90

/** How long the "reply sent" confirmation stays on screen before the reply is dispatched. */
private const val REPLY_SENT_FEEDBACK_MS = 900L

/** Time for the rotating album art to complete one full turn. */
private const val ALBUM_SPIN_MS = 8000

/**
 * The optional ring around the album cover, as fractions of the cover's own footprint: the stroke
 * itself, then the breathing space between it and the artwork. Kept proportional so the ring reads
 * the same on the collapsed pill and in the (larger) expanded layout.
 */
private const val ALBUM_STROKE_FRACTION = 0.055f
private const val ALBUM_STROKE_GAP_FRACTION = 0.06f


/**
 * The tuned baseline for the island's primary expand/collapse transition. Every tween-based
 * animation is expressed relative to this, so the user's single "animation duration" knob scales
 * them all in proportion (see `animScale` in DynamicIsland). Its default equals this value.
 */
private const val BASE_TRANSITION_MS = IslandMotion.BASE_TRANSITION_MS

/**
 * Extra height added to the expanded island when it shows action buttons, so the added row grows
 * downward instead of pushing the content up into the camera cutout: one chip row (at its configured
 * height) plus its spacing. The controller grows the host window by the same amount so it never clips.
 */
internal fun expandedActionsExtraDp(buttonHeightDp: Int): Int = buttonHeightDp + ACTIONS_ROW_SPACING_DP

/**
 * Calculates the total target height for an expanded notification card.
 * Ensures the height is at least the base expanded height (plus any action button extra height
 * and top margin offset beyond the default), and automatically adjusts upward if the measured
 * content height requires more space, so action buttons and multi-line text are never squished.
 */
internal fun calculateExpandedNotificationHeightDp(
    baseExpandedHeightDp: Int,
    topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP,
    measuredContentHeightDp: Int = 0,
    buttonHeightDp: Int = 0,
    hasActions: Boolean = false,
    maxHeightLimitDp: Int = Int.MAX_VALUE,
): Int {
    val baseExtra = if (hasActions) expandedActionsExtraDp(buttonHeightDp) else 0
    val topMarginExtra = maxOf(0, topMarginDp - IslandDimensions.DEFAULT_TOP_MARGIN_DP)
    val baseHeight = baseExpandedHeightDp + baseExtra + topMarginExtra
    if (measuredContentHeightDp > 0) {
        return maxOf(baseHeight, measuredContentHeightDp).coerceAtMost(maxHeightLimitDp)
    }
    return baseHeight
}

/**
 * Height of the music progress bar, matching Material 3's LinearProgressIndicator default track.
 */
private const val MEDIA_PROGRESS_HEIGHT_DP = 4

/**
 * Breathing room above and below the progress bar, on top of the column's own row spacing. Without
 * it the bar reads as glued to the album row above and the transport buttons below.
 */
private const val MEDIA_PROGRESS_GAP_DP = 6

/** Alpha applied to the progress bar's colour to derive its track, so one picked colour drives both. */
private const val MEDIA_PROGRESS_TRACK_ALPHA = 0.3f

/**
 * Extra height added to the expanded music tile when it shows the progress bar: the bar itself, its
 * own gap on each side, plus the spacing above it. Reserved separately from [expandedActionsExtraDp]
 * because the bar is a third row in the same column — without its own allowance the track text is
 * squeezed out of its slot and the bar, drawn after it, paints over the artist line.
 */
internal fun expandedMediaProgressExtraDp(): Int =
    MEDIA_PROGRESS_HEIGHT_DP + MEDIA_PROGRESS_GAP_DP * 2 + ACTIONS_ROW_SPACING_DP

/** The music tile's artwork/track row: the album badge's own size, which the text column matches. */
private const val MEDIA_CONTENT_ROW_HEIGHT_DP = 44

/** Bottom inset under the music tile's column, matching its layout's own bottom padding. */
private const val MEDIA_EXPANDED_BOTTOM_PADDING_DP = 16

/**
 * Extra height reserved for the expanded music tile only, on top of what its rows strictly measure.
 * The tile packs artwork, track text, the progress bar and the transport row into one column, and at
 * the bare content height they read as cramped against each other and the cutout.
 */
private const val MEDIA_EXPANDED_EXTRA_HEIGHT_DP = 40

/**
 * The expanded music tile's base height, taken from its own content rather than the user's expanded
 * height: the camera band, the artwork row, and the bottom inset. Its layout is a top-anchored column
 * with no filler, so a taller card would strand the controls above dead space and a shorter one would
 * squeeze them out of it entirely — hence the height knob is deliberately not applied here. The
 * progress bar and transport controls are added on top of this by the usual height bonuses.
 */
internal fun mediaExpandedBaseHeightDp(topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP): Int =
    topMarginDp + MEDIA_CONTENT_ROW_HEIGHT_DP + MEDIA_EXPANDED_BOTTOM_PADDING_DP +
        MEDIA_EXPANDED_EXTRA_HEIGHT_DP

/**
 * Bottom inset under the action chips (or the text column when there are none). Kept equal to the
 * expanded notification column's bottom padding so measured inner height converts back to island height.
 */
internal const val EXPANDED_NOTIFICATION_BOTTOM_PADDING_DP = 18

/** How far the "Pinned" tag is pulled in from the island's right edge, past the content padding. */
private const val PINNED_TAG_END_INSET_DP = 6

/** The scale animation grows from and shrinks to the island's right edge, where both controls sit. */
private val PIN_SWAP_ORIGIN = TransformOrigin(1f, 0.5f)

/**
 * Island height from the inner expanded column (icon/text + chips), plus the camera band and bottom
 * padding. [measuredInnerHeightDp] must not include those insets — that is what
 * [onGloballyPositioned] reports when padding sits outside the callback.
 *
 * When nothing has been measured yet, falls back to the configured expanded height plus a chip row
 * if [hasActions] so the first frame is not shorter than the chips.
 */
internal fun calculateExpandedNotificationHeightDp(
    baseExpandedHeightDp: Int,
    topMarginDp: Int = 36,
    measuredInnerHeightDp: Int = 0,
    buttonHeightDp: Int = 0,
    hasActions: Boolean = false,
    maxHeightLimitDp: Int = Int.MAX_VALUE,
    bottomPaddingDp: Int = EXPANDED_NOTIFICATION_BOTTOM_PADDING_DP,
): Int {
    if (measuredInnerHeightDp <= 0) {
        val fallback = baseExpandedHeightDp + if (hasActions) expandedActionsExtraDp(buttonHeightDp) else 0
        return fallback.coerceAtMost(maxHeightLimitDp)
    }

    return (topMarginDp + measuredInnerHeightDp + bottomPaddingDp)
        .coerceAtLeast(baseExpandedHeightDp)
        .coerceAtMost(maxHeightLimitDp)
}

/**
 * Estimates the total height needed to display an expanded notification given its text components,
 * actions, and progress state, providing a smooth precomputed height target before expansion.
 */
internal fun estimateNotificationContentHeightDp(
    topMarginDp: Int,
    titleLines: Int = 1,
    detailLines: Int = 1,
    secondaryLinesCount: Int = 0,
    hasHeader: Boolean = false,
    hasActions: Boolean = false,
    buttonHeightDp: Int = 44,
    hasProgress: Boolean = false,
    bottomPaddingDp: Int = EXPANDED_NOTIFICATION_BOTTOM_PADDING_DP,
): Int {
    val headerHeight = if (hasHeader) 16 else 0
    val titleHeight = maxOf(1, titleLines) * 24
    val detailHeight = maxOf(0, detailLines) * 20
    val secondaryHeight = if (secondaryLinesCount > 0) secondaryLinesCount * 20 else 0
    val progressHeight = if (hasProgress) (PROGRESS_BAR_HEIGHT_DP + PROGRESS_BAR_TOP_GAP_DP) else 0
    val textBlockHeight = headerHeight + titleHeight + detailHeight + secondaryHeight + progressHeight

    val contentRowHeight = maxOf(44, textBlockHeight)
    val actionsHeight = if (hasActions) (ACTIONS_ROW_SPACING_DP + buttonHeightDp) else 0

    return topMarginDp + contentRowHeight + actionsHeight + bottomPaddingDp
}

/**
 * A safe upper bound on the height the expanded "center" claims below the base expanded cutout. The
 * visible island fits its measured content exactly (see the height-bonus logic in [DynamicIsland]);
 * the controller reserves this for the host window and touchable region so they never clip the
 * tallest (labels-on) layout — the window being a touch taller than the content is invisible.
 */
internal const val CENTER_SHORTCUTS_EXTRA_DP = 135

/**
 * Gap between the camera cutout (cleared by a collapsed-pill-height band at the top) and the
 * center's content, used when fitting the island height to its measured shortcut row.
 */
private const val CENTER_TOP_GAP_DP = 8

/**
 * Maps the configured chip placement onto the [Row] arrangement that positions the chip row.
 * [ActionButtonAlignment.FULL] stretches the chips with weight rather than positioning them, so it
 * falls back to leading here (the arrangement is irrelevant once the chips fill the whole width).
 */
internal fun ActionButtonAlignment.toHorizontal(): Alignment.Horizontal = when (this) {
    ActionButtonAlignment.LEFT, ActionButtonAlignment.FULL -> Alignment.Start
    ActionButtonAlignment.CENTER -> Alignment.CenterHorizontally
    ActionButtonAlignment.RIGHT -> Alignment.End
}

/** Maps the configured "Sent" confirmation placement onto its [Row] arrangement. */
internal fun SentAlignment.toHorizontal(): Alignment.Horizontal = when (this) {
    SentAlignment.LEFT -> Alignment.Start
    SentAlignment.CENTER -> Alignment.CenterHorizontally
    SentAlignment.RIGHT -> Alignment.End
}

/**
 * Which of the pill's three faces is showing, used as the cross-fade key for the island's content.
 * Keying on [expanded] alone would swap an event for the resting empty pill in a single frame, so a
 * music tile losing the cutout (playback ending, or the player app coming to the foreground with
 * "Visible in player app" off) made its album cover vanish abruptly. Folding [emptyPill] into the
 * key cross-dissolves that swap in both directions.
 */
private data class IslandContentKey(
    val emptyPill: Boolean,
    val expanded: Boolean,
    /** The music tile's tiny "Mini player" pill, so toggling it cross-dissolves too. */
    val tiny: Boolean = false,
)

/**
 * The interactive overlay island. The hosting window is a fixed size; the island's size,
 * position and corners are all animated here in Compose, so expand/collapse never resizes the
 * window (which caused per-frame relayout jank). Tapping toggles expanded; [forcedExpanded]
 * locks the state (used by the settings preview).
 */
@Composable
fun DynamicIsland(
    event: IslandEvent?,
    collapsed: IslandDimensions,
    expanded: IslandDimensions,
    displayWidthDp: Int,
    displayWidthExactDp: Float = displayWidthDp.toFloat(),
    /**
     * The camera cutout's right edge in dp from the screen's horizontal centre, used only to hang
     * the music tile's tiny "Mini player" pill off the hole. Null when the device reports no cutout.
     */
    cameraRightEdgeDp: Float? = null,
    /**
     * The camera cutout's left edge in dp from the screen's horizontal centre (negative left of it),
     * which the status dot is parked beside. Null when the device reports no cutout.
     */
    cameraLeftEdgeDp: Float? = null,
    forcedExpanded: Boolean?,
    collapseTrigger: Long = 0L,
    isStickToCamera: Boolean = false,
    isRotation270: Boolean = false,
    snapGeometry: Boolean = false,
    offsetYDp: Int = 6,
    animationStyle: AnimationStyle,
    animationSpeed: AnimationSpeed,
    animationBounce: AnimationBounce,
    actionButtonAnimation: ActionButtonAnimation,
    animationDurationMs: Int,
    autoCollapse: Boolean,
    autoCollapseMs: Long,
    appearance: AppearanceSettings,
    showActions: Boolean,
    normalTap: GestureAction,
    normalSwipeUp: GestureAction,
    expandedTap: GestureAction,
    expandedSwipeUp: GestureAction,
    expandedSwipeDown: GestureAction,
    normalSwipeLeft: GestureAction,
    normalSwipeRight: GestureAction,
    expandedSwipeLeft: GestureAction,
    expandedSwipeRight: GestureAction,
    showsWhenEmpty: Boolean,
    /** Whether the resting pill is drawn; when false it is an invisible tap area of [hiddenEmptyWidthPercent]. */
    showEmptyCutout: Boolean = true,
    /** Width, in percent of the screen, of the invisible tap area used while [showEmptyCutout] is off. */
    hiddenEmptyWidthPercent: Int = BehaviourSettings.DEFAULT_HIDDEN_EMPTY_WIDTH_PERCENT,
    emptyInfo: EmptyPillInfoSettings = EmptyPillInfoSettings(),
    unreadCounts: UnreadCounts = UnreadCounts(),
    hotspot: HotspotState = HotspotState(),
    canTurnOffHotspot: Boolean = false,
    onTurnOffHotspot: () -> Unit = {},
    battery: BatteryStatus? = null,
    wifi: WifiStatus? = null,
    cell: CellStatus? = null,
    emptyOpensCenter: Boolean = false,
    centerShortcuts: List<CenterShortcut> = emptyList(),
    centerShowLabels: Boolean = true,
    centerFillContainers: Boolean = false,
    centerThemedIcons: Boolean = false,
    vibrateOnTap: Boolean = true,
    hapticsOnPop: Boolean = false,
    /** Whether system-event pills may draw the radiating status dot on their trailing edge. */
    statusDotEnabled: Boolean = true,
    /** Which side of the camera hole the status dot sits on. */
    statusDotSide: StatusDotSide = StatusDotSide.LEFT,
    permissionDotsEnabled: Boolean = false,
    permissionUsage: PermissionUsage = PermissionUsage(),
    permissionDotPosition: PermissionDotPosition = PermissionDotPosition.RIGHT,
    permissionDotColors: PermissionDotColors = PermissionDotColors(),
    permissionDotsVertical: Boolean = false,
    /** The event the pill displaced, shown in a bubble beside it, or null when the island is whole. */
    satellite: IslandEvent? = null,
    satellitePosition: SatellitePosition = SatellitePosition.RIGHT,
    onSatelliteClick: () -> Unit = {},
    /** Samsung Now Bar stacked-card side arc indicators: true iff sibling live activities exist on that side. */
    samsungHasLeftArc: Boolean = false,
    samsungHasRightArc: Boolean = false,
    onSamsungCycle: (Int) -> Unit = {},
    /** When true, runs Apple Dynamic Island gesture semantics: tap opens app, long-press expands. */
    appleBehaviourMode: Boolean = false,
    appleLongPressMs: Int = BehaviourSettings.DEFAULT_APPLE_LONG_PRESS_MS,
    onEmptyClick: () -> Unit = {},
    onCenterShortcut: (CenterShortcut) -> Unit = {},
    onExpandedChange: (Boolean) -> Unit,
    onActivate: () -> Unit,
    onOpenCall: () -> Unit = onActivate,
    onAction: (IslandAction) -> Unit,
    onReply: (IslandAction, String) -> Unit,
    onReplyActiveChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onPinToggle: () -> Unit = {},
) {
    var lastEvent by remember { mutableStateOf<IslandEvent?>(null) }
    if (event != null) {
        lastEvent = event
    }

    val shownEvent = lastEvent
    val emptyPill = event == null && showsWhenEmpty

    val initialExpandedState = if (forcedExpanded == false) false else (shownEvent?.initiallyExpanded ?: false)
    val tapExpandedState = remember(shownEvent?.id, forcedExpanded) { mutableStateOf(initialExpandedState) }
    var tapExpanded by tapExpandedState
    var centerInteraction by remember { mutableStateOf(0) }
    var replyingTo by remember(shownEvent?.id) { mutableStateOf<IslandAction?>(null) }
    val replying = replyingTo != null
    var sentReply by remember(shownEvent?.id) { mutableStateOf<Pair<IslandAction, String>?>(null) }
    val confirmingSent = sentReply != null
    val isCall = shownEvent?.call != null
    val liveCall by OnCallBus.state.collectAsStateWithLifecycle()
    val callIncoming = isCall && liveCall?.ongoing == false
    // A ringing call owns its own layout and never expands; a connected one opens into the call controls.
    val isNormalOnly = callIncoming || shownEvent?.normalOnly == true
    val centerExpanded = emptyPill && emptyOpensCenter && tapExpanded
    val isExpanded = when {
        forcedExpanded == false -> false
        emptyPill -> centerExpanded
        isNormalOnly -> false
        else -> forcedExpanded ?: tapExpanded
    }
    val emptyPillHidden = emptyPill && !isExpanded && !showEmptyCutout

    val boopScale = remember { Animatable(1f) }
    val pressExpand = remember { Animatable(0f) }
    val pullStretch = remember(shownEvent?.id) { Animatable(0f) }
    val pressWidens = actionButtonAnimation == ActionButtonAnimation.EXPAND
    val dismissOffsetX = remember(shownEvent?.id) { Animatable(0f) }
    // The collapsed cutout only gets the window treatment with no resting pill to slide back into.
    val windowDismiss = appearance.windowDismiss && !emptyPill && (isExpanded || !showsWhenEmpty)
    // Set when a window-mode swipe dismisses into the resting pill: the window then outlives the
    // island and shrinks into the pill, instead of vanishing and popping the pill in from a dot.
    var windowSettling by remember(shownEvent?.id) { mutableStateOf(false) }
    val canActivate = shownEvent?.contentIntent != null || shownEvent?.actionIntentAction != null
    val dismissIsland = {
        windowSettling = windowDismiss && showsWhenEmpty
        onDismiss()
    }
    val performGesture: (GestureAction) -> Unit = { action ->
        when (action) {
            GestureAction.EXPAND -> tapExpanded = true
            GestureAction.SHRINK -> tapExpanded = false
            GestureAction.OPEN_APP -> if (canActivate) {
                tapExpanded = false
                onActivate()
            }
            GestureAction.DISMISS -> dismissIsland()
            GestureAction.NONE -> Unit
        }
    }
    // Derived so only these two flips recompose, not every frame of the slide.
    val sliding by remember(dismissOffsetX) { derivedStateOf { dismissOffsetX.value != 0f } }
    val dismissGapOnStart by remember(dismissOffsetX) { derivedStateOf { dismissOffsetX.value > 0f } }
    val scope = rememberCoroutineScope()

    val animScale = animationDurationMs / BASE_TRANSITION_MS.toFloat()
    fun scaled(baseMs: Int) = (baseMs * animScale).roundToInt()

    val motion = remember(animationStyle, animationSpeed, animationBounce, animationDurationMs) {
        IslandMotion(animationStyle, animationSpeed, animationBounce, animationDurationMs)
    }
    // Faded rather than snapped, so a hidden pill opening into the center (or closing back) is seen
    // growing out of nothing and shrinking away instead of popping
    val hiddenPillAlpha by animateFloatAsState(
        targetValue = if (emptyPillHidden) 0f else 1f,
        animationSpec = motion.fade(),
        label = "hiddenPillAlpha",
    )
    // A shrink mid-pull restarts the drag detector without a release, so the stretch would stay on the normal pill
    LaunchedEffect(isExpanded) {
        if (!isExpanded && pullStretch.value != 0f) {
            pullStretch.animateTo(0f, motion.boop())
        }
        if (!isExpanded && dismissOffsetX.value != 0f && !windowSettling) {
            dismissOffsetX.snapTo(0f)
        }
    }

    LaunchedEffect(replying) { onReplyActiveChange(replying) }
    LaunchedEffect(isExpanded, event != null, emptyPill, emptyOpensCenter) {
        if (event != null || (emptyPill && emptyOpensCenter)) {
            onExpandedChange(isExpanded)
        }
    }

    LaunchedEffect(collapseTrigger) {
        if (collapseTrigger > 0L && forcedExpanded == null && isExpanded) {
            tapExpanded = false
            replyingTo = null
        }
        if (collapseTrigger > 0L && dismissOffsetX.value != 0f && !windowSettling) {
            dismissOffsetX.snapTo(0f)
        }
    }

    // Collapsing mid-swipe would shrink the island while it is translated aside, leaving a stray
    // half-faded pill on the edge of the screen; the timer restarts once it springs back.
    LaunchedEffect(tapExpanded, forcedExpanded, autoCollapse, autoCollapseMs, replying, confirmingSent, centerInteraction, sliding, appleBehaviourMode) {
        if (!appleBehaviourMode && forcedExpanded == null && tapExpanded && autoCollapse && !replying && !confirmingSent && !sliding) {
            delay(autoCollapseMs)
            tapExpanded = false
        }
    }

    val hasActions = showActions && (shownEvent?.actions?.isNotEmpty() == true)
    val hasMediaControls = shownEvent?.media?.showControls == true
    val hasMediaProgress = shownEvent?.media?.showProgress == true
    val hasCallActions = shownEvent?.call?.showActions == true && (shownEvent?.actions?.isNotEmpty() == true)
    val hasTimerActions = shownEvent?.timer?.showActions == true && (shownEvent?.actions?.isNotEmpty() == true)
    val callTwoRow = callIncoming && shownEvent?.call?.incomingExpandedLayout == true && hasCallActions
    val callTrailingButtons = when {
        !isCall || !hasCallActions -> 0
        callTwoRow -> 0
        callIncoming -> 2
        else -> 1
    }

    val density = LocalDensity.current.density

    // "Mini player" / "Mini call": while music plays or a call is connected, the normal cutout
    // shrinks to a tiny pill. Every other event keeps the normal (or expanded) cutout the user chose.
    val isTiny = !emptyPill && !isExpanded &&
        shownEvent?.usesTinyCutout(callOngoing = liveCall?.ongoing == true) == true

    // A connected call splits in two: a narrow pill and the detached hang-up capsule beside it.
    // Never beside the resting empty pill: the dialer taking the call full screen clears the cutout
    // while [shownEvent] still holds the call, and the capsule would hang on beside nothing.
    val callSplit = !emptyPill && usesSplitCallCutout(
        event = shownEvent,
        callOngoing = liveCall?.ongoing == true,
        expanded = isExpanded,
        tiny = isTiny,
    )
    val callWidthPercent = remember(
        isCall, shownEvent?.label, callTrailingButtons, callIncoming, displayWidthDp, density,
    ) {
        if (isCall) {
            callCutoutWidthPercent(shownEvent.label, callTrailingButtons, callIncoming, displayWidthDp, density)
        } else {
            CALL_MIN_WIDTH_PERCENT
        }
    }
    val callLongClock = callClockCarriesHours(liveCall?.startTimeMs)
    val callSplitContentDp = remember(collapsed.heightDp, density, callLongClock) {
        callSplitContentWidthDp(collapsed.heightDp, density, callLongClock)
    }

    // The dots belong on the collapsed pill only: the expanded card keeps its top clear for the
    // camera, the call cutout already fills its trailing edge with the hang-up button, and the
    // stuck-to-camera pill is barely wider than its own icon.
    // Mounted for as long as the feature is on rather than only while something is in use, so each
    // dot fades in and out with its own resource instead of appearing the instant the row exists.
    val showPermissionDots = permissionDotsEnabled && !isExpanded && !isCall && !isStickToCamera &&
        !isTiny
    val permissionDotsOnLeft = permissionDotPosition == PermissionDotPosition.LEFT
    // Lit dots take room on their side of the resting pill, so it grows to hold them beside the info.
    val emptyDotRoomDp = if (emptyPill && showPermissionDots) {
        emptyPillDotRoomDp(permissionUsage, collapsed.heightDp, permissionDotsVertical)
    } else {
        0f
    }
    val emptyDotsLeftDp = if (permissionDotsOnLeft) emptyDotRoomDp else 0f
    val emptyDotsRightDp = if (permissionDotsOnLeft) 0f else emptyDotRoomDp

    val emptyPillCutout = remember(collapsed, emptyInfo, unreadCounts, battery != null, wifi != null, cell != null, displayWidthDp, density, cameraRightEdgeDp, isStickToCamera, emptyDotsLeftDp, emptyDotsRightDp, showEmptyCutout, hiddenEmptyWidthPercent) {
        if (isStickToCamera) {
            collapsed
        } else if (!showEmptyCutout) {
            collapsed.asHiddenEmptyCutout(hiddenEmptyWidthPercent)
        } else {
            val sweData = SweData(unreadCounts, battery, wifi, cell)
            val (left, right) = emptyPillSideWidthsDp(
                emptyInfo, collapsed.heightDp, density, sweData, emptyDotsLeftDp, emptyDotsRightDp,
                emptyInfoSideRoomDp(displayWidthDp, cameraRightEdgeDp),
            )
            collapsed.asEmptyInfoCutout(
                displayWidthDp, left, right, cameraRightEdgeDp,
                centerIfFits = !emptyPillHasItems(emptyInfo, sweData),
            )
        }
    }

    val dims = when {
        emptyPill && !isExpanded -> emptyPillCutout
        isTiny -> collapsed.asTinyCutout(displayWidthDp, cameraRightEdgeDp)
        callTwoRow -> expanded
        // A tapped-open connected call takes the full expanded cutout for its controls.
        isCall && isExpanded -> expanded
        // The split call keeps the normal pill's own height and corners, but is sized and placed
        // around the camera hole so its badge and clock never end up behind it.
        callSplit -> collapsed.asSplitCallCutout(displayWidthDp, callSplitContentDp, cameraRightEdgeDp)
        isCall -> collapsed.asCallCutout(callWidthPercent)
        // The music tile keeps the expanded width, corners and offsets, but sizes itself from its own
        // content — see [mediaExpandedBaseHeightDp].
        isExpanded && shownEvent?.media != null ->
            expanded.copy(heightDp = mediaExpandedBaseHeightDp(expanded.topMarginDp))
        isExpanded -> expanded
        else -> collapsed
    }

    var expandedNotificationHeightDp by remember(shownEvent?.id) { mutableStateOf(0) }
    var centerContentHeightDp by remember { mutableStateOf(0) }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    val textMeasurer = rememberTextMeasurer()
    val textDensity = LocalDensity.current
    val precomputedNotificationHeightDp = remember(
        shownEvent?.id,
        shownEvent?.label,
        shownEvent?.detail,
        shownEvent?.progressData,
        shownEvent?.actions,
        showActions,
        appearance.showFullNotificationText,
        appearance.actionButtonHeightDp,
        displayWidthDp,
        expanded.widthPercent,
    ) {
        val e = shownEvent ?: return@remember 0
        if (e.media != null || e.timer != null || e.call != null) {
            return@remember 0
        }

        val availableWidthDp = displayWidthDp * expanded.widthPercent / 100 - 36
        val textWidthDp = maxOf(100, availableWidthDp - 44 - 14)
        val textWidthPx = with(textDensity) { textWidthDp.dp.roundToPx() }

        val titleMeasured = textMeasurer.measure(
            text = e.label,
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            constraints = Constraints(maxWidth = textWidthPx),
            maxLines = 1,
        )
        val titleHeightDp = with(textDensity) { titleMeasured.size.height.toDp().value.roundToInt() }

        val detailMaxLines = if (appearance.showFullNotificationText) 20 else 2
        val detailHeightDp = if (e.detail.isNullOrEmpty()) {
            0
        } else {
            val measured = textMeasurer.measure(
                text = e.detail,
                style = TextStyle(fontSize = 12.sp),
                constraints = Constraints(maxWidth = textWidthPx),
                maxLines = detailMaxLines,
            )
            with(textDensity) { measured.size.height.toDp().value.roundToInt() }
        }

        val progressHeightDp = if (e.progressData != null) (PROGRESS_BAR_HEIGHT_DP + PROGRESS_BAR_TOP_GAP_DP) else 0
        val textColumnHeightDp = titleHeightDp + detailHeightDp + progressHeightDp
        val contentRowHeightDp = maxOf(44, textColumnHeightDp)
        val notificationHasActions = showActions && e.actions.isNotEmpty()
        val actionsHeightDp = if (notificationHasActions) {
            ACTIONS_ROW_SPACING_DP + appearance.actionButtonHeightDp
        } else {
            0
        }
        contentRowHeightDp + actionsHeightDp
    }

    val heightBonus = when {
        emptyPill && isExpanded -> {
            if (centerContentHeightDp > 0) {
                collapsed.heightDp + CENTER_TOP_GAP_DP + centerContentHeightDp - dims.heightDp
            } else {
                CENTER_SHORTCUTS_EXTRA_DP
            }
        }
        emptyPill -> 0
        isExpanded && shownEvent?.media != null -> {
            val controlsExtra = if (hasMediaControls) expandedActionsExtraDp(appearance.actionButtonHeightDp) else 0
            controlsExtra + if (hasMediaProgress) expandedMediaProgressExtraDp() else 0
        }
        isExpanded && shownEvent?.timer != null ->
            if (hasTimerActions) expandedActionsExtraDp(appearance.actionButtonHeightDp) else 0
        isExpanded && isCall -> callExpandedExtraDp(hasCallActions)
        isExpanded -> {
            val maxCutoutHeightDp = (screenHeightDp * 0.70f).toInt()
            val innerHeightDp = maxOf(precomputedNotificationHeightDp, expandedNotificationHeightDp)
            val targetHeightDp = calculateExpandedNotificationHeightDp(
                baseExpandedHeightDp = dims.heightDp,
                topMarginDp = expanded.topMarginDp,
                measuredInnerHeightDp = innerHeightDp,
                buttonHeightDp = appearance.actionButtonHeightDp,
                hasActions = hasActions,
                maxHeightLimitDp = maxCutoutHeightDp,
            )
            targetHeightDp - dims.heightDp
        }
        callTwoRow -> callIncomingExtraDp()
        else -> 0
    }

    val present = event != null || showsWhenEmpty
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(present) {
        reveal.animateTo(
            targetValue = if (present) 1f else 0f,
            animationSpec = motion.float(baseMs = if (present) 320 else 200),
        )
    }

    // The normal cutout's icon pops in whenever a new event takes the pill over. What counts as
    // "new" is deliberately not the event id: a live tile re-resolves on every refresh (a media
    // progress tick, a timer second) and gets a fresh id each time, which would re-pop constantly.
    // A notification's key survives its own updates, and a tile's label survives its lifetime.
    val iconPop = remember { Animatable(1f) }
    val iconPopKey = event?.let {
        when {
            it.navigation != null -> "nav:${it.navigation.packageName}"
            it.timer != null -> "timer:${it.packageName ?: it.label}"
            it.media != null -> "media:${it.packageName ?: it.label}"
            else -> it.notificationKey ?: it.label
        }
    }
    LaunchedEffect(iconPopKey) {
        if (iconPopKey != null) {
            motion.popIn(iconPop)
        }
    }

    LaunchedEffect(emptyPill) {
        if (emptyPill) {
            tapExpanded = false
            if (dismissOffsetX.value != 0f && !windowSettling) {
                reveal.snapTo(0f)
                dismissOffsetX.snapTo(0f)
                reveal.animateTo(1f, animationSpec = motion.float(baseMs = 320))
            }
        }
    }

    // Stuck to the camera the island has exactly one placement and one size for the whole
    // orientation, so there is never anything to animate towards — and springing into it on arrival
    // is what reads as the pill sliding in from where it was in portrait.
    val snapAllGeometry = reveal.value == 0f || snapGeometry || isStickToCamera
    // The notch-like card is fused to the screen edge, so an overshoot pulls it visibly off the bezel
    val spec: AnimationSpec<Dp> = when {
        snapAllGeometry -> snap()
        dims.bottomEars -> motion.dpFirm()
        else -> motion.dp()
    }
    val isDynamicHeight = isExpanded && (precomputedNotificationHeightDp > 0 || expandedNotificationHeightDp > 0)
    val heightSpec: AnimationSpec<Dp> = when {
        snapAllGeometry -> snap()
        isDynamicHeight -> motion.dpSmooth()
        else -> spec
    }

    // Only a tile that writes on the trailing edge — the timer's remaining time, a progress ring,
    // a battery percentage, the status dot — has anything for the dots to collide with. Everything
    // else has empty pill there, so the dots fit as they are and the pill is left at the width the
    // user chose.
    //
    // Dropped for the resting pill, which is nobody's event: [shownEvent] outlives the cutout being
    // cleared, so an adaptive fill would keep wearing the last app's colour until something replaced it.
    val surfaceColor = if (emptyPill) null else shownEvent?.primaryColor()

    // Read from [event] or [shownEvent]: keeps the trailing width stable while the pill is visible
    // or fading out, but clears it for the resting empty pill.
    val hasTrailingContent = !emptyPill &&
        (event ?: shownEvent)?.hasCollapsedTrailingContent() == true

    // The status dot sits between the badge and the camera, so it steps past dots drawn on the left
    val collapsedLeadingInsetDp = if (showPermissionDots && permissionDotsOnLeft) {
        permissionDotLeadingInsetDp(permissionUsage, collapsed.heightDp, permissionDotsVertical)
    } else {
        0
    }

    // Room for dots beside that content: the pill grows to the right by this much and the content is
    // inset by the same amount, so the content doesn't move and the dots sit in the new space.
    val statusDotShown = !emptyPill && !isStickToCamera && !isTiny && !isCall && statusDotEnabled &&
        (event ?: shownEvent)?.statusDotColor != null
    val statusDotOnPill = statusDotShown && !isExpanded
    val dotOnRight = statusDotSide == StatusDotSide.RIGHT
    val collapsedTrailingInsetDp = if (showPermissionDots && !permissionDotsOnLeft &&
        (hasTrailingContent || (statusDotOnPill && dotOnRight))
    ) {
        permissionDotTrailingInsetDp(permissionUsage, collapsed.heightDp, permissionDotsVertical)
    } else {
        0
    }

    val isSamsungStyle = appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR
    val isSamsungCompact = isSamsungStyle && !isExpanded && !isCall && !isStickToCamera

    // With a bubble up, the pair shares the normal cutout's width rather than growing past it: the
    // pill gives up the bubble's diameter plus the gap, and the two together still span exactly the
    // width the user chose. Both the width and the offset below animate, so the pill visibly makes
    // room rather than jumping.
    val satelliteSharing = !isSamsungStyle && satellite != null && !isExpanded && !isCall && !isStickToCamera &&
        !isTiny
    val satelliteSplitDp = if (satelliteSharing) collapsed.heightDp + SATELLITE_GAP_DP else 0
    // The pair stays centred on the span the pill had to itself, so the pill's own centre steps away
    // from the side the bubble takes by half of what it gave up.
    val satelliteShiftDp = when {
        !satelliteSharing -> 0f
        satellitePosition == SatellitePosition.LEFT -> satelliteSplitDp / 2f
        else -> -satelliteSplitDp / 2f
    }

    // Where the pill's leading edge sits from the screen's centre before any growth decides how far
    // the status dot is from the camera. A bubble beside the pill takes width from one side and
    // steps the centre away from it, which is what [satelliteShiftDp] and [satelliteSplitDp] carry.
    val pillLeftEdgeDp = dims.offsetXDp + satelliteShiftDp -
        (displayWidthExactDp * dims.widthPercent / 100f - satelliteSplitDp) / 2f
    // The pill grows on its leading edge when the status dot would not otherwise fit between the
    // badge and the camera, the way it grows on the trailing edge to seat the permission dots.
    val pillRightEdgeDp = pillLeftEdgeDp + (displayWidthExactDp * dims.widthPercent / 100f - satelliteSplitDp)
    // Mirrored coordinates: the left-handed helpers measure from the pill's trailing edge when the dot is on the right.
    // That edge is the drawn one, already pushed out by the permission dots' room
    val dotEdgeDp = if (dotOnRight) -(pillRightEdgeDp + collapsedTrailingInsetDp) else pillLeftEdgeDp
    val dotCameraDp = if (dotOnRight) cameraRightEdgeDp?.let { -it } else cameraLeftEdgeDp
    val dotInsetDp = if (dotOnRight) collapsedTrailingInsetDp else collapsedLeadingInsetDp
    val statusDotGrowthDp = if (statusDotOnPill) {
        statusDotLeadingGrowthDp(dotEdgeDp, dotCameraDp, collapsed.heightDp, dotInsetDp, onRight = dotOnRight)
    } else {
        0
    }
    val dotStartDp = statusDotStartDp(
        dotEdgeDp, dotCameraDp, collapsed.heightDp, dotInsetDp, statusDotGrowthDp,
        onRight = dotOnRight, expanded = isExpanded,
    )
    val targetWidth = if (isStickToCamera) collapsed.heightDp.dp
        else (displayWidthExactDp * dims.widthPercent / 100f).dp + collapsedTrailingInsetDp.dp +
            statusDotGrowthDp.dp - satelliteSplitDp.dp
    val targetHeight = if (isStickToCamera) (displayWidthDp * dims.widthPercent / 100f).dp
        else (dims.heightDp + heightBonus).dp
    val width by animateDpAsState(targetWidth, spec, label = "islandWidth")
    val height by animateDpAsState(targetHeight, heightSpec, label = "islandHeight")

    // While the window shrinks into the resting pill, its panel turns into the pill's own colour and
    // the dismiss glyph fades out, so the hand-over to the real pill is seamless.
    val settle = animateFloatAsState(
        targetValue = if (windowSettling && emptyPill) 1f else 0f,
        animationSpec = motion.fade(),
        label = "dismissSettle",
    )

    // The island stays slid aside until the window has fully shrunk and turned into the pill, so the
    // pill never shows mid-shrink
    LaunchedEffect(windowSettling && emptyPill, targetWidth, targetHeight) {
        if (!windowSettling || !emptyPill) {
            return@LaunchedEffect
        }
        snapshotFlow { width == targetWidth && height == targetHeight && settle.value >= 1f }.first { it }
        dismissOffsetX.snapTo(0f)
        windowSettling = false
    }

    val cornerRadius = (collapsed.heightDp / 2f).dp
    // Half the extra width, so the pill grows on its trailing edge only and its leading edge — where
    // the tile's icon sits — stays put.
    val offsetX by animateDpAsState(
        if (isStickToCamera) 0.dp
        else dims.offsetXDp.dp +
            ((collapsedTrailingInsetDp + if (dotOnRight) statusDotGrowthDp else -statusDotGrowthDp) / 2f).dp +
            satelliteShiftDp.dp,
        spec, label = "islandOffsetX"
    )
    val dotBandDp = if (isExpanded) expanded.topMarginDp else collapsed.heightDp
    val dotEdge by animateDpAsState(dotStartDp.dp, spec, label = "statusDotEdge")
    val dotTop by animateDpAsState(((dotBandDp - statusDotBoxDp(collapsed.heightDp)) / 2f).dp, spec, label = "statusDotTop")
    val offsetY by animateDpAsState(if (isStickToCamera) 0.dp else dims.offsetYDp.dp, spec, label = "islandOffsetY")
    // In window mode the sliding island rounds itself; the window it slides in keeps the corners the
    // cutout was given in Size & position.
    fun innerCorner(override: Int?, own: Int) =
        (if (windowDismiss && isExpanded) override ?: own else own).dp

    // A notch has no top radius — the flare replaces the corner it sits on — so the stored value is
    // held at zero while one is up. That is also what makes the morph out of a notch continuous: the
    // top corners open from nothing exactly as the ears pull in, instead of snapping to a radius
    // that was animating unseen underneath them.
    val notched = dims.isNotch && !isSamsungCompact
    fun topCorner(corner: Dp) = if (notched) 0.dp else corner

    // Stuck to the camera the island runs down the side of the screen, so a notch there flares into
    // that edge instead of the top one — the same shape, a quarter turn round.
    val notchEdge = when {
        !isStickToCamera -> NotchEdge.TOP
        isRotation270 -> NotchEdge.RIGHT
        else -> NotchEdge.LEFT
    }

    val topLeft by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius
        else topCorner(innerCorner(appearance.dismissCornerTopLeftDp, dims.cornerTopLeftDp)),
        spec, label = "cornerTL"
    )
    val topRight by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius
        else topCorner(innerCorner(appearance.dismissCornerTopRightDp, dims.cornerTopRightDp)),
        spec, label = "cornerTR"
    )
    val bottomLeft by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else innerCorner(appearance.dismissCornerBottomLeftDp, dims.cornerBottomLeftDp),
        spec, label = "cornerBL"
    )
    val bottomRight by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else innerCorner(appearance.dismissCornerBottomRightDp, dims.cornerBottomRightDp),
        spec, label = "cornerBR"
    )

    val windowTopLeft by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else topCorner(dims.cornerTopLeftDp.dp), spec, label = "windowCornerTL"
    )
    val windowTopRight by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else topCorner(dims.cornerTopRightDp.dp), spec, label = "windowCornerTR"
    )
    val windowBottomLeft by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else dims.cornerBottomLeftDp.dp, spec, label = "windowCornerBL"
    )
    val windowBottomRight by animateDpAsState(
        if (isStickToCamera || isSamsungCompact) cornerRadius else dims.cornerBottomRightDp.dp, spec, label = "windowCornerBR"
    )
    val flareTarget = if (notched) dims.notchFlareDp.dp else 0.dp
    // The ears are the one part of the silhouette with no counterpart in a plain pill, so there is
    // nothing for them to morph into — the shape swaps outright the moment the flare leaves or
    // reaches zero. Running them well ahead of the transition around them keeps that swap short in
    // both directions: growing or shrinking, the island is only ever briefly between silhouettes.
    // The reveal is not affected, since it scales the flare itself (see revealFlare).
    val flareSpec: AnimationSpec<Dp> = if (snapAllGeometry) {
        snap()
    } else {
        tween(durationMillis = scaled(NOTCH_EAR_TRANSITION_MS))
    }
    val notchFlare by animateDpAsState(flareTarget, flareSpec, label = "notchFlare")
    // The notch-like design's bottom ears take the lower corner radii and hang below the body. They
    // have no counterpart in a plain pill either, so they ride the same fast swap as the notch ears.
    val eared = dims.bottomEars && !isStickToCamera
    val bottomEarLeft by animateDpAsState(
        if (eared) dims.cornerBottomLeftDp.dp else 0.dp, flareSpec, label = "bottomEarLeft",
    )
    val bottomEarRight by animateDpAsState(
        if (eared) dims.cornerBottomRightDp.dp else 0.dp, flareSpec, label = "bottomEarRight",
    )
    val expandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = motion.fade(),
        label = "islandBackgroundFade",
    )

    val dotDp = collapsed.heightDp.dp
    // The ears grow with the reveal like the radii do, so a notch unfolds out of the dot rather than
    // popping in at full width. Clamped non-negative for the same reason the radii are: the spring
    // undershoots its target, and a negative flare reaches Modifier.padding, which rejects it.
    val revealFlare = lerpDp(0.dp, notchFlare, reveal.value).coerceAtLeast(0.dp)
    // The ears hang off the ends rather than eating into the body, so the pill still measures the
    // width the user chose. Everything downstream — the bubble and the hang-up capsule parked beside
    // it, the window, the touchable region — steps off this total. Stuck to the camera the island
    // runs down the screen, so the ears grow it the other way.
    val earsAlongWidth = if (isStickToCamera) 0.dp else revealFlare * 2
    val earsAlongHeight = if (isStickToCamera) revealFlare * 2 else 0.dp
    val revealEarLeft = lerpDp(0.dp, bottomEarLeft, reveal.value).coerceAtLeast(0.dp)
    val revealEarRight = lerpDp(0.dp, bottomEarRight, reveal.value).coerceAtLeast(0.dp)
    // The ears only read as part of the screen edge while the card sits on it. As a swipe slides it
    // away they shrink to nothing over the first half of the dismiss threshold, and the stored
    // bottom radii round in over the second — a corner can't carry both at once, so one follows the
    // other. In window mode the card slides inside a static window, which keeps its ears instead.
    val slide = if (windowDismiss) 0f else {
        (abs(dismissOffsetX.value) / (SWIPE_DISMISS_THRESHOLD_DP * density)).coerceIn(0f, 1f)
    }
    val slidEarLeft = revealEarLeft * (1f - (slide * 2f).coerceAtMost(1f))
    val slidEarRight = revealEarRight * (1f - (slide * 2f).coerceAtMost(1f))
    val slidBottomGrow = if (eared) (slide * 2f - 1f).coerceAtLeast(0f) else 1f
    val earsBelow = maxOf(slidEarLeft, slidEarRight)
    val revealWidth = lerpDp(dotDp, width, reveal.value) + earsAlongWidth
    val revealHeight = lerpDp(dotDp, height, reveal.value) + earsAlongHeight + earsBelow
    val dotCorner = dotDp / 2
    val revealTopLeft = lerpDp(dotCorner, topLeft, reveal.value)
    val revealTopRight = lerpDp(dotCorner, topRight, reveal.value)
    val revealBottomLeft = lerpDp(dotCorner, bottomLeft, reveal.value)
    val revealBottomRight = lerpDp(dotCorner, bottomRight, reveal.value)
    val revealWindowTopLeft = lerpDp(dotCorner, windowTopLeft, reveal.value)
    val revealWindowTopRight = lerpDp(dotCorner, windowTopRight, reveal.value)
    val revealWindowBottomLeft = lerpDp(dotCorner, windowBottomLeft, reveal.value)
    val revealWindowBottomRight = lerpDp(dotCorner, windowBottomRight, reveal.value)

    // The bubble is hidden whenever the expanded card is up (it would claim the same room), during a
    // call (the call cutout fills its own trailing edge) and when stuck to the camera. Kept in a
    // remembered slot like the pill's own event so it can animate out after being cleared.
    var lastSatellite by remember { mutableStateOf<IslandEvent?>(null) }
    if (satellite != null) {
        lastSatellite = satellite
    }
    val satelliteShown = satelliteSharing && present
    val satelliteReveal = remember { Animatable(0f) }
    LaunchedEffect(satelliteShown) {
        satelliteReveal.animateTo(
            targetValue = if (satelliteShown) 1f else 0f,
            animationSpec = motion.float(baseMs = if (satelliteShown) 320 else 200),
        )
    }

    // The capsule gets an animatable of its own for the same reason the bubble does: it has to be
    // able to scale away while the pill it is parked beside stays up as the resting empty cutout.
    val callSplitReveal = remember { Animatable(0f) }
    LaunchedEffect(callSplit) {
        callSplitReveal.animateTo(
            targetValue = if (callSplit) 1f else 0f,
            animationSpec = motion.float(baseMs = if (callSplit) 320 else 200),
        )
    }

    val showSamsungArcs = isSamsungStyle && !emptyPill && !isExpanded && !isCall &&
        !isStickToCamera && !isTiny && present
    val (drawSamsungLeftArc, drawSamsungRightArc) = samsungSideArcVisibility(
        hasLeftSibling = samsungHasLeftArc,
        hasRightSibling = samsungHasRightArc,
        alwaysShowForSingle = appearance.samsungAlwaysShowSideArcs,
    )
    val samsungLeftArcProgress by animateFloatAsState(
        targetValue = if (showSamsungArcs && drawSamsungLeftArc) 1f else 0f,
        animationSpec = motion.float(baseMs = 220),
        label = "samsungLeftArc",
    )
    val samsungRightArcProgress by animateFloatAsState(
        targetValue = if (showSamsungArcs && drawSamsungRightArc) 1f else 0f,
        animationSpec = motion.float(baseMs = 220),
        label = "samsungRightArc",
    )
    val samsungCanSwipeLeft = showSamsungArcs && samsungHasRightArc
    val samsungCanSwipeRight = showSamsungArcs && samsungHasLeftArc

    val haptic = LocalHapticFeedback.current

    val hasEvent = event != null
    var lastHasEvent by remember { mutableStateOf(hasEvent) }
    LaunchedEffect(hasEvent) {
        if (hapticsOnPop && hasEvent != lastHasEvent) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastHasEvent = hasEvent
    }

    CompositionLocalProvider(LocalActionButtonAnimation provides actionButtonAnimation) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isExpanded, forcedExpanded) {
                if (!isExpanded || forcedExpanded != null) {
                    return@pointerInput
                }
                detectTapGestures(
                    onTap = {
                        tapExpanded = false
                        replyingTo = null
                    }
                )
            }
    ) {
        val stickAlignment = if (isRotation270) Alignment.CenterEnd else Alignment.CenterStart
        val stickPaddingStart = if (isStickToCamera && !isRotation270) offsetYDp.dp else 0.dp
        val stickPaddingEnd = if (isStickToCamera && isRotation270) offsetYDp.dp else 0.dp

        val useSamsungSquirclePill = isSamsungCompact && revealFlare <= 0.dp &&
            slidEarLeft <= 0.dp && slidEarRight <= 0.dp && expandProgress < 0.05f
        val islandShape = if (useSamsungSquirclePill) {
            SamsungNowBarPillShape
        } else {
            cornerShape(
                revealTopLeft,
                revealTopRight,
                revealBottomLeft * slidBottomGrow,
                revealBottomRight * slidBottomGrow,
                revealFlare,
                notchEdge,
                slidEarLeft,
                slidEarRight,
            )
        }
        val windowShape = if (useSamsungSquirclePill) {
            SamsungNowBarPillShape
        } else {
            cornerShape(
                revealWindowTopLeft,
                revealWindowTopRight,
                revealWindowBottomLeft,
                revealWindowBottomRight,
                revealFlare,
                notchEdge,
                revealEarLeft,
                revealEarRight,
            )
        }
        // The expanded island stays truncated by the window even at rest, which is the whole point
        // of the mode; the collapsed pill only gets clipped mid-swipe, so a press can still widen it.
        val windowed = (windowDismiss && (isExpanded || sliding)) || windowSettling
        // The outline belongs to whichever shape the user actually sees the edge of.
        val outline = appearance.outlineStroke(surfaceColor, surfaceColor)
        val windowStroke = outline.takeIf { windowed }

        // Samsung Now Bar stacked-card side arcs
        val arcsAlpha = ((reveal.value / 0.2f).coerceIn(0f, 1f)) * (1f - expandProgress) * hiddenPillAlpha
        if ((samsungLeftArcProgress > 0.01f || samsungRightArcProgress > 0.01f) && arcsAlpha > 0.01f) {
            val arcOverhang = samsungSideArcOverhangDp(collapsed.heightDp).dp
            SamsungSideArcs(
                pillWidth = revealWidth,
                pillHeight = revealHeight,
                overhang = arcOverhang,
                leftProgress = samsungLeftArcProgress * arcsAlpha,
                rightProgress = samsungRightArcProgress * arcsAlpha,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = offsetX, y = offsetY)
                    .graphicsLayer {
                        scaleX = boopScale.value
                        scaleY = boopScale.value
                        translationX = dismissOffsetX.value
                    },
            )
        }

        Box(
            modifier = Modifier
                .align(if (isStickToCamera) stickAlignment else Alignment.TopCenter)
                .padding(start = stickPaddingStart, end = stickPaddingEnd)
                .offset(x = if (isStickToCamera) 0.dp else offsetX, y = if (isStickToCamera) 0.dp else offsetY)
                .then(
                    if (windowed) {
                        Modifier
                            .graphicsLayer {
                                shape = windowShape
                                // One fade for the whole window: the island, the backdrop behind it,
                                // the stroke and this layer's own shadow.
                                alpha = (reveal.value / 0.2f).coerceIn(0f, 1f)
                                // The island's shadow is cut away by the clip below, so the window
                                // casts it instead.
                                shadowElevation = if (appearance.shadowEnabled) {
                                    ISLAND_SHADOW_ELEVATION_DP.dp.toPx()
                                } else {
                                    0f
                                }
                            }
                            // Outside the clip, so the stroke keeps its full width on the curve.
                            .then(windowStroke?.let { Modifier.outlineBorder(it, windowShape) } ?: Modifier)
                            .graphicsLayer {
                                shape = windowShape
                                clip = true
                            }
                    } else {
                        Modifier
                    }
                ),
        ) {
            if (present || reveal.value > 0f) {
                if (windowed && sliding) {
                    DismissBackdrop(
                        appearance = appearance,
                        appColor = surfaceColor,
                        iconSize = badgeIconSizeFor(collapsed.heightDp),
                        gapOnStart = dismissGapOnStart,
                        modifier = Modifier.matchParentSize(),
                        settle = { settle.value },
                    )
                }
                IslandSurface(
                    modifier = Modifier
                        .width(revealWidth)
                        .height(revealHeight + PULL_STRETCH_MAX_DP.dp * pullStretch.value)
                        .graphicsLayer {
                            val extraPx = PRESS_EXPAND_DP.toPx() * 2f * pressExpand.value
                            val widen = if (size.width > 0f) (size.width + extraPx) / size.width else 1f
                            scaleX = boopScale.value * widen
                            scaleY = boopScale.value
                            translationX = dismissOffsetX.value
                            val travel = abs(dismissOffsetX.value) / size.width.coerceAtLeast(1f)
                            val revealAlpha = (reveal.value / 0.2f).coerceIn(0f, 1f)
                            val isSamsungCarouselDrag = (dismissOffsetX.value < 0f && samsungCanSwipeLeft) ||
                                (dismissOffsetX.value > 0f && samsungCanSwipeRight)
                            val fade = if (windowDismiss || isSamsungCarouselDrag) 1f else (1f - travel).coerceIn(0.25f, 1f)
                            // The window layer fades everything inside it, so this must not fade twice.
                            val shownAlpha = if (windowed) 1f else fade * revealAlpha
                            // Hidden, not removed: the surface stays laid out so taps on the empty area still land.
                            alpha = shownAlpha * hiddenPillAlpha
                        }
                        .islandTapGestures(
                            event = shownEvent,
                            forcedExpanded = forcedExpanded,
                            isExpanded = isExpanded,
                            isNormalOnly = isNormalOnly,
                            replying = replying,
                            emptyPill = emptyPill,
                            emptyOpensCenter = emptyOpensCenter,
                            pressWidens = pressWidens,
                            vibrateOnTap = vibrateOnTap,
                            scope = scope,
                            motion = motion,
                            haptic = haptic,
                            boopScale = boopScale,
                            pressExpand = pressExpand,
                            tapExpanded = tapExpandedState,
                            tapAction = if (isExpanded) expandedTap else normalTap,
                            canActivate = canActivate,
                            perform = performGesture,
                            onEmptyClick = onEmptyClick,
                            onActivate = onActivate,
                            appleBehaviourMode = appleBehaviourMode,
                            appleLongPressMs = appleLongPressMs,
                        )
                        .islandVerticalSwipe(
                            event = shownEvent,
                            forcedExpanded = forcedExpanded,
                            replying = replying,
                            emptyPill = emptyPill,
                            upAction = if (appleBehaviourMode) {
                                if (isExpanded) GestureAction.SHRINK else GestureAction.NONE
                            } else if (isExpanded) expandedSwipeUp else normalSwipeUp,
                            downAction = if (appleBehaviourMode) {
                                if (!isExpanded && !isNormalOnly) GestureAction.EXPAND else GestureAction.NONE
                            } else if (isExpanded) expandedSwipeDown else GestureAction.NONE,
                            perform = performGesture,
                            isExpanded = isExpanded,
                            pullStretch = pullStretch,
                            scope = scope,
                            motion = motion,
                        )
                        .islandSwipeToDismiss(
                            event = shownEvent,
                            forcedExpanded = forcedExpanded,
                            leftAction = if (appleBehaviourMode) {
                                GestureAction.DISMISS
                            } else if (isExpanded) expandedSwipeLeft else normalSwipeLeft,
                            rightAction = if (appleBehaviourMode) {
                                GestureAction.DISMISS
                            } else if (isExpanded) expandedSwipeRight else normalSwipeRight,
                            replying = replying,
                            emptyPill = emptyPill,
                            scope = scope,
                            dismissOffsetX = dismissOffsetX,
                            onDismiss = dismissIsland,
                            samsungCanSwipeLeft = samsungCanSwipeLeft,
                            samsungCanSwipeRight = samsungCanSwipeRight,
                            onSamsungCycle = onSamsungCycle,
                            haptic = haptic,
                            vibrateOnTap = vibrateOnTap,
                        ),
                    shape = islandShape,
                    appearance = appearance,
                    drawStroke = !windowed,
                    progress = expandProgress,
                    appColor = surfaceColor,
                    adaptiveColor = surfaceColor,
                    contentInsetHorizontal = earsAlongWidth / 2,
                    contentInsetVertical = earsAlongHeight / 2,
                    contentInsetBottom = earsBelow,
                ) {
                    Crossfade(
                        targetState = IslandContentKey(
                            emptyPill = emptyPill,
                            expanded = isExpanded,
                            tiny = isTiny,
                        ),
                        animationSpec = tween(scaled(150)),
                        label = "islandContent"
                    ) { content ->
                        if (content.emptyPill) {
                            if (content.expanded) {
                                CenterContent(
                                    shortcuts = centerShortcuts,
                                    showLabels = centerShowLabels,
                                    fillContainers = centerFillContainers,
                                    themedIcons = centerThemedIcons,
                                    onContentHeight = { centerContentHeightDp = it },
                                    onShortcut = { shortcut ->
                                        // Any press counts as activity, restarting the auto-collapse
                                        // timer so the center stays up while it's being used.
                                        centerInteraction++
                                        // In-place toggles (torch) keep the center open; everything
                                        // else closes it as we act, so it isn't left over the screen
                                        // (and out of a screenshot the shortcut may trigger).
                                        if (!shortcut.keepsCenterOpen) {
                                            tapExpanded = false
                                        }

                                        onCenterShortcut(shortcut)
                                    },
                                )
                            } else if (!isStickToCamera) {
                                EmptyPillInfoContent(
                                    emptyInfo,
                                    collapsed.heightDp,
                                    SweData(unreadCounts, battery, wifi, cell),
                                    emptyDotsLeftDp,
                                    emptyDotsRightDp,
                                    sideRoomDp = emptyInfoSideRoomDp(displayWidthDp, cameraRightEdgeDp),
                                )
                            }
                        } else {
                            shownEvent?.let { e ->
                                if (content.tiny) {
                                    TinyTileContent(
                                        event = e,
                                        heightDp = collapsed.heightDp,
                                        iconPop = iconPop,
                                    )
                                } else if (e.call != null) {
                                    if (content.expanded) {
                                        CallExpandedContent(
                                            event = e,
                                            call = e.call,
                                            onCall = liveCall,
                                            topMarginDp = expanded.topMarginDp,
                                            onAction = onAction,
                                            onOpen = {
                                                tapExpanded = false
                                                onOpenCall()
                                            },
                                        )
                                    } else {
                                        CallNormalContent(
                                            event = e,
                                            heightDp = dims.heightDp,
                                            appearance = appearance,
                                            onAction = onAction,
                                        )
                                    }
                                } else if (content.expanded) {
                                    ExpandedContent(
                                        event = e,
                                        showActions = showActions,
                                        appearance = appearance,
                                        targetWidthDp = displayWidthDp * expanded.widthPercent / 100,
                                        expandProgress = expandProgress,
                                        topMarginDp = expanded.topMarginDp,
                                        hotspot = hotspot,
                                        canTurnOffHotspot = canTurnOffHotspot,
                                        onTurnOffHotspot = onTurnOffHotspot,
                                        replyingTo = replyingTo,
                                        replySent = confirmingSent,
                                        progressData = e.progressData,
                                        motion = motion,
                                        onAction = onAction,
                                        onStartReply = { replyingTo = it },
                                        onCancelReply = { replyingTo = null },
                                        onSendReply = { text ->
                                            replyingTo?.let { action ->
                                                sentReply = action to text
                                                scope.launch {
                                                    delay(REPLY_SENT_FEEDBACK_MS)
                                                    onReply(action, text)
                                                }
                                            }
                                            replyingTo = null
                                        },
                                        onDismiss = onDismiss,
                                        onPinToggle = onPinToggle,
                                        onHeightMeasured = { hDp -> expandedNotificationHeightDp = hDp },
                                    )
                                } else {
                                    CollapsedContent(
                                        event = e,
                                        heightDp = collapsed.heightDp,
                                        isStickToCamera = isStickToCamera,
                                        trailingInsetDp = collapsedTrailingInsetDp,
                                        iconPop = iconPop,
                                        hotspot = hotspot,
                                        samsungStyle = isSamsungStyle,
                                        progressBarColor = appearance.progressBarColor,
                                    )
                                }
                            }
                        }
                    }

                    // Microphone / camera / location dots
                    AnimatedVisibility(
                        visible = showPermissionDots,
                        modifier = Modifier.fillMaxSize(),
                        enter = fadeIn(motion.swapFade()),
                        exit = fadeOut(motion.swapFade()),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PermissionDotRow(
                                usage = permissionUsage,
                                colors = permissionDotColors,
                                heightDp = collapsed.heightDp,
                                vertical = permissionDotsVertical,
                                modifier = Modifier
                                    .align(
                                        if (permissionDotsOnLeft) Alignment.CenterStart
                                        else Alignment.CenterEnd
                                    )
                                    .padding(
                                        start = if (permissionDotsOnLeft) {
                                            if (emptyPill) emptyPillEdgeInsetDp(collapsed.heightDp).dp
                                            else permissionDotStartInsetDp(collapsed.heightDp).dp
                                        } else {
                                            0.dp
                                        },
                                        end = if (permissionDotsOnLeft) {
                                            0.dp
                                        } else if (emptyPill) {
                                            emptyPillEdgeInsetDp(collapsed.heightDp).dp
                                        } else {
                                            permissionDotEndInsetDp(collapsed.heightDp).dp
                                        },
                                    ),
                            )
                        }
                    }

                    // Radiating status dot: beside the camera on the pill, up in the header when expanded
                    AnimatedStatusDot(
                        color = (event ?: shownEvent)?.statusDotColor.takeIf { statusDotShown },
                        sizeDp = (collapsed.heightDp * STATUS_DOT_SIZE_FRACTION).dp,
                        modifier = Modifier
                            .align(if (dotOnRight) Alignment.TopEnd else Alignment.TopStart)
                            .padding(
                                start = if (dotOnRight) 0.dp else dotEdge.coerceAtLeast(0.dp),
                                end = if (dotOnRight) dotEdge.coerceAtLeast(0.dp) else 0.dp,
                                top = dotTop.coerceAtLeast(0.dp),
                            ),
                    )
                }
            }
        }

        // Placed as a sibling of the pill rather than wrapping both in a Row: the pill keeps its own
        // centred, camera-anchored offset, so it can never slide off the cutout as a bubble appears
        // or leaves. The bubble tracks the pill's animated width instead, staying glued to its edge.
        lastSatellite?.takeIf { satelliteReveal.value > 0.01f }?.let { bubble ->
            val diameterDp = collapsed.heightDp
            val step = revealWidth / 2 + SATELLITE_GAP_DP.dp + (diameterDp / 2).dp
            val satelliteOffsetX =
                if (satellitePosition == SatellitePosition.LEFT) offsetX - step else offsetX + step
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = satelliteOffsetX, y = offsetY),
            ) {
                SatelliteBubble(
                    event = bubble,
                    diameterDp = diameterDp,
                    appearance = appearance,
                    onClick = onSatelliteClick,
                    modifier = Modifier.graphicsLayer {
                        scaleX = satelliteReveal.value
                        scaleY = satelliteReveal.value
                        alpha = satelliteReveal.value
                    },
                )
            }
        }

        // The connected call's hang-up button, parked beside the pill the same way: the pill keeps
        // its own centred, camera-anchored offset and the capsule tracks its animated trailing edge.
        val capsuleAction = shownEvent?.actions?.firstOrNull { it.destructive }
            ?: shownEvent?.actions?.firstOrNull()
        val capsuleCall = shownEvent?.call
        val capsuleReveal = minOf(reveal.value, callSplitReveal.value)
        if (capsuleAction != null && capsuleCall != null && capsuleReveal > 0.01f) {
            val capsuleWidthDp = callSplitHangUpWidthDp(dims.heightDp)
            val step = revealWidth / 2 + callSplitGapDp(notched).dp + (capsuleWidthDp / 2).dp
            // Dropped and shortened by the same amount beside a notch, so it keeps the notch's own
            // bottom line while clearing the screen edge the notch is flush with. The width is left
            // alone: the capsule stays as wide as the pill is tall, which is what the touchable
            // region reserves for it.
            val capsuleInsetDp = if (notched) CALL_SPLIT_NOTCH_INSET_DP else 0
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = offsetX + step, y = offsetY + capsuleInsetDp.dp),
            ) {
                CallHangUpCapsule(
                    call = capsuleCall,
                    hangUp = capsuleAction,
                    heightDp = dims.heightDp - capsuleInsetDp,
                    widthDp = capsuleWidthDp,
                    onAction = onAction,
                    modifier = Modifier.graphicsLayer {
                        scaleX = capsuleReveal
                        scaleY = capsuleReveal
                        alpha = capsuleReveal
                    },
                )
            }
        }
    }
    }
}

/**
 * Press-and-tap gestures for the island surface, lifted out of the layout so the composable reads as
 * structure. A press "boops" the collapsed pill and releases on lift: [pressWidens] chooses between
 * briefly widening it by [PRESS_EXPAND_DP] on each side and scaling it down. While a reply is being
 * typed the surface ignores presses and taps entirely. A tap runs [tapAction] (the user's choice for
 * the current state) through [perform]: the resting empty pill opens the shortcut center when
 * [emptyOpensCenter] is set and otherwise runs its own click action, and a normal-only tile (a
 * ringing call) never expands and goes straight to its content intent. On an island forced
 * collapsed an expand action falls back to opening the app. An island forced open takes no
 * gestures at all.
 */
private fun Modifier.islandTapGestures(
    event: IslandEvent?,
    forcedExpanded: Boolean?,
    isExpanded: Boolean,
    isNormalOnly: Boolean,
    replying: Boolean,
    emptyPill: Boolean,
    emptyOpensCenter: Boolean,
    pressWidens: Boolean,
    vibrateOnTap: Boolean,
    scope: CoroutineScope,
    motion: IslandMotion,
    haptic: HapticFeedback,
    boopScale: Animatable<Float, AnimationVector1D>,
    pressExpand: Animatable<Float, AnimationVector1D>,
    tapExpanded: MutableState<Boolean>,
    tapAction: GestureAction,
    canActivate: Boolean,
    perform: (GestureAction) -> Unit,
    onEmptyClick: () -> Unit,
    onActivate: () -> Unit,
    appleBehaviourMode: Boolean = false,
    appleLongPressMs: Int = BehaviourSettings.DEFAULT_APPLE_LONG_PRESS_MS,
): Modifier = pointerInput(
    forcedExpanded, isExpanded, replying, emptyPill, pressWidens, event?.id, tapAction, canActivate,
    appleBehaviourMode, appleLongPressMs,
) {
    if (forcedExpanded == true) {
        return@pointerInput
    }

    detectTapGestures(
        onPress = {
            if (replying) {
                return@detectTapGestures
            }
            var expandedByLongPress = false
            var longPressJob: Job? = null

            if (!isExpanded) {
                scope.launch {
                    if (pressWidens) {
                        pressExpand.animateTo(1f, motion.boop())
                    } else {
                        boopScale.animateTo(0.96f, motion.boop())
                    }
                }
                if (appleBehaviourMode && !emptyPill && !isNormalOnly && forcedExpanded == null) {
                    longPressJob = scope.launch {
                        delay(appleLongPressMs.toLong())
                        expandedByLongPress = true
                        if (vibrateOnTap) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        tapExpanded.value = true
                    }
                }
            }

            val released = tryAwaitRelease()
            longPressJob?.cancel()

            if (!isExpanded) {
                scope.launch {
                    if (pressWidens) {
                        pressExpand.animateTo(0f, motion.boop())
                    } else {
                        boopScale.animateTo(1f, motion.boop())
                    }
                }
            }

            if (released && appleBehaviourMode && !expandedByLongPress && !emptyPill && !isExpanded && !replying) {
                if (vibrateOnTap) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (canActivate) {
                    onActivate()
                } else if (!isNormalOnly && forcedExpanded == null) {
                    // Expand instead of dropping the tap when the item has no launch intent.
                    tapExpanded.value = true
                }
            }
        },
        onTap = {
            if (appleBehaviourMode && !emptyPill && !isExpanded) {
                // Already handled in onPress so releasing a long-press never fires a second action.
                return@detectTapGestures
            }
            if (vibrateOnTap) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            if (emptyPill) {
                if (!emptyOpensCenter) {
                    onEmptyClick()
                } else if (forcedExpanded == null) {
                    tapExpanded.value = !tapExpanded.value
                    if (tapExpanded.value) {
                        scope.launch { motion.pop(boopScale, peak = 1.03f) }
                    }
                }
                return@detectTapGestures
            }

            if (replying) {
                return@detectTapGestures
            }

            if (isNormalOnly) {
                if (canActivate) {
                    onActivate()
                }
                return@detectTapGestures
            }

            val action = if (forcedExpanded == false && tapAction == GestureAction.EXPAND) {
                GestureAction.OPEN_APP
            } else {
                tapAction
            }
            perform(action)
            if (isExpanded && action == GestureAction.SHRINK) {
                scope.launch { motion.pop(boopScale, peak = 1.02f) }
            }
        },
    )
}

/**
 * Runs [upAction] or [downAction] through [perform] when a drag up or down past
 * [SWIPE_VERTICAL_THRESHOLD_DP] is released. While expanded, a downward drag also stretches the card
 * through [pullStretch], with resistance that grows as it nears [PULL_STRETCH_MAX_DP], and lets go
 * with the release speed so it bounces back on the user's own spring. The detector is left uninstalled whenever it could not act anyway
 * (a forced state, both actions set to none, or the resting empty pill) so it never swallows a
 * vertical drag meant for whatever is underneath.
 */
private fun Modifier.islandVerticalSwipe(
    event: IslandEvent?,
    forcedExpanded: Boolean?,
    replying: Boolean,
    emptyPill: Boolean,
    upAction: GestureAction,
    downAction: GestureAction,
    perform: (GestureAction) -> Unit,
    isExpanded: Boolean,
    pullStretch: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    motion: IslandMotion,
): Modifier = pointerInput(forcedExpanded, replying, emptyPill, event?.id, upAction, downAction, isExpanded) {
    val idle = upAction == GestureAction.NONE && downAction == GestureAction.NONE
    if (forcedExpanded != null || idle || emptyPill) {
        return@pointerInput
    }

    val threshold = SWIPE_VERTICAL_THRESHOLD_DP.dp.toPx()
    val stretches = isExpanded && !replying
    val resistancePx = PULL_STRETCH_MAX_DP.dp.toPx() * PULL_STRETCH_RESISTANCE
    val tracker = VelocityTracker()
    var dragTotal = 0f

    fun springBack(fingerVelocity: Float) {
        if (!stretches) {
            return
        }
        // The stretch is 1 - e^(-d / r), so its rate of change is (1 - stretch) / r times the finger's.
        val velocity = fingerVelocity.coerceAtLeast(0f) * (1f - pullStretch.value) / resistancePx
        scope.launch { pullStretch.animateTo(0f, motion.float(), initialVelocity = velocity) }
    }

    detectVerticalDragGestures(
        onDragStart = {
            dragTotal = 0f
            tracker.resetTracking()
        },
        onDragEnd = {
            springBack(tracker.calculateVelocity().y)
            if (!replying) {
                if (dragTotal <= -threshold) {
                    perform(upAction)
                } else if (dragTotal >= threshold) {
                    perform(downAction)
                }
            }
        },
        onDragCancel = { springBack(0f) },
    ) { change, dragAmount ->
        dragTotal += dragAmount
        tracker.addPosition(change.uptimeMillis, change.position)
        change.consume()
        if (stretches) {
            val stretch = 1f - exp(-dragTotal.coerceAtLeast(0f) / resistancePx)
            scope.launch { pullStretch.snapTo(stretch) }
        }
    }
}

/** Horizontal drag threshold and visual nudge clamp for cycling Samsung Now Bar stacked cards. */
private const val SAMSUNG_SWIPE_SWITCH_THRESHOLD_DP = 32
private const val SAMSUNG_SWIPE_MAX_NUDGE_DP = 24

/**
 * Swipe sideways to dismiss the cutout past [SWIPE_DISMISS_THRESHOLD_DP], which for a notification
 * also clears it from the system. The caller passes the current size's [leftAction] and
 * [rightAction]; only a side set to [GestureAction.DISMISS] can be dragged (the offset is clamped
 * to the allowed side), and a drag that stops short springs back to rest. The resting empty
 * cutout is meant to stay, so a swipe must neither slide it away nor clear the departed
 * notification it still remembers.
 */
private fun Modifier.islandSwipeToDismiss(
    event: IslandEvent?,
    forcedExpanded: Boolean?,
    leftAction: GestureAction,
    rightAction: GestureAction,
    replying: Boolean,
    emptyPill: Boolean,
    scope: CoroutineScope,
    dismissOffsetX: Animatable<Float, AnimationVector1D>,
    onDismiss: () -> Unit,
    samsungCanSwipeLeft: Boolean = false,
    samsungCanSwipeRight: Boolean = false,
    onSamsungCycle: (Int) -> Unit = {},
    haptic: HapticFeedback? = null,
    vibrateOnTap: Boolean = false,
): Modifier = pointerInput(
    forcedExpanded, leftAction, rightAction, replying, emptyPill, event?.id,
    samsungCanSwipeLeft, samsungCanSwipeRight,
) {
    val allowLeft = leftAction == GestureAction.DISMISS
    val allowRight = rightAction == GestureAction.DISMISS
    val canLeft = allowLeft || samsungCanSwipeLeft
    val canRight = allowRight || samsungCanSwipeRight
    if (forcedExpanded != null || (!canLeft && !canRight) || replying || emptyPill) {
        return@pointerInput
    }

    val dismissThreshold = SWIPE_DISMISS_THRESHOLD_DP.dp.toPx()
    val switchThreshold = SAMSUNG_SWIPE_SWITCH_THRESHOLD_DP.dp.toPx()
    val maxNudge = SAMSUNG_SWIPE_MAX_NUDGE_DP.dp.toPx()
    var rawDragTotal = 0f

    detectHorizontalDragGestures(
        onDragStart = { rawDragTotal = 0f },
        onDragEnd = {
            val x = dismissOffsetX.value
            val switchRightSibling = samsungCanSwipeLeft && rawDragTotal <= -switchThreshold
            val switchLeftSibling = samsungCanSwipeRight && rawDragTotal >= switchThreshold
            when {
                switchRightSibling -> {
                    if (vibrateOnTap) {
                        haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSamsungCycle(+1)
                    scope.launch {
                        dismissOffsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        )
                    }
                }
                switchLeftSibling -> {
                    if (vibrateOnTap) {
                        haptic?.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSamsungCycle(-1)
                    scope.launch {
                        dismissOffsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                        )
                    }
                }
                (!samsungCanSwipeLeft && x <= -dismissThreshold && allowLeft) ||
                    (!samsungCanSwipeRight && x >= dismissThreshold && allowRight) -> {
                    onDismiss()
                }
                else -> {
                    scope.launch {
                        dismissOffsetX.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
                        )
                    }
                }
            }
        },
        onDragCancel = { scope.launch { dismissOffsetX.animateTo(0f) } },
    ) { change, dragAmount ->
        rawDragTotal += dragAmount
        val next = when {
            rawDragTotal < 0f && samsungCanSwipeLeft ->
                (rawDragTotal * 0.45f).coerceIn(-maxNudge, 0f)
            rawDragTotal > 0f && samsungCanSwipeRight ->
                (rawDragTotal * 0.45f).coerceIn(0f, maxNudge)
            else -> (dismissOffsetX.value + dragAmount).let {
                when {
                    !canLeft -> it.coerceAtLeast(0f)
                    !canRight -> it.coerceAtMost(0f)
                    else -> it
                }
            }
        }
        scope.launch { dismissOffsetX.snapTo(next) }
        change.consume()
    }
}


/** The elevation the island casts when its shadow is switched on. */
private const val ISLAND_SHADOW_ELEVATION_DP = 6

/**
 * How long a notch's ears take to grow or pull in when the island morphs between a notch and a state
 * that isn't one — deliberately shorter than the transition around it, so the ears are settled well
 * before the body has finished changing shape. Scaled by the user's animation-duration setting like
 * every other timing.
 */
private const val NOTCH_EAR_TRANSITION_MS = 110

/** How far the dismiss glyph sits from the window edge it is pinned to. */
private const val DISMISS_GLYPH_INSET_DP = 20

/**
 * The panel uncovered behind the island while a window-mode dismiss swipe slides it aside. The
 * glyph is pinned to the edge the island is leaving ([gapOnStart] when it slides right), so it
 * always lands in the gap rather than under the island, and defaults to a trash can when the user
 * has picked no icon of their own. A picked image is drawn untinted: flattening a photo or a logo
 * to a single colour would destroy it, so the icon colour reaches Material glyphs only.
 *
 * [settle] (0 to 1) is how far the panel has turned back into the normal cutout: its colour
 * cross-fades to the normal background while the glyph fades out. Read inside draw lambdas, so a
 * moving value never recomposes the panel.
 */
@Composable
internal fun DismissBackdrop(
    appearance: AppearanceSettings,
    appColor: Color?,
    iconSize: Dp,
    gapOnStart: Boolean,
    modifier: Modifier = Modifier,
    settle: () -> Float = { 0f },
) {
    val restingBrush = appearance.backgroundNormal.resolveBrush(appColor, appColor)
    val backdrop = appearance.dismissBackdropColor?.resolve(appColor, appColor)
        ?: MaterialTheme.colorScheme.surfaceContainerHigh
    val glyphColor = appearance.dismissIconColor?.resolve(appColor, appColor)
        ?: if (backdrop.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR
    val resolved = rememberResolvedIcon(appearance.dismissIcon)

    Box(
        modifier = modifier.background(backdrop),
        contentAlignment = if (gapOnStart) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        // Normal cutout fill, fading in over the panel colour
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = settle() }
                .background(restingBrush),
        )
        val placement = Modifier
            .padding(horizontal = DISMISS_GLYPH_INSET_DP.dp)
            .size(iconSize)
            .graphicsLayer { alpha = 1f - settle() }
        val bitmap = resolved.bitmap
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = placement,
            )
        } else {
            Icon(
                imageVector = resolved.vector ?: Icons.Rounded.Delete,
                contentDescription = null,
                tint = glyphColor,
                modifier = placement,
            )
        }
    }
}

/** A static, non-interactive pill used by the settings screen for previewing one state. */
@Composable
fun IslandPreview(
    event: IslandEvent,
    width: Dp,
    heightDp: Int,
    cornerTopLeftDp: Int,
    cornerTopRightDp: Int,
    cornerBottomLeftDp: Int,
    cornerBottomRightDp: Int,
    topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP,
    expanded: Boolean,
    appearance: AppearanceSettings = AppearanceSettings(),
    showActions: Boolean = true,
    collapsedHeightDp: Int = IslandLayout.DEFAULT_COLLAPSED.heightDp,
    onHeightMeasured: ((Int) -> Unit)? = null,
) {
    // [ExpandedContent] measures its inner column only, so the camera band and the column's bottom
    // padding have to be added back before the value can be used as an island height — otherwise the
    // pill ends up short by both insets and the chip row is clipped against its bottom edge.
    var measuredInnerHeightDp by remember(event.id, expanded, topMarginDp, appearance.actionButtonHeightDp, showActions) {
        mutableStateOf(0)
    }
    val hasActions = showActions && event.actions.isNotEmpty()
    fun islandHeightFor(innerHeightDp: Int): Int = calculateExpandedNotificationHeightDp(
        baseExpandedHeightDp = heightDp,
        topMarginDp = topMarginDp,
        measuredInnerHeightDp = innerHeightDp,
        buttonHeightDp = appearance.actionButtonHeightDp,
        hasActions = hasActions,
    )
    val effectiveHeightDp = if (expanded) islandHeightFor(measuredInnerHeightDp) else heightDp
    val eventPrimaryColor = event.primaryColor()
    val previewShape = if (!expanded && appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR) {
        SamsungNowBarPillShape
    } else {
        cornerShape(
            topLeft = cornerTopLeftDp.dp,
            topRight = cornerTopRightDp.dp,
            bottomLeft = cornerBottomLeftDp.dp,
            bottomRight = cornerBottomRightDp.dp,
        )
    }
    IslandSurface(
        modifier = Modifier.size(width, effectiveHeightDp.dp),
        shape = previewShape,
        appearance = appearance,
        // A static preview shows one state outright, so snap the fill to it.
        progress = if (expanded) 1f else 0f,
        appColor = eventPrimaryColor,
        adaptiveColor = eventPrimaryColor,
    ) {
        if (expanded) {
            ExpandedContent(
                event = event,
                showActions = showActions,
                appearance = appearance,
                topMarginDp = topMarginDp,
                replyingTo = null,
                replySent = false,
                progressData = event.progressData,
                onAction = {},
                onStartReply = {},
                onCancelReply = {},
                onSendReply = {},
                showPinButton = false,
                onHeightMeasured = { measured ->
                    measuredInnerHeightDp = measured
                    onHeightMeasured?.invoke(islandHeightFor(measured))
                },
            )
        } else {
            CollapsedContent(
                event = event,
                heightDp = heightDp,
                samsungStyle = appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR,
                progressBarColor = appearance.progressBarColor,
            )
        }
    }
}

/**
 * The island's outline stroke, or null when the user has it switched off. The stroke's own opacity
 * folds into the colour's alpha.
 */
@Composable
internal fun AppearanceSettings.outlineStroke(appColor: Color?, adaptiveColor: Color?): BorderStroke? {
    if (!strokeEnabled) {
        return null
    }
    val baseColor = strokeColor.resolve(appColor, adaptiveColor)
    return BorderStroke(
        width = strokeWidthDp.dp,
        color = baseColor.copy(alpha = (baseColor.alpha * strokeOpacity).coerceIn(0f, 1f)),
    )
}

/**
 * The island's surface: shadow, optional stroke and the background fill. [progress] (0 = collapsed,
 * 1 = expanded) cross-fades the normal fill into the expanded fill, so if the two states use
 * different colours (or gradients) the background morphs in lockstep with the size animation.
 *
 * @param contentInsetHorizontal keeps [content] clear of a shape that doesn't use the full width of
 *   its box — the flared ears of a [NotchShape]. The fills still cover the whole shape, ears
 *   included; only the content is pulled in.
 * @param contentInsetVertical the same, for a notch turned onto a side edge, whose ears run down the
 *   box rather than across it.
 * @param contentInsetBottom the same, for the bottom ears of a [NotchLikeShape], which hang below
 *   the body rather than beside it.
 */
@Composable
internal fun IslandSurface(
    modifier: Modifier,
    shape: Shape,
    appearance: AppearanceSettings,
    progress: Float,
    appColor: Color? = null,
    adaptiveColor: Color? = null,
    drawStroke: Boolean = true,
    contentInsetHorizontal: Dp = 0.dp,
    contentInsetVertical: Dp = 0.dp,
    contentInsetBottom: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val isSamsung = appearance.islandStyle == IslandStyle.SAMSUNG_NOW_BAR
    val normalBrush = if (isSamsung) {
        SolidColor(SAMSUNG_PILL_BACKGROUND)
    } else {
        appearance.backgroundNormal.resolveBrush(appColor, adaptiveColor)
    }
    val expandedBrush = appearance.backgroundExpanded.resolveBrush(appColor, adaptiveColor)
    val normalBaseColor = if (isSamsung) {
        SAMSUNG_PILL_BACKGROUND
    } else {
        appearance.backgroundNormal.resolveBaseColor(appColor, adaptiveColor)
    }
    val expandedBaseColor = appearance.backgroundExpanded.resolveBaseColor(appColor, adaptiveColor)
    val currentBaseColor = lerp(normalBaseColor, expandedBaseColor, progress)

    val repColor = lerp(
        if (isSamsung) SAMSUNG_PILL_BACKGROUND else appearance.backgroundNormal.representativeColor(appColor, adaptiveColor),
        appearance.backgroundExpanded.representativeColor(appColor, adaptiveColor),
        progress,
    )

    val autoContentColor = if (repColor.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR
    val contentColor = if (isSamsung && progress < 0.5f) {
        Color.White
    } else {
        appearance.textColor?.resolve(appColor, adaptiveColor) ?: autoContentColor
    }
    val userBorder = if (drawStroke) appearance.outlineStroke(appColor, adaptiveColor) else null
    val border = if (!drawStroke) {
        null
    } else if (isSamsung) {
        val compactAlpha = (1f - progress).coerceIn(0f, 1f)
        when {
            compactAlpha > 0.01f && userBorder == null -> BorderStroke(
                width = SAMSUNG_PILL_STROKE_WIDTH_DP.dp,
                color = SAMSUNG_PILL_STROKE_COLOR.copy(alpha = SAMSUNG_PILL_STROKE_COLOR.alpha * compactAlpha),
            )
            compactAlpha > 0.01f && userBorder != null -> if (progress < 0.5f) {
                BorderStroke(
                    width = SAMSUNG_PILL_STROKE_WIDTH_DP.dp,
                    color = SAMSUNG_PILL_STROKE_COLOR,
                )
            } else {
                userBorder
            }
            else -> userBorder
        }
    } else {
        userBorder
    }
    val shadowDp = if (isSamsung) {
        lerpDp(0.dp, if (appearance.shadowEnabled) ISLAND_SHADOW_ELEVATION_DP.dp else 0.dp, progress)
    } else if (appearance.shadowEnabled) {
        ISLAND_SHADOW_ELEVATION_DP.dp
    } else {
        0.dp
    }
    // [Surface] strokes a shape whole, with no way to leave a segment out, so a notch draws its own.
    val notch = shape as? NotchShape
    val notchBorder =
        if (notch != null && border != null) Modifier.notchBorder(border, notch) else Modifier

    Surface(
        modifier = modifier
            .then(notchBorder)
            .background(currentBaseColor, shape),
        shape = shape,
        color = currentBaseColor,
        contentColor = contentColor,
        shadowElevation = shadowDp,
        tonalElevation = 0.dp,
        border = if (notch == null) border else null,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(modifier = Modifier.fillMaxSize().background(currentBaseColor)) {
                Box(modifier = Modifier.fillMaxSize().background(normalBrush))
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = progress }
                            .background(expandedBrush),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = contentInsetHorizontal, vertical = contentInsetVertical)
                        .padding(bottom = contentInsetBottom)
                ) {
                    content()
                }
            }
        }
    }
}

/**
 * Strokes a notch's outline everywhere except along its top edge, which lies on the screen's own
 * edge where a line reads as a stray mark rather than part of the shape. Stroked at double width and
 * clipped to the silhouette so only the inner half lands, which is what [Modifier.border] does for
 * every other island shape — the two have to look identical where they do overlap.
 */
private fun Modifier.notchBorder(stroke: BorderStroke, shape: NotchShape) = drawWithContent {
    drawContent()
    val widthPx = stroke.width.toPx()
    if (widthPx <= 0f) {
        return@drawWithContent
    }
    clipPath(shape.path(size, this, includeFlatEdge = true)) {
        drawPath(
            path = shape.path(size, this@drawWithContent, includeFlatEdge = false),
            brush = stroke.brush,
            style = Stroke(widthPx * 2f),
        )
    }
}

/**
 * The island's outline: [Modifier.border] for an ordinary rounded shape, and a top-edge-less stroke
 * for a notch. Lets a call site that doesn't know which shape it has draw the right one.
 */
private fun Modifier.outlineBorder(stroke: BorderStroke, shape: Shape): Modifier =
    if (shape is NotchShape) notchBorder(stroke, shape) else border(stroke, shape)

/**
 * Builds a rounded shape with each corner independently sized (LTR-mapped). Corners are clamped to
 * be non-negative: the spring animation driving the radii overshoots below its target, so easing a
 * corner down to 0 dp momentarily produces a negative value, which Compose refuses to render
 * ("RoundRect with negative corners could not be rendered"). Clamping yields a plain rectangle at 0.
 *
 * A positive [flare] swaps in the [NotchShape] instead, whose outward-curving top corners replace
 * the top radii entirely. A positive [earLeft] or [earRight] swaps in the [NotchLikeShape], whose
 * lower corners are concave ears. At zero for both this returns exactly what it always did, so a
 * state that is neither renders through the same path as before.
 */
private fun cornerShape(
    topLeft: Dp,
    topRight: Dp,
    bottomLeft: Dp,
    bottomRight: Dp,
    flare: Dp = 0.dp,
    edge: NotchEdge = NotchEdge.TOP,
    earLeft: Dp = 0.dp,
    earRight: Dp = 0.dp,
): Shape = if (flare > 0.dp) {
    NotchShape(
        flare = flare,
        bottomLeft = bottomLeft.coerceAtLeast(0.dp),
        bottomRight = bottomRight.coerceAtLeast(0.dp),
        edge = edge,
    )
} else if (earLeft > 0.dp || earRight > 0.dp) {
    NotchLikeShape(
        topLeft = topLeft.coerceAtLeast(0.dp),
        topRight = topRight.coerceAtLeast(0.dp),
        earLeft = earLeft,
        earRight = earRight,
    )
} else {
    RoundedCornerShape(
        topStart = topLeft.coerceAtLeast(0.dp),
        topEnd = topRight.coerceAtLeast(0.dp),
        bottomStart = bottomLeft.coerceAtLeast(0.dp),
        bottomEnd = bottomRight.coerceAtLeast(0.dp),
    )
}

/**
 * The cover to draw for the music tile, or null to fall back to the note glyph. The media session's
 * own art wins; a player that publishes its cover as a remote URI (Spotify) leaves the session
 * without one, so the tile uses the cover lifted off that same player's media notification. Matched
 * on package so a stale cover is never drawn over a different player's track.
 */
@Composable
internal fun albumArtFor(
    event: IslandEvent,
    nowPlaying: NowPlaying?,
    expandedBackground: Boolean = false,
): ImageBitmap? {
    val notificationArt by MediaArtBus.state.collectAsStateWithLifecycle()
    if (event.media?.showAlbumArt != true &&
        !(expandedBackground && event.media?.showAlbumBackground == true)
    ) {
        return null
    }
    return if (expandedBackground && event.media?.showAlbumBackground == true) {
        nowPlaying?.albumBackgroundArt ?: nowPlaying?.albumArt
    } else {
        nowPlaying?.albumArt
    }
        ?: notificationArt?.takeIf { it.packageName == nowPlaying?.packageName }?.art
}

/**
 * The colour of the ring around the album cover, or null when the user hasn't asked for one. An
 * enabled ring with no colour picked falls back to the tile's own accent, matching what the
 * settings screen offers as its default swatch. An app/adaptive colour follows the event's own
 * colour, like the island background does.
 */
@Composable
internal fun albumArtStrokeFor(event: IslandEvent): Color? =
    event.media?.takeIf { it.albumArtStroke }?.let { media ->
        val eventColor = event.primaryColor()
        media.albumArtStrokeColor?.resolve(appColor = eventColor, adaptiveColor = eventColor)
            ?: event.accent
    }

/** The fraction of its container a badge takes, and the fraction the glyph inside it takes. */
private const val BADGE_SIZE_FRACTION = 0.72f
/** The share of the pill's height left before its badge, shared by the collapsed and split pills. */
private const val COLLAPSED_BADGE_INSET_FRACTION = 0.16f
private const val BADGE_ICON_FRACTION = 0.46f
/** The status dot's diameter as a fraction of the pill's height. */
private const val STATUS_DOT_SIZE_FRACTION = 0.18f
/**
 * The dot's box is this many dots wide, so the radiating ring (which grows to 2.4 dots) is never
 * clipped.
 */
private const val STATUS_DOT_BOX_SCALE = 2.5f
/** The room left between the status dot's box and the camera hole, with the dot left of the camera. */
private const val STATUS_DOT_CAMERA_GAP_DP = 4f
/** The room left between the status dot itself (not its box) and the camera hole, with the dot right of it. */
private const val STATUS_DOT_RIGHT_CAMERA_GAP_DP = 3f
/** [STATUS_DOT_RIGHT_CAMERA_GAP_DP] on the expanded card, whose larger header reads tighter around the hole. */
private const val STATUS_DOT_RIGHT_EXPANDED_CAMERA_GAP_DP = 4f

/** The width of the status dot's box on a pill [heightDp] tall. */
private fun statusDotBoxDp(heightDp: Int): Float = heightDp * STATUS_DOT_SIZE_FRACTION * STATUS_DOT_BOX_SCALE

/**
 * The room between the status dot's box and the camera hole. On the right the dot hugs the camera:
 * the gap is measured from the dot itself, so the box's ring margin may overlap the hole, and it is
 * a little wider on the [expanded] card.
 */
private fun statusDotCameraGapDp(heightDp: Int, onRight: Boolean, expanded: Boolean = false): Float = if (onRight) {
    val gap = if (expanded) STATUS_DOT_RIGHT_EXPANDED_CAMERA_GAP_DP else STATUS_DOT_RIGHT_CAMERA_GAP_DP
    gap - (statusDotBoxDp(heightDp) - heightDp * STATUS_DOT_SIZE_FRACTION) / 2f
} else {
    STATUS_DOT_CAMERA_GAP_DP
}

/**
 * The earliest the status dot's box can start from the pill's leading edge (its trailing edge when
 * the caller feeds mirrored, negated coordinates for a dot [onRight]): past the edge inset, past the
 * badge and its gap unless [onRight] (the badge only lives on the leading edge), then past
 * [leadingInsetDp] of whatever else the caller draws on that side.
 */
internal fun statusDotMinStartDp(heightDp: Int, leadingInsetDp: Int, onRight: Boolean = false): Float {
    val badgeDp = if (onRight) 0f else heightDp * (BADGE_SIZE_FRACTION + COLLAPSED_BADGE_INSET_FRACTION)
    return heightDp * COLLAPSED_BADGE_INSET_FRACTION + badgeDp + leadingInsetDp
}

/**
 * How far the collapsed pill has to grow on its leading edge so the status dot fits between the
 * badge and the camera hole with [statusDotCameraGapDp] to spare. Zero when it already fits, or
 * when the device reports no cutout.
 *
 * Shared by [DynamicIsland]'s drawing and the overlay's window sizing, so the window and the
 * touchable region always cover the grown pill.
 *
 * "Edge" means the leading edge, or the trailing edge when fed mirrored (negated) coordinates.
 *
 * @param pillLeftEdgeDp the pill's leading edge before growing, from the screen's horizontal centre.
 * @param cameraLeftEdgeDp the camera's near edge, from the same centre.
 * @param leadingInsetDp room already taken beside the badge, see [statusDotMinStartDp].
 * @param onRight whether the dot sits right of the camera and the caller fed mirrored coordinates.
 */
internal fun statusDotLeadingGrowthDp(
    pillLeftEdgeDp: Float,
    cameraLeftEdgeDp: Float?,
    heightDp: Int,
    leadingInsetDp: Int,
    onRight: Boolean = false,
): Int {
    if (cameraLeftEdgeDp == null) {
        return 0
    }
    val dotEnd = pillLeftEdgeDp + statusDotMinStartDp(heightDp, leadingInsetDp, onRight) + statusDotBoxDp(heightDp)
    val limit = cameraLeftEdgeDp - statusDotCameraGapDp(heightDp, onRight)
    return kotlin.math.ceil(dotEnd - limit).coerceAtLeast(0f).toInt()
}

/**
 * Where the status dot's box starts from the pill's leading edge (trailing edge when fed mirrored,
 * negated coordinates) once the pill has grown by
 * [growthDp]: flush against the camera's gap, and never closer to the badge than
 * [statusDotMinStartDp]. Without a known camera it stays just past the badge.
 */
internal fun statusDotStartDp(
    pillLeftEdgeDp: Float,
    cameraLeftEdgeDp: Float?,
    heightDp: Int,
    leadingInsetDp: Int,
    growthDp: Int,
    onRight: Boolean = false,
    expanded: Boolean = false,
): Float {
    val minStart = statusDotMinStartDp(heightDp, leadingInsetDp, onRight)
    if (cameraLeftEdgeDp == null) {
        return minStart
    }
    val fromCamera = cameraLeftEdgeDp - statusDotCameraGapDp(heightDp, onRight, expanded) - statusDotBoxDp(heightDp) -
        (pillLeftEdgeDp - growthDp)
    return maxOf(minStart, fromCamera)
}

/**
 * The badge diameter for a container [containerDp] tall. Shared by every collapsed surface that
 * draws one — the pill, the resting pill's glyph and the satellite bubble — so a badge is the same
 * fraction of its container whichever one it sits in.
 */
internal fun badgeSizeFor(containerDp: Int): Dp = (containerDp * BADGE_SIZE_FRACTION).dp

/** The glyph diameter to pair with [badgeSizeFor] for the same container. */
internal fun badgeIconSizeFor(containerDp: Int): Dp = (containerDp * BADGE_ICON_FRACTION).dp

/**
 * The badge an event draws for itself: the music tile's cover, the phone tile's caller photo, or the
 * event's icon. One place, so every surface showing an event — the collapsed pill, the satellite
 * bubble, the expanded music layout — resolves its art and falls back identically.
 *
 * @param showCallPhoto false on a surface a call can never reach, which then skips subscribing to
 *   [OnCallBus] altogether. The satellite bubble passes false: a call owns the whole cutout, so it
 *   is never parked beside one (see the overlay controller's satelliteAllowed).
 */
@Composable
internal fun EventBadge(
    event: IslandEvent,
    badgeSize: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    showCallPhoto: Boolean = true,
    samsungStyle: Boolean = false,
) {
    val nowPlaying by NowPlayingBus.state.collectAsStateWithLifecycle()
    val albumArt = albumArtFor(event, nowPlaying)
    val callPhoto = if (showCallPhoto) {
        val onCall = OnCallBus.state.collectAsStateWithLifecycle().value
        event.call?.takeIf { it.showPhoto }?.let { onCall?.photo }
    } else {
        null
    }
    val navTurnIcon = if (event.navigation != null) {
        ActiveNavigationBus.state.collectAsStateWithLifecycle().value
            ?.takeIf { it.packageName == event.navigation.packageName }
            ?.turnIcon
    } else {
        null
    }

    when {
        navTurnIcon != null -> Box(
            modifier = modifier
                .size(badgeSize)
                .clip(if (samsungStyle) OneUiSquircleShape else CircleShape)
                .background(event.accent),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Image(
                bitmap = navTurnIcon,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(badgeSize * 0.72f),
            )
        }

        albumArt != null -> AlbumArt(
            bitmap = albumArt,
            size = badgeSize,
            modifier = modifier,
            rotate = event.media?.rotateAlbumArt == true,
            circle = event.media?.circleCover == true,
            playing = nowPlaying?.isPlaying == true,
            strokeColor = albumArtStrokeFor(event),
            samsungSquircle = samsungStyle,
        )

        callPhoto != null -> ContactPhoto(
            bitmap = callPhoto,
            size = badgeSize,
            modifier = modifier,
            samsungSquircle = samsungStyle,
        )

        else -> IconBadge(
            event = event,
            badgeSize = badgeSize,
            iconSize = iconSize,
            modifier = modifier,
            samsungStyle = samsungStyle,
        )
    }
}

/**
 * The collapsed pill's contents: the badge, the label, and whatever the live tiles want to put
 * beside them. Sized to [heightDp] so it fits the user's own geometry.
 *
 * @param trailingInsetDp extra room to leave on the trailing edge, so whatever the caller draws
 *   there — today the permission dots — isn't overlapped by the timer's remaining time or the
 *   progress ring.
 * @param iconPop scale for the badge's arrival pop, driven by the caller. Hoisted rather than owned
 *   here because the collapsed content re-enters composition every time the island collapses back
 *   from expanded, which would otherwise re-fire the pop on a collapse. Null (the settings preview)
 *   leaves the badge at rest.
 * @param progressBarColor the user's chosen colour for the progress ring; null keeps the theme's.
 */
@Composable
private fun CollapsedContent(
    event: IslandEvent,
    heightDp: Int,
    isStickToCamera: Boolean = false,
    trailingInsetDp: Int = 0,
    iconPop: Animatable<Float, AnimationVector1D>? = null,
    hotspot: HotspotState = HotspotState(),
    samsungStyle: Boolean = false,
    progressBarColor: CutoutColor? = null,
) {
    // The music tile's single transport button, opposite its cover. Never on the stuck-to-camera
    // pill (barely wider than the badge) nor beside the tiny player, which has no room for it.
    val rightButton = event.media
        ?.takeIf { it.rightButton && !it.miniPlayer && !isStickToCamera }
        ?.rightButtonAction
    val badgeSize = if (samsungStyle) (heightDp * SAMSUNG_BADGE_SIZE_FRACTION).dp else badgeSizeFor(heightDp)
    val iconSize = if (samsungStyle) (heightDp * SAMSUNG_BADGE_ICON_FRACTION).dp else badgeIconSizeFor(heightDp)
    val leadingInset = if (samsungStyle) (heightDp * SAMSUNG_BADGE_INSET_FRACTION).dp else (heightDp * 0.16f).dp
    val trailingInsetFraction = if (samsungStyle) SAMSUNG_TRAILING_INSET_FRACTION else COLLAPSED_TRAILING_INSET_FRACTION
    val trailingFontSize = if (samsungStyle) (heightDp * 0.36f).sp else (heightDp * 0.34f).sp

    Box(modifier = Modifier.fillMaxSize()) {
        // Scaled after the padding so the pop grows the badge about its own centre instead of
        // dragging it in from the pill's edge, and read inside the layer block so each frame redraws
        // without recomposing the pill.
        val placement = Modifier
            .align(if (isStickToCamera) Alignment.BottomCenter else Alignment.CenterStart)
            .padding(
                start = if (isStickToCamera) 0.dp else leadingInset,
                bottom = if (isStickToCamera) (heightDp * 0.14f).dp else 0.dp,
            )
            .then(
                if (iconPop != null) {
                    Modifier.graphicsLayer {
                        scaleX = iconPop.value
                        scaleY = iconPop.value
                    }
                } else {
                    Modifier
                }
            )
        // The music tile shows album art, the phone tile the caller's photo, on the normal cutout.
        EventBadge(
            event = event,
            badgeSize = badgeSize,
            iconSize = iconSize,
            modifier = placement,
            samsungStyle = samsungStyle,
        )
        // The timer tile shows the remaining time on the trailing edge, opposite its icon.
        if (event.timer != null && !isStickToCamera) {
            timerDisplayText()?.let { remaining ->
                Text(
                    text = remaining,
                    color = if (samsungStyle) Color.White else LocalContentColor.current,
                    fontSize = trailingFontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            end = (heightDp * trailingInsetFraction).dp + trailingInsetDp.dp,
                        ),
                )
            }
        }
        event.progressData?.takeIf { !isStickToCamera }?.let { progress ->
            CollapsedProgressIndicator(
                progress = progress,
                heightDp = heightDp,
                trailingInsetDp = trailingInsetDp,
                modifier = Modifier.align(Alignment.CenterEnd),
                customColor = progressBarColor?.resolve(event.primaryColor(), event.primaryColor()),
            )
        }
        rightButton?.let { action ->
            MediaNormalButton(
                action = action,
                heightDp = heightDp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = (heightDp * 0.16f).dp + trailingInsetDp.dp),
            )
        }
        // Live navigation cue
        if (event.navigation != null && !isStickToCamera) {
            val liveNav by ActiveNavigationBus.state.collectAsStateWithLifecycle()
            val cue = liveNav?.takeIf { it.packageName == event.navigation.packageName }?.compactCue
                ?: event.trailingText
            cue?.takeIf { it.isNotBlank() }?.let { navCue ->
                Text(
                    text = navCue,
                    color = if (samsungStyle) Color.White else LocalContentColor.current,
                    fontSize = trailingFontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            end = (heightDp * trailingInsetFraction).dp + trailingInsetDp.dp,
                        ),
                )
            }
        }
        // Trailing text (e.g. battery percentage for charging/battery low)
        if (event.timer == null && event.navigation == null && event.progressData == null && rightButton == null && !isStickToCamera) {
            event.trailingText?.let { trailingText ->
                Text(
                    text = trailingText,
                    color = event.colorOverride?.resolve() ?: event.trailingTextColor ?: if (samsungStyle) Color.White else LocalContentColor.current,
                    fontSize = trailingFontSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = (heightDp * trailingInsetFraction).dp + trailingInsetDp.dp),
                )
            }
        }
        
        // Connected-device count (hotspot)
        if (event.timer == null && event.progressData == null && rightButton == null && !isStickToCamera) {
            val badge = event.hotspot?.badge
            val count = hotspot.count
            if (badge != null && count != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = (heightDp * COLLAPSED_TRAILING_INSET_FRACTION).dp + trailingInsetDp.dp),
                ) {
                    badge.DrawCount(count, heightDp, showZero = true)
                }
            }
        }
    }
}

/**
 * One transport button on the trailing edge of the music tile's normal cutout, opposite the cover.
 * Which action it carries — previous, play/pause, next — is the user's pick; the play/pause icon
 * follows live playback from [NowPlayingBus], which is also where the tap is sent. Sized off
 * [heightDp], the user's own normal-cutout height, exactly as the badge opposite it is.
 */
@Composable
private fun MediaNormalButton(
    action: MusicRightButtonAction,
    heightDp: Int,
    modifier: Modifier = Modifier,
) {
    val nowPlaying by NowPlayingBus.state.collectAsStateWithLifecycle()
    val isPlaying = nowPlaying?.isPlaying == true
    val transport = nowPlaying?.transport
    val interaction = remember { MutableInteractionSource() }

    val icon = when (action) {
        MusicRightButtonAction.PREVIOUS -> Icons.Rounded.SkipPrevious
        MusicRightButtonAction.PLAY_PAUSE -> if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
        MusicRightButtonAction.NEXT -> Icons.Rounded.SkipNext
    }
    val label = stringResource(
        when (action) {
            MusicRightButtonAction.PREVIOUS -> R.string.music_prev_label
            MusicRightButtonAction.PLAY_PAUSE ->
                if (isPlaying) R.string.music_playpause_label_pause else R.string.music_playpause_label_play
            MusicRightButtonAction.NEXT -> R.string.music_next_label
        }
    )

    Box(
        modifier = modifier
            .size(badgeSizeFor(heightDp))
            .pressScale(interaction)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                enabled = transport != null,
                onClick = {
                    when (action) {
                        MusicRightButtonAction.PREVIOUS -> transport?.previous()
                        MusicRightButtonAction.PLAY_PAUSE -> transport?.playPause()
                        MusicRightButtonAction.NEXT -> transport?.next()
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = LocalContentColor.current,
            modifier = Modifier.size(badgeIconSizeFor(heightDp)),
        )
    }
}

/**
 * The tiny cutout's contents, drawn for the music tile's "Mini player" and the phone tile's "Mini
 * call": one glyph alone, on the leading edge — the pill swallows the camera hole with its trailing
 * half, so the leading extension is the only part of it free to hold anything. Deliberately nothing
 * else (no album cover, no contact photo): the pill is too small to carry one and still read as the
 * camera grown a little wider.
 * Sized off [heightDp] — the user's own normal-cutout height — so it scales with their geometry.
 *
 * @param iconPop scale for the glyph's arrival pop, hoisted by the caller exactly as
 *   [CollapsedContent] hoists the badge's.
 */
@Composable
private fun TinyTileContent(
    event: IslandEvent,
    heightDp: Int,
    iconPop: Animatable<Float, AnimationVector1D>? = null,
) {
    // A call event's own icon is the avatar standing in for a missing contact photo, which reads as
    // "a contact" rather than "a call" once it's alone on the pill; the tiny call shows a handset.
    val glyph = if (event.call != null) TINY_CALL_GLYPH else event.icon
    val pop = if (iconPop != null) {
        Modifier.graphicsLayer {
            scaleX = iconPop.value
            scaleY = iconPop.value
        }
    } else {
        Modifier
    }
    Box(modifier = Modifier.fillMaxSize()) {
        val placement = Modifier
            .align(Alignment.CenterStart)
            .padding(start = (heightDp * TINY_INSET_FRACTION).dp)
            .then(pop)
        when (glyph) {
            is IslandIcon.Vector -> Icon(
                imageVector = glyph.image,
                contentDescription = null,
                tint = LocalContentColor.current,
                modifier = placement.size(badgeIconSizeFor(heightDp)),
            )

            else -> IconBadge(
                event = event,
                badgeSize = badgeSizeFor(heightDp),
                iconSize = badgeIconSizeFor(heightDp),
                modifier = placement,
            )
        }
    }
}

/** The share of the tiny cutout's height left as padding at each end. */
private const val TINY_INSET_FRACTION = 0.18f

/** The glyph the tiny cutout carries for a call, standing in for the event's contact avatar. */
private val TINY_CALL_GLYPH = IslandIcon.Vector(Icons.Rounded.PhoneInTalk)

/** Opacity of the collapsed ring's track once the download completes, faded behind the fill disc. */
private const val PROGRESS_TRACK_ALPHA = 0.2f

/** How far a custom progress colour is blended toward white to derive its track. */
private const val CUSTOM_TRACK_LIGHTEN = 0.5f

/** Opacity of the track derived from a custom progress colour. */
private const val CUSTOM_TRACK_ALPHA = 0.7f

/**
 * The bar colour and track colour for a progress indicator, as a pair. A null [custom] keeps the
 * theme's primary and primaryContainer; otherwise the track is [custom] lightened by
 * [CUSTOM_TRACK_LIGHTEN] at [CUSTOM_TRACK_ALPHA].
 */
@Composable
private fun progressColors(custom: Color?): Pair<Color, Color> =
    if (custom != null) {
        custom to lerp(custom, Color.White, CUSTOM_TRACK_LIGHTEN).copy(alpha = CUSTOM_TRACK_ALPHA)
    } else {
        MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }

/**
 * A circular progress indicator on the trailing edge of the collapsed island. Sweeps from 0% to
 * 100% while in progress, and upon completion seamlessly fills in, bounces in a checkmark, and
 * emits an expanding radiating pulse wave.
 *
 * @param customColor the user's progress colour, already resolved; null keeps the theme colours.
 */
@Composable
private fun CollapsedProgressIndicator(
    progress: ProgressData,
    heightDp: Int,
    trailingInsetDp: Int,
    modifier: Modifier = Modifier,
    customColor: Color? = null,
) {
    val indicatorSize = (heightDp * 0.5f).dp
    val strokeWidth = (heightDp * 0.06f).dp
    val (primaryColor, primaryContainer) = progressColors(customColor)
    // Black or white by luminance so the tick stays readable on any custom fill
    val onPrimaryColor = when {
        customColor == null -> MaterialTheme.colorScheme.onPrimary
        customColor.luminance() > 0.5f -> Color.Black
        else -> Color.White
    }

    val indicatorModifier = modifier
        .padding(end = (heightDp * COLLAPSED_TRAILING_INSET_FRACTION).dp + trailingInsetDp.dp)

    if (progress.isIndeterminate) {
        CircularProgressIndicator(
            modifier = indicatorModifier.size(indicatorSize),
            color = primaryColor,
            trackColor = primaryContainer,
            strokeWidth = strokeWidth,
        )
        return
    }

    val fraction = if (progress.max <= 0) 0f
        else (progress.current.toFloat() / progress.max).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "collapsedProgress",
    )

    val isComplete = progress.isComplete || (fraction >= 1f && progress.max > 0)

    val fillScale by animateFloatAsState(
        targetValue = if (isComplete) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "progressCompleteFill",
    )

    val checkmarkScale by animateFloatAsState(
        targetValue = if (isComplete) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "progressCompleteCheckmark",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "completedProgressPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseScale",
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = if (isComplete) 0.65f else 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseAlpha",
    )

    Box(
        modifier = indicatorModifier.size(indicatorSize),
        contentAlignment = Alignment.Center,
    ) {
        // Radiating pulse wave upon download completion
        if (isComplete && pulseAlpha > 0f) {
            Box(
                modifier = Modifier
                    .size(indicatorSize)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    }
                    .clip(CircleShape)
                    .background(primaryColor),
            )
        }

        // Circular progress ring
        CircularProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier.size(indicatorSize),
            color = primaryColor,
            trackColor = if (isComplete) primaryColor.copy(alpha = PROGRESS_TRACK_ALPHA) else primaryContainer,
            strokeWidth = strokeWidth,
            strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
        )

        // Seamless inner fill disc
        if (fillScale > 0f) {
            Box(
                modifier = Modifier
                    .size(indicatorSize)
                    .graphicsLayer {
                        scaleX = fillScale
                        scaleY = fillScale
                    }
                    .clip(CircleShape)
                    .background(primaryColor),
                contentAlignment = Alignment.Center,
            ) {
                // Check mark icon
                if (checkmarkScale > 0f) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = onPrimaryColor,
                        modifier = Modifier
                            .size(indicatorSize * 0.65f)
                            .graphicsLayer {
                                scaleX = checkmarkScale
                                scaleY = checkmarkScale
                            },
                    )
                }
            }
        }
    }
}

/**
 * [RadiatingStatusDot] that pops in and out as [color] becomes non-null or null, like the permission
 * dots do. It keeps the last colour it was given, so the dot fades out in the colour it had instead
 * of vanishing the moment the colour is gone.
 */
@Composable
private fun AnimatedStatusDot(
    color: Color?,
    sizeDp: Dp,
    modifier: Modifier = Modifier,
) {
    var lastColor by remember { mutableStateOf(Color.Transparent) }
    if (color != null && color != lastColor) {
        lastColor = color
    }
    AnimatedVisibility(
        visible = color != null,
        modifier = modifier,
        enter = fadeIn() + scaleIn(initialScale = 0.4f),
        exit = fadeOut() + scaleOut(targetScale = 0.4f),
    ) {
        RadiatingStatusDot(color = lastColor, sizeDp = sizeDp)
    }
}

/**
 * A pulsing status dot, beside the camera on the pill and in the header band of the expanded card,
 * that radiates animated expanding rings
 * in the semantic status colour (e.g. green for Connected, red for Disconnected, yellow for Battery Low, blue for Lock).
 */
@Composable
private fun RadiatingStatusDot(
    color: Color,
    sizeDp: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radiatingStatus")
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "waveScale",
    )
    val waveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "waveAlpha",
    )

    Box(
        modifier = modifier.size(sizeDp * STATUS_DOT_BOX_SCALE),
        contentAlignment = Alignment.Center,
    ) {
        // Radiating pulse ring
        Box(
            modifier = Modifier
                .size(sizeDp)
                .graphicsLayer {
                    scaleX = waveScale
                    scaleY = waveScale
                    alpha = waveAlpha
                }
                .clip(CircleShape)
                .background(color),
        )
        // Solid center core dot
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(color),
        )
    }
}

/**
 * A chosen [IconSource] ready to draw: at most one of [bitmap] (a picked image, null while it is
 * still loading) and [vector] (a Material glyph) is set.
 */
private data class ResolvedIcon(val bitmap: ImageBitmap?, val vector: ImageVector?)

/** Resolves [icon] for drawing, loading a picked image off the main thread as the source changes. */
@Composable
private fun rememberResolvedIcon(icon: IconSource?): ResolvedIcon {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = icon) {
        value = when (icon) {
            is IconSource.Image -> withContext(Dispatchers.IO) {
                Uri.parse(icon.uri).loadImageBitmapOrNull(context)
            }
            is IconSource.Material, null -> null
        }
    }
    return ResolvedIcon(
        bitmap = bitmap,
        vector = (icon as? IconSource.Material)?.let { MaterialIconCatalog.iconFor(it.iconName) },
    )
}


/** The height of each shortcut button in the expanded center (its diameter too, in disc mode). */
private val CENTER_DISC_DP = 64.dp

/**
 * The expanded "center" the resting pill opens with [com.ekoehler.expressivecutout.data.EmptyClickAction.OPEN_CENTER]:
 * a titled row of round shortcut buttons, scrolling horizontally when they overflow. Sits in the
 * lower part of the cutout (clear of the camera), mirroring [ExpandedContent]'s placement.
 */
@Composable
private fun CenterContent(
    shortcuts: List<CenterShortcut>,
    showLabels: Boolean,
    fillContainers: Boolean,
    themedIcons: Boolean,
    onContentHeight: (Int) -> Unit,
    onShortcut: (CenterShortcut) -> Unit,
) {
    val density = LocalDensity.current.density
    val torchOn by TorchStateBus.on.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                // Report the content's natural height so the cutout can fit itself to it.
                .onGloballyPositioned { onContentHeight((it.size.height / density).toInt()) },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.center_shortcuts_title),
                color = LocalContentColor.current,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (shortcuts.isEmpty()) {
                Text(
                    text = stringResource(R.string.center_shortcuts_empty),
                    color = LocalContentColor.current.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                )
            } else {
                // Every shortcut shares the width equally (flex: 1), so the row always fills the
                // cutout with evenly-spread buttons. Under the EXPAND press animation a pressed button
                // borrows width from its siblings (they spring thinner) instead of overflowing in
                // place — the same give-and-take as the action chips (see [ActionChipRow]).
                val redistribute = LocalActionButtonAnimation.current == ActionButtonAnimation.EXPAND &&
                    shortcuts.size > 1
                val interactions = remember(shortcuts.size) {
                    List(shortcuts.size) { MutableInteractionSource() }
                }
                val pressedFlags = interactions.map { it.collectIsPressedAsState().value }
                val pressedIndex = if (redistribute) pressedFlags.indexOfFirst { it } else -1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shortcuts.forEachIndexed { i, shortcut ->
                        val target = when {
                            !redistribute || pressedIndex < 0 -> 1f
                            i == pressedIndex -> 1f + FULL_EXPAND_DELTA
                            else -> 1f - FULL_EXPAND_DELTA / (shortcuts.size - 1)
                        }
                        val weight by animateFloatAsState(
                            targetValue = target,
                            animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
                            label = "centerWeight",
                        )
                        CenterShortcutButton(
                            shortcut = shortcut,
                            showLabel = showLabels,
                            fillContainer = fillContainers,
                            themedIcon = themedIcons,
                            active = shortcut is CenterShortcut.Torch && torchOn,
                            onClick = { onShortcut(shortcut) },
                            interaction = interactions[i],
                            // When redistributing, the width give-and-take IS the press animation, so
                            // the button must not also widen itself in place.
                            animatePress = !redistribute,
                            modifier = Modifier.weight(weight),
                        )
                    }
                }
            }
        }
    }
}

/**
 * A single center shortcut: its container (a fixed disc, or a slot-filling pill when [fillContainer])
 * holding the glyph or the real launcher icon, with a small label beneath. A togglable shortcut that
 * is [active] lights up in the theme's primary / on-primary. Shares the island's [pressScale].
 */
@Composable
private fun CenterShortcutButton(
    shortcut: CenterShortcut,
    showLabel: Boolean,
    fillContainer: Boolean,
    themedIcon: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    animatePress: Boolean = true,
) {
    val containerColor = if (active) MaterialTheme.colorScheme.primary else LocalContentColor.current.copy(alpha = 0.14f)
    val glyphColor = if (active) MaterialTheme.colorScheme.onPrimary else LocalContentColor.current
    val shapeModifier = if (fillContainer) {
        Modifier.fillMaxWidth().height(CENTER_DISC_DP)
    } else {
        Modifier.size(CENTER_DISC_DP)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interaction,
            shape = CircleShape,
            color = containerColor,
            contentColor = glyphColor,
            modifier = shapeModifier.then(if (animatePress) Modifier.pressScale(interaction) else Modifier),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val appIcon = (shortcut as? CenterShortcut.LaunchApp)?.let { rememberAppIcon(it.packageName, themedIcon) }
                when {
                    // A themed (monochrome) app icon: tint its glyph to match the built-in shortcuts.
                    // Its safe-zone padding means it reads well filling the whole button.
                    appIcon?.themed == true -> Icon(
                        bitmap = appIcon.bitmap,
                        contentDescription = null,
                        tint = glyphColor,
                        modifier = Modifier.size(CENTER_DISC_DP),
                    )

                    appIcon != null -> androidx.compose.foundation.Image(
                        bitmap = appIcon.bitmap,
                        contentDescription = null,
                        modifier = Modifier.size(CENTER_DISC_DP * 0.6f).clip(CircleShape),
                    )

                    else -> Icon(
                        imageVector = CenterShortcutCatalog.iconFor(shortcut),
                        contentDescription = null,
                        tint = glyphColor,
                        modifier = Modifier.size(CENTER_DISC_DP * 0.46f),
                    )
                }
            }
        }
        if (showLabel) {
            Text(
                text = centerShortcutLabel(shortcut),
                color = LocalContentColor.current.copy(alpha = 0.85f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The label for a shortcut: its fixed string resource, or the app's display name for a launcher. */
@Composable
private fun centerShortcutLabel(shortcut: CenterShortcut): String {
    CenterShortcutCatalog.labelResFor(shortcut)?.let { return stringResource(it) }
    val pkg = (shortcut as? CenterShortcut.LaunchApp)?.packageName ?: return ""
    val context = LocalContext.current
    val label by produceState(initialValue = pkg, pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        }
    }
    return label
}

/** An app's loaded icon, and whether it's the themed (monochrome, tint-me) glyph vs the full-colour icon. */
private class LoadedAppIcon(val bitmap: ImageBitmap, val themed: Boolean)

/**
 * Loads an app's launcher icon off the main thread, or null if the package is gone. When [themed] is
 * on and the app ships an adaptive icon with a monochrome layer (API 33+), that layer is returned to
 * be tinted like the built-in shortcut glyphs; otherwise the full-colour icon is used.
 */
@Composable
private fun rememberAppIcon(packageName: String, themed: Boolean): LoadedAppIcon? {
    val context = LocalContext.current
    val icon by produceState<LoadedAppIcon?>(initialValue = null, packageName, themed) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val monochrome = if (themed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    (drawable as? AdaptiveIconDrawable)?.monochrome
                } else {
                    null
                }
                if (monochrome != null) {
                    LoadedAppIcon(monochrome.toBitmap().asImageBitmap(), themed = true)
                } else {
                    LoadedAppIcon(drawable.toBitmap().asImageBitmap(), themed = false)
                }
            }.getOrNull()
        }
    }
    return icon
}

/**
 * The time shown on the timer tile, formatted m:ss (or h:mm:ss past an hour), or null when no
 * timer is present. Reads [RunningTimerBus]: a running timer ticks against
 * [SystemClock.elapsedRealtime] (re-derived a few times a second so the collapsed pill and expanded
 * card stay in sync) — down towards its end for a countdown, up from its start for a count-up
 * stopwatch — while a paused timer shows its frozen value without ticking. A countdown rounds
 * seconds up so a fresh 5:00 timer reads "5:00" and lands on "0:00" exactly at zero; a count-up
 * rounds seconds down so a fresh stopwatch reads "0:00" and only advances once a full second passed.
 */
@Composable
private fun timerDisplayText(): String? {
    val timer by RunningTimerBus.state.collectAsStateWithLifecycle()
    val t = timer ?: return null
    val end = t.endElapsedRealtimeMs
    val ms = if (end != null) {
        var nowElapsed by remember(end) { mutableStateOf(SystemClock.elapsedRealtime()) }
        LaunchedEffect(end) {
            while (true) {
                nowElapsed = SystemClock.elapsedRealtime()
                delay(250L)
            }
        }
        (if (t.countsUp) nowElapsed - end else end - nowElapsed).coerceAtLeast(0L)
    } else {
        (t.pausedRemainingMs ?: return null).coerceAtLeast(0L)
    }
    return formatCallDuration(if (t.countsUp) ms / 1_000L else (ms + 999L) / 1_000L)
}

/** Formats an elapsed timestamp into a relative time string (e.g. "Now", "5s ago", "2m ago", "2h ago", "1d ago"). */
fun formatRelativeTime(postTimeMs: Long, nowMs: Long = System.currentTimeMillis()): String =
    NotificationHeaderResolver.formatRelativeTime(postTimeMs, nowMs)

/** Combines source app name and relative timestamp according to visibility settings. */
fun formatNotificationHeader(
    appName: String?,
    relativeTime: String?,
    showAppName: Boolean,
    showTimestamp: Boolean,
): String? = NotificationHeaderResolver.formatHeader(
    appName = appName,
    relativeTime = relativeTime,
    showAppName = showAppName,
    showTimestamp = showTimestamp,
)

@Composable
fun rememberRelativeTime(postTimeMs: Long?): String? {
    if (postTimeMs == null) {
        return null
    }
    val context = LocalContext.current
    val relativeTime by produceState(
        initialValue = NotificationHeaderResolver.formatLocalizedRelativeTime(context, postTimeMs),
        key1 = postTimeMs, key2 = context.resources.configuration,
    ) {
        while (true) {
            delay(1_000L)
            value = NotificationHeaderResolver.formatLocalizedRelativeTime(context, postTimeMs)
        }
    }
    return relativeTime
}

/**
 * A small rounded "Pinned" label with the filled pin glyph, vertically centred in the band beside
 * the camera so a pinned notification is recognisable at a glance. Tapping it calls [onClick] to
 * unpin.
 */
@Composable
private fun PinnedTag(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(LocalContentColor.current.copy(alpha = 0.15f))
                .clickable(onClickLabel = stringResource(R.string.cutout_unpin), onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.cutout_pinned_tag),
                color = LocalContentColor.current.copy(alpha = 0.7f),
                fontSize = 12.sp,
            )
            Icon(
                painter = painterResource(R.drawable.ic_pin_filled),
                contentDescription = null,
                tint = LocalContentColor.current.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * The notification header line with the app name and the relative time painted in their own
 * colours. Visibility and the " • " separator follow [NotificationHeaderResolver.formatHeader];
 * null when neither part is shown.
 */
private fun notificationHeaderText(
    appName: String?,
    relativeTime: String?,
    showAppName: Boolean,
    showTimestamp: Boolean,
    appNameColor: Color,
    timestampColor: Color,
): AnnotatedString? {
    val showApp = showAppName && !appName.isNullOrBlank()
    val showTime = showTimestamp && !relativeTime.isNullOrBlank()
    if (!showApp && !showTime) {
        return null
    }
    return buildAnnotatedString {
        if (showApp) {
            withStyle(SpanStyle(color = appNameColor)) { append(appName) }
        }
        if (showTime) {
            withStyle(SpanStyle(color = timestampColor)) {
                if (showApp) {
                    append(" • ")
                }
                append(relativeTime)
            }
        }
    }
}

@Composable
private fun ExpandedContent(
    event: IslandEvent,
    showActions: Boolean,
    appearance: AppearanceSettings,
    targetWidthDp: Int = 0,
    expandProgress: Float = 1f,
    topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP,
    hotspot: HotspotState = HotspotState(),
    canTurnOffHotspot: Boolean = false,
    onTurnOffHotspot: () -> Unit = {},
    replyingTo: IslandAction?,
    replySent: Boolean,
    progressData: ProgressData? = null,
    motion: IslandMotion = IslandMotion(
        AnimationStyle.EASE_IN_OUT,
        AnimationSpeed.DEFAULT,
        AnimationBounce.NORMAL,
        BASE_TRANSITION_MS,
    ),
    onAction: (IslandAction) -> Unit,
    onStartReply: (IslandAction) -> Unit,
    onCancelReply: () -> Unit,
    onSendReply: (String) -> Unit,
    onDismiss: () -> Unit = {},
    onPinToggle: () -> Unit = {},
    showPinButton: Boolean = true,
    onHeightMeasured: ((Int) -> Unit)? = null,
) {
    // The music tile has its own expanded layout (album art + playback controls).
    if (event.media != null) {
        MediaExpandedContent(
            event = event,
            appearance = appearance,
            buttonHeightDp = appearance.actionButtonHeightDp,
            topMarginDp = topMarginDp,
        )
        return
    }
    // The timer tile: icon + ticking time, and its Reset / Add 1 min chips.
    if (event.timer != null) {
        TimerExpandedContent(
            event = event,
            appearance = appearance,
            topMarginDp = topMarginDp,
            onAction = onAction,
        )
        return
    }
    val density = LocalDensity.current
    val hotspotCard = event.hotspot
    val ssidTitle = hotspotCard != null && hotspot.ssid != null
    val relativeTime = rememberRelativeTime(event.postTimeMs)
    val eventColor = event.primaryColor()
    val headerText = notificationHeaderText(
        appName = event.appName,
        relativeTime = relativeTime,
        showAppName = appearance.showSourceAppName,
        showTimestamp = appearance.showTimestamp,
        appNameColor = appearance.appNameColor?.resolve(eventColor, eventColor) ?: event.accent,
        timestampColor = appearance.timestampColor?.resolve(eventColor, eventColor) ?: event.accent,
    )
    val contentAlpha = if (expandProgress >= 1f) 1f else ((expandProgress - 0.25f) / 0.75f).coerceIn(0f, 1f)
    val contentWidthModifier = if (targetWidthDp > 36) {
        Modifier.width((targetWidthDp - 36).dp)
    } else {
        Modifier.fillMaxWidth()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .graphicsLayer { alpha = contentAlpha },
    ) {
        val swapEnter = fadeIn(motion.swapFade()) +
            scaleIn(motion.swapScale(), initialScale = motion.swapMinScale, transformOrigin = PIN_SWAP_ORIGIN)
        val swapExit = fadeOut(motion.swapFade()) +
            scaleOut(motion.swapScale(), targetScale = motion.swapMinScale, transformOrigin = PIN_SWAP_ORIGIN)

        // Pinned tag (tap to unpin)
        AnimatedVisibility(
            visible = event.pinned,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = -PINNED_TAG_END_INSET_DP.dp),
            enter = swapEnter,
            exit = swapExit,
        ) {
            PinnedTag(
                onClick = onPinToggle,
                modifier = Modifier.height(topMarginDp.dp),
            )
        }

        // Pin button
        AnimatedVisibility(
            visible = showPinButton && !event.pinned,
            modifier = Modifier.align(Alignment.TopEnd),
            enter = swapEnter,
            exit = swapExit,
        ) {
            IconButton(
                onClick = onPinToggle,
                modifier = Modifier.size(topMarginDp.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_pin),
                    contentDescription = stringResource(R.string.cutout_pin),
                    tint = LocalContentColor.current.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .then(contentWidthModifier)
                .wrapContentHeight(unbounded = true, align = Alignment.Top)
                .padding(top = topMarginDp.dp, bottom = EXPANDED_NOTIFICATION_BOTTOM_PADDING_DP.dp)
                .onGloballyPositioned { coordinates ->
                    val hDp = with(density) { coordinates.size.height.toDp().value.roundToInt() }
                    if (hDp > 0) {
                        onHeightMeasured?.invoke(hDp)
                    }
                },
            verticalArrangement = Arrangement.spacedBy(ACTIONS_ROW_SPACING_DP.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconBadge(
                    event = event,
                    badgeSize = 44.dp,
                    iconSize = 26.dp,
                    defaultContainer = appearance.badgeContainerColor?.resolve(eventColor, eventColor),
                    defaultGlyph = appearance.badgeContentColor?.resolve(eventColor, eventColor),
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (headerText != null) {
                        Text(
                            text = headerText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (ssidTitle) hotspot.ssid.orEmpty() else event.label,
                        color = appearance.titleColor?.resolve(eventColor, eventColor) ?: LocalContentColor.current,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    event.detail?.takeIf { !ssidTitle }?.let { detail ->
                        Text(
                            text = detail,
                            color = LocalContentColor.current.copy(alpha = 0.70f),
                            fontSize = 12.sp,
                            maxLines = if (appearance.showFullNotificationText) 20 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (event.secondaryLines.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            event.secondaryLines.forEach { line ->
                                Text(
                                    text = line,
                                    color = LocalContentColor.current.copy(alpha = 0.70f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val (progressBarColor, progressTrackColor) =
                        progressColors(appearance.progressBarColor?.resolve(eventColor, eventColor))
                    var lastProgressData by remember { mutableStateOf(progressData) }
                    if (progressData != null) {
                        lastProgressData = progressData
                    }
                    AnimatedVisibility(visible = progressData != null && !progressData.isComplete) {
                        // Material's default indicator is a 4dp hairline at a fixed 240dp width,
                        // which reads as a stray line on the island. Span the text column and set
                        // the thickness explicitly — the bar derives its stroke from this height.
                        // requiredHeight, not height: the latter coerces into whatever the column
                        // has left over, which is what let a tight card flatten the bar.
                        val barModifier = Modifier
                            .fillMaxWidth()
                            .padding(top = PROGRESS_BAR_TOP_GAP_DP.dp)
                            .requiredHeight(PROGRESS_BAR_HEIGHT_DP.dp)
                        lastProgressData?.let { p ->
                            if (p.isIndeterminate) {
                                LinearProgressIndicator(
                                    modifier = barModifier,
                                    color = progressBarColor,
                                    trackColor = progressTrackColor,
                                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                                )
                            } else {
                                val fraction = if (p.max <= 0) 0f
                                    else (p.current.toFloat() / p.max).coerceIn(0f, 1f)
                                val animatedFraction by animateFloatAsState(
                                    targetValue = fraction,
                                    label = "notificationProgress",
                                )
                                LinearProgressIndicator(
                                    progress = { animatedFraction },
                                    modifier = barModifier,
                                    color = progressBarColor,
                                    trackColor = progressTrackColor,
                                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                                )
                            }
                        }
                    }
                }
            }

            if (hotspotCard != null) {
                // Connected devices
                if (hotspot.clients.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val deviceFill = hotspotCard.deviceContainerColor?.resolve() ?: MaterialTheme.colorScheme.surfaceContainerHigh
                        val deviceInk = hotspotCard.deviceTextColor?.resolve() ?: inkOn(deviceFill)
                        hotspot.clients.forEachIndexed { index, mac ->
                            Text(
                                text = mac,
                                color = deviceInk,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        deviceFill,
                                        groupedShape(isFirst = index == 0, isLast = index == hotspot.clients.lastIndex),
                                    )
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            )
                        }
                    }
                }

                // Turn off button
                if (canTurnOffHotspot) {
                    val turnOffFill = hotspotCard.turnOffColor?.resolve() ?: event.effectiveTint()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .height(appearance.actionButtonHeightDp.dp)
                                .clip(actionChipShape(appearance.actionButtonStyle))
                                .background(turnOffFill)
                                .clickable(onClick = onTurnOffHotspot)
                                .padding(horizontal = 18.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.hotspot_turn_off),
                                color = inkOn(turnOffFill),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Fall back to the notification's own accent / a neutral tint when unset.
            val sendColor = appearance.sendButtonColor?.resolve() ?: event.accent
            when {
                replySent -> ReplySentRow(
                    tint = sendColor,
                    heightDp = appearance.actionButtonHeightDp,
                    alignment = appearance.sentAlignment,
                )

                replyingTo != null -> ReplyRow(
                    hint = replyingTo.reply?.hint,
                    accent = event.accent,
                    sendColor = sendColor,
                    cancelColor = appearance.cancelButtonColor?.resolve(),
                    inputStyle = appearance.replyInputStyle,
                    cancelOnLeft = appearance.cancelButtonOnLeft,
                    heightDp = appearance.actionButtonHeightDp,
                    onSend = onSendReply,
                    onCancel = onCancelReply,
                )

                showActions && event.actions.isNotEmpty() -> {
                    val chipFill = appearance.actionButtonColor?.resolve() ?: event.accent
                    ActionChipRow(
                        actions = event.actions.take(3),
                        style = appearance.actionButtonStyle,
                        fill = chipFill,
                        heightDp = appearance.actionButtonHeightDp,
                        alignment = appearance.actionButtonAlignment,
                        onChip = { action ->
                            if (action.reply != null) {
                                onStartReply(action)
                            } else {
                                onAction(action)
                            }
                        },
                    )
                }
            }
        }
    }
}

/** The corner shape every expanded action button shares: rounded square for Material You, a pill otherwise. */
private fun actionChipShape(style: ActionButtonStyle): Shape = when (style) {
    ActionButtonStyle.MATERIAL_YOU -> RoundedCornerShape(16.dp)
    else -> CircleShape
}

/** The tint the event's icon and accents resolve to: per-event override, then theme role, then the event's own accent. */
@Composable
private fun IslandEvent.effectiveTint(): Color =
    colorOverride?.resolve() ?: if (useThemeColor) MaterialTheme.colorScheme.forRole(themeColorRole) else accent

/**
 * A single action chip. [style] selects between the Material 3 Expressive and Material You looks;
 * [fill] is the base colour those looks derive their container/outline from.
 */
@Composable
private fun ActionChip(
    action: IslandAction,
    style: ActionButtonStyle,
    fill: Color,
    heightDp: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interaction: MutableInteractionSource = remember { MutableInteractionSource() },
    animatePress: Boolean = true,
    horizontalPaddingDp: Int = 18,
) {
    val shape = actionChipShape(style)
    val container = when (style) {
        ActionButtonStyle.EXPRESSIVE_TONAL -> fill.copy(alpha = 0.22f)
        ActionButtonStyle.EXPRESSIVE_FILLED -> fill
        ActionButtonStyle.MATERIAL_YOU -> fill.copy(alpha = 0.16f)
        ActionButtonStyle.OUTLINED -> Color.Transparent
    }
    val content = when (style) {
        // A solid fill needs ink that contrasts with it; the rest sit on a translucent tint.
        ActionButtonStyle.EXPRESSIVE_FILLED -> if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR
        ActionButtonStyle.OUTLINED -> fill
        else -> LocalContentColor.current
    }
    val border = if (style == ActionButtonStyle.OUTLINED) {
        BorderStroke(1.5.dp, fill.copy(alpha = 0.7f))
    } else {
        null
    }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = container,
        contentColor = content,
        border = border,
        modifier = modifier
            .height(heightDp.dp)
            .then(if (animatePress) Modifier.pressScale(interaction) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = action.label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = horizontalPaddingDp.dp),
            )
        }
    }
}

/**
 * The button press reaction, chosen in settings and provided by [DynamicIsland] so every
 * [pressScale] call site (action chips, reply buttons, call buttons) picks it up without threading
 * the setting through each one. Defaults to [ActionButtonAnimation.SCALE].
 */
private val LocalActionButtonAnimation = staticCompositionLocalOf { ActionButtonAnimation.SCALE }

/** How far the EXPAND press animation widens a button, on each side. */
private val PRESS_EXPAND_DP = 7.dp

/**
 * In a full-width (flex) row, how much extra weight a pressed chip borrows from its siblings under
 * the EXPAND animation: it grows by this share while the others give up the same total between
 * them, so the row always fills exactly its own width.
 */
private const val FULL_EXPAND_DELTA = 0.15f

/**
 * The expanded action chips row. In [ActionButtonAlignment.FULL] the chips share the width equally;
 * every other alignment sizes them to content and positions the row as a group. When the button
 * animation is [ActionButtonAnimation.EXPAND] *and* the row is full with more than one chip, a
 * pressed chip borrows width from its siblings ([FULL_EXPAND_DELTA]) — its weight springs up while
 * theirs spring down by the same total — an expressive give-and-take that keeps the row at 100%.
 * In every other case each chip animates itself in place via [ActionChip]'s own [pressScale].
 */
@Composable
private fun ActionChipRow(
    actions: List<IslandAction>,
    style: ActionButtonStyle,
    fill: Color,
    heightDp: Int,
    alignment: ActionButtonAlignment,
    onChip: (IslandAction) -> Unit,
) {
    val full = alignment == ActionButtonAlignment.FULL
    val redistribute = full && actions.size > 1 &&
        LocalActionButtonAnimation.current == ActionButtonAnimation.EXPAND
    val interactions = remember(actions.size) { List(actions.size) { MutableInteractionSource() } }
    // Which chip is currently held (first press wins) — drives the width give-and-take. Collected for
    // every chip on each composition so the number of composable calls stays constant.
    val pressedFlags = interactions.map { it.collectIsPressedAsState().value }
    val pressedIndex = if (redistribute) pressedFlags.indexOfFirst { it } else -1
    val chipPadding = if (actions.size >= 3) 12 else 18
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, alignment.toHorizontal()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEachIndexed { i, action ->
            val chipModifier = when {
                redistribute -> {
                    val target = when {
                        pressedIndex < 0 -> 1f
                        i == pressedIndex -> 1f + FULL_EXPAND_DELTA
                        else -> 1f - FULL_EXPAND_DELTA / (actions.size - 1)
                    }
                    val weight by animateFloatAsState(
                        targetValue = target,
                        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
                        label = "chipWeight",
                    )
                    Modifier.weight(weight)
                }
                full -> Modifier.weight(1f)
                else -> Modifier.weight(1f, fill = false)
            }
            ActionChip(
                action = action,
                style = style,
                fill = fill,
                heightDp = heightDp,
                onClick = { onChip(action) },
                modifier = chipModifier,
                interaction = interactions[i],
                // When redistributing, the give-and-take of widths IS the press animation, so the
                // chip must not also expand itself in place.
                animatePress = !redistribute,
                horizontalPaddingDp = chipPadding,
            )
        }
    }
}

/**
 * The press reaction shared by the action chips and the reply buttons, so every tap on the island
 * feels the same. Two flavours, selected via [LocalActionButtonAnimation]:
 * [ActionButtonAnimation.SCALE] is the expressive "squish" — a springy scale-down that settles back
 * with a little bounce on release; [ActionButtonAnimation.EXPAND] instead briefly widens the button
 * by [PRESS_EXPAND_DP] on each side. Both animate on the same spring and via [graphicsLayer], so the
 * surrounding layout never reflows.
 */
/**
 * The animated row weights for a group of call buttons sharing one row, one per [interactions]
 * entry: holding a button down springs it wider while its neighbours shrink by the same total,
 * the expressive button-group squeeze. See [callGroupWeight].
 */
@Composable
private fun rememberCallGroupWeights(interactions: List<MutableInteractionSource>): List<Float> {
    val pressed = interactions.map { it.collectIsPressedAsState().value }
    val pressedIndex = pressed.indexOf(true)
    return pressed.indices.map { index ->
        animateFloatAsState(
            targetValue = callGroupWeight(pressedIndex, index, interactions.size),
            animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
            label = "callGroupWeight",
        ).value
    }
}

/**
 * The row weight the button at [index] should take while the button at [pressedIndex] (-1 for none)
 * is held down: the pressed one swells by [CALL_GROUP_PRESS_GROW] and the other [count] - 1 buttons
 * split that same width between them, so the group keeps its own bounds while it squeezes.
 */
private fun callGroupWeight(pressedIndex: Int, index: Int, count: Int): Float = when {
    pressedIndex < 0 -> 1f
    pressedIndex == index -> 1f + CALL_GROUP_PRESS_GROW
    else -> 1f - CALL_GROUP_PRESS_GROW / (count - 1)
}

@Composable
private fun Modifier.pressScale(
    interaction: MutableInteractionSource,
    pressedScale: Float = 0.88f,
): Modifier {
    val animation = LocalActionButtonAnimation.current
    val pressed by interaction.collectIsPressedAsState()
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "pressScale",
    )
    return this.graphicsLayer {
        when (animation) {
            ActionButtonAnimation.SCALE -> {
                val scale = 1f + (pressedScale - 1f) * progress
                scaleX = scale
                scaleY = scale
            }
            ActionButtonAnimation.EXPAND -> {
                // Grow the width by PRESS_EXPAND_DP on each side, expressed as a scale relative to the
                // button's own measured width so layout stays put.
                val extraPx = PRESS_EXPAND_DP.toPx() * 2f * progress
                if (size.width > 0f) {
                    scaleX = (size.width + extraPx) / size.width
                }
            }
        }
    }
}

/**
 * The post-send confirmation shown briefly in place of the reply field: a circular [tint] badge
 * whose check mark springs in with a little overshoot, and a "Sent" label that fades up beside it,
 * so the user gets clear feedback that the message went out before the island dismisses.
 */
@Composable
private fun ReplySentRow(tint: Color, heightDp: Int, alignment: SentAlignment) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp, alignment.toHorizontal()),
    ) {
        Box(
            modifier = Modifier
                .size(heightDp.dp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                }
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = if (tint.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = stringResource(R.string.reply_sent),
            color = LocalContentColor.current.copy(alpha = appear.value),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * An inline reply field with send/cancel affordances; requests focus so the keyboard appears.
 * [inputStyle] shapes the text field (Expressive pill / Material You / Material 2), [cancelOnLeft]
 * moves the cancel button to the leading edge, and [heightDp] sizes the field and buttons.
 */
@Composable
private fun ReplyRow(
    hint: String?,
    accent: Color,
    sendColor: Color,
    cancelColor: Color?,
    inputStyle: ReplyInputStyle,
    cancelOnLeft: Boolean,
    heightDp: Int,
    onSend: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val send = {
        if (text.isNotBlank()) {
            onSend(text.trim())
        }
    }

    val cancelInteraction = remember { MutableInteractionSource() }
    val sendInteraction = remember { MutableInteractionSource() }

    // The segmented style joins cancel, field and send into one bar (see SegmentedReplyRow); the
    // others are separate controls with only the field's corner rounding differing.
    if (inputStyle == ReplyInputStyle.SEGMENTED) {
        SegmentedReplyRow(
            text = text,
            onValueChange = { text = it },
            hint = hint,
            accent = accent,
            sendColor = sendColor,
            cancelColor = cancelColor,
            cancelOnLeft = cancelOnLeft,
            heightDp = heightDp,
            focusRequester = focusRequester,
            onSend = send,
            onCancel = onCancel,
        )
        return
    }

    val fieldShape = when (inputStyle) {
        ReplyInputStyle.EXPRESSIVE -> CircleShape
        ReplyInputStyle.MATERIAL_YOU -> RoundedCornerShape(16.dp)
        ReplyInputStyle.MATERIAL_2 -> RoundedCornerShape(4.dp)
        ReplyInputStyle.SEGMENTED -> CircleShape // handled above; unreachable.
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Cancel can sit before the field (leading) or between the field and send (trailing).
        if (cancelOnLeft) {
            ReplyCancelButton(cancelColor, heightDp, cancelInteraction, onCancel)
        }
        ReplyField(
            modifier = Modifier.weight(1f),
            text = text,
            onValueChange = { text = it },
            hint = hint,
            accent = accent,
            shape = fieldShape,
            heightDp = heightDp,
            focusRequester = focusRequester,
            onSend = send,
        )
        if (!cancelOnLeft) {
            ReplyCancelButton(cancelColor, heightDp, cancelInteraction, onCancel)
        }
        ReplySendButton(sendColor, text.isNotBlank(), heightDp, sendInteraction, send)
    }
}

/**
 * The "segmented" reply style: cancel, field and send sit flush in one connected bar, split by a
 * small gap, with the two outer segments carrying fully-rounded end-caps and the inner edges only
 * lightly rounded. [cancelOnLeft] chooses which end the cancel button caps (send always trails).
 */
@Composable
private fun SegmentedReplyRow(
    text: String,
    onValueChange: (String) -> Unit,
    hint: String?,
    accent: Color,
    sendColor: Color,
    cancelColor: Color?,
    cancelOnLeft: Boolean,
    heightDp: Int,
    focusRequester: FocusRequester,
    onSend: () -> Unit,
    onCancel: () -> Unit,
) {
    val cap = (heightDp / 2).dp
    val inner = 8.dp
    val startCap = RoundedCornerShape(topStart = cap, bottomStart = cap, topEnd = inner, bottomEnd = inner)
    val endCap = RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = cap, bottomEnd = cap)
    val innerShape = RoundedCornerShape(inner)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val cancel = @Composable { shape: Shape ->
            ReplySegmentButton(
                icon = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_cancel_reply),
                container = LocalContentColor.current.copy(alpha = 0.12f),
                content = cancelColor ?: LocalContentColor.current.copy(alpha = 0.7f),
                shape = shape,
                heightDp = heightDp,
                onClick = onCancel,
            )
        }
        // Leading end-cap: cancel when it's on the left, otherwise the field itself.
        if (cancelOnLeft) {
            cancel(startCap)
        }
        ReplyField(
            modifier = Modifier.weight(1f),
            text = text,
            onValueChange = onValueChange,
            hint = hint,
            accent = accent,
            shape = if (cancelOnLeft) innerShape else startCap,
            heightDp = heightDp,
            focusRequester = focusRequester,
            onSend = onSend,
        )
        if (!cancelOnLeft) {
            cancel(innerShape)
        }
        val sendEnabled = text.isNotBlank()
        ReplySegmentButton(
            icon = Icons.AutoMirrored.Rounded.Send,
            contentDescription = stringResource(R.string.cd_send_reply),
            container = if (sendEnabled) sendColor else LocalContentColor.current.copy(alpha = 0.12f),
            content = when {
                !sendEnabled -> LocalContentColor.current.copy(alpha = 0.4f)
                sendColor.luminance() > 0.5f -> PILL_TEXT_COLOR_DARK
                else -> PILL_TEXT_COLOR
            },
            shape = endCap,
            heightDp = heightDp,
            enabled = sendEnabled,
            onClick = onSend,
        )
    }
}

/** One end-cap of the segmented reply bar: a shaped, filled tap target with a centred icon. */
@Composable
private fun ReplySegmentButton(
    icon: ImageVector,
    contentDescription: String,
    container: Color,
    content: Color,
    shape: Shape,
    heightDp: Int,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = container,
        contentColor = content,
        modifier = Modifier.size(heightDp.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun ReplyField(
    modifier: Modifier,
    text: String,
    onValueChange: (String) -> Unit,
    hint: String?,
    accent: Color,
    shape: Shape,
    heightDp: Int,
    focusRequester: FocusRequester,
    onSend: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(heightDp.dp)
            .clip(shape)
            .background(LocalContentColor.current.copy(alpha = 0.12f))
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = text,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = LocalContentColor.current, fontSize = 15.sp),
            cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            decorationBox = { inner ->
                if (text.isEmpty() && !hint.isNullOrBlank()) {
                    Text(
                        text = hint,
                        color = LocalContentColor.current.copy(alpha = 0.5f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
private fun ReplyCancelButton(
    cancelColor: Color?,
    heightDp: Int,
    interaction: MutableInteractionSource,
    onCancel: () -> Unit,
) {
    IconButton(
        onClick = onCancel,
        interactionSource = interaction,
        modifier = Modifier
            .size(heightDp.dp)
            .pressScale(interaction),
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.cd_cancel_reply),
            tint = cancelColor ?: LocalContentColor.current.copy(alpha = 0.7f),
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ReplySendButton(
    sendColor: Color,
    enabled: Boolean,
    heightDp: Int,
    interaction: MutableInteractionSource,
    onSend: () -> Unit,
) {
    FilledIconButton(
        onClick = onSend,
        enabled = enabled,
        interactionSource = interaction,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = sendColor,
            contentColor = if (sendColor.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
            disabledContainerColor = LocalContentColor.current.copy(alpha = 0.12f),
            disabledContentColor = LocalContentColor.current.copy(alpha = 0.4f),
        ),
        modifier = Modifier
            .size(heightDp.dp)
            .pressScale(interaction),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Send,
            contentDescription = stringResource(R.string.cd_send_reply),
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * The music tile's expanded layout: album art + track/artist, and (when enabled) a row of
 * previous / play‑pause / next controls. Live state — art, the play vs pause icon and the
 * transport handle — is read from [NowPlayingBus] so the controls stay in sync as playback changes.
 */
@Composable
private fun MediaExpandedContent(
    event: IslandEvent,
    appearance: AppearanceSettings,
    buttonHeightDp: Int,
    topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP,
) {
    val nowPlaying by NowPlayingBus.state.collectAsStateWithLifecycle()
    val albumArt = albumArtFor(event, nowPlaying)
    val notificationArt by MediaArtBus.state.collectAsStateWithLifecycle()
    val like = notificationArt?.takeIf { it.packageName == nowPlaying?.packageName }?.like
    val albumBackground = albumArtFor(event, nowPlaying, expandedBackground = true)
    val relativeTime = rememberRelativeTime(event.postTimeMs)
    val headerText = formatNotificationHeader(
        appName = event.appName,
        relativeTime = relativeTime,
        showAppName = appearance.showSourceAppName,
        showTimestamp = appearance.showTimestamp,
    )
    val backdropState = remember { HazeState() }

    Box(
        modifier = Modifier
            .fillMaxSize()
    ) {
        if (albumBackground != null && event.media?.showAlbumBackground == true) {
            val blurRadius = event.media.albumBackgroundBlurRadius
            Image(
                bitmap = albumBackground,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                // The source wraps the blur, so frosted buttons sample the blurred cover, not the sharp one.
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(backdropState)
                    // Rectangle edges clamp instead of fading the cover's rim to transparent.
                    .then(if (blurRadius != null) Modifier.blur(blurRadius.dp, BlurredEdgeTreatment.Rectangle) else Modifier),
                // Dimmed by darkening rather than fading: the cover must stay opaque, or a blurred
                // button lets the sharp cover underneath show through its frosted copy.
                colorFilter = ColorFilter.tint(
                    Color.Black.copy(alpha = event.media.albumBackgroundDim),
                    BlendMode.SrcAtop,
                ),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp)
                .padding(top = topMarginDp.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ACTIONS_ROW_SPACING_DP.dp),
        ) {
            // Weighted so the transport controls keep their height and the track text gives way.
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                EventBadge(
                    event = event,
                    badgeSize = 44.dp,
                    iconSize = 26.dp,
                    showCallPhoto = false,
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (headerText != null) {
                        Text(
                            text = headerText,
                            // Same colour the fallback cover container uses, so the header and the
                            // note badge read as one pick; the tile accent when nothing is chosen.
                            color = event.iconContainerColor?.resolve() ?: event.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = event.label,
                        color = LocalContentColor.current,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    event.detail?.let { detail ->
                        Text(
                            text = detail,
                            color = LocalContentColor.current.copy(alpha = 0.70f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                like?.let { LikeButton(it) }
            }

            event.media?.takeIf { it.showProgress }?.let { media ->
                val eventColor = event.primaryColor()
                val progressColor = media.progressColor
                    ?.resolve(appColor = eventColor, adaptiveColor = eventColor)
                    ?: MaterialTheme.colorScheme.primary
                // The column's own row spacing alone leaves the bar crowded between the artwork row
                // above and the transport controls below, so it gets a gap of its own on each side.
                Box(modifier = Modifier.padding(vertical = MEDIA_PROGRESS_GAP_DP.dp)) {
                    MediaProgressBar(progress = nowPlaying?.progress, color = progressColor)
                }
            }

            event.media?.takeIf { it.showControls }?.let { media ->
                MediaControls(
                    isPlaying = nowPlaying?.isPlaying == true,
                    accent = event.accent,
                    eventColor = event.primaryColor(),
                    enabled = nowPlaying != null,
                    heightDp = buttonHeightDp,
                    skipStyle = media.skipStyle,
                    previousExpand = media.previousExpand,
                    previousText = media.previousText,
                    previousTextWidth = media.previousTextWidth,
                    nextExpand = media.nextExpand,
                    nextText = media.nextText,
                    nextTextWidth = media.nextTextWidth,
                    playPauseStyle = media.playPauseStyle,
                    playPauseExpand = media.playPauseExpand,
                    playPauseText = media.playPauseText,
                    playPauseTextWidth = media.playPauseTextWidth,
                    backdropState = backdropState,
                    onPrevious ={ nowPlaying?.transport?.previous() },
                    onPlayPause = { nowPlaying?.transport?.playPause() },
                    onNext = { nowPlaying?.transport?.next() },
                )
            }
        }
    }
}

/**
 * The discreet heart at the right of the track title: an outline while the track is not liked, a
 * filled heart in [LIKED_HEART_COLOR] once it is. Borderless and background-less; tapping fires the
 * player's own like action, and the player's re-posted notification flips the state.
 */
@Composable
private fun LikeButton(like: MediaLike) {
    IconButton(
        onClick = { runCatching { like.intent.send() } },
        modifier = Modifier.size(LIKE_BUTTON_SIZE_DP.dp),
    ) {
        Icon(
            imageVector = if (like.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = like.label,
            tint = if (like.liked) LIKED_HEART_COLOR else LocalContentColor.current.copy(alpha = 0.6f),
            modifier = Modifier.size(LIKE_ICON_SIZE_DP.dp),
        )
    }
}

private val LIKED_HEART_COLOR = Color(0xFFE57373)
private const val LIKE_BUTTON_SIZE_DP = 36
private const val LIKE_ICON_SIZE_DP = 22

/**
 * The music tile's playback bar. [MediaProgress] is an anchor rather than a live position — the
 * media session only republishes on a real change, never on a tick — so this drives its own clock
 * while playback runs and extrapolates from that anchor. A session that publishes no track length
 * (a live stream) gets the indeterminate bar instead, matching the notification tile's.
 *
 * @param color Colour of the filled bar; the track is the same colour at [MEDIA_PROGRESS_TRACK_ALPHA].
 */
@Composable
private fun MediaProgressBar(progress: MediaProgress?, color: Color) {
    val trackColor = color.copy(alpha = MEDIA_PROGRESS_TRACK_ALPHA)

    if (progress?.durationMs == null) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth(),
            color = color,
            trackColor = trackColor,
            strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
        )
        return
    }

    // Re-anchored on every new snapshot, so a seek or a track change lands immediately rather than
    // being animated across from the stale position.
    var fraction by remember(progress) {
        mutableFloatStateOf(progress.fractionAt(SystemClock.elapsedRealtime()) ?: 0f)
    }
    LaunchedEffect(progress) {
        // Re-read every frame so the cursor glides; the session pushes nothing between real changes.
        while (progress.speed > 0f) {
            withFrameMillis { }
            fraction = progress.fractionAt(SystemClock.elapsedRealtime()) ?: 0f
        }
    }

    WavyProgressBar(
        progress = fraction,
        modifier = Modifier.fillMaxWidth(),
        waveColor = color,
        trackColor = trackColor,
        isWavy = progress.speed != 0f,
        animated = false,
    )
//    LinearProgressIndicator(
//        progress = { fraction },
//        modifier = Modifier.fillMaxWidth(),
//        color = color,
//        trackColor = trackColor,
//        strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
//    )
}

/**
 * Previous / play‑pause / next. Each button's fill colour, opacity and corner rounding come from the
 * music tile's settings: the skip buttons share [skipStyle] (plain over the pill by default), the
 * centre button uses [playPauseStyle] (the tile accent by default). [eventColor] is what an
 * app/adaptive button colour resolves to, the same colour the island background takes. A style
 * with [MusicButtonStyle.blur] frosts the content registered with [backdropState] behind its fill.
 */
@Composable
private fun MediaControls(
    isPlaying: Boolean,
    accent: Color,
    eventColor: Color,
    enabled: Boolean,
    heightDp: Int,
    skipStyle: MusicButtonStyle,
    previousExpand: Boolean,
    previousText: Boolean,
    previousTextWidth: Float,
    nextExpand: Boolean,
    nextText: Boolean,
    nextTextWidth: Float,
    playPauseStyle: MusicButtonStyle,
    playPauseExpand: Boolean,
    playPauseText: Boolean,
    playPauseTextWidth: Float,
    backdropState: HazeState,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Previous button
        MediaButton(
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = stringResource(R.string.music_prev_label),
            enabled = enabled,
            heightDp = heightDp,
            iconSize = 26.dp,
            fill = skipStyle.resolveFill(fallback = null, eventColor = eventColor),
            cornerPercent = skipStyle.cornerPercent,
            blurState = skipStyle.blurState(backdropState),
            blurRadius = skipStyle.blurRadius.dp,
            onClick = onPrevious,
            label = stringResource(R.string.music_prev_label)
                .takeIf { previousExpand && previousText },
            labelWidth = previousTextWidth,
            expand = previousExpand,
            modifier = if (previousExpand) Modifier.weight(1f) else Modifier,
        )

        // Play/pause button
        MediaButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(
                if (isPlaying) R.string.music_playpause_label_pause else R.string.music_playpause_label_play
            ),
            enabled = enabled,
            heightDp = heightDp,
            // The play/pause button is a 16:9 rectangle rather than a square, unless it's been
            // asked to expand — then it takes whatever width the skip buttons leave over.
            widthDp = heightDp * 16 / 9,
            iconSize = 24.dp,
            fill = playPauseStyle.resolveFill(fallback = accent, eventColor = eventColor),
            cornerPercent = playPauseStyle.cornerPercent,
            blurState = playPauseStyle.blurState(backdropState),
            blurRadius = playPauseStyle.blurRadius.dp,
            onClick = onPlayPause,
            label = stringResource(
                if (isPlaying) R.string.music_playpause_label_pause else R.string.music_playpause_label_play
            ).takeIf { playPauseExpand && playPauseText },
            labelWidth = playPauseTextWidth,
            expand = playPauseExpand,
            modifier = if (playPauseExpand) Modifier.weight(1f) else Modifier,
        )

        // Next button
        MediaButton(
            icon = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.music_next_label),
            enabled = enabled,
            heightDp = heightDp,
            iconSize = 26.dp,
            fill = skipStyle.resolveFill(fallback = null, eventColor = eventColor),
            cornerPercent = skipStyle.cornerPercent,
            blurState = skipStyle.blurState(backdropState),
            blurRadius = skipStyle.blurRadius.dp,
            onClick = onNext,
            label = stringResource(R.string.music_next_label)
                .takeIf { nextExpand && nextText },
            labelWidth = nextTextWidth,
            expand = nextExpand,
            modifier = if (nextExpand) Modifier.weight(1f) else Modifier,
        )
    }
}

/** The concrete fill for a transport button, or null (a plain, unfilled button) when neither the
 *  style nor the [fallback] supplies a colour and the style isn't [MusicButtonStyle.filled].
 *  A filled style with no colour falls back to [MUSIC_BUTTON_FILLED_DEFAULT]. Opacity folds into alpha.
 *  An app/adaptive colour resolves to [eventColor]. */
@Composable
private fun MusicButtonStyle.resolveFill(fallback: Color?, eventColor: Color): Color? {
    val base = color?.resolve(appColor = eventColor, adaptiveColor = eventColor)
        ?: fallback ?: if (filled) MUSIC_BUTTON_FILLED_DEFAULT else return null
    return base.copy(alpha = opacity)
}

/** [state] when this style asks for a frosted backdrop its translucent fill would let through, else null. */
private fun MusicButtonStyle.blurState(state: HazeState): HazeState? =
    state.takeIf { blur && opacity < 1f }

/**
 * A transport button with the shared press "squish". A null [fill] renders a plain (unfilled) button
 * tinted with the content colour; a non-null [fill] renders a filled button whose corners are rounded
 * by [cornerPercent] relative to its height (50 = a pill / stadium, 0 = a square) with an
 * auto-contrasting icon. [widthDp] defaults to [heightDp] (a square); a larger value makes a
 * rectangle — e.g. the 16:9 play/pause button — and [modifier] carrying a width (a row weight)
 * overrides it. A non-null [label] is drawn in place of the icon, at Roboto Flex's [labelWidth]
 * `wdth` axis. A non-null [blurState] frosts that backdrop behind a filled button's shape, [blurRadius]
 * strong.
 */
@Composable
private fun MediaButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    heightDp: Int,
    iconSize: Dp,
    fill: Color?,
    cornerPercent: Int,
    onClick: () -> Unit,
    widthDp: Int = heightDp,
    label: String? = null,
    labelWidth: Float = ROBOTO_FLEX_DEFAULT_WIDTH,
    expand: Boolean = false,
    blurState: HazeState? = null,
    blurRadius: Dp = Dp.Unspecified,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    // Corner radius keyed to height (not width) so a wide button still reads as a clean
    // pill at 50% rather than an ellipse: 50 → height/2 (stadium), 0 → square.
    val shape = RoundedCornerShape((heightDp * cornerPercent / 100f).dp)
    val sized = modifier
        .then(if (expand) Modifier.height(heightDp.dp) else Modifier.size(width = widthDp.dp, height = heightDp.dp))
        .pressScale(interaction)
        .then(
            if (blurState != null && fill != null) {
                Modifier
                    .clip(shape)
                    .hazeEffect(blurState) {
                        // Haze insists on a colour; the album backdrop is opaque, so this never shows.
                        backgroundColor = Color.Transparent
                        this.blurRadius = blurRadius
                        // Haze's default frosted grain reads as dirt on buttons this small.
                        noiseFactor = 0f
                    }
                    // The button's 48dp minimum touch target would otherwise size the blur past a smaller fill.
                    .fillMaxSize()
            } else {
                Modifier
            }
        )
    if (fill == null) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            modifier = sized,
        ) {
            MediaButtonContent(icon, contentDescription, label, labelWidth, iconSize)
        }
    } else {
        FilledIconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = shape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = fill,
                contentColor = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                disabledContainerColor = LocalContentColor.current.copy(alpha = 0.12f),
                disabledContentColor = LocalContentColor.current.copy(alpha = 0.4f),
            ),
            modifier = sized,
        ) {
            MediaButtonContent(icon, contentDescription, label, labelWidth, iconSize)
        }
    }
}

/**
 * The face of a transport button: its [label], drawn uppercase in Roboto Flex narrowed or widened
 * to [labelWidth], when one is set — otherwise its icon.
 */
@Composable
private fun MediaButtonContent(
    icon: ImageVector,
    contentDescription: String,
    label: String?,
    labelWidth: Float,
    iconSize: Dp,
) {
    if (label != null) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            fontFamily = rememberRobotoFlexFamily(labelWidth),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    } else {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Layout metrics for the call cutout, shared by CallNormalContent (which draws it) and
 * callCutoutWidthPercent (which measures the name to size the pill) so the two stay in agreement.
 */
private const val CALL_ROW_PADDING_DP = 8
private const val CALL_ROW_SPACING_DP = 12
/**
 * The photo/icon container and the hang-up button are deliberately the same size so the cutout
 * reads as symmetrical, with the caller between two equal circles.
 */
private const val CALL_HANGUP_BUTTON_DP = 44
private const val CALL_AVATAR_DP = CALL_HANGUP_BUTTON_DP
private const val CALL_NAME_SIZE_SP = 15
/**
 * A little breathing room so the name never sits flush against the button before the pill grows.
 */
private const val CALL_NAME_SLACK_DP = 8

/**
 * Metrics for the split connected-call cutout: the user's own normal pill, carrying the caller's
 * photo (or the tile's icon) on its leading edge and the ticking duration on its trailing one, with
 * the hang-up button detached into a capsule beside it. Shared with [IslandOverlayController], which
 * reserves the same room in the touchable region.
 */
internal const val CALL_SPLIT_GAP_DP = 8
/** The detached capsule is a stadium twice as wide as the pill is tall. */
private const val CALL_SPLIT_HANGUP_ASPECT = 2f
/**
 * How far the capsule is dropped from the top of the screen, and shortened by, beside a notch. The
 * notch itself is flush with the screen edge; a free-standing button sitting hard against that edge
 * reads as part of the bezel, so it is tucked in and left hanging from the notch's own bottom line.
 * One value for both, which is what keeps that bottom line shared however far it is tucked.
 */
private const val CALL_SPLIT_NOTCH_INSET_DP = 8

/**
 * The gap between a notch and its detached capsule, tighter than [CALL_SPLIT_GAP_DP]: the notch's
 * ear already curves away from the capsule, so the two read as further apart than they measure.
 * Shared with [IslandOverlayController], which reserves the same room in the touchable region.
 */
internal const val CALL_SPLIT_NOTCH_GAP_DP = 0

/** The room between the pill and its detached capsule, which a notch keeps tighter. */
internal fun callSplitGapDp(isNotch: Boolean): Int =
    if (isNotch) CALL_SPLIT_NOTCH_GAP_DP else CALL_SPLIT_GAP_DP
/** The duration's text size as a share of the pill's height, matching the timer tile's own. */
private const val CALL_SPLIT_DURATION_FRACTION = 0.34f
/** Room between the badge and the clock. */
private const val CALL_SPLIT_TEXT_GAP_FRACTION = 0.34f
/** Room the clock keeps clear of the camera hole, so it never reads as crowding it. */
private const val CALL_SPLIT_CONTENT_CAMERA_GAP_DP = 10
/**
 * The durations the pill is sized for: the longest minutes-and-seconds form [formatCallDuration]
 * reaches, so the pill never has to grow as a call rolls past a minute, and the hours form for a
 * call that has already passed one — which would otherwise leave the clock's widest digits sitting
 * in dead space on every short call.
 */
private const val CALL_SPLIT_DURATION_SAMPLE = "00:00"
private const val CALL_SPLIT_DURATION_SAMPLE_LONG = "0:00:00"

/** When [formatCallDuration] switches to the hours form, and the pill to the longer sample. */
private const val CALL_SPLIT_LONG_CLOCK_MS = 3_600_000L

/** Whether the call has been running long enough for its clock to carry hours. */
internal fun callClockCarriesHours(startTimeMs: Long?): Boolean =
    startTimeMs != null && System.currentTimeMillis() - startTimeMs >= CALL_SPLIT_LONG_CLOCK_MS

/** The detached hang-up capsule's width beside a pill [heightDp] tall. */
internal fun callSplitHangUpWidthDp(heightDp: Int): Int = (heightDp * CALL_SPLIT_HANGUP_ASPECT).roundToInt()

/** What the capsule and its gap claim beside the split pill. */
internal fun callSplitExtraDp(heightDp: Int): Int = callSplitHangUpWidthDp(heightDp) + CALL_SPLIT_GAP_DP

/**
 * Whether the call cutout is drawn split — the normal pill plus the detached hang-up capsule. Only a
 * connected call at its normal size qualifies: a ringing one needs its caller and two buttons, the
 * tiny "Mini call" pill has room for neither, and the expanded card carries its own hang-up row.
 * There is nothing to detach either when the dialer gives us no action or the user hid the buttons.
 */
internal fun usesSplitCallCutout(
    event: IslandEvent?,
    callOngoing: Boolean,
    expanded: Boolean,
    tiny: Boolean,
): Boolean {
    val call = event?.call ?: return false
    return callOngoing && !expanded && !tiny && call.showActions && event.actions.isNotEmpty()
}

/**
 * The room the split pill's content claims on its leading side — the badge, the gap and the widest
 * clock it will show, plus the room it keeps clear of the hole — which [asSplitCallCutout] parks
 * left of the camera. Mirrors the insets
 * [CallSplitRowContent] lays that content out with, so the two stay in agreement.
 */
internal fun callSplitContentWidthDp(heightDp: Int, density: Float, longClock: Boolean): Float {
    val fixedDp = heightDp * (COLLAPSED_BADGE_INSET_FRACTION + BADGE_SIZE_FRACTION +
        CALL_SPLIT_TEXT_GAP_FRACTION) + CALL_SPLIT_CONTENT_CAMERA_GAP_DP
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = heightDp * CALL_SPLIT_DURATION_FRACTION * density
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    val sample = if (longClock) CALL_SPLIT_DURATION_SAMPLE_LONG else CALL_SPLIT_DURATION_SAMPLE
    return fixedDp + paint.measureText(sample) / density
}

/**
 * Metrics for the two-row incoming-call layout (caller row over Take / Hang up buttons). The layout
 * grows past the expanded cutout by [callIncomingExtraDp] so the caller row can sit below the
 * camera hole with a flexible gap before the buttons pinned to the bottom edge.
 */
private const val CALL_INCOMING_SIDE_PAD_DP = 14
private const val CALL_INCOMING_BOTTOM_PAD_DP = 14
/** Top clearance for the camera hole, matching the empty top the expanded card leaves for it. */
private const val CALL_INCOMING_TOP_PAD_DP = 34
private const val CALL_INCOMING_BUTTON_GAP_DP = 10
private const val CALL_INCOMING_BUTTON_DP = 44
private const val CALL_INCOMING_AVATAR_DP = 40

/**
 * The extra height (over the expanded cutout) the incoming two-row layout claims for its bottom Take /
 * Hang up row, mirroring [expandedActionsExtraDp]. Shared with the overlay controller so the window and
 * touchable region stay as tall as what [IncomingCallExpandedContent] renders.
 */
internal fun callIncomingExtraDp(): Int = CALL_INCOMING_BUTTON_DP + CALL_INCOMING_BUTTON_GAP_DP

/**
 * Metrics for the expanded connected-call layout ([CallExpandedContent]): the caller row over a row
 * of Mute / Speaker / Open buttons, over one full-width hang-up button.
 */
private const val CALL_EXPANDED_SIDE_PAD_DP = 14
private const val CALL_EXPANDED_BOTTOM_PAD_DP = 14
private const val CALL_EXPANDED_ROW_GAP_DP = 10
private const val CALL_EXPANDED_BUTTON_GAP_DP = 8
private const val CALL_EXPANDED_TOGGLE_DP = 56
private const val CALL_EXPANDED_TOGGLE_CORNER_DP = 18
private const val CALL_EXPANDED_HANGUP_DP = 48

/** How many buttons sit in the expanded card's toggle row (Mute / Speaker / Open). */
private const val CALL_TOGGLE_COUNT = 3

/** The extra row weight a pressed button in a call button group takes from its neighbours. */
private const val CALL_GROUP_PRESS_GROW = 0.11f
private const val CALL_EXPANDED_AVATAR_DP = 40

/**
 * The height the expanded call layout claims below the expanded cutout (whose own height covers the
 * caller row): its button row, plus the hang-up row when the dialer gives us an action to fire
 * ([showHangUp]). Shared with the overlay's window sizing so the touchable region stays as tall as
 * what [CallExpandedContent] renders.
 */
internal fun callExpandedExtraDp(showHangUp: Boolean): Int =
    CALL_EXPANDED_ROW_GAP_DP + CALL_EXPANDED_TOGGLE_DP +
        if (showHangUp) CALL_EXPANDED_ROW_GAP_DP + CALL_EXPANDED_HANGUP_DP else 0

/**
 * The width (as a screen-width percentage) the call cutout should span for [callerName]:
 * [CALL_MIN_WIDTH_PERCENT] by default, widening to fit a long name up to [CALL_MAX_WIDTH_PERCENT].
 * [trailingButtons] reserves room for that many trailing call buttons (one for a connected call's
 * hang-up, two for an incoming call's decline + answer, zero when actions are hidden). An [incoming]
 * call always spans the full [CALL_MAX_WIDTH_PERCENT] (never narrower) so its two buttons and the
 * number/name always have room. The pill is sized to this width and its content laid out within it —
 * a name too long for even the max width ellipsizes — so measuring the name here (rather than letting
 * content drive the size) lets the overlay's rendering and its touchable region agree exactly on the
 * pill's width. [density] converts the measured text to dp.
 */
internal fun callCutoutWidthPercent(
    callerName: String,
    trailingButtons: Int,
    incoming: Boolean,
    displayWidthDp: Int,
    density: Float,
): Int {
    // Everything on the row that isn't the name: leading avatar + its spacing, the trailing button(s) +
    // their spacing (when shown), and the row's horizontal padding on both edges. Mirrors CallNormalContent.
    val trailingDp = trailingButtons * (CALL_HANGUP_BUTTON_DP + CALL_ROW_SPACING_DP)
    val fixedDp = CALL_ROW_PADDING_DP * 2 + CALL_AVATAR_DP + CALL_ROW_SPACING_DP + trailingDp
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = CALL_NAME_SIZE_SP * density
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
    }
    val nameWidthDp = paint.measureText(callerName) / density
    val neededDp = fixedDp + nameWidthDp + CALL_NAME_SLACK_DP
    val percent = (neededDp / displayWidthDp.coerceAtLeast(1) * 100f).roundToInt()
    // An incoming call is pinned to the full width; a connected one adapts from the minimum up.
    val floor = if (incoming) CALL_MAX_WIDTH_PERCENT else CALL_MIN_WIDTH_PERCENT
    return percent.coerceIn(floor, CALL_MAX_WIDTH_PERCENT)
}

/**
 * The phone tile's normal-only layout (it has no expanded state), dispatched by call state. A
 * connected call, and an incoming call when the two-row layout is off, use one compact row
 * ([CallSingleRowContent]). An incoming (still ringing) call with the "Expanded layout for incoming
 * calls" setting on uses the taller two-row [IncomingCallExpandedContent] — the caller (below the
 * camera) over full-width Take / Hang up buttons, matching the fuller shape from [asCallCutout]. Live
 * state (photo, caller number, connected-or-ringing, duration start) is read from [OnCallBus].
 */
@Composable
private fun CallNormalContent(
    event: IslandEvent,
    heightDp: Int,
    appearance: AppearanceSettings = AppearanceSettings(),
    onAction: (IslandAction) -> Unit,
) {
    val call = event.call ?: return
    val onCall by OnCallBus.state.collectAsStateWithLifecycle()
    val incoming = onCall?.ongoing == false
    // The two-row layout only earns its extra height when there are buttons to fill the second row.
    val hasActions = call.showActions && event.actions.isNotEmpty()
    if (incoming && call.incomingExpandedLayout && hasActions) {
        IncomingCallExpandedContent(event = event, call = call, onCall = onCall, appearance = appearance, onAction = onAction)
    } else if (!incoming && hasActions) {
        // Connected: the pill keeps the badge and the clock, and the hang-up button rides beside
        // it in [CallHangUpCapsule] — see [usesSplitCallCutout].
        CallSplitRowContent(event = event, call = call, onCall = onCall, heightDp = heightDp)
    } else {
        CallSingleRowContent(event = event, call = call, onCall = onCall, incoming = incoming, onAction = onAction)
    }
}

/**
 * The connected call's split pill, laid out like the collapsed pill it borrows its geometry from:
 * the caller's photo — or the tile's icon when there is none, or the user hid photos — on the
 * leading edge with the ticking duration beside it. Both stay left of the camera hole — the pill is
 * placed around it by [asSplitCallCutout] and left empty over it. No caller name and no hang-up
 * button: that rides beside the pill in [CallHangUpCapsule].
 */
@Composable
private fun CallSplitRowContent(
    event: IslandEvent,
    call: CallTileOptions,
    onCall: OnCall?,
    heightDp: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxHeight()
            .padding(start = (heightDp * COLLAPSED_BADGE_INSET_FRACTION).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((heightDp * CALL_SPLIT_TEXT_GAP_FRACTION).dp),
    ) {
        EventBadge(
            event = event,
            badgeSize = badgeSizeFor(heightDp),
            iconSize = badgeIconSizeFor(heightDp),
        )
        if (call.showDuration) {
            CallStatus(
                onCall = onCall,
                fontSize = (heightDp * CALL_SPLIT_DURATION_FRACTION).sp,
                fontWeight = FontWeight.SemiBold,
                alpha = 1f,
            )
        }
    }
}

/**
 * The connected call's hang-up button, detached from the pill into a capsule of its own beside it.
 * Filled with the tile's hang-up colour and shaped as a stadium of the call cutout's own height, so
 * the two read as one system split in half rather than as a pill with a stray button next to it.
 *
 * @param widthDp the capsule's width, which beside a notch no longer follows from [heightDp]: the
 *   capsule is shortened there but stays as wide as the pill is tall.
 */
@Composable
private fun CallHangUpCapsule(
    call: CallTileOptions,
    hangUp: IslandAction,
    heightDp: Int,
    widthDp: Int,
    modifier: Modifier = Modifier,
    onAction: (IslandAction) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val fill = call.hangUpColor.resolve()
    Surface(
        onClick = { onAction(hangUp) },
        interactionSource = interaction,
        shape = CircleShape,
        color = fill,
        contentColor = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
        modifier = modifier
            .size(width = widthDp.dp, height = heightDp.dp)
            .pressScale(interaction),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.CallEnd,
                contentDescription = stringResource(R.string.phone_hang_up),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * The compact single-row call layout. Left to right: photo, the caller text, and the call button(s).
 * A connected call shows the duration over the caller name and one hang-up button; an [incoming] call
 * shows just the caller label (the contact name if known, otherwise the number — never both) and two
 * buttons, decline then answer.
 */
@Composable
private fun CallSingleRowContent(
    event: IslandEvent,
    call: CallTileOptions,
    onCall: OnCall?,
    incoming: Boolean,
    onAction: (IslandAction) -> Unit,
) {
    val photo = onCall?.photo?.takeIf { call.showPhoto }
    // The decline / hang-up (destructive) action; fall back to the first action if the dialer flags none.
    val hangUp = event.actions.firstOrNull { it.destructive } ?: event.actions.firstOrNull()
    val answer = event.actions.firstOrNull { it.answer }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CALL_ROW_PADDING_DP.dp,
                end = CALL_ROW_PADDING_DP.dp,
                // An incoming call sits its content at the bottom so the single caller label clears
                // the camera hole at the pill's top edge; a connected call stays vertically centred.
                bottom = if (incoming) CALL_ROW_PADDING_DP.dp else 0.dp,
            ),
        verticalAlignment = if (incoming) Alignment.Bottom else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CALL_ROW_SPACING_DP.dp),
    ) {
        if (photo != null) {
            ContactPhoto(bitmap = photo, size = CALL_AVATAR_DP.dp)
        } else {
            IconBadge(event = event, badgeSize = CALL_AVATAR_DP.dp, iconSize = 24.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            // Connected calls put the ticking duration above the name; an incoming call shows only
            // the caller label (name or number), so there is nothing to stack above it.
            if (!incoming) {
                AnimatedVisibility(visible = call.showDuration) {
                    CallStatus(onCall = onCall)
                }
            }
            Text(
                text = event.label,
                color = LocalContentColor.current,
                fontSize = CALL_NAME_SIZE_SP.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (call.showActions) {
            if (incoming) {
                if (answer != null) {
                    val fill = call.incomingAnswerColor.resolve()
                    CallCircleButton(
                        icon = Icons.Rounded.Call,
                        description = stringResource(R.string.cd_answer_call),
                        container = fill,
                        content = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                        onClick = { onAction(answer) },
                    )
                }
                if (hangUp != null) {
                    val fill = call.incomingHangUpColor.resolve()
                    CallCircleButton(
                        icon = Icons.Rounded.CallEnd,
                        description = stringResource(R.string.cd_decline_call),
                        container = fill,
                        content = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                        onClick = { onAction(hangUp) },
                    )
                }
            } else if (hangUp != null) {
                val fill = call.hangUpColor.resolve()
                CallCircleButton(
                    icon = Icons.Rounded.CallEnd,
                    description = stringResource(R.string.cd_hang_up),
                    container = fill,
                    content = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                    onClick = { onAction(hangUp) },
                )
            }
        }
    }
}

/**
 * The incoming-call two-row layout, sized to the expanded cutout plus [callIncomingExtraDp]. Top (below
 * a camera-clearing pad): the caller's photo and a single label — their contact name if they have one,
 * otherwise their number. Bottom (pinned to the edge, a flexible gap between): full-width Take (answer,
 * primary) and Hang up (decline, red) buttons, degrading to a single full-width button if the dialer
 * exposes only one of the two actions.
 */
@Composable
private fun IncomingCallExpandedContent(
    event: IslandEvent,
    call: CallTileOptions,
    onCall: OnCall?,
    appearance: AppearanceSettings = AppearanceSettings(),
    onAction: (IslandAction) -> Unit,
) {
    val photo = onCall?.photo?.takeIf { call.showPhoto }
    val hangUp = event.actions.firstOrNull { it.destructive } ?: event.actions.firstOrNull()
    val answer = event.actions.firstOrNull { it.answer }
    val relativeTime = rememberRelativeTime(event.postTimeMs)
    val headerText = formatNotificationHeader(
        appName = event.appName,
        relativeTime = relativeTime,
        showAppName = appearance.showSourceAppName,
        showTimestamp = appearance.showTimestamp,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CALL_INCOMING_SIDE_PAD_DP.dp,
                end = CALL_INCOMING_SIDE_PAD_DP.dp,
                top = CALL_INCOMING_TOP_PAD_DP.dp,
                bottom = CALL_INCOMING_BOTTOM_PAD_DP.dp,
            ),
    ) {
        // Caller row — pinned just below the top camera clearance, so the single label (already the
        // name when known, else the number) sits clear of the camera hole.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CALL_ROW_SPACING_DP.dp),
        ) {
            if (photo != null) {
                ContactPhoto(bitmap = photo, size = CALL_INCOMING_AVATAR_DP.dp)
            } else {
                IconBadge(event = event, badgeSize = CALL_INCOMING_AVATAR_DP.dp, iconSize = 24.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                if (headerText != null) {
                    Text(
                        text = headerText,
                        color = event.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = event.label,
                    color = LocalContentColor.current,
                    fontSize = CALL_NAME_SIZE_SP.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // A flexible gap pushes the button row down to the bottom edge.
        Spacer(modifier = Modifier.weight(1f))
        // Button row — Take (answer) then Hang up (decline), each filling half the width.
        if (call.showActions && (answer != null || hangUp != null)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CALL_INCOMING_BUTTON_GAP_DP.dp),
            ) {
                if (answer != null) {
                    val fill = call.incomingAnswerColor.resolve()
                    CallWideButton(
                        icon = Icons.Rounded.Call,
                        label = stringResource(R.string.phone_answer),
                        showLabel = call.showButtonLabels,
                        container = fill,
                        content = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(answer) },
                    )
                }
                if (hangUp != null) {
                    val fill = call.incomingHangUpColor.resolve()
                    CallWideButton(
                        icon = Icons.Rounded.CallEnd,
                        label = stringResource(R.string.phone_hang_up),
                        showLabel = call.showButtonLabels,
                        container = fill,
                        content = if (fill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(hangUp) },
                    )
                }
            }
        }
    }
}

/**
 * The connected call's expanded layout, reached by tapping the normal call cutout. Top: the caller's
 * photo beside their name and the ticking duration. Middle: Mute, Speaker and Open, the first two
 * toggling the live call's audio through [CallAudioBus] and lighting up while on, the third handing
 * the call over to the dialer's own in-call screen via [onOpen]. Bottom: one full-width hang-up
 * button firing the dialer's own end-call action. Sized by [callExpandedExtraDp].
 */
@Composable
private fun CallExpandedContent(
    event: IslandEvent,
    call: CallTileOptions,
    onCall: OnCall?,
    topMarginDp: Int,
    onAction: (IslandAction) -> Unit,
    onOpen: () -> Unit,
) {
    val context = LocalContext.current
    val photo = onCall?.photo?.takeIf { call.showPhoto }
    val hangUp = event.actions.firstOrNull { it.destructive } ?: event.actions.firstOrNull()
    val muted by CallAudioBus.muted.collectAsStateWithLifecycle()
    val speakerOn by CallAudioBus.speakerOn.collectAsStateWithLifecycle()
    val activeFill = call.otherButtonColor.resolve()
    val toggleInteractions = remember { List(CALL_TOGGLE_COUNT) { MutableInteractionSource() } }

    // The dialer's in-call screen moves both behind our back, so re-read them as the card opens.
    LaunchedEffect(Unit) { CallAudioBus.refresh(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = CALL_EXPANDED_SIDE_PAD_DP.dp,
                end = CALL_EXPANDED_SIDE_PAD_DP.dp,
                top = topMarginDp.dp,
                bottom = CALL_EXPANDED_BOTTOM_PAD_DP.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(CALL_EXPANDED_ROW_GAP_DP.dp),
    ) {
        // Contact + time
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CALL_ROW_SPACING_DP.dp),
        ) {
            // Profile pic
            if (photo != null) {
                ContactPhoto(bitmap = photo, size = CALL_EXPANDED_AVATAR_DP.dp)
            } else {
                IconBadge(event = event, badgeSize = CALL_EXPANDED_AVATAR_DP.dp, iconSize = 24.dp)
            }

            // Number + duration
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.label,
                    color = LocalContentColor.current,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                AnimatedVisibility(visible = call.showDuration) {
                    CallStatus(onCall = onCall)
                }
            }
        }

        val toggleWeights = rememberCallGroupWeights(toggleInteractions)

        CallToggleTheme {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {

                // Mute button
                CallToggleButton(
                    icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    label = stringResource(R.string.phone_mute),
                    active = muted,
                    activeFill = activeFill,
                    interaction = toggleInteractions[0],
                    modifier = Modifier.weight(toggleWeights[0]),
                    shape = RoundedCornerShape(
                        topStart = 24.dp,
                        topEnd = 4.dp,
                        bottomStart = 24.dp,
                        bottomEnd = 4.dp
                    ),
                    onClick = { CallAudioBus.toggleMute(context) },
                )

                // Speaker button
                CallToggleButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    label = stringResource(R.string.phone_speaker),
                    active = speakerOn,
                    activeFill = activeFill,
                    interaction = toggleInteractions[1],
                    modifier = Modifier.weight(toggleWeights[1]),
                    onClick = { CallAudioBus.toggleSpeaker(context) },
                )

                // Open in phone app button
                CallToggleButton(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    label = stringResource(R.string.phone_open),
                    active = false,
                    activeFill = activeFill,
                    interaction = toggleInteractions[2],
                    modifier = Modifier.weight(toggleWeights[2]),
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 24.dp,
                        bottomStart = 4.dp,
                        bottomEnd = 24.dp
                    ),
                    onClick = onOpen,
                )
            }
        }
        if (call.showActions && hangUp != null) {
            val hangUpFill = call.expandedHangUpColor.resolve()
            CallWideButton(
                icon = Icons.Rounded.CallEnd,
                label = stringResource(R.string.phone_hang_up),
                showLabel = false,
                container = hangUpFill,
                content = if (hangUpFill.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR,
                modifier = Modifier.fillMaxWidth(),
                heightDp = CALL_EXPANDED_HANGUP_DP,
                onClick = { onAction(hangUp) },
            )
        }
    }
}

/**
 * Pins Material's *dark* scheme (dynamic on Android 12+) for the expanded card's Mute / Speaker /
 * Open row alone. Those three sit on a neutral `surfaceVariant` container, and the cutout is a dark
 * card whatever the system theme is, so the light scheme's pale container would glare against it.
 * Every other call button carries a user-picked fill and keeps the ambient theme.
 */
@Composable
private fun CallToggleTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val scheme = remember(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            dynamicDarkColorScheme(context)
        } else {
            darkColorScheme()
        }
    }
    MaterialTheme(colorScheme = scheme, content = content)
}

/**
 * One of the expanded call layout's three square buttons — an icon over its label — filled with the
 * tile's "other buttons" colour while [active] and a neutral container otherwise, so Mute and
 * Speaker read as on/off at a glance while Open (which toggles nothing) always stays neutral.
 * Presses aren't scaled here: the row reads [interaction] to widen this button and squeeze its
 * neighbours instead — see [rememberCallGroupWeights].
 */
@Composable
private fun CallToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeFill: Color,
    interaction: MutableInteractionSource,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    shape: RoundedCornerShape = RoundedCornerShape(4.dp)
) {
    val container = if (active) activeFill else MaterialTheme.colorScheme.surfaceVariant
    val content = if (active) {
        if (container.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = container,
        contentColor = content,
        modifier = modifier.height(CALL_EXPANDED_TOGGLE_DP.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** A full-width, filled call button (Take / Hang up) with a leading icon and its [label], drawn in
 *  Roboto Flex at its widest `wdth` like the music transport labels. A false [showLabel] centres the
 *  icon alone, the [label] staying on as the button's content description. Used by the incoming-call
 *  layout's bottom row and the expanded call layout's hang-up row. */
@Composable
private fun CallWideButton(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    heightDp: Int = CALL_INCOMING_BUTTON_DP,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier
            .height(heightDp.dp)
            .pressScale(interaction),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
            if (showLabel) {
                Text(
                    text = label,
                    fontSize = 15.sp,
                    fontFamily = rememberRobotoFlexFamily(ROBOTO_FLEX_MAX_WIDTH),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A round, filled call button (hang up / decline / answer) on the trailing edge of the call cutout. */
@Composable
private fun CallCircleButton(
    icon: ImageVector,
    description: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    FilledIconButton(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = content,
        ),
        modifier = Modifier
            .size(CALL_HANGUP_BUTTON_DP.dp)
            .pressScale(interaction),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** The phone tile's secondary line: a duration that ticks up once connected, else "incoming call". */
@Composable
private fun CallStatus(
    onCall: OnCall?,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 12.sp,
    fontWeight: FontWeight? = null,
    alpha: Float = 0.70f,
    textAlign: TextAlign? = null,
) {
    val start = onCall?.startTimeMs
    val text = if (start != null) {
        var now by remember(start) { mutableStateOf(System.currentTimeMillis()) }
        LaunchedEffect(start) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000L)
            }
        }
        formatCallDuration(((now - start) / 1_000L).coerceAtLeast(0L))
    } else if (onCall != null) {
        stringResource(R.string.phone_ringing)
    } else {
        return
    }
    Text(
        text = text,
        color = LocalContentColor.current.copy(alpha = alpha),
        fontSize = fontSize,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * The timer tile's expanded layout: a timer icon + the ticking time, and (when enabled)
 * the Reset / Add 1 min chips. The time is read live from [RunningTimerBus]; the chips fire the
 * clock app's own notification actions, coloured by [TimerTileOptions] (Reset apart from Add 1 min).
 */
@Composable
private fun TimerExpandedContent(
    event: IslandEvent,
    appearance: AppearanceSettings,
    topMarginDp: Int = IslandDimensions.DEFAULT_TOP_MARGIN_DP,
    onAction: (IslandAction) -> Unit,
) {
    val timer = event.timer ?: return
    val relativeTime = rememberRelativeTime(event.postTimeMs)
    val headerText = formatNotificationHeader(
        appName = event.appName,
        relativeTime = relativeTime,
        showAppName = appearance.showSourceAppName,
        showTimestamp = appearance.showTimestamp,
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(top = topMarginDp.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(ACTIONS_ROW_SPACING_DP.dp),
        ) {
            // Weighted so the Reset / Add 1 min chips keep their height and the text gives way.
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconBadge(event = event, badgeSize = 44.dp, iconSize = 26.dp)
                Column(modifier = Modifier.weight(1f)) {
                    if (headerText != null) {
                        Text(
                            text = headerText,
                            color = event.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // The remaining time is the headline; the timer's name (or "Timer") sits beneath.
                    Text(
                        text = timerDisplayText() ?: event.label,
                        color = LocalContentColor.current,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = event.label,
                        color = LocalContentColor.current.copy(alpha = 0.70f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (timer.showActions && event.actions.isNotEmpty()) {
                // A reset / stop button gets its own colour; every other button shares the second.
                val resetFill = timer.resetColor.resolve()
                val addFill = timer.addButtonColor.resolve()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    event.actions.take(3).forEach { action ->
                        ActionChip(
                            action = action,
                            style = appearance.actionButtonStyle,
                            fill = if (action.destructive) resetFill else addFill,
                            heightDp = appearance.actionButtonHeightDp,
                            onClick = { onAction(action) },
                        )
                    }
                }
            }
        }
    }
}

/** Formats elapsed call seconds as m:ss, or h:mm:ss once the call passes an hour. */
private fun formatCallDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

/** The caller's contact photo, cropped to a circle (or One UI squircle in Samsung Now Bar mode). */
@Composable
internal fun ContactPhoto(
    bitmap: ImageBitmap,
    size: Dp,
    modifier: Modifier = Modifier,
    samsungSquircle: Boolean = false,
) {
    androidx.compose.foundation.Image(
        bitmap = bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(if (samsungSquircle) OneUiSquircleShape else CircleShape),
    )
}

/**
 * Album art, cropped to fill. Normally a rounded square; [circle] crops it to a full disc instead,
 * and [rotate] implies that while also spinning it ([ALBUM_SPIN_MS] per turn) while [playing],
 * freezing at its current angle when paused. A non-null [strokeColor] rings the cover, set apart
 * from it by a small gap.
 *
 * [size] is the cover's ceiling rather than a promise. The expanded layout gives this a height budget
 * that shrinks as the track text and transport controls take their share, and because a `size()` is
 * still coerced into the parent's maximum, a tight budget used to squash the (width-unconstrained)
 * cover into an ellipse. Capping both axes and pinning the ratio instead keeps a spinning cover
 * perfectly round, scaling down as one piece when there isn't room for the full [size].
 */
@Composable
internal fun AlbumArt(
    bitmap: ImageBitmap,
    size: Dp,
    modifier: Modifier = Modifier,
    rotate: Boolean = false,
    circle: Boolean = false,
    playing: Boolean = false,
    /** Colour of the ring drawn around the cover, or null to leave it bare. */
    strokeColor: Color? = null,
    samsungSquircle: Boolean = false,
) {
    val round = circle || rotate
    val useSquircle = samsungSquircle && !rotate
    val angle = remember { Animatable(0f) }
    // Spin only while enabled and playing; on pause the effect cancels and the angle holds. Restart
    // repeats identical 0→360 turns from the held value, so a pause/resume is seamless.
    LaunchedEffect(rotate, playing) {
        if (rotate && playing) {
            angle.animateTo(
                targetValue = angle.value + 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = ALBUM_SPIN_MS, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            )
        }
    }
    // The ring sits inside the cover's existing footprint rather than around it, so switching it on
    // never grows the badge or shoves the pill's text along. Without a ring the artwork fills the
    // footprint exactly as before.
    val strokeWidth = if (strokeColor != null) size * ALBUM_STROKE_FRACTION else 0.dp
    val gap = if (strokeColor != null) size * ALBUM_STROKE_GAP_FRACTION else 0.dp
    val coverSize = size - (strokeWidth + gap) * 2

    Box(
        modifier = modifier
            .sizeIn(maxWidth = size, maxHeight = size)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        if (strokeColor != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    // A spinning square would visibly swing its corners, so a rotatable cover — and
                    // the ring tracking it — is drawn as a circle, as is one the user asked to round.
                    .border(strokeWidth, strokeColor, albumArtShape(round, size, useSquircle)),
            )
        }
        androidx.compose.foundation.Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(strokeWidth + gap)
                .rotate(if (rotate) angle.value else 0f)
                .clip(albumArtShape(round, coverSize, useSquircle)),
        )
    }
}

/** Circle for a round (spinning or circle-cropped) cover, One UI squircle in Samsung mode, else a rounded square. */
private fun albumArtShape(round: Boolean, size: Dp, samsungSquircle: Boolean = false): Shape = when {
    samsungSquircle -> OneUiSquircleShape
    round -> CircleShape
    else -> RoundedCornerShape(size * 0.24f)
}

/**
 * The round app-icon badge. Colour precedence: a tile's chosen container colour wins (a filled disc
 * with contrasting ink), then a per-event colour override (a faint tinted disc + full-colour glyph),
 * then "Dynamic color for all events" (a role-coloured disc with its matching "on" ink). Only when
 * none applies do [defaultContainer] and [defaultGlyph] take effect, falling back to a faint
 * accent-tinted disc behind a full-accent glyph.
 */
@Composable
internal fun IconBadge(
    event: IslandEvent,
    badgeSize: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    defaultContainer: Color? = null,
    defaultGlyph: Color? = null,
    samsungStyle: Boolean = false,
) {
    val container = event.iconContainerColor
    val override = event.colorOverride
    val isFullBleedSamsungAppIcon = samsungStyle && event.icon is IslandIcon.Raster && !event.icon.tint
    val badgeColor: Color
    val glyphColor: Color
    when {
        isFullBleedSamsungAppIcon -> {
            badgeColor = Color.Transparent
            glyphColor = Color.White
        }

        container != null -> {
            badgeColor = container.resolve()
            glyphColor = when (container) {
                is CutoutColor.Dynamic -> onDynamicRole(container.role)
                is CutoutColor.Solid, is CutoutColor.AppIcon ->
                    if (badgeColor.luminance() > 0.5f) PILL_TEXT_COLOR_DARK else PILL_TEXT_COLOR
            }
        }

        override != null -> {
            val tint = override.resolve()
            if (samsungStyle) {
                badgeColor = tint
                glyphColor = if (tint.luminance() > 0.65f) PILL_TEXT_COLOR_DARK else Color.White
            } else {
                badgeColor = tint.copy(alpha = 0.20f)
                glyphColor = tint
            }
        }

        event.useThemeColor -> {
            badgeColor = MaterialTheme.colorScheme.forRole(event.themeColorRole)
                .copy(alpha = event.themeColorOpacity)
            glyphColor = MaterialTheme.colorScheme.onForRole(event.themeColorRole)
        }

        samsungStyle -> {
            val solidColor = if (event.timer != null) SAMSUNG_TIMER_BADGE_COLOR else event.accent
            badgeColor = defaultContainer ?: solidColor
            glyphColor = defaultGlyph ?: if (badgeColor.luminance() > 0.65f) PILL_TEXT_COLOR_DARK else Color.White
        }

        else -> {
            badgeColor = defaultContainer ?: event.accent.copy(alpha = 0.20f)
            glyphColor = defaultGlyph ?: event.accent
        }
    }
    val badgeShape: Shape = if (samsungStyle) OneUiSquircleShape else CircleShape
    Box(
        modifier = modifier
            .size(badgeSize)
            .clip(badgeShape)
            .background(badgeColor),
        contentAlignment = Alignment.Center,
    ) {
        when (val icon = event.icon) {
            is IslandIcon.Vector -> Icon(
                imageVector = if (samsungStyle && event.timer != null) Icons.Rounded.HourglassBottom else icon.image,
                contentDescription = null,
                tint = glyphColor,
                modifier = Modifier.size(iconSize),
            )

            // Raster icon badge
            is IslandIcon.Raster -> androidx.compose.foundation.Image(
                bitmap = icon.bitmap,
                contentDescription = null,
                contentScale = if (icon.tint) ContentScale.Fit else ContentScale.Crop,
                colorFilter = if (icon.tint) ColorFilter.tint(glyphColor) else null,
                modifier = if (isFullBleedSamsungAppIcon) {
                    Modifier.fillMaxSize().clip(OneUiSquircleShape)
                } else {
                    Modifier.size(badgeSize * 0.78f).clip(badgeShape)
                },
            )

            is IslandIcon.Lottie -> {
                val composition by rememberLottieComposition(
                    LottieCompositionSpec.RawRes(icon.resId),
                )
                // Each animation carries its own playback: the unlock padlock clips to frames 0..45
                // and holds open, while a looping icon (e.g. charging) runs its full range forever.
                val clip = if (icon.clipStartFrame != null && icon.clipEndFrame != null) {
                    LottieClipSpec.Frame(icon.clipStartFrame, icon.clipEndFrame)
                } else {
                    null
                }
                // Recolour every layer to the badge glyph colour (the settings' role/accent) when asked.
                val dynamicProperties = if (icon.tint) {
                    rememberLottieDynamicProperties(
                        rememberLottieDynamicProperty(
                            property = LottieProperty.COLOR_FILTER,
                            value = SimpleColorFilter(glyphColor.toArgb()),
                            keyPath = arrayOf("**"),
                        ),
                    )
                } else {
                    null
                }
                key(icon.clipStartFrame, icon.clipEndFrame, icon.iterations, icon.speed) {
                    LottieAnimation(
                        composition = composition,
                        iterations = icon.iterations,
                        clipSpec = clip,
                        speed = icon.speed,
                        dynamicProperties = dynamicProperties,
                        // requiredSize (not size) so a scale > 1 can render past the badge bounds instead of
                        // being clamped to them; the overflow is clipped to the badge circle by the parent.
                        modifier = Modifier.requiredSize(iconSize * icon.scale),
                    )
                }
            }
        }
    }
}
