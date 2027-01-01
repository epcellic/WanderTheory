package com.wandertheory.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.wandertheory.app.data.CloudSyncClient
import com.wandertheory.app.data.SampleDataSeeder
import com.wandertheory.app.data.ShareCardRenderer
import com.wandertheory.app.data.SyncOutcome
import com.wandertheory.app.data.UnpackedZipPackage
import com.wandertheory.app.data.WanderRepository
import com.wandertheory.app.data.ZipArchiveManager
import com.wandertheory.app.model.AppSettings
import com.wandertheory.app.model.CloudAccountState
import com.wandertheory.app.model.SyncUiStatus
import com.wandertheory.app.model.TravelPlan
import com.wandertheory.app.ui.components.AmbientGlassBackground
import com.wandertheory.app.ui.i18n.AppLanguage
import com.wandertheory.app.ui.i18n.LocalAppStrings
import com.wandertheory.app.ui.i18n.stringsFor
import com.wandertheory.app.ui.screens.CloudAuthDialog
import com.wandertheory.app.ui.screens.PlanDetailShareScreen
import com.wandertheory.app.ui.screens.PlanEditorScreen
import com.wandertheory.app.ui.screens.PlansHomeScreen
import com.wandertheory.app.ui.screens.SettingsDataScreen
import com.wandertheory.app.ui.screens.SplashWelcomeScreen
import com.wandertheory.app.ui.theme.LocalWanderPalette
import com.wandertheory.app.ui.theme.ThemeMode
import com.wandertheory.app.ui.theme.WanderTheoryTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface AppRoute {
    data object Splash : AppRoute
    data object Home : AppRoute
    data object Settings : AppRoute
    data class Editor(val editingPlanId: String?) : AppRoute
    data class Detail(val planId: String) : AppRoute
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WanderTheoryApp()
        }
    }
}

