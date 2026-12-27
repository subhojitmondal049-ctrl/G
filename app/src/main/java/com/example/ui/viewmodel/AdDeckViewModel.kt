package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AdAiService
import com.example.data.AdDeck
import com.example.data.AdDeckRepository
import com.example.data.AdGenerationRequest
import com.example.data.AdPlatform
import com.example.data.AdSlide
import com.example.data.AdTone
import com.example.data.DeckTemplate
import com.example.data.QuickIdeaPreset
import com.example.data.RewriteStyle
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AdDeckViewModel"

sealed interface DecksUiState {
    data object Loading : DecksUiState
    data class Success(val decks: List<AdDeck>) : DecksUiState
    data class Error(val message: String) : DecksUiState
}

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Loading(val statusMessage: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

sealed interface SlideVisualUiState {
    data object Idle : SlideVisualUiState
    data object Loading : SlideVisualUiState
    data class Error(val message: String) : SlideVisualUiState
}

data class GeneratorFormState(
    val brandName: String = "",
    val productBrief: String = "",
    val platform: AdPlatform = AdPlatform.PITCH_DECK,
    val tone: AdTone = AdTone.BOLD,
    val themeId: String = "OBSIDIAN_CORAL",
    val productBitmap: Bitmap? = null,
)

enum class AppDestination {
    STUDIO,
    DECKS,
    TEMPLATES,
}

sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data class Editor(val deckId: String, val initialSlide: Int = 0) : ActiveOverlay
    data class Presenter(val deckId: String, val initialSlide: Int = 0) : ActiveOverlay
}

