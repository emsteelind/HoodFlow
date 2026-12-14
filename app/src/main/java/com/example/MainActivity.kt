package com.example

import android.Manifest
import android.content.Context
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
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.CREATOR_SAFETY_DISCLAIMER
import com.example.domain.DimensionUnitSystem
import com.example.domain.GENERAL_REPORT_NOTES
import com.example.domain.ReportDetailLevel
import com.example.location.CountryLocationResolver
import com.example.report.ExcelWorkbookGenerator
import com.example.report.PdfReportGenerator
import com.example.report.webapp.SelfContainedWebAppGenerator
import com.example.ui.AppTab
import com.example.ui.HoodCalculatorViewModel
import com.example.ui.components.CinematicSplashScreen
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.DcvScopeScreen
import com.example.ui.screens.HoodStudioScreen
import com.example.ui.screens.ProjectHubScreen
import com.example.ui.screens.ReferenceLibraryScreen
import com.example.ui.screens.StartupSetupFlow
import com.example.ui.screens.WebAppPreviewScreen
import com.example.ui.theme.AppThemeSkin
import com.example.ui.theme.HoodFlowTheme
import com.example.ui.theme.LocalEngineeringColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREFS_NAME = "hoodflow_prefs"
private const val KEY_THEME_SKIN = "theme_skin"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val vm: HoodCalculatorViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val savedName = prefs.getString(KEY_THEME_SKIN, null)
                val savedSkin = AppThemeSkin.entries.firstOrNull { it.name == savedName }
                if (savedSkin != null && savedSkin != uiState.themeSkin) {
                    vm.selectThemeSkin(savedSkin)
                }
            }

            LaunchedEffect(uiState.themeSkin) {
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_THEME_SKIN, uiState.themeSkin.name)
                    .apply()
            }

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
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var onboardingComplete by rememberSaveable { mutableStateOf(false) }
    var showWebAppPreview by rememberSaveable { mutableStateOf(false) }
    var gpsAutoAttempted by rememberSaveable { mutableStateOf(false) }
    var pendingPdfDetailLevel by remember { mutableStateOf(ReportDetailLevel.DETAILED) }
    var pendingExcelDetailLevel by remember { mutableStateOf(ReportDetailLevel.DETAILED) }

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

    LaunchedEffect(showSplash) {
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

    val saveHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        SelfContainedWebAppGenerator.writeHtmlToUri(
                            context = context,
                            uri = uri,
                            bundle = uiState.bundle,
                            multiKitchenConfig = uiState.multiKitchenConfig,
                            themeSkin = uiState.themeSkin
                        )
                    }
                }
                if (result.isSuccess) {
                    viewModel.setStatusMessage("Self-contained Web App (.html) saved for Computer & Mobile browsers.")
                } else {
                    viewModel.setStatusMessage("Failed to save Web App: ${result.exceptionOrNull()?.message ?: "Unknown error"}")
                }
            }
        }
    }

    val launchSaveHtml: () -> Unit = {
        saveHtmlLauncher.launch(SelfContainedWebAppGenerator.suggestedFileName(uiState.bundle))
    }

    val launchShareHtml: () -> Unit = {
        scope.launch {
            val shareResult = runCatching {
                val htmlFile = withContext(Dispatchers.IO) {
                    SelfContainedWebAppGenerator.createShareableHtmlFile(
                        context = context,
                        bundle = uiState.bundle,
                        multiKitchenConfig = uiState.multiKitchenConfig,
                        themeSkin = uiState.themeSkin
                    )
                }
                SelfContainedWebAppGenerator.buildShareIntent(context, htmlFile, uiState.bundle)
            }
            shareResult.onSuccess { intent ->
                context.startActivity(Intent.createChooser(intent, "Share HoodFlow Self-Contained Web App (.html)"))
            }.onFailure { err ->
                viewModel.setStatusMessage("Unable to share Web App: ${err.message ?: "Unknown error"}")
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

    if (onboardingComplete && uiState.selectedTab != AppTab.PROJECT) {
        BackHandler {
            viewModel.selectTab(AppTab.PROJECT)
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
        showWebAppPreview -> 3
        else -> 2
    }

    Crossfade(
        targetState = screenPhase,
        animationSpec = tween(420),
        label = "splash_setup_workspace"
    ) { phase ->
        if (phase == 0) {
            CinematicSplashScreen(onFinished = { showSplash = false })
        } else if (phase == 1) {
            StartupSetupFlow(
                uiState = uiState,
                viewModel = viewModel,
                onRequestGpsCountry = requestGpsCountryDetection,
                onSetupComplete = { onboardingComplete = true }
            )
        } else if (phase == 3) {
            WebAppPreviewScreen(
                uiState = uiState,
                onExportHtmlClick = launchSaveHtml,
                onShareHtmlClick = launchShareHtml,
                onClose = { showWebAppPreview = false }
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
                                    text = "${uiState.input.selectedCountry.shortCode} • ${uiState.input.selectedStandard.shortName} • ${if (uiState.input.unitSystem == DimensionUnitSystem.IMPERIAL) "IMPERIAL" else "METRIC"}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = engColors.royalGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.selectTab(AppTab.ABOUT) },
                                modifier = Modifier.testTag("top_bar_about_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "About HoodFlow Application",
                                    tint = if (uiState.selectedTab == AppTab.ABOUT) engColors.royalGold else Color.White.copy(alpha = 0.92f)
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
                                onClick = { viewModel.resetDefaults() },
                                modifier = Modifier.testTag("reset_defaults_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = stringResource(R.string.cd_reset_defaults),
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
                        val bottomNavTabs = AppTab.entries
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            bottomNavTabs.forEach { tab ->
                                val selected = uiState.selectedTab == tab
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
                                            text = tab.shortLabel,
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
                        AppTab.entries.forEach { tab ->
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
                        onOpenWebAppClick = { showWebAppPreview = true },
                        onExportHtmlClick = launchSaveHtml,
                        onShareHtmlClick = launchShareHtml,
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
                        onSelectThemeSkin = { skin ->
                            viewModel.selectThemeSkin(skin)
                        },
                        onOpenWebAppClick = { showWebAppPreview = true },
                        onExportHtmlClick = launchSaveHtml,
                        onShareHtmlClick = launchShareHtml
                    )
                }
            }
        }
    }
    }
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
