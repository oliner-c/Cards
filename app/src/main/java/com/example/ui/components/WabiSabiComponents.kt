package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.DeckAccent
import com.example.data.srs.FuriganaParser
import com.example.ui.theme.LocalWabiExtras
import com.example.ui.theme.NotoSansJpFamily
import com.example.ui.theme.NotoSerifJpFamily
import kotlin.random.Random

/**
 * Tactile Washi paper card container with subtle organic grain specks and hairline outline.
 */
@Composable
fun WashiPaperCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    showGrain: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val grainColor = LocalWabiExtras.current.paperGrain
    val specks = remember {
        val rng = Random(42)
        List(70) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.7f + rng.nextFloat() * 1.4f)
        }
    }

    val body: @Composable () -> Unit = {
        Box {
            if (showGrain) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    specks.forEach { (fx, fy, r) ->
                        drawCircle(
                            color = grainColor,
                            radius = r,
                            center = Offset(fx * size.width, fy * size.height)
                        )
                    }
                }
            }
            Column(content = content)
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            content = body
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            tonalElevation = 1.dp,
            content = body
        )
    }
}

/**
 * Traditional square Japanese hanko seal emblem for deck categorization.
 */
@Composable
fun HankoBadge(
    glyph: String,
    accent: DeckAccent,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp
) {
    val extras = LocalWabiExtras.current
    val fg = extras.accentColor(accent)
    val bg = extras.accentBg(accent)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.2.dp, fg.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph.take(2).ifBlank { "語" },
            color = fg,
            fontFamily = NotoSerifJpFamily,
            fontSize = (size.value * 0.48f).sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Renders Japanese words with crisp ruby furigana stacked directly above kanji segments.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FuriganaText(
    front: String,
    fallbackReading: String = "",
    showFurigana: Boolean = true,
    mainFontSize: TextUnit = 42.sp,
    rubyFontSize: TextUnit = 13.sp,
    mainColor: Color = MaterialTheme.colorScheme.onSurface,
    rubyColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    val segments = remember(front, fallbackReading) {
        FuriganaParser.parse(front, fallbackReading)
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Bottom
    ) {
        segments.forEach { seg ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (showFurigana && !seg.reading.isNullOrBlank()) {
                    Text(
                        text = seg.reading,
                        color = rubyColor,
                        fontFamily = NotoSansJpFamily,
                        fontSize = rubyFontSize,
                        lineHeight = rubyFontSize * 1.25f,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
                Text(
                    text = seg.text,
                    color = mainColor,
                    fontFamily = NotoSerifJpFamily,
                    fontSize = mainFontSize,
                    lineHeight = mainFontSize * 1.28f,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Coil-backed async drawable loader with preview-safe placeholder guard.
 */
@Composable
fun AsyncWabiDrawable(
    resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        alpha = alpha,
        modifier = modifier
    )
}
