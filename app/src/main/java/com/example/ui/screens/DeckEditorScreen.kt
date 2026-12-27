package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdDeck
import com.example.data.AdSlide
import com.example.data.RewriteStyle
import com.example.data.SlideExporter
import com.example.ui.components.SectionLabel
import com.example.ui.components.SlideCard
import com.example.ui.components.StudioErrorBanner
import com.example.ui.components.ThemeSwatchRow
import com.example.ui.viewmodel.SlideVisualUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckEditorScreen(
    deck: AdDeck,
    initialSlide: Int,
    slideBitmaps: Map<String, Bitmap>,
    slideVisualStates: Map<String, SlideVisualUiState>,
    isRewritingSlide: Boolean,
    editorMessage: String?,
    slideKeyProvider: (String, Int) -> String,
    onDismissMessage: () -> Unit,
    onBack: () -> Unit,
    onPresent: (Int) -> Unit,
    onRewriteSlide: (Int, RewriteStyle) -> Unit,
    onGenerateVisual: (Int) -> Unit,
    onSaveSlide: (Int, AdSlide) -> Unit,
    onChangeTheme: (String) -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val safeInitial = initialSlide.coerceIn(0, (deck.slides.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { deck.slides.size })
    var editingSlideIndex by remember { mutableStateOf<Int?>(null) }

    BackHandler(onBack = onBack)

    LaunchedEffect(editorMessage) {
        if (!editorMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(editorMessage)
            onDismissMessage()
        }
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, (deck.slides.size - 1).coerceAtLeast(0))
    val currentSlide = deck.slides.getOrNull(currentIndex)
    val currentKey = slideKeyProvider(deck.id, currentIndex)
    val currentBitmap = slideBitmaps[currentKey]
    val currentVisualState = slideVisualStates[currentKey] ?: SlideVisualUiState.Idle

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("editor_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${deck.brandName} • ${deck.platformEnum.shortLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { SlideExporter.shareTextScript(context, deck) },
                        modifier = Modifier.testTag("share_script_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = stringResource(R.string.share_deck_script),
                        )
                    }
                    Button(
                        onClick = { onPresent(currentIndex) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .height(48.dp)
                            .testTag("editor_present_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.present_now))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Interactive horizontal slide pager
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val slide = deck.slides[page]
                    val key = slideKeyProvider(deck.id, page)
                    val bitmap = slideBitmaps[key]
                    val vState = slideVisualStates[key] ?: SlideVisualUiState.Idle
                    SlideCard(
                        brandName = deck.brandName,
                        slide = slide,
                        slideIndex = page,
                        totalSlides = deck.slides.size,
                        themeId = deck.themeId,
                        visualBitmap = bitmap,
                        isGeneratingVisual = vState is SlideVisualUiState.Loading,
                        isFullscreen = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(440.dp),
                    )
                }

                // Slide indicator dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(deck.slides.size) { index ->
                        val active = index == currentIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                        )
                    }
                }

                if (currentVisualState is SlideVisualUiState.Error) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        StudioErrorBanner(
                            message = currentVisualState.message,
                            onDismiss = {},
                        )
                    }
                }

                // Action toolbar for current slide
                if (currentSlide != null) {
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { editingSlideIndex = currentIndex },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_slide_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit", maxLines = 1)
                            }

                            Button(
                                onClick = { onGenerateVisual(currentIndex) },
                                enabled = currentVisualState !is SlideVisualUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("generate_visual_button"),
                            ) {
                                if (currentVisualState is SlideVisualUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (currentBitmap != null) "New Visual" else "AI Visual",
                                    maxLines = 1,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    SlideExporter.shareSlideCard(
                                        context = context,
                                        deck = deck,
                                        slide = currentSlide,
                                        slideIndex = currentIndex,
                                        visualBitmap = currentBitmap,
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_card_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Card", maxLines = 1)
                            }
                        }

                        // AI Polish copy bar
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    SectionLabel("AI Polish Slide ${currentIndex + 1}")
                                    if (isRewritingSlide) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    RewriteStyle.entries.forEach { style ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable(enabled = !isRewritingSlide) {
                                                    onRewriteSlide(currentIndex, style)
                                                }
                                                .testTag("rewrite_${style.name.lowercase()}"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                            ) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Speaker notes & Art direction card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    SectionLabel(stringResource(R.string.speaker_notes))
                                }
                                Text(
                                    text = currentSlide.speakerNote.ifBlank {
                                        "Tap Edit to add talking points for your live pitch."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (currentSlide.visualPrompt.isNotBlank()) {
                                    SectionLabel("Art Direction")
                                    Text(
                                        text = currentSlide.visualPrompt,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // Live deck palette switcher
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionLabel("Deck Palette")
                            ThemeSwatchRow(
                                selectedThemeId = deck.themeId,
                                onSelectTheme = onChangeTheme,
                            )
                        }
                    }
                }
            }
        }
    }

    editingSlideIndex?.let { index ->
        val slideToEdit = deck.slides.getOrNull(index)
        if (slideToEdit != null) {
            EditSlideSheet(
                slide = slideToEdit,
                onDismiss = { editingSlideIndex = null },
                onSave = { updated ->
                    onSaveSlide(index, updated)
                    editingSlideIndex = null
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditSlideSheet(
    slide: AdSlide,
    onDismiss: () -> Unit,
    onSave: (AdSlide) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var kicker by remember(slide) { mutableStateOf(slide.kicker) }
    var headline by remember(slide) { mutableStateOf(slide.headline) }
    var subheadline by remember(slide) { mutableStateOf(slide.subheadline) }
    var bulletsText by remember(slide) { mutableStateOf(slide.bullets.joinToString("\n")) }
    var cta by remember(slide) { mutableStateOf(slide.cta) }
    var speakerNote by remember(slide) { mutableStateOf(slide.speakerNote) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.edit_slide),
                    style = MaterialTheme.typography.headlineSmall,
                )
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
            OutlinedTextField(
                value = kicker,
                onValueChange = { kicker = it.take(60) },
                label = { Text("Eyebrow Kicker") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it.take(120) },
                label = { Text("Headline") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = subheadline,
                onValueChange = { subheadline = it.take(240) },
                label = { Text("Subheadline") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = bulletsText,
                onValueChange = { bulletsText = it },
                label = { Text("Bullet Points (one per line)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = cta,
                onValueChange = { cta = it.take(60) },
                label = { Text("Call to Action") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = speakerNote,
                onValueChange = { speakerNote = it.take(400) },
                label = { Text("Speaker Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val bullets = bulletsText.lines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .take(5)
                    onSave(
                        slide.copy(
                            kicker = kicker.trim().uppercase(),
                            headline = headline.trim(),
                            subheadline = subheadline.trim(),
                            bullets = bullets,
                            cta = cta.trim(),
                            speakerNote = speakerNote.trim(),
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}