class AdDeckViewModel(
    private val repository: AdDeckRepository,
    private val aiService: AdAiService = AdAiService(),
) : ViewModel() {

    // Real-time Firestore observation with two-tier CancellationException unwrapping
    val decksState: StateFlow<DecksUiState> = repository.observeDecks()
        .map<List<AdDeck>, DecksUiState> { DecksUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            emit(DecksUiState.Error(rootError.message ?: "Unable to load saved decks."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DecksUiState.Loading,
        )

    private val _currentTab = MutableStateFlow(AppDestination.STUDIO)
    val currentTab: StateFlow<AppDestination> = _currentTab.asStateFlow()

    private val _overlay = MutableStateFlow<ActiveOverlay>(ActiveOverlay.None)
    val overlay: StateFlow<ActiveOverlay> = _overlay.asStateFlow()

    private val _formState = MutableStateFlow(GeneratorFormState())
    val formState: StateFlow<GeneratorFormState> = _formState.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    // Track last created deck immediately so editor opens seamlessly before snapshot roundtrip
    private val _localDeckCache = MutableStateFlow<Map<String, AdDeck>>(emptyMap())

    private val _isRewritingSlide = MutableStateFlow(false)
    val isRewritingSlide: StateFlow<Boolean> = _isRewritingSlide.asStateFlow()

    private val _editorMessage = MutableStateFlow<String?>(null)
    val editorMessage: StateFlow<String?> = _editorMessage.asStateFlow()

    private val _slideBitmaps = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val slideBitmaps: StateFlow<Map<String, Bitmap>> = _slideBitmaps.asStateFlow()

    private val _slideVisualStates = MutableStateFlow<Map<String, SlideVisualUiState>>(emptyMap())
    val slideVisualStates: StateFlow<Map<String, SlideVisualUiState>> = _slideVisualStates.asStateFlow()

    fun slideKey(deckId: String, slideIndex: Int): String = "${deckId}_$slideIndex"

    fun resolveDeck(deckId: String): AdDeck? {
        val fromStream = (decksState.value as? DecksUiState.Success)
            ?.decks
            ?.firstOrNull { it.id == deckId }
        return fromStream ?: _localDeckCache.value[deckId]
    }

    fun selectTab(tab: AppDestination) {
        _currentTab.value = tab
    }

    fun openEditor(deckId: String, initialSlide: Int = 0) {
        _editorMessage.value = null
        _overlay.value = ActiveOverlay.Editor(deckId, initialSlide)
    }

    fun openPresenter(deckId: String, initialSlide: Int = 0) {
        _overlay.value = ActiveOverlay.Presenter(deckId, initialSlide)
    }

    fun closeOverlay() {
        when (val current = _overlay.value) {
            is ActiveOverlay.Presenter -> {
                _overlay.value = ActiveOverlay.Editor(current.deckId, current.initialSlide)
            }
            is ActiveOverlay.Editor -> {
                _overlay.value = ActiveOverlay.None
            }
            ActiveOverlay.None -> Unit
        }
    }

    fun dismissEditorMessage() {
        _editorMessage.value = null
    }

    fun updateBrandName(value: String) {
        _formState.update { it.copy(brandName = value.take(80)) }
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun updateProductBrief(value: String) {
        _formState.update { it.copy(productBrief = value.take(600)) }
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun updatePlatform(platform: AdPlatform) {
        _formState.update { it.copy(platform = platform) }
    }

    fun updateTone(tone: AdTone) {
        _formState.update { it.copy(tone = tone) }
    }

    fun updateThemeId(themeId: String) {
        _formState.update { it.copy(themeId = themeId) }
    }

    fun updateProductBitmap(bitmap: Bitmap?) {
        _formState.update { it.copy(productBitmap = bitmap) }
    }

    fun applyPreset(preset: QuickIdeaPreset) {
        _formState.update {
            it.copy(
                brandName = preset.brandName,
                productBrief = preset.brief,
                platform = preset.platform,
                tone = preset.tone,
                themeId = preset.themeId,
            )
        }
        _generationState.value = GenerationUiState.Idle
    }

    fun applyTemplate(template: DeckTemplate) {
        _formState.update {
            it.copy(
                brandName = template.brandSuggestion,
                productBrief = template.briefSuggestion,
                platform = template.platform,
                tone = template.tone,
                themeId = template.themeId,
            )
        }
        _generationState.value = GenerationUiState.Idle
        _currentTab.value = AppDestination.STUDIO
    }

    fun dismissGenerationError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun generateDeck() {
        val form = _formState.value
        val brand = form.brandName.trim()
        val brief = form.productBrief.trim()
        if (brand.isBlank() || brief.isBlank()) {
            _generationState.value = GenerationUiState.Error(
                "Add both a brand name and a short offer description to generate your deck."
            )
            return
        }

        if (_generationState.value is GenerationUiState.Loading) return

        viewModelScope.launch {
            _generationState.value = GenerationUiState.Loading("Preparing creative brief...")
            try {
                val generated = aiService.generateDeck(
                    request = AdGenerationRequest(
                        brandName = brand,
                        productBrief = brief,
                        platform = form.platform,
                        tone = form.tone,
                        themeId = form.themeId,
                        hasProductPhoto = form.productBitmap != null,
                    ),
                    productBitmap = form.productBitmap,
                    onStatus = { status ->
                        _generationState.value = GenerationUiState.Loading(status)
                    },
                )

                _generationState.value = GenerationUiState.Loading("Saving to your library...")
                val saveResult = repository.createDeck(generated)
                saveResult.fold(
                    onSuccess = { savedDeck ->
                        _localDeckCache.update { it + (savedDeck.id to savedDeck) }
                        _generationState.value = GenerationUiState.Idle
                        _overlay.value = ActiveOverlay.Editor(savedDeck.id, 0)
                    },
                    onFailure = { error ->
                        _generationState.value = GenerationUiState.Error(
                            "Generated deck could not be saved: ${error.localizedMessage ?: "Permission or network error."}"
                        )
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Ad deck generation timed out after fallback attempt", e)
                _generationState.value = GenerationUiState.Error(
                    "Generation timed out. Please check your connection and try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Ad deck generation failed", e)
                _generationState.value = GenerationUiState.Error(
                    e.localizedMessage ?: "Failed to generate ad presentation."
                )
            }
        }
    }

    fun rewriteSlide(deck: AdDeck, slideIndex: Int, style: RewriteStyle) {
        val currentSlide = deck.slides.getOrNull(slideIndex) ?: return
        if (_isRewritingSlide.value) return

        viewModelScope.launch {
            _isRewritingSlide.value = true
            _editorMessage.value = null
            try {
                val rewritten = aiService.rewriteSlide(deck, currentSlide, style)
                val updatedSlides = deck.slides.toMutableList().apply {
                    set(slideIndex, rewritten)
                }
                val result = repository.updateDeckSlides(deck.id, updatedSlides)
                result.fold(
                    onSuccess = {
                        _localDeckCache.update { it + (deck.id to deck.copy(slides = updatedSlides)) }
                        _editorMessage.value = "Slide refined (${style.label})."
                    },
                    onFailure = { error ->
                        _editorMessage.value = "Could not save rewrite: ${error.localizedMessage ?: "Save failed."}"
                    },
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Slide rewrite timed out", e)
                _editorMessage.value = "Rewrite timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Slide rewrite failed", e)
                _editorMessage.value = e.localizedMessage ?: "Could not rewrite slide."
            } finally {
                _isRewritingSlide.value = false
            }
        }
    }

    fun saveSlideEdit(deck: AdDeck, slideIndex: Int, updatedSlide: AdSlide) {
        if (slideIndex !in deck.slides.indices) return
        val updatedSlides = deck.slides.toMutableList().apply {
            set(slideIndex, updatedSlide)
        }
        viewModelScope.launch {
            val result = repository.updateDeckSlides(deck.id, updatedSlides)
            result.fold(
                onSuccess = {
                    _localDeckCache.update { it + (deck.id to deck.copy(slides = updatedSlides)) }
                    _editorMessage.value = "Slide updated."
                },
                onFailure = { error ->
                    _editorMessage.value = "Failed to save slide: ${error.localizedMessage ?: "Try again."}"
                },
            )
        }
    }

    fun updateDeckTheme(deck: AdDeck, themeId: String) {
        if (deck.themeId == themeId) return
        viewModelScope.launch {
            val result = repository.updateDeckTheme(deck.id, themeId)
            result.fold(
                onSuccess = {
                    _localDeckCache.update { it + (deck.id to deck.copy(themeId = themeId)) }
                },
                onFailure = { error ->
                    _editorMessage.value = "Theme change failed: ${error.localizedMessage ?: "Try again."}"
                },
            )
        }
    }

    fun updateDeckTitle(deck: AdDeck, newTitle: String, newTagline: String) {
        val safeTitle = newTitle.trim().take(120)
        if (safeTitle.isBlank()) return
        viewModelScope.launch {
            val result = repository.updateDeckMetadata(
                deckId = deck.id,
                title = safeTitle,
                tagline = newTagline.trim().take(160),
                themeId = deck.themeId,
                slides = deck.slides,
            )
            result.fold(
                onSuccess = {
                    _localDeckCache.update {
                        it + (deck.id to deck.copy(title = safeTitle, tagline = newTagline.trim()))
                    }
                    _editorMessage.value = "Deck details saved."
                },
                onFailure = { error ->
                    _editorMessage.value = "Save failed: ${error.localizedMessage ?: "Try again."}"
                },
            )
        }
    }

    fun deleteDeck(deckId: String) {
        viewModelScope.launch {
            val result = repository.deleteDeck(deckId)
            result.fold(
                onSuccess = {
                    _localDeckCache.update { it - deckId }
                    val active = _overlay.value
                    if ((active is ActiveOverlay.Editor && active.deckId == deckId) ||
                        (active is ActiveOverlay.Presenter && active.deckId == deckId)
                    ) {
                        _overlay.value = ActiveOverlay.None
                    }
                },
                onFailure = { error ->
                    _editorMessage.value = "Delete failed: ${error.localizedMessage ?: "Try again."}"
                },
            )
        }
    }

    fun generateSlideVisual(deck: AdDeck, slideIndex: Int) {
        val slide = deck.slides.getOrNull(slideIndex) ?: return
        val key = slideKey(deck.id, slideIndex)
        if (_slideVisualStates.value[key] is SlideVisualUiState.Loading) return

        viewModelScope.launch {
            _slideVisualStates.update { it + (key to SlideVisualUiState.Loading) }
            try {
                val bitmap = aiService.generateSlideVisual(deck.brandName, slide)
                _slideBitmaps.update { it + (key to bitmap) }
                _slideVisualStates.update { it + (key to SlideVisualUiState.Idle) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Slide image generation timed out", e)
                _slideVisualStates.update {
                    it + (key to SlideVisualUiState.Error("Image generation timed out after 60s."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Slide image generation failed", e)
                _slideVisualStates.update {
                    it + (key to SlideVisualUiState.Error(e.localizedMessage ?: "Visual generation failed."))
                }
            }
        }
    }

    companion object {
        fun provideFactory(db: FirebaseFirestore): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AdDeckViewModel(
                    repository = AdDeckRepository(db),
                    aiService = AdAiService(),
                )
            }
        }
    }
}
