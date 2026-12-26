package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CardsRepository
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.launchInteractiveGoogleSignIn
import com.example.data.cloud.signOutGoogle
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.service.AnkiPackageExporter
import com.example.data.service.ExportFormat
import com.example.data.service.JapaneseTtsHelper
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.components.ExportDeckDialog
import com.example.ui.components.ImportDeckDialog
import com.example.data.model.DeckEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.resolveStrings
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.DeckPreviewScreen
import com.example.ui.screens.DecksScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.StudyScreen
import com.example.ui.theme.CardsTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val cardsRepo = CardsRepository(db.cardsDao())
        val prefsRepo = PreferencesRepository(applicationContext)
        val cloudSyncRepo = CloudSyncRepository(applicationContext, db.cardsDao())

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { MainViewModel(cardsRepo, prefsRepo, cloudSyncRepo) }
                }
            )
            CardsAppRoot(viewModel = viewModel)
        }
    }
}

private data class NavItemSpec(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private data class ExportFileRequest(
    val fileName: String,
    val mimeType: String
)

private data class PendingExportConfig(
    val format: ExportFormat = ExportFormat.APKG,
    val selectedDeckId: String? = null,
    val includeScheduling: Boolean = true
)

private class CreateExportDocumentContract : ActivityResultContract<ExportFileRequest, Uri?>() {
    override fun createIntent(context: Context, input: ExportFileRequest): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = input.mimeType
            putExtra(Intent.EXTRA_TITLE, input.fileName)
        }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == Activity.RESULT_OK) intent?.data else null
}

