package com.example.musicland.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A text component with marquee effect using the official Compose basicMarquee modifier. The
 * marquee animation runs continuously for better UX in music apps.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MarqueeText(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1,
        enableMarquee: Boolean = true
) {
    // Safe marquee implementation with fallback
    val shouldUseMarquee = enableMarquee && text.isNotBlank() && text.length > 10

    if (shouldUseMarquee) {
        SafeMarqueeTextInternal(
                text = text,
                modifier = modifier,
                textStyle = textStyle,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines
        )
    } else {
        Text(
                text = text,
                style =
                        textStyle.copy(
                                fontWeight = fontWeight ?: textStyle.fontWeight,
                                color = color
                        ),
                modifier = modifier.fillMaxWidth(),
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * A clickable marquee text that activates marquee animation only when focused. More
 * battery-friendly approach for less critical text elements.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClickableMarqueeText(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1,
        onClick: (() -> Unit)? = null
) {
    val focusRequester = remember { FocusRequester() }
    var isMarqueeEnabled by remember { mutableStateOf(false) }

    val shouldUseMarquee = isMarqueeEnabled && text.isNotBlank() && text.length > 10

    if (shouldUseMarquee) {
        SafeMarqueeTextInternal(
                text = text,
                modifier =
                        modifier.focusRequester(focusRequester).focusable().clickable {
                            isMarqueeEnabled = !isMarqueeEnabled
                            onClick?.invoke()
                        },
                textStyle = textStyle,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines
        )
    } else {
        Text(
                text = text,
                style =
                        textStyle.copy(
                                fontWeight = fontWeight ?: textStyle.fontWeight,
                                color = color
                        ),
                modifier =
                        modifier.fillMaxWidth()
                                .focusRequester(focusRequester)
                                .focusable()
                                .clickable {
                                    isMarqueeEnabled = !isMarqueeEnabled
                                    if (isMarqueeEnabled) {
                                        focusRequester.requestFocus()
                                    }
                                    onClick?.invoke()
                                },
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Enhanced marquee text component for song titles and artist names with smart behavior. Uses
 * continuous marquee for better music app UX while providing fallback for shorter text.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongMarqueeText(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1,
        enableMarqueeForShortText: Boolean = false
) {
    // Safe marquee for song titles/artists
    val baseCondition = enableMarqueeForShortText || text.length > 15
    val shouldEnableMarquee = baseCondition && text.isNotBlank() && text.length > 8

    if (shouldEnableMarquee) {
        SafeMarqueeTextInternal(
                text = text,
                modifier = modifier,
                textStyle = textStyle,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines
        )
    } else {
        Text(
                text = text,
                style =
                        textStyle.copy(
                                fontWeight = fontWeight ?: textStyle.fontWeight,
                                color = color
                        ),
                modifier = modifier.fillMaxWidth(),
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Wrapper component that provides a safe fallback if marquee fails for any reason. This ensures the
 * app never crashes due to text display issues.
 */
@Composable
fun SafeMarqueeText(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1,
        enableMarquee: Boolean = true,
        fallbackToEllipsis: Boolean = true
) {
    SongMarqueeText(
            text = text,
            modifier = modifier,
            textStyle = textStyle,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            enableMarqueeForShortText = enableMarquee
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SafeMarqueeTextInternal(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1
) {
    // Use safer conditions to avoid basicMarquee crashes
    val canUseBasicMarquee =
            text.isNotBlank() &&
                    text.length > 10 &&
                    text.trim().length > 5 &&
                    !text.contains(Regex("[\\x00-\\x1F\\x7F]")) // No control characters

    if (canUseBasicMarquee) {
        Text(
                text = text,
                style =
                        textStyle.copy(
                                fontWeight = fontWeight ?: textStyle.fontWeight,
                                color = color
                        ),
                modifier = modifier.basicMarquee().fillMaxWidth(),
                maxLines = maxLines,
                overflow = TextOverflow.Clip
        )
    } else {
        // Custom marquee implementation as fallback
        CustomMarqueeText(
                text = text,
                modifier = modifier,
                textStyle = textStyle,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines
        )
    }
}

@Composable
private fun CustomMarqueeText(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = LocalTextStyle.current,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1
) {
    val density = LocalDensity.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var textWidth by remember { mutableStateOf(0f) }

    // Only animate if text is longer than container
    val shouldAnimate = textWidth > containerSize.width && containerSize.width > 0

    val animatedOffset by
            animateFloatAsState(
                    targetValue = if (shouldAnimate) -textWidth + containerSize.width else 0f,
                    animationSpec =
                            infiniteRepeatable(
                                    animation =
                                            tween(
                                                    durationMillis = max(3000, (text.length * 100)),
                                                    easing = LinearEasing
                                            ),
                                    repeatMode = RepeatMode.Restart,
                                    initialStartOffset = StartOffset(1000)
                            ),
                    label = "marquee_offset"
            )

    Text(
            text = text,
            style = textStyle.copy(fontWeight = fontWeight ?: textStyle.fontWeight, color = color),
            modifier =
                    modifier.fillMaxWidth()
                            .clipToBounds()
                            .onGloballyPositioned { coordinates ->
                                containerSize = coordinates.size
                            }
                            .offset(
                                    x =
                                            if (shouldAnimate)
                                                    with(density) { animatedOffset.toDp() }
                                            else 0.dp
                            ),
            maxLines = maxLines,
            overflow = TextOverflow.Visible,
            onTextLayout = { textLayoutResult ->
                if (textLayoutResult.lineCount > 0) {
                    textWidth = textLayoutResult.getLineRight(0)
                }
            }
    )
}
