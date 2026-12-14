package com.example.report.webapp

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.FullCalculationBundle
import com.example.domain.MultiKitchenProjectConfig
import com.example.ui.theme.AppThemeSkin
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream

object SelfContainedWebAppGenerator {

    fun suggestedFileName(bundle: FullCalculationBundle): String {
        val safeProj = bundle.input.projectName
            .ifBlank { "HoodFlow" }
            .replace(Regex("[^A-Za-z0-9_-]+"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "HoodFlow" }
        return "${safeProj}_WebApp.html"
    }

    fun loadLogoBase64(context: Context): String = runCatching {
        val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.hoodflow_logo)
        if (bmp != null) {
            val scaled = Bitmap.createScaledBitmap(bmp, 96, 96, true)
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, baos)
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } else {
            ""
        }
    }.getOrDefault("")

    fun buildHtml(
        bundle: FullCalculationBundle,
        multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
        themeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
        logoBase64: String = ""
    ): String {
        val css = WebAppStyles.buildCss()
        val json = WebAppDataSerializer.buildBootstrapJson(bundle, multiKitchenConfig, themeSkin)
        val js = WebAppScript.buildJs()
        val logoMarkup = if (logoBase64.isNotBlank()) {
            """<img class="brand-logo" src="data:image/png;base64,$logoBase64" alt="HoodFlow Logo">"""
        } else {
            """<div class="brand-logo">HF</div>"""
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover">
  <title>HoodFlow — Self-Contained Engineering Web App</title>
  <style>$css</style>
</head>
<body class="skin-${themeSkin.name}">
  <div class="app-shell">
    <header class="topbar">
      <div class="brand-row">
        $logoMarkup
        <div class="brand-titles">
          <div class="brand-name">HoodFlow</div>
          <div class="brand-sub" id="topbar-sub">Auto Responsive Web App</div>
        </div>
      </div>
      <div class="topbar-controls">
        <span id="vp-status-label" style="font-size:11px;opacity:0.85;font-weight:600">Auto</span>
        <div class="viewport-pill-group" role="group" aria-label="Layout Size Mode">
          <button type="button" class="vp-btn active" data-vp-mode="auto">Auto</button>
          <button type="button" class="vp-btn" data-vp-mode="desktop">Computer</button>
          <button type="button" class="vp-btn" data-vp-mode="mobile">Mobile</button>
        </div>
        <button type="button" class="top-action-btn" onclick="window.print()">Print / PDF</button>
      </div>
    </header>

    <div class="workspace-body">
      <aside class="side-rail" aria-label="Desktop Navigation">
        <div class="rail-section-label">Engineering Workspace</div>
        <button type="button" class="nav-item active" data-tab="project"><span>Project Hub</span><span>01</span></button>
        <button type="button" class="nav-item" data-tab="studio"><span>Hood Studio</span><span>02</span></button>
        <button type="button" class="nav-item" data-tab="codex"><span>Design Codex</span><span>03</span></button>
        <button type="button" class="nav-item" data-tab="scope_dcv"><span>PCU &amp; BMS</span><span>04</span></button>
        <button type="button" class="nav-item" data-tab="about"><span>Themes &amp; About</span><span>05</span></button>
        <div class="rail-badge">
          <strong>Self-Contained Web App</strong><br>
          Works 100% offline on Desktop &amp; Mobile browsers with automatic layout switching.
        </div>
      </aside>

      <main class="main-content">
        <section id="tab-project" class="tab-panel active"></section>
        <section id="tab-studio" class="tab-panel"></section>
        <section id="tab-codex" class="tab-panel"></section>
        <section id="tab-scope_dcv" class="tab-panel"></section>
        <section id="tab-about" class="tab-panel"></section>
      </main>
    </div>

    <nav class="bottom-nav" aria-label="Mobile Navigation">
      <button type="button" class="bnav-btn active" data-tab="project">Project</button>
      <button type="button" class="bnav-btn" data-tab="studio">Studio</button>
      <button type="button" class="bnav-btn" data-tab="codex">Codex</button>
      <button type="button" class="bnav-btn" data-tab="scope_dcv">PCU/BMS</button>
      <button type="button" class="bnav-btn" data-tab="about">About</button>
    </nav>
  </div>

  <script id="hoodflow-bootstrap" type="application/json">$json</script>
  <script>$js</script>
</body>
</html>
""".trimIndent()
    }

    fun writeHtmlToStream(
        bundle: FullCalculationBundle,
        outputStream: OutputStream,
        multiKitchenConfig: MultiKitchenProjectConfig = MultiKitchenProjectConfig(),
        themeSkin: AppThemeSkin = AppThemeSkin.ROYAL_NAVY_GOLD,
        logoBase64: String = ""
    ) {
        val html = buildHtml(bundle, multiKitchenConfig, themeSkin, logoBase64)
        outputStream.use { it.write(html.toByteArray(Charsets.UTF_8)) }
    }

    fun writeHtmlToUri(
        context: Context,
        uri: Uri,
        bundle: FullCalculationBundle,
        multiKitchenConfig: MultiKitchenProjectConfig,
        themeSkin: AppThemeSkin
    ) {
        val logo = loadLogoBase64(context)
        val os = context.contentResolver.openOutputStream(uri)
            ?: error("Unable to open output stream for HTML file")
        writeHtmlToStream(bundle, os, multiKitchenConfig, themeSkin, logo)
    }

    fun createShareableHtmlFile(
        context: Context,
        bundle: FullCalculationBundle,
        multiKitchenConfig: MultiKitchenProjectConfig,
        themeSkin: AppThemeSkin
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, suggestedFileName(bundle))
        val logo = loadLogoBase64(context)
        file.outputStream().use { os ->
            writeHtmlToStream(bundle, os, multiKitchenConfig, themeSkin, logo)
        }
        return file
    }

    fun buildShareIntent(context: Context, file: File, bundle: FullCalculationBundle): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "HoodFlow Self-Contained Web App — ${bundle.input.projectName.ifBlank { "Kitchen Project" }}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
