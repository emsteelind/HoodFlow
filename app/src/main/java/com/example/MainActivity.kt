package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.auth.AuthRepository
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.ProjectDatabase
import com.example.data.local.ProjectRepository
import com.example.domain.AppExperienceMode
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.DimensionUnitSystem
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.ReportDetailLevel
import com.example.location.CountryLocationResolver
import com.example.report.ExcelWorkbookGenerator
import com.example.report.PdfReportGenerator
import com.example.ui.AppTab
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.AuthAndAccessDialog
import com.example.ui.components.CinematicSplashScreen
import com.example.ui.components.SavedProjectsDialog
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.DcvScopeScreen
import com.example.ui.screens.HoodStudioScreen
import com.example.ui.screens.ProjectHubScreen
import com.example.ui.screens.ReferenceLibraryScreen
import com.example.ui.screens.StartupSetupFlow
import com.example.ui.theme.HoodFlowTheme
import com.example.ui.theme.LocalEngineeringColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val context = LocalContext.current
            val db = remember { ProjectDatabase.getInstance(context) }
            val prefsRepo = remember { AppPreferencesRepository(context) }
            val projectRepo = remember { ProjectRepository(context, db.projectDao()) }
            val authRepo = remember { AuthRepository(context, prefsRepo) }
            val vm: HoodCalculatorViewModel = viewModel(
                factory = HoodCalculatorViewModel.Factory(projectRepo, prefsRepo, authRepo)
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            HoodFlowTheme(themeSkin = uiState.themeSkin) {
                HoodFlowApp(viewModel = vm)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoodFlowApp(
    viewModel: HoodCalculatorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDisclaimerDialog by remember { mutableStateOf(false) }
    var showFileMenu by remember { mutableStateOf(false) }
    var showSavedProjectsDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showRestartPromptDialog by remember { mutableStateOf(false) }

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var onboardingComplete by rememberSaveable { mutableStateOf(false) }
    var isOfflineSuperUnlocked by rememberSaveable { mutableStateOf(false) }
    var gpsAutoAttempted by rememberSaveable { mutableStateOf(false) }
    var pendingPdfDetailLevel by remember { mutableStateOf(ReportDetailLevel.DETAILED) }
    var pendingExcelDetailLevel by remember { mutableStateOf(ReportDetailLevel.DETAILED) }

    val handleLogoutToWelcome: () -> Unit = {
        viewModel.logoutToWelcomeScreen {
            showSplash = true
            onboardingComplete = false
            isOfflineSuperUnlocked = false
        }
    }

    val runCountryDetection: () -> Unit = {
        scope.launch {
            val outcome = CountryLocationResolver.detectJurisdiction(context)
            viewModel.applyDetectedCountryFromGps(
                jurisdiction = outcome.jurisdiction,
                sourceLabel = outcome.sourceDescription,
                detectedFromGps = outcome.detectedFromGps
            )
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        runCountryDetection()
    }

    val requestGpsCountryDetection: () -> Unit = {
        if (CountryLocationResolver.hasCoarseLocationPermission(context)) {
            runCountryDetection()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    LaunchedEffect(showSplash, uiState.authSession.canEnterWorkspace) {
        if (!uiState.authSession.canEnterWorkspace && !showSplash) {
            showSplash = true
            onboardingComplete = false
        }
        if (!showSplash && !gpsAutoAttempted) {
            gpsAutoAttempted = true
            requestGpsCountryDetection()
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val detailLevel = pendingPdfDetailLevel
            val sectionSel = uiState.reportSectionSelection
            scope.launch {
                viewModel.setExportingPdf(true)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        PdfReportGenerator.writePdfToUri(context, uri, uiState.bundle, detailLevel, sectionSel)
                    }
                }
                viewModel.setExportingPdf(false)
                if (result.isSuccess) {
                    viewModel.setStatusMessage("${detailLevel.shortLabel} PDF calculation report saved successfully.")
                } else {
                    viewModel.setStatusMessage("Failed to save PDF: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
                }
            }
        }
    }

    val launchSavePdfWithLevel: (ReportDetailLevel) -> Unit = { level ->
        pendingPdfDetailLevel = level
        savePdfLauncher.launch(PdfReportGenerator.suggestedFileName(uiState.bundle, level))
    }

    val launchSavePdf: () -> Unit = {
        launchSavePdfWithLevel(uiState.reportDetailLevel)
    }

    val launchSharePdf: () -> Unit = {
        val level = uiState.reportDetailLevel
        val sectionSel = uiState.reportSectionSelection
        scope.launch {
            viewModel.setExportingPdf(true)
            val shareResult = runCatching {
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfReportGenerator.createShareablePdfFile(context, uiState.bundle, level, sectionSel)
                }
                PdfReportGenerator.buildShareIntent(context, pdfFile, uiState.bundle)
            }
            viewModel.setExportingPdf(false)
            shareResult.onSuccess { intent ->
                context.startActivity(Intent.createChooser(intent, "Share HoodFlow ${level.shortLabel} PDF Report"))
            }.onFailure { err ->
                viewModel.setStatusMessage("Unable to share PDF: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val launchPrintPdfWithLevel: (ReportDetailLevel) -> Unit = { level ->
        val sectionSel = uiState.reportSectionSelection
        scope.launch {
            viewModel.setExportingPdf(true)
            val printResult = runCatching {
                val pdfFile = withContext(Dispatchers.IO) {
                    PdfReportGenerator.createShareablePdfFile(context, uiState.bundle, level, sectionSel)
                }
                PdfReportGenerator.printPdfReport(context, pdfFile, uiState.bundle)
            }
            viewModel.setExportingPdf(false)
            printResult.onFailure { err ->
                viewModel.setStatusMessage("Unable to print PDF: ${err.message ?: "Unknown error"}")
            }
        }
    }

    val launchPrintPdf: () -> Unit = {
        launchPrintPdfWithLevel(uiState.reportDetailLevel)
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            val level = pendingExcelDetailLevel
            val sectionSel = uiState.reportSectionSelection
            scope.launch {
                viewModel.setExportingExcel(true)
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ExcelWorkbookGenerator.writeWorkbookToUri(context, uri, uiState.bundle, level, sectionSel)
                    }
                }
                viewModel.setExportingExcel(false)
                if (result.isSuccess) {
                    viewModel.setStatusMessage("${level.shortLabel} commercial kitchen Excel workbook (.xlsx) saved successfully.")
                } else {
                    viewModel.setStatusMessage("Failed to save Excel workbook: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
                }
            }
        }
    }

    val launchSaveExcelWithLevel: (ReportDetailLevel) -> Unit = { level ->
        pendingExcelDetailLevel = level
        saveExcelLauncher.launch(ExcelWorkbookGenerator.suggestedFileName(uiState.bundle, level))
    }

    val launchSaveExcel: () -> Unit = {
        launchSaveExcelWithLevel(uiState.reportDetailLevel)
    }

    val launchShareExcel: () -> Unit = {
        val level = uiState.reportDetailLevel
        val sectionSel = uiState.reportSectionSelection
        scope.launch {
            viewModel.setExportingExcel(true)
            val shareResult = runCatching {
                val xlsxFile = withContext(Dispatchers.IO) {
                    ExcelWorkbookGenerator.createShareableWorkbookFile(context, uiState.bundle, level, sectionSel)
                }
                ExcelWorkbookGenerator.buildShareIntent(context, xlsxFile, uiState.bundle)
            }
            viewModel.setExportingExcel(false)
            shareResult.onSuccess { intent ->
                context.startActivity(Intent.createChooser(intent, "Share HoodFlow ${level.shortLabel} Excel Workbook (.xlsx)"))
            }.onFailure { err ->
                viewModel.setStatusMessage("Unable to share Excel workbook: ${err.message ?: "Unknown error"}")
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.setStatusMessage(null)
        }
    }

    val activeTabs = remember(uiState.experienceMode) {
        if (uiState.experienceMode == AppExperienceMode.USER) {
            listOf(AppTab.STUDIO, AppTab.SCOPE_DCV, AppTab.ABOUT)
        } else {
            AppTab.entries
        }
    }
    val rootTab = if (uiState.experienceMode == AppExperienceMode.USER) AppTab.STUDIO else AppTab.PROJECT

    if (onboardingComplete && uiState.selectedTab != rootTab) {
        BackHandler {
            viewModel.selectTab(rootTab)
        }
    }

    val engColors = LocalEngineeringColors.current
    val royalTopBrush = Brush.linearGradient(
        colors = listOf(engColors.royalStart, engColors.royalEnd)
    )
    val goldHairlineBrush = Brush.horizontalGradient(
        colors = listOf(
            engColors.royalGold.copy(alpha = 0.25f),
            engColors.royalGold,
            engColors.royalGold.copy(alpha = 0.25f)
        )
    )

    val screenPhase = when {
        showSplash -> 0
        !onboardingComplete -> 1
        else -> 2
    }

    Crossfade(
        targetState = screenPhase,
        animationSpec = tween(420),
        label = "splash_setup_workspace"
    ) { phase ->
        if (phase == 0) {
            CinematicSplashScreen(
                authSession = uiState.authSession,
                isOfflineSuperUnlocked = isOfflineSuperUnlocked,
                onUnlockOfflineSuper = { isOfflineSuperUnlocked = true },
                onGoogleSignIn = { viewModel.signInOnlineWithGoogle(context) },
                onSwitchUser = { viewModel.switchUserOnline(context) },
                onOpenOfflineSuperDialog = { showAuthDialog = true },
                onLogout = handleLogoutToWelcome,
                isAuthLoading = uiState.isAuthLoading,
                authStatusMessage = uiState.statusMessage,
                onFinished = {
                    if (uiState.authSession.canEnterWorkspace) {
                        showSplash = false
                    }
                }
            )
        } else if (phase == 1) {
            StartupSetupFlow(
                uiState = uiState,
                viewModel = viewModel,
                onRequestGpsCountry = requestGpsCountryDetection,
                onSetupComplete = { onboardingComplete = true }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 700.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.background(royalTopBrush)) {
                            CenterAlignedTopAppBar(
                                navigationIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { viewModel.selectTab(AppTab.ABOUT) },
                                            modifier = Modifier.testTag("top_bar_logo_about_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFFF8F5EE))
                                                    .border(1.dp, engColors.royalGold, RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.hoodflow_logo),
                                                    contentDescription = "Open About HoodFlow Application",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(8.dp))
                                                )
                                            }
                                        }
                                        Box {
                                            IconButton(
                                                onClick = { showFileMenu = true },
                                                modifier = Modifier.testTag("top_bar_file_menu_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.FolderOpen,
                                                    contentDescription = "Project File Menu",
                                                    tint = engColors.royalGold
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showFileMenu,
                                                onDismissRequest = { showFileMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("New Blank Project") },
                                                    leadingIcon = { Icon(Icons.Outlined.NoteAdd, contentDescription = null) },
                                                    onClick = {
                                                        showFileMenu = false
                                                        viewModel.newBlankProject()
                                                    },
                                                    modifier = Modifier.testTag("file_menu_new")
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Load Existing (${uiState.savedProjects.size})") },
                                                    leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
                                                    onClick = {
                                                        showFileMenu = false
                                                        showSavedProjectsDialog = true
                                                    },
                                                    modifier = Modifier.testTag("file_menu_load")
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Save Project") },
                                                    leadingIcon = { Icon(Icons.Outlined.Save, contentDescription = null) },
                                                    onClick = {
                                                        showFileMenu = false
                                                        viewModel.saveCurrentProject()
                                                    },
                                                    modifier = Modifier.testTag("file_menu_save")
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Discard Changes") },
                                                    leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
                                                    onClick = {
                                                        showFileMenu = false
                                                        viewModel.discardAndResetToDefaults()
                                                    },
                                                    modifier = Modifier.testTag("file_menu_discard")
                                                )
                                            }
                                        }
                                    }
                                },
                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${uiState.experienceMode.shortLabel} • ${uiState.input.selectedCountry.shortCode} • ${if (uiState.input.unitSystem == DimensionUnitSystem.IMPERIAL) "IMP" else "SI"}",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                            color = engColors.royalGold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(
                                        onClick = { showAuthDialog = true },
                                        modifier = Modifier.testTag("top_bar_auth_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.VerifiedUser,
                                            contentDescription = "Account & Access Login",
                                            tint = if (uiState.authSession.isAuthorizedOnline || uiState.authSession.isSuperUser) {
                                                engColors.pass
                                            } else {
                                                Color.White.copy(alpha = 0.92f)
                                            }
                                        )
                                    }
                                    IconButton(
                                        onClick = { showDisclaimerDialog = true },
                                        modifier = Modifier.testTag("disclaimer_info_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Gavel,
                                            contentDescription = "General Disclaimer and Creator Safety",
                                            tint = engColors.royalGold
                                        )
                                    }
                                    IconButton(
                                        onClick = { showRestartPromptDialog = true },
                                        modifier = Modifier.testTag("reset_defaults_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.RestartAlt,
                                            contentDescription = stringResource(R.string.cd_reset_defaults),
                                            tint = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                    IconButton(
                                        onClick = handleLogoutToWelcome,
                                        modifier = Modifier.testTag("top_bar_logout_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Logout,
                                            contentDescription = "Logout to Welcome Screen",
                                            tint = Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                },
                                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                    containerColor = Color.Transparent
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(goldHairlineBrush)
                            )
                        }
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            Column {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    activeTabs.forEach { tab ->
                                        val selected = uiState.selectedTab == tab
                                        val shortText = if (uiState.experienceMode == AppExperienceMode.USER && tab == AppTab.STUDIO) {
                                            "Extract"
                                        } else {
                                            tab.shortLabel
                                        }
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = tabIcon(tab, selected),
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = shortText,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = engColors.royalGoldSoft,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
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
                        if (useNavigationRail) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                activeTabs.forEach { tab ->
                                    val selected = uiState.selectedTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = engColors.royalGoldSoft,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        when (uiState.selectedTab) {
                            AppTab.PROJECT -> ProjectHubScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onExportPdfClick = launchSavePdf,
                                onSharePdfClick = launchSharePdf,
                                onPrintPdfClick = launchPrintPdf,
                                onPrintWithLevel = launchPrintPdfWithLevel,
                                onExportPdfWithLevel = launchSavePdfWithLevel,
                                onExportExcelClick = launchSaveExcel,
                                onShareExcelClick = launchShareExcel,
                                onExportExcelWithLevel = launchSaveExcelWithLevel,
                                onReopenSetupWizard = { onboardingComplete = false }
                            )
                            AppTab.STUDIO -> HoodStudioScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onExportPdfClick = launchSavePdf,
                                onSharePdfClick = launchSharePdf,
                                onOpenScopeTab = { viewModel.selectTab(AppTab.SCOPE_DCV) },
                                onRequestGpsCountry = requestGpsCountryDetection
                            )
                            AppTab.CODEX -> ReferenceLibraryScreen(
                                activeCountry = uiState.input.selectedCountry,
                                defaultSector = uiState.input.facilitySector
                            )
                            AppTab.SCOPE_DCV -> DcvScopeScreen(
                                uiState = uiState,
                                viewModel = viewModel
                            )
                            AppTab.ABOUT -> AboutAppScreen(
                                activeThemeSkin = uiState.themeSkin,
                                onSelectThemeSkin = { skin -> viewModel.selectThemeSkin(skin) },
                                experienceMode = uiState.experienceMode,
                                onSelectExperienceMode = { mode -> viewModel.setExperienceMode(mode) },
                                workspaceViewMode = uiState.workspaceViewMode,
                                onSelectWorkspaceViewMode = { vmMode -> viewModel.setWorkspaceViewMode(vmMode) },
                                authSession = uiState.authSession,
                                onOpenAuthDialog = { showAuthDialog = true },
                                onSwitchUser = { viewModel.switchUserOnline(context) },
                                onLogoutToWelcome = handleLogoutToWelcome
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSavedProjectsDialog) {
        SavedProjectsDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showSavedProjectsDialog = false }
        )
    }

    if (showAuthDialog) {
        AuthAndAccessDialog(
            uiState = uiState,
            viewModel = viewModel,
            isOfflineSuperUnlocked = isOfflineSuperUnlocked,
            onLogoutToWelcome = {
                showSplash = true
                onboardingComplete = false
                isOfflineSuperUnlocked = false
            },
            onDismiss = { showAuthDialog = false }
        )
    }

    if (showRestartPromptDialog) {
        AlertDialog(
            onDismissRequest = { showRestartPromptDialog = false },
            icon = { Icon(Icons.Outlined.RestartAlt, contentDescription = null) },
            title = { Text("Restart Project?") },
            text = {
                Text(
                    text = "Would you like to save the current project (${uiState.input.projectName.ifBlank { "Untitled Project" }}) to your phone database before restarting?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentProject {
                            showRestartPromptDialog = false
                            viewModel.newBlankProject()
                            onboardingComplete = false
                        }
                    },
                    modifier = Modifier.testTag("restart_save_and_reset_button")
                ) {
                    Text("Save & Restart")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = { showRestartPromptDialog = false },
                        modifier = Modifier.testTag("restart_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    OutlinedButton(
                        onClick = {
                            showRestartPromptDialog = false
                            viewModel.discardAndResetToDefaults()
                            onboardingComplete = false
                        },
                        modifier = Modifier.testTag("restart_discard_button")
                    ) {
                        Text("Discard & Restart")
                    }
                }
            }
        )
    }

    if (showDisclaimerDialog) {
        AlertDialog(
            onDismissRequest = { showDisclaimerDialog = false },
            title = { Text("General Disclaimer & Creator Safety") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = CREATOR_SAFETY_DISCLAIMER,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    GENERAL_REPORT_NOTES.forEach { note ->
                        Text(
                            text = "• $note",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDisclaimerDialog = false }) {
                    Text("Acknowledge")
                }
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.PROJECT -> if (selected) Icons.Filled.Assignment else Icons.Outlined.Assignment
    AppTab.STUDIO -> if (selected) Icons.Filled.Tune else Icons.Outlined.Tune
    AppTab.CODEX -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    AppTab.SCOPE_DCV -> if (selected) Icons.Filled.Engineering else Icons.Outlined.Engineering
    AppTab.ABOUT -> if (selected) Icons.Filled.Info else Icons.Outlined.Info
}