@Composable
private fun CardsAppRoot(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val decks by viewModel.decksWithStats.collectAsStateWithLifecycle()
    val allCards by viewModel.allCards.collectAsStateWithLifecycle()
    val stats by viewModel.statsSnapshot.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val studyState by viewModel.studyState.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val isImporting by viewModel.isImporting.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val strings = remember(prefs.language) { resolveStrings(prefs.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Optional Firebase Auth state listener (app stays 100% functional locally when signed out)
    var currentUser by remember {
        mutableStateOf(
            try {
                Firebase.auth.currentUser
            } catch (_: Exception) {
                null
            }
        )
    }
    var isAuthLoading by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        try {
            Firebase.auth.addAuthStateListener(listener)
        } catch (_: Exception) {
            // Firebase unavailable in local-only fallback
        }
        onDispose {
            try {
                Firebase.auth.removeAuthStateListener(listener)
            } catch (_: Exception) {
            }
        }
    }

    val credentialManager = remember(context) { CredentialManager.create(context) }

    // On-device Japanese TextToSpeech
    val ttsHelper = remember(context) {
        JapaneseTtsHelper(
            context = context,
            onUnavailable = { viewModel.postToast(strings.ttsUnavailable) }
        )
    }
    DisposableEffect(ttsHelper) {
        onDispose { ttsHelper.shutdown() }
    }

    // Multi-format import dialog state (.txt, .csv, .tsv, .apkg, .colpkg)
    var showImportDialog by remember { mutableStateOf(false) }
    var importInitialDeckId by remember { mutableStateOf<String?>(null) }
    var pendingImportTarget by remember { mutableStateOf<Pair<String?, Boolean>>(null to true) }
    var wasImporting by remember { mutableStateOf(false) }

    LaunchedEffect(isImporting) {
        if (wasImporting && !isImporting) {
            showImportDialog = false
        }
        wasImporting = isImporting
    }

    // Multi-format export dialog state (.txt, .csv, .tsv, .apkg, .colpkg)
    var showExportDialog by remember { mutableStateOf(false) }
    var exportInitialDeckId by remember { mutableStateOf<String?>(null) }
    var pendingExportConfig by remember { mutableStateOf(PendingExportConfig()) }
    var wasExporting by remember { mutableStateOf(false) }

    LaunchedEffect(isExporting) {
        if (wasExporting && !isExporting) {
            showExportDialog = false
        }
        wasExporting = isExporting
    }

    // SAF Export / Import Launchers (zero broad storage permissions)
    val exportLauncher = rememberLauncherForActivityResult(
        CreateExportDocumentContract()
    ) { uri ->
        if (uri != null) {
            viewModel.exportPackage(
                context = context,
                uri = uri,
                format = pendingExportConfig.format,
                selectedDeckId = pendingExportConfig.selectedDeckId,
                includeScheduling = pendingExportConfig.includeScheduling,
                successWithDecksFmt = strings.exportSuccessDecksCardsFormat,
                successCardsOnlyFmt = strings.exportSuccessFormat,
                emptyErrorMsg = strings.exportErrorEmpty,
                genericErrorMsg = strings.exportError
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (targetDeckId, createNewFromFilename) = pendingImportTarget
            viewModel.importPackage(
                context = context,
                uri = uri,
                targetDeckId = targetDeckId,
                createDeckFromFilename = createNewFromFilename,
                successWithDecksFmt = strings.importSuccessDecksCardsFormat,
                successCardsOnlyFmt = strings.importSuccessFormat,
                zstdErrorMsg = strings.importErrorZstd,
                emptyErrorMsg = strings.importErrorEmpty,
                genericErrorMsg = strings.importError
            )
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    var previewDeck by remember { mutableStateOf<DeckEntity?>(null) }

    CardsTheme(themeMode = prefs.themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val activePreview = previewDeck
            if (studyState.isActive) {
                StudyScreen(
                    state = studyState,
                    prefs = prefs,
                    onBack = { viewModel.closeStudy() },
                    onReveal = { viewModel.revealAnswer() },
                    onRate = { viewModel.rateCurrentCard(it) },
                    onUndo = { viewModel.undoLastRating() },
                    onSpeak = { ttsHelper.speak(it) },
                    onToggleFurigana = { viewModel.toggleSessionFurigana() },
                    onToggleRomaji = { viewModel.toggleSessionRomaji() }
                )
            } else if (activePreview != null) {
                DeckPreviewScreen(
                    deck = activePreview,
                    cards = allCards.filter { it.deckId == activePreview.id },
                    prefs = prefs,
                    onBack = { previewDeck = null },
                    onStartStudy = {
                        previewDeck = null
                        viewModel.startStudy(activePreview)
                    },
                    onSpeak = { ttsHelper.speak(it) }
                )
            } else {
                val navItems = listOf(
                    NavItemSpec(MainTab.DECKS, strings.tabDecks, Icons.Rounded.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, "nav_decks"),
                    NavItemSpec(MainTab.CARDS, strings.tabCards, Icons.Rounded.Style, Icons.Outlined.Style, "nav_cards"),
                    NavItemSpec(MainTab.STATS, strings.tabStats, Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_stats"),
                    NavItemSpec(MainTab.SETTINGS, strings.tabSettings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 1.dp
                                ) {
                                    navItems.forEach { item ->
                                        val selected = selectedTab == item.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label, maxLines = 1) },
                                            modifier = Modifier.testTag(item.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    navItems.forEach { item ->
                                        val selected = selectedTab == item.tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(item.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                    contentDescription = item.label
                                                )
                                            },
                                            label = { Text(item.label, maxLines = 1) },
                                            modifier = Modifier.testTag(item.tag)
                                        )
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "tab_content",
                                modifier = Modifier.weight(1f)
                            ) { tab ->
                                when (tab) {
                                    MainTab.DECKS -> DecksScreen(
                                        decks = decks,
                                        stats = stats,
                                        schedulerType = prefs.schedulerType,
                                        onStudyDeck = { viewModel.startStudy(it) },
                                        onPreviewDeck = { previewDeck = it },
                                        onSaveDeck = { existing, name, desc, glyph, accent, newLim, revLim ->
                                            viewModel.saveDeck(existing, name, desc, glyph, accent, newLim, revLim)
                                        },
                                        onDeleteDeck = { viewModel.deleteDeck(it) },
                                        onOpenImport = {
                                            importInitialDeckId = null
                                            showImportDialog = true
                                        },
                                        onExport = {
                                            exportInitialDeckId = null
                                            showExportDialog = true
                                        }
                                    )

                                    MainTab.CARDS -> BrowserScreen(
                                        decks = decks,
                                        cards = allCards,
                                        onSaveCard = { viewModel.saveCard(it) },
                                        onDeleteCard = { viewModel.deleteCard(it) },
                                        onToggleSuspend = { viewModel.toggleSuspendCard(it) },
                                        onResetProgress = { viewModel.resetCardProgress(it) },
                                        onOpenImport = {
                                            importInitialDeckId = decks.firstOrNull()?.deck?.id
                                            showImportDialog = true
                                        },
                                        onExport = {
                                            exportInitialDeckId = null
                                            showExportDialog = true
                                        }
                                    )

                                    MainTab.STATS -> StatsScreen(
                                        stats = stats,
                                        desiredRetention = prefs.desiredRetention
                                    )

                                    MainTab.SETTINGS -> SettingsScreen(
                                        prefs = prefs,
                                        currentUser = currentUser,
                                        syncStatus = syncStatus,
                                        isAuthLoading = isAuthLoading,
                                        onThemeChange = { viewModel.setThemeMode(it) },
                                        onLanguageChange = { viewModel.setLanguage(it) },
                                        onSchedulerChange = { viewModel.setSchedulerType(it) },
                                        onRetentionChange = { viewModel.setDesiredRetention(it) },
                                        onLearningStepsChange = { viewModel.setLearningSteps(it) },
                                        onFuriganaModeChange = { viewModel.setFuriganaMode(it) },
                                        onShowRomajiChange = { viewModel.setShowRomaji(it) },
                                        onAutoAudioChange = { viewModel.setAutoPlayAudio(it) },
                                        onDailyNewLimitChange = { viewModel.setDailyNewLimit(it) },
                                        onDailyReviewLimitChange = { viewModel.setDailyReviewLimit(it) },
                                        onExportTsv = {
                                            exportInitialDeckId = null
                                            showExportDialog = true
                                        },
                                        onImportTsv = {
                                            importInitialDeckId = null
                                            showImportDialog = true
                                        },
                                        onSignInGoogle = {
                                            isAuthLoading = true
                                            launchInteractiveGoogleSignIn(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSuccess = {
                                                    isAuthLoading = false
                                                    currentUser = Firebase.auth.currentUser
                                                    viewModel.triggerCloudSync(strings.syncDoneFormat, strings.syncFailed)
                                                },
                                                onError = { err ->
                                                    isAuthLoading = false
                                                    viewModel.postToast(err)
                                                },
                                                onCancelled = {
                                                    isAuthLoading = false
                                                }
                                            )
                                        },
                                        onSyncNow = {
                                            viewModel.triggerCloudSync(strings.syncDoneFormat, strings.syncFailed)
                                        },
                                        onSignOut = {
                                            signOutGoogle(credentialManager, scope) {
                                                currentUser = null
                                                viewModel.resetSyncStatus()
                                            }
                                        },
                                        ttsEngineLabel = ttsHelper.engineLabel,
                                        onOpenSystemTtsSettings = {
                                            JapaneseTtsHelper.openSystemTtsSettings(context)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showImportDialog) {
                ImportDeckDialog(
                    decks = decks.map { it.deck },
                    initialTargetDeckId = importInitialDeckId,
                    isImporting = isImporting,
                    onDismiss = { showImportDialog = false },
                    onConfirmPickFile = { targetDeckId, createNewFromFilename ->
                        pendingImportTarget = targetDeckId to createNewFromFilename
                        importLauncher.launch(arrayOf("*/*"))
                    }
                )
            }

            if (showExportDialog) {
                val deckList = decks.map { it.deck }
                ExportDeckDialog(
                    decks = deckList,
                    initialSelectedDeckId = exportInitialDeckId,
                    isExporting = isExporting,
                    onDismiss = { showExportDialog = false },
                    onConfirmSaveFile = { format, selectedDeckId, includeScheduling ->
                        pendingExportConfig = PendingExportConfig(
                            format = format,
                            selectedDeckId = selectedDeckId,
                            includeScheduling = includeScheduling
                        )
                        val selectedDeck = selectedDeckId?.let { id -> deckList.firstOrNull { it.id == id } }
                        val fileName = AnkiPackageExporter.suggestedFileName(format, selectedDeck)
                        exportLauncher.launch(
                            ExportFileRequest(
                                fileName = fileName,
                                mimeType = format.mimeType
                            )
                        )
                    }
                )
            }
        }
    }
}