@Composable
private fun WanderTheoryApp() {
    val context = LocalContext.current
    val repository = remember { WanderRepository(context) }
    val initialLoad = remember { repository.loadPlansOrSeedInitial() }

    var plans by remember { mutableStateOf(initialLoad.first) }
    var tombstones by remember { mutableStateOf(repository.loadTombstones()) }
    var settings by remember { mutableStateOf(initialLoad.second) }
    var cloudAccount by remember { mutableStateOf(repository.loadCloudAccount()) }
    var syncStatus by remember {
        mutableStateOf(
            if (cloudAccount.isLoggedIn) SyncUiStatus.SYNCED else SyncUiStatus.UNLOGGED
        )
    }
    var isSyncRunning by remember { mutableStateOf(false) }
    var pendingResync by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }

    var route by remember {
        mutableStateOf<AppRoute>(
            if (initialLoad.second.hasSeenWelcome) AppRoute.Home else AppRoute.Splash
        )
    }
    var tutorialStep by remember { mutableStateOf<Int?>(null) }

    // Pending unpacked archives for confirmation / preview dialogs
    var pendingBackupArchive by remember { mutableStateOf<UnpackedZipPackage?>(null) }
    var pendingSharedArchive by remember { mutableStateOf<UnpackedZipPackage?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val strings = remember(settings.language) { stringsFor(settings.language) }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(settings)
        settings = updated
        repository.saveSettings(updated)
    }

    fun updateCloudAccount(transform: (CloudAccountState) -> CloudAccountState) {
        val updated = transform(cloudAccount)
        cloudAccount = updated
        repository.saveCloudAccount(updated)
    }

    fun showToast(msg: String) {
        scope.launch {
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun triggerCloudSync(manual: Boolean = false) {
        if (!cloudAccount.isLoggedIn) {
            syncStatus = SyncUiStatus.UNLOGGED
            if (manual) {
                showAuthDialog = true
            }
            return
        }
        if (isSyncRunning) {
            pendingResync = true
            return
        }
        isSyncRunning = true
        syncStatus = SyncUiStatus.SYNCING

        val accountSnapshot = cloudAccount
        val liveSnapshot = plans
        val tombSnapshot = tombstones
        val dirtyAtStart = accountSnapshot.dirtyPlanIds

        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                CloudSyncClient.performTwoWaySync(
                    account = accountSnapshot,
                    localLivePlans = liveSnapshot,
                    localTombstones = tombSnapshot,
                    imagesDir = repository.imagesDir
                )
            }
            isSyncRunning = false
            when (outcome) {
                is SyncOutcome.Success -> {
                    plans = outcome.mergedLivePlans
                    tombstones = outcome.mergedTombstones
                    repository.savePlans(outcome.mergedLivePlans)
                    repository.saveTombstones(outcome.mergedTombstones)
                    val remainingDirty = cloudAccount.dirtyPlanIds - dirtyAtStart
                    updateCloudAccount {
                        it.copy(
                            lastSyncSeq = outcome.latestSeq,
                            dirtyPlanIds = remainingDirty,
                            lastSyncedAt = System.currentTimeMillis()
                        )
                    }
                    syncStatus = SyncUiStatus.SYNCED
                    if (manual) {
                        showToast(strings.syncSuccessToast)
                    }
                    if (pendingResync || remainingDirty.isNotEmpty()) {
                        pendingResync = false
                        triggerCloudSync(manual = false)
                    }
                }
                is SyncOutcome.Failure -> {
                    pendingResync = false
                    syncStatus = SyncUiStatus.ERROR
                    if (manual || outcome.authExpired) {
                        showToast(String.format(strings.syncFailedToast, outcome.message))
                    }
                }
            }
        }
    }

    // Auto-sync once on startup when logged in
    LaunchedEffect(cloudAccount.isLoggedIn) {
        if (cloudAccount.isLoggedIn) {
            triggerCloudSync(manual = false)
        } else {
            syncStatus = SyncUiStatus.UNLOGGED
        }
    }

    fun markDirtyAndSync(planIds: Collection<String>) {
        if (planIds.isEmpty()) return
        if (cloudAccount.isLoggedIn) {
            updateCloudAccount { it.copy(dirtyPlanIds = it.dirtyPlanIds + planIds) }
            triggerCloudSync(manual = false)
        }
    }

    fun deletePlansLocallyAndSync(idsToDelete: Set<String>) {
        if (idsToDelete.isEmpty()) return
        val now = System.currentTimeMillis()
        val updatedLive = plans.filterNot { it.id in idsToDelete }
        val newTombs = idsToDelete.map { id ->
            TravelPlan(id = id, deletedAt = now, updatedAt = now)
        }
        val mergedTombs = (tombstones.filterNot { it.id in idsToDelete }) + newTombs
        plans = updatedLive
        tombstones = mergedTombs
        repository.savePlans(updatedLive)
        repository.saveTombstones(mergedTombs)
        markDirtyAndSync(idsToDelete)
    }

    fun clearDemoSamples(showFeedback: Boolean = false) {
        val cleaned = plans.filterNot { it.id in SampleDataSeeder.SAMPLE_IDS }
        if (cleaned.size != plans.size) {
            plans = cleaned
            repository.savePlans(cleaned)
            if (showFeedback) {
                showToast(strings.samplesClearedToast)
            }
        }
    }

    // SAF Launcher: Export cloud archive directly from server (.zip)
    val exportCloudZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null && cloudAccount.isLoggedIn) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            CloudSyncClient.downloadCloudExportZip(
                                cloudAccount.serverUrl,
                                cloudAccount.authToken,
                                out
                            )
                        } ?: com.wandertheory.app.data.SimpleApiResponse(false, "Cannot open file")
                    }.getOrElse { com.wandertheory.app.data.SimpleApiResponse(false, it.message ?: "Error") }
                }
                if (res.ok) {
                    showToast(strings.exportCloudSuccess)
                } else {
                    showToast(String.format(strings.syncFailedToast, res.error))
                }
            }
        }
    }

    // SAF Launcher: Export full local archive (.zip)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            ZipArchiveManager.exportPlansToZip(
                                imagesDir = repository.imagesDir,
                                plans = plans,
                                outputStream = out,
                                archiveType = "backup"
                            )
                        } != null
                    }.getOrDefault(false)
                }
                showToast(if (ok) strings.exportSuccess else strings.importFailed)
            }
        }
    }

    // SAF Launcher: Import full backup (.zip)
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val unpacked = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            ZipArchiveManager.unpackZip(input)
                        }
                    }.getOrNull()
                }
                if (unpacked != null) {
                    pendingBackupArchive = unpacked
                } else {
                    showToast(strings.importFailed)
                }
            }
        }
    }

    // SAF Launcher: Import someone else's shared package (.zip)
    val importSharedLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val unpacked = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            ZipArchiveManager.unpackZip(input)
                        }
                    }.getOrNull()
                }
                if (unpacked != null) {
                    pendingSharedArchive = unpacked
                } else {
                    showToast(strings.importFailed)
                }
            }
        }
    }

    val isDarkResolved = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkResolved
            insetsController.isAppearanceLightNavigationBars = !isDarkResolved
        }
    }

    WanderTheoryTheme(themeMode = settings.themeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val palette = LocalWanderPalette.current

            // Handle system Back cleanly
            BackHandler(enabled = route !is AppRoute.Home && route !is AppRoute.Splash) {
                route = AppRoute.Home
            }

            AmbientGlassBackground {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = {
                        when {
                            initialState is AppRoute.Splash && targetState is AppRoute.Home -> {
                                (fadeIn(tween(340)) + scaleIn(initialScale = 0.96f, animationSpec = tween(340))) togetherWith
                                    (fadeOut(tween(260)) + scaleOut(targetScale = 1.04f, animationSpec = tween(260)))
                            }
                            targetState is AppRoute.Editor -> {
                                (slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(260))) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(200)))
                            }
                            initialState is AppRoute.Editor -> {
                                (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                                    (slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(200)))
                            }
                            targetState is AppRoute.Detail -> {
                                (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally(tween(240)) { -it / 4 } + fadeOut(tween(180)))
                            }
                            initialState is AppRoute.Detail && targetState is AppRoute.Home -> {
                                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(200)))
                            }
                            targetState is AppRoute.Settings -> {
                                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
                            }
                            initialState is AppRoute.Settings && targetState is AppRoute.Home -> {
                                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)))
                            }
                            else -> {
                                fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                            }
                        }
                    },
                    label = "routeTransition"
                ) { currentRoute ->
                when (currentRoute) {
                    is AppRoute.Splash -> {
                        SplashWelcomeScreen(
                            currentLanguage = settings.language,
                            onToggleLanguage = {
                                updateSettings {
                                    it.copy(
                                        language = if (it.language == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
                                    )
                                }
                            },
                            onEnterHome = {
                                val shouldShowTutorialOnce = !settings.hasCompletedTutorial
                                updateSettings {
                                    it.copy(
                                        hasSeenWelcome = true,
                                        hasCompletedTutorial = true
                                    )
                                }
                                route = AppRoute.Home
                                if (shouldShowTutorialOnce) {
                                    tutorialStep = 0
                                }
                            },
                            onImportSharedZip = {
                                updateSettings {
                                    it.copy(
                                        hasSeenWelcome = true,
                                        hasCompletedTutorial = true
                                    )
                                }
                                importSharedLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            }
                        )
                    }

                    is AppRoute.Home -> {
                        PlansHomeScreen(
                            plans = plans,
                            settings = settings,
                            syncStatus = syncStatus,
                            tutorialStep = tutorialStep,
                            onSyncClick = { triggerCloudSync(manual = true) },
                            onSortChange = { opt -> updateSettings { it.copy(sortOption = opt) } },
                            onGroupChange = { opt -> updateSettings { it.copy(groupOption = opt) } },
                            onFilterVisibilityChange = { fv -> updateSettings { it.copy(filterVisibility = fv) } },
                            onPlanClick = { plan -> route = AppRoute.Detail(plan.id) },
                            onDeletePlans = { idsToDelete ->
                                deletePlansLocallyAndSync(idsToDelete)
                                showToast(String.format(strings.batchDeletedToast, idsToDelete.size))
                            },
                            onSetPlansVisited = { idsToUpdate, visited ->
                                val now = System.currentTimeMillis()
                                val updated = plans.map { p ->
                                    if (p.id in idsToUpdate) p.copy(isVisited = visited, updatedAt = now) else p
                                }
                                plans = updated
                                repository.savePlans(updated)
                                markDirtyAndSync(idsToUpdate)
                                showToast(
                                    String.format(
                                        if (visited) strings.batchMovedVisitedToast else strings.batchRestoredVisitedToast,
                                        idsToUpdate.size
                                    )
                                )
                            },
                            onClearSamplePlans = {
                                clearDemoSamples(showFeedback = true)
                            },
                            onCreateClick = {
                                if (tutorialStep != null) {
                                    tutorialStep = null
                                    clearDemoSamples(showFeedback = false)
                                }
                                route = AppRoute.Editor(null)
                            },
                            onOpenSettings = {
                                if (tutorialStep == 4) {
                                    tutorialStep = null
                                    updateSettings { it.copy(hasCompletedTutorial = true) }
                                    clearDemoSamples(showFeedback = true)
                                }
                                route = AppRoute.Settings
                            },
                            onTutorialNext = {
                                val next = (tutorialStep ?: 0) + 1
                                if (next >= 5) {
                                    tutorialStep = null
                                    updateSettings { it.copy(hasCompletedTutorial = true) }
                                    clearDemoSamples(showFeedback = true)
                                } else {
                                    tutorialStep = next
                                }
                            },
                            onTutorialSkip = {
                                tutorialStep = null
                                updateSettings { it.copy(hasCompletedTutorial = true) }
                                clearDemoSamples(showFeedback = true)
                            },
                            onTutorialDemoPreviewPlan = { plan ->
                                tutorialStep = 2
                                route = AppRoute.Detail(plan.id)
                            }
                        )
                    }

                    is AppRoute.Editor -> {
                        val editingPlan = currentRoute.editingPlanId?.let { id ->
                            plans.firstOrNull { it.id == id }
                        }
                        PlanEditorScreen(
                            initialPlan = editingPlan,
                            onImportImageUri = { uri -> repository.copyUriToLocalImage(uri) },
                            onSave = { savedPlan ->
                                val updatedList = if (plans.any { it.id == savedPlan.id }) {
                                    plans.map { if (it.id == savedPlan.id) savedPlan else it }
                                } else {
                                    listOf(savedPlan) + plans
                                }
                                plans = updatedList
                                tombstones = tombstones.filterNot { it.id == savedPlan.id }
                                repository.savePlans(updatedList)
                                repository.saveTombstones(tombstones)
                                markDirtyAndSync(listOf(savedPlan.id))
                                route = AppRoute.Detail(savedPlan.id)
                            },
                            onCancel = {
                                route = if (editingPlan != null) AppRoute.Detail(editingPlan.id) else AppRoute.Home
                            },
                            onShowMessage = { showToast(it) }
                        )
                    }

                    is AppRoute.Detail -> {
                        val plan = plans.firstOrNull { it.id == currentRoute.planId }
                        if (plan == null) {
                            route = AppRoute.Home
                        } else {
                            PlanDetailShareScreen(
                                plan = plan,
                                onBack = { route = AppRoute.Home },
                                onEdit = { route = AppRoute.Editor(plan.id) },
                                onToggleVisited = {
                                    val newVisited = !plan.isVisited
                                    val updated = plans.map { p ->
                                        if (p.id == plan.id) {
                                            p.copy(isVisited = newVisited, updatedAt = System.currentTimeMillis())
                                        } else p
                                    }
                                    plans = updated
                                    repository.savePlans(updated)
                                    markDirtyAndSync(listOf(plan.id))
                                    showToast(if (newVisited) strings.movedToVisitedToast else strings.restoredFromVisitedToast)
                                    if (newVisited) {
                                        route = AppRoute.Home
                                    }
                                },
                                onDelete = {
                                    deletePlansLocallyAndSync(setOf(plan.id))
                                    route = AppRoute.Home
                                },
                                onSaveShareCard = {
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            val bmp = ShareCardRenderer.renderShareCardBitmap(
                                                context, plan, strings, isDarkResolved
                                            )
                                            val safeName = "WanderTheory_${System.currentTimeMillis()}"
                                            ShareCardRenderer.saveBitmapToGallery(context, bmp, safeName)
                                        }
                                        showToast(if (ok) strings.cardSavedSuccess else strings.cardSaveFailed)
                                    }
                                },
                                onShareCardImage = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            val bmp = ShareCardRenderer.renderShareCardBitmap(
                                                context, plan, strings, isDarkResolved
                                            )
                                            withContext(Dispatchers.Main) {
                                                ShareCardRenderer.shareBitmap(context, bmp, plan.title)
                                            }
                                        }
                                    }
                                },
                                onExportShareZip = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            ShareCardRenderer.shareSinglePlanZip(context, repository.imagesDir, plan)
                                        }
                                        showToast(strings.zipShareReady)
                                    }
                                }
                            )
                        }
                    }

                    is AppRoute.Settings -> {
                        SettingsDataScreen(
                            settings = settings,
                            cloudAccount = cloudAccount,
                            syncStatus = syncStatus,
                            onLoginClick = { showAuthDialog = true },
                            onSyncNowClick = { triggerCloudSync(manual = true) },
                            onLogoutClick = {
                                val oldServer = cloudAccount.serverUrl
                                val oldToken = cloudAccount.authToken
                                val oldEmail = cloudAccount.email
                                scope.launch(Dispatchers.IO) {
                                    CloudSyncClient.logout(oldServer, oldToken)
                                }
                                updateCloudAccount {
                                    CloudAccountState(
                                        serverUrl = oldServer,
                                        email = oldEmail,
                                        authToken = "",
                                        lastSyncSeq = 0L,
                                        dirtyPlanIds = emptySet(),
                                        lastSyncedAt = 0L
                                    )
                                }
                                syncStatus = SyncUiStatus.UNLOGGED
                                showToast(strings.authLogoutSuccess)
                            },
                            onExportCloudZip = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportCloudZipLauncher.launch("WanderTheory_Cloud_$stamp.zip")
                            },
                            onLanguageChange = { lang -> updateSettings { it.copy(language = lang) } },
                            onThemeModeChange = { mode -> updateSettings { it.copy(themeMode = mode) } },
                            onDefaultGroupChange = { g -> updateSettings { it.copy(groupOption = g) } },
                            onExportAllZip = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportBackupLauncher.launch("WanderTheory_Backup_$stamp.zip")
                            },
                            onImportBackupZip = {
                                importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                            onImportSharedZip = {
                                importSharedLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                            },
                            onReplayTutorial = {
                                if (plans.none { it.id in SampleDataSeeder.SAMPLE_IDS }) {
                                    plans = repository.restoreSamplePlans(plans)
                                }
                                updateSettings {
                                    it.copy(
                                        filterVisibility = it.filterVisibility.copy(hideAllFilters = false)
                                    )
                                }
                                tutorialStep = 0
                                route = AppRoute.Home
                            },
                            onReplaySplash = {
                                route = AppRoute.Splash
                            },
                            onRestoreSamples = {
                                plans = repository.restoreSamplePlans(plans)
                                showToast(strings.samplesRestored)
                            },
                            onBackToPlans = { route = AppRoute.Home },
                            onCreateClick = { route = AppRoute.Editor(null) }
                        )
                    }
                }
                }

                // Snackbar host floating above nav bar
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
                )

                // Dialog: Import Backup Mode (Merge vs Replace)
                val backupPkg = pendingBackupArchive
                if (backupPkg != null) {
                    AlertDialog(
                        onDismissRequest = { pendingBackupArchive = null },
                        containerColor = palette.glassSurfaceStrong,
                        titleContentColor = palette.onSurface,
                        textContentColor = palette.onSurfaceVariant,
                        title = { Text(strings.importModeTitle, fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${backupPkg.plans.size} ${strings.itemCountUnit} · ${strings.sharedPreviewImagesCount}: ${backupPkg.imagesByFileName.size}")
                                backupPkg.plans.take(4).forEach { p ->
                                    Text("• ${p.title} (${p.destination})", color = palette.onSurface, fontSize = 13.sp)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val pkg = backupPkg
                                pendingBackupArchive = null
                                scope.launch {
                                    val imported = withContext(Dispatchers.IO) {
                                        ZipArchiveManager.materializeImagesAndRemapPlans(
                                            repository.imagesDir, pkg, generateNewPlanIds = true
                                        )
                                    }
                                    val updated = imported + plans
                                    plans = updated
                                    repository.savePlans(updated)
                                    markDirtyAndSync(imported.map { it.id })
                                    route = AppRoute.Home
                                    showToast(String.format(strings.importSuccessCount, imported.size))
                                }
                            }) {
                                Text(strings.importModeMerge, color = palette.primary, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                val pkg = backupPkg
                                pendingBackupArchive = null
                                scope.launch {
                                    val imported = withContext(Dispatchers.IO) {
                                        ZipArchiveManager.materializeImagesAndRemapPlans(
                                            repository.imagesDir, pkg, generateNewPlanIds = false
                                        )
                                    }
                                    plans = imported
                                    repository.savePlans(imported)
                                    markDirtyAndSync(imported.map { it.id })
                                    route = AppRoute.Home
                                    showToast(String.format(strings.importSuccessCount, imported.size))
                                }
                            }) {
                                Text(strings.importModeReplace, color = palette.tertiary, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }

                // Dialog: Unpacked Shared Package Preview (shows extracted JSON + image count)
                val sharedPkg = pendingSharedArchive
                if (sharedPkg != null) {
                    AlertDialog(
                        onDismissRequest = { pendingSharedArchive = null },
                        containerColor = palette.glassSurfaceStrong,
                        titleContentColor = palette.onSurface,
                        textContentColor = palette.onSurfaceVariant,
                        title = { Text(strings.sharedPreviewTitle, fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                sharedPkg.plans.forEach { p ->
                                    Text(
                                        text = "✦ ${p.title} · ${p.destination}",
                                        color = palette.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = "${strings.sharedPreviewImagesCount}: ${sharedPkg.imagesByFileName.size}",
                                    color = palette.tertiary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.sharedPreviewJsonLabel,
                                    color = palette.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.backgroundDeep)
                                        .border(1.dp, palette.glassBorder, RoundedCornerShape(12.dp))
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = sharedPkg.jsonText.take(1500),
                                        color = palette.primary,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val pkg = sharedPkg
                                pendingSharedArchive = null
                                scope.launch {
                                    val imported = withContext(Dispatchers.IO) {
                                        ZipArchiveManager.materializeImagesAndRemapPlans(
                                            repository.imagesDir, pkg, generateNewPlanIds = true
                                        )
                                    }
                                    val updated = imported + plans
                                    plans = updated
                                    repository.savePlans(updated)
                                    markDirtyAndSync(imported.map { it.id })
                                    route = if (imported.size == 1) {
                                        AppRoute.Detail(imported.first().id)
                                    } else {
                                        AppRoute.Home
                                    }
                                    showToast(String.format(strings.importSuccessCount, imported.size))
                                }
                            }) {
                                Text(strings.importNow, color = palette.primary, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingSharedArchive = null }) {
                                Text(strings.cancel, color = palette.onSurfaceVariant)
                            }
                        }
                    )
                }

                // Dialog: Email OTP Auth (Login / Register / Reset Password)
                if (showAuthDialog) {
                    CloudAuthDialog(
                        initialServerUrl = cloudAccount.serverUrl,
                        initialEmail = cloudAccount.email,
                        onAuthenticated = { url, email, token ->
                            showAuthDialog = false
                            // First login sets lastSyncSeq = 0 so ALL local plans (active & visited) merge to cloud!
                            updateCloudAccount {
                                CloudAccountState(
                                    serverUrl = url,
                                    email = email,
                                    authToken = token,
                                    lastSyncSeq = 0L,
                                    dirtyPlanIds = plans.map { it.id }.toSet(),
                                    lastSyncedAt = 0L
                                )
                            }
                            showToast(strings.authLoginSuccess)
                            triggerCloudSync(manual = false)
                        },
                        onDismiss = { showAuthDialog = false }
                    )
                }
            }
        }
    }
}
