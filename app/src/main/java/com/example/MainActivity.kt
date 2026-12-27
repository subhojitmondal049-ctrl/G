package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.signOut
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeckEditorScreen
import com.example.ui.screens.DecksScreen
import com.example.ui.screens.PresenterScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TemplatesScreen
import com.example.ui.theme.AdDeckTheme
import com.example.ui.viewmodel.ActiveOverlay
import com.example.ui.viewmodel.AdDeckViewModel
import com.example.ui.viewmodel.AppDestination
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            AdDeckTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppContent()
                }
            }
        }
    }
}

@Composable
private fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        // Key composition and ViewModel by uid so account switches dispose old Firestore listeners cleanly
        key(uid) {
            AuthenticatedApp(
                currentUserId = uid,
                userDisplayName = user.displayName,
            )
        }
    }
}

private data class NavTabItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NavTabs = listOf(
    NavTabItem(
        destination = AppDestination.STUDIO,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
    ),
    NavTabItem(
        destination = AppDestination.DECKS,
        labelRes = R.string.nav_decks,
        selectedIcon = Icons.Rounded.Slideshow,
        unselectedIcon = Icons.Outlined.Slideshow,
    ),
    NavTabItem(
        destination = AppDestination.TEMPLATES,
        labelRes = R.string.nav_templates,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
    ),
)

@Composable
private fun AuthenticatedApp(
    currentUserId: String,
    userDisplayName: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }
    val viewModel: AdDeckViewModel = viewModel(
        key = currentUserId,
        factory = AdDeckViewModel.provideFactory(db),
    )

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val overlay by viewModel.overlay.collectAsStateWithLifecycle()
    val decksState by viewModel.decksState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val isRewritingSlide by viewModel.isRewritingSlide.collectAsStateWithLifecycle()
    val editorMessage by viewModel.editorMessage.collectAsStateWithLifecycle()
    val slideBitmaps by viewModel.slideBitmaps.collectAsStateWithLifecycle()
    val slideVisualStates by viewModel.slideVisualStates.collectAsStateWithLifecycle()

    val handleSignOut: () -> Unit = {
        signOut(
            credentialManager = credentialManager,
            scope = scope,
        )
    }

    when (val active = overlay) {
        is ActiveOverlay.Presenter -> {
            val deck = viewModel.resolveDeck(active.deckId)
            if (deck != null) {
                PresenterScreen(
                    deck = deck,
                    initialSlide = active.initialSlide,
                    slideBitmaps = slideBitmaps,
                    slideKeyProvider = viewModel::slideKey,
                    onExit = { currentSlide ->
                        viewModel.openEditor(deck.id, currentSlide)
                    },
                )
            } else {
                viewModel.closeOverlay()
            }
        }
        is ActiveOverlay.Editor -> {
            val deck = viewModel.resolveDeck(active.deckId)
            if (deck != null) {
                DeckEditorScreen(
                    deck = deck,
                    initialSlide = active.initialSlide,
                    slideBitmaps = slideBitmaps,
                    slideVisualStates = slideVisualStates,
                    isRewritingSlide = isRewritingSlide,
                    editorMessage = editorMessage,
                    slideKeyProvider = viewModel::slideKey,
                    onDismissMessage = viewModel::dismissEditorMessage,
                    onBack = viewModel::closeOverlay,
                    onPresent = { slideIdx -> viewModel.openPresenter(deck.id, slideIdx) },
                    onRewriteSlide = { slideIdx, style -> viewModel.rewriteSlide(deck, slideIdx, style) },
                    onGenerateVisual = { slideIdx -> viewModel.generateSlideVisual(deck, slideIdx) },
                    onSaveSlide = { slideIdx, updated -> viewModel.saveSlideEdit(deck, slideIdx, updated) },
                    onChangeTheme = { themeId -> viewModel.updateDeckTheme(deck, themeId) },
                )
            } else {
                viewModel.closeOverlay()
            }
        }
        ActiveOverlay.None -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                if (useNavRail) {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding),
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                NavTabs.forEach { tab ->
                                    val selected = tab.destination == currentTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                    )
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                TabContent(
                                    currentTab = currentTab,
                                    viewModel = viewModel,
                                    userDisplayName = userDisplayName,
                                    decksState = decksState,
                                    formState = formState,
                                    generationState = generationState,
                                    onSignOut = handleSignOut,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                                )
                            }
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                NavTabs.forEach { tab ->
                                    val selected = tab.destination == currentTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        TabContent(
                            currentTab = currentTab,
                            viewModel = viewModel,
                            userDisplayName = userDisplayName,
                            decksState = decksState,
                            formState = formState,
                            generationState = generationState,
                            onSignOut = handleSignOut,
                            contentPadding = innerPadding,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    currentTab: AppDestination,
    viewModel: AdDeckViewModel,
    userDisplayName: String?,
    decksState: com.example.ui.viewmodel.DecksUiState,
    formState: com.example.ui.viewmodel.GeneratorFormState,
    generationState: com.example.ui.viewmodel.GenerationUiState,
    onSignOut: () -> Unit,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
) {
    when (currentTab) {
        AppDestination.STUDIO -> {
            StudioScreen(
                formState = formState,
                generationState = generationState,
                userName = userDisplayName,
                onBrandChange = viewModel::updateBrandName,
                onBriefChange = viewModel::updateProductBrief,
                onPlatformChange = viewModel::updatePlatform,
                onToneChange = viewModel::updateTone,
                onThemeChange = viewModel::updateThemeId,
                onProductBitmapChange = viewModel::updateProductBitmap,
                onApplyPreset = viewModel::applyPreset,
                onGenerateClick = viewModel::generateDeck,
                onDismissError = viewModel::dismissGenerationError,
                onSignOutClick = onSignOut,
                contentPadding = contentPadding,
            )
        }
        AppDestination.DECKS -> {
            DecksScreen(
                decksState = decksState,
                onOpenDeck = { id -> viewModel.openEditor(id, 0) },
                onPresentDeck = { id -> viewModel.openPresenter(id, 0) },
                onDeleteDeck = viewModel::deleteDeck,
                onCreateNewClick = { viewModel.selectTab(AppDestination.STUDIO) },
                contentPadding = contentPadding,
            )
        }
        AppDestination.TEMPLATES -> {
            TemplatesScreen(
                onSelectTemplate = viewModel::applyTemplate,
                contentPadding = contentPadding,
            )
        }
    }
}
