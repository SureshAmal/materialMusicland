package com.example.musicland.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun StandardTextDisplay(
        text: String,
        modifier: Modifier = Modifier,
        textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
        color: Color = Color.Unspecified,
        fontWeight: FontWeight? = null,
        maxLines: Int = 1,
        overflow: TextOverflow = TextOverflow.Ellipsis,
        enableMarquee: Boolean = false
) {
    if (enableMarquee) {
        SongMarqueeText(
                text = text,
                modifier = modifier,
                textStyle = textStyle,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines,
                enableMarqueeForShortText = true
        )
    } else {
        Text(
                text = text,
                style =
                        textStyle.copy(
                                fontWeight = fontWeight ?: textStyle.fontWeight,
                                color = color
                        ),
                modifier = modifier,
                maxLines = maxLines,
                overflow = overflow
        )
    }
}
