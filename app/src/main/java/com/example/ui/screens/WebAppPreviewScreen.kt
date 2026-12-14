package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.report.webapp.SelfContainedWebAppGenerator
import com.example.ui.HoodCalculatorUiState
import com.example.ui.theme.LocalEngineeringColors

enum class WebViewportMode(val jsMode: String, val label: String) {
    AUTO("auto", "Auto"),
    DESKTOP("desktop", "Computer"),
    MOBILE("mobile", "Mobile")
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebAppPreviewScreen(
    uiState: HoodCalculatorUiState,
    onExportHtmlClick: () -> Unit,
    onShareHtmlClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val engColors = LocalEngineeringColors.current
    val royalTopBrush = Brush.linearGradient(listOf(engColors.royalStart, engColors.royalEnd))

    var viewportMode by rememberSaveable { mutableStateOf(WebViewportMode.AUTO) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val htmlContent = remember(
        uiState.bundle,
        uiState.multiKitchenConfig,
        uiState.themeSkin
    ) {
        val logoBase64 = SelfContainedWebAppGenerator.loadLogoBase64(context)
        SelfContainedWebAppGenerator.buildHtml(
            bundle = uiState.bundle,
            multiKitchenConfig = uiState.multiKitchenConfig,
            themeSkin = uiState.themeSkin,
            logoBase64 = logoBase64
        )
    }

    LaunchedEffect(viewportMode, webViewRef) {
        webViewRef?.evaluateJavascript(
            "if (window.setViewportMode) window.setViewportMode('${viewportMode.jsMode}');",
            null
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("webapp_preview_screen")
    ) {
        // Royal Web App Bar
        Column(modifier = Modifier.background(royalTopBrush)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("webapp_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to App",
                        tint = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Self-Contained Web App",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "Auto-sized for Computer & Mobile Browsers",
                        style = MaterialTheme.typography.labelSmall,
                        color = engColors.royalGold
                    )
                }
                IconButton(
                    onClick = onExportHtmlClick,
                    modifier = Modifier.testTag("webapp_toolbar_save_html")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "Save Self-Contained HTML Web App",
                        tint = engColors.royalGold
                    )
                }
                IconButton(
                    onClick = onShareHtmlClick,
                    modifier = Modifier.testTag("webapp_toolbar_share_html")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share Self-Contained HTML Web App",
                        tint = Color.White
                    )
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                val autoDetectedLabel = if (maxWidth >= 700.dp) "Computer" else "Mobile"
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    WebViewportMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            WebViewportMode.AUTO -> Icons.Outlined.Devices
                            WebViewportMode.DESKTOP -> Icons.Outlined.Computer
                            WebViewportMode.MOBILE -> Icons.Outlined.Smartphone
                        }
                        val label = if (mode == WebViewportMode.AUTO) {
                            "Auto ($autoDetectedLabel)"
                        } else {
                            mode.label
                        }
                        FilterChip(
                            selected = viewportMode == mode,
                            onClick = { viewportMode = mode },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("webapp_vp_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Responsive Container Frame
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            contentAlignment = Alignment.TopCenter
        ) {
            val frameModifier = when (viewportMode) {
                WebViewportMode.MOBILE -> Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                WebViewportMode.DESKTOP -> Modifier.fillMaxSize()
                WebViewportMode.AUTO -> Modifier.fillMaxSize()
            }
            Surface(
                modifier = frameModifier,
                border = if (viewportMode == WebViewportMode.MOBILE) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else null
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean = true

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    view?.evaluateJavascript(
                                        "if (window.setViewportMode) window.setViewportMode('${viewportMode.jsMode}');",
                                        null
                                    )
                                }
                            }
                            loadDataWithBaseURL(
                                "https://hoodflow.local/",
                                htmlContent,
                                "text/html",
                                "UTF-8",
                                null
                            )
                            webViewRef = this
                        }
                    },
                    update = { webView ->
                        val tagMode = viewportMode == WebViewportMode.DESKTOP
                        if (webView.settings.loadWithOverviewMode != tagMode) {
                            webView.settings.loadWithOverviewMode = true
                        }
                        webView.evaluateJavascript(
                            "if (window.setViewportMode) window.setViewportMode('${viewportMode.jsMode}');",
                            null
                        )
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
