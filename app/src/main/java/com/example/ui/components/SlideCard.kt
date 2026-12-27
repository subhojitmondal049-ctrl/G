package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdSlide
import com.example.data.SlideLayout
import com.example.ui.theme.slidePaletteFor

@Composable
fun SlideCard(
    brandName: String,
    slide: AdSlide,
    slideIndex: Int,
    totalSlides: Int,
    themeId: String,
    visualBitmap: Bitmap? = null,
    isGeneratingVisual: Boolean = false,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = slidePaletteFor(themeId)
    val layout = slide.layoutEnum
    val cornerRadius = if (isFullscreen) 0.dp else 24.dp

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = palette.background,
        tonalElevation = 0.dp,
        modifier = modifier
            .then(
                if (!isFullscreen) {
                    Modifier.border(
                        width = 1.dp,
                        color = palette.divider,
                        shape = RoundedCornerShape(cornerRadius),
                    )
                } else {
                    Modifier
                }
            ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle architectural geometric accent drawn via Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = palette.accent,
                    topLeft = Offset.Zero,
                    size = Size(width = size.width, height = 6.dp.toPx()),
                )
                when (layout) {
                    SlideLayout.HERO -> {
                        drawCircle(
                            color = palette.secondaryAccent.copy(alpha = 0.14f),
                            radius = size.minDimension * 0.42f,
                            center = Offset(size.width * 0.92f, size.height * 0.88f),
                        )
                        drawCircle(
                            color = palette.accent.copy(alpha = 0.12f),
                            radius = size.minDimension * 0.18f,
                            center = Offset(size.width * 0.86f, size.height * 0.16f),
                        )
                    }
                    SlideLayout.OFFER, SlideLayout.CTA -> {
                        drawRect(
                            color = palette.accent.copy(alpha = 0.1f),
                            topLeft = Offset(0f, size.height * 0.72f),
                            size = Size(size.width, size.height * 0.28f),
                        )
                    }
                    SlideLayout.FEATURE, SlideLayout.SOCIAL_PROOF -> {
                        drawLine(
                            color = palette.divider,
                            start = Offset(24.dp.toPx(), size.height * 0.2f),
                            end = Offset(size.width - 24.dp.toPx(), size.height * 0.2f),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isFullscreen) 28.dp else 22.dp,
                        vertical = if (isFullscreen) 32.dp else 22.dp,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top metadata bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = brandName.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "%02d / %02d".format(slideIndex + 1, totalSlides),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.muted,
                    )
                }

                // Middle creative content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.Center,
                ) {
                    // Optional generated visual or active synthesis state
                    if (visualBitmap != null) {
                        Image(
                            bitmap = visualBitmap.asImageBitmap(),
                            contentDescription = slide.visualPrompt.ifBlank { slide.headline },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isFullscreen) 220.dp else 168.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, palette.divider, RoundedCornerShape(16.dp)),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    } else if (isGeneratingVisual) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isFullscreen) 180.dp else 140.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.surface)
                                .border(1.dp, palette.divider, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Creating visual (30–60s)...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.muted,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (layout == SlideLayout.SOCIAL_PROOF) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(if (isFullscreen) 36.dp else 28.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    if (slide.kicker.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = palette.accent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = slide.kicker.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    val headlineSize = when {
                        isFullscreen && visualBitmap == null -> 38.sp
                        isFullscreen -> 30.sp
                        visualBitmap == null -> 27.sp
                        else -> 22.sp
                    }
                    Text(
                        text = slide.headline,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = headlineSize,
                            lineHeight = headlineSize * 1.12f,
                        ),
                        color = palette.onBackground,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (slide.subheadline.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = slide.subheadline,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = if (isFullscreen) 16.sp else 14.sp,
                                lineHeight = if (isFullscreen) 24.sp else 20.sp,
                            ),
                            color = palette.muted,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (slide.bullets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            slide.bullets.take(3).forEach { bullet ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = if (isFullscreen) 15.sp else 13.sp,
                                        ),
                                        color = palette.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom CTA & layout indicator
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (slide.cta.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accent,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = slide.cta,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = palette.onAccent,
                                    maxLines = 1,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = palette.onAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.muted.copy(alpha = 0.7f),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = layout.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }
    }
}
