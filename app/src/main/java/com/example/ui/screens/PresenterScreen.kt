package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdDeck
import com.example.ui.components.SlideCard
import com.example.ui.theme.slidePaletteFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val AUTO_ADVANCE_MS = 6000

@Composable
fun PresenterScreen(
    deck: AdDeck,
    initialSlide: Int,
    slideBitmaps: Map<String, Bitmap>,
    slideKeyProvider: (String, Int) -> String,
    onExit: (Int) -> Unit,
) {
    val palette = slidePaletteFor(deck.themeId)
    val safeInitial = initialSlide.coerceIn(0, (deck.slides.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { deck.slides.size })
    val scope = rememberCoroutineScope()
    var isAutoPlaying by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var timerProgress by remember { mutableFloatStateOf(0f) }

    BackHandler { onExit(pagerState.currentPage) }

    LaunchedEffect(isAutoPlaying, pagerState.currentPage) {
        timerProgress = 0f
        if (!isAutoPlaying) return@LaunchedEffect
        val steps = 60
        val stepMs = AUTO_ADVANCE_MS / steps
        for (step in 1..steps) {
            delay(stepMs.toLong())
            timerProgress = step.toFloat() / steps.toFloat()
        }
        val nextPage = if (pagerState.currentPage + 1 < deck.slides.size) {
            pagerState.currentPage + 1
        } else {
            0
        }
        pagerState.animateScrollToPage(nextPage)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (isAutoPlaying) {
            timerProgress
        } else {
            (pagerState.currentPage + 1).toFloat() / deck.slides.size.coerceAtLeast(1).toFloat()
        },
        animationSpec = tween(durationMillis = if (isAutoPlaying) 120 else 280, easing = LinearEasing),
        label = "presenter_progress",
    )

    val currentSlide = deck.slides.getOrNull(pagerState.currentPage)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val slide = deck.slides[page]
            val key = slideKeyProvider(deck.id, page)
            SlideCard(
                brandName = deck.brandName,
                slide = slide,
                slideIndex = page,
                totalSlides = deck.slides.size,
                themeId = deck.themeId,
                visualBitmap = slideBitmaps[key],
                isFullscreen = true,
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 48.dp, bottom = 104.dp),
            )
        }

        // Top presenter chrome (progress bar + exit + notes toggle)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = palette.accent,
                trackColor = palette.onBackground.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onExit(pagerState.currentPage) },
                    modifier = Modifier.testTag("presenter_exit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit presentation",
                        tint = palette.onBackground,
                    )
                }
                Text(
                    text = deck.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
                IconButton(
                    onClick = { showNotes = !showNotes },
                    modifier = Modifier.testTag("presenter_notes_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = "Toggle speaker notes",
                        tint = if (showNotes) palette.accent else palette.onBackground,
                    )
                }
            }
        }

        // Bottom controls + collapsible speaker notes drawer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = showNotes && currentSlide != null,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xE6111318),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "SPEAKER NOTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentSlide?.speakerNote.orEmpty()
                                .ifBlank { "No speaker notes for this slide." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF5F2EC),
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surface.copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                            }
                        },
                        modifier = Modifier.testTag("presenter_prev_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = "Previous slide",
                            tint = if (pagerState.currentPage > 0) {
                                palette.onBackground
                            } else {
                                palette.muted.copy(alpha = 0.4f)
                            },
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = { isAutoPlaying = !isAutoPlaying },
                            modifier = Modifier.testTag("presenter_autoplay_button"),
                        ) {
                            Icon(
                                imageVector = if (isAutoPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isAutoPlaying) "Pause auto-play" else "Start auto-play",
                                tint = palette.accent,
                            )
                        }
                        Text(
                            text = "${pagerState.currentPage + 1} / ${deck.slides.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onBackground,
                        )
                    }

                    IconButton(
                        enabled = pagerState.currentPage < deck.slides.size - 1,
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    (pagerState.currentPage + 1).coerceAtMost(deck.slides.size - 1)
                                )
                            }
                        },
                        modifier = Modifier.testTag("presenter_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = "Next slide",
                            tint = if (pagerState.currentPage < deck.slides.size - 1) {
                                palette.onBackground
                            } else {
                                palette.muted.copy(alpha = 0.4f)
                            },
                        )
                    }
                }
            }
        }
    }
}
