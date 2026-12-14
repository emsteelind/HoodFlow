package com.example.report.webapp

object WebAppStyles {

    fun buildCss(): String = """
:root {
  --royal-start: #0d1832;
  --royal-end: #1c3464;
  --royal-gold: #d4a84e;
  --royal-gold-soft: rgba(212, 168, 78, 0.16);
  --bg: #f4f3ee;
  --surface: #ffffff;
  --surface-alt: #f8f7f3;
  --text: #111827;
  --text-muted: #556070;
  --border: #ddd8cc;
  --primary: #142a57;
  --pass: #117a54;
  --pass-bg: #e7f6ef;
  --warn: #b45309;
  --warn-bg: #fef3c7;
  --alert: #b91c1c;
  --alert-bg: #fee2e2;
  --shadow: 0 6px 20px rgba(15, 29, 58, 0.08);
  --radius: 14px;
  --rail-w: 248px;
}

body.skin-EMERALD_BRASS {
  --royal-start: #082e24;
  --royal-end: #134e3e;
  --royal-gold: #c99d44;
  --royal-gold-soft: rgba(201, 157, 68, 0.16);
  --bg: #f1f6f3;
  --primary: #0a3b2e;
  --border: #d0dfd6;
}

body.skin-OBSIDIAN_COPPER {
  --royal-start: #090d14;
  --royal-end: #172030;
  --royal-gold: #e08b55;
  --royal-gold-soft: rgba(224, 139, 85, 0.18);
  --bg: #0c111b;
  --surface: #141c2b;
  --surface-alt: #1b2538;
  --text: #f3f4f6;
  --text-muted: #9ca3af;
  --border: #2b384e;
  --primary: #e08b55;
  --pass: #34d399;
  --pass-bg: rgba(52, 211, 153, 0.15);
  --warn: #fbbf24;
  --warn-bg: rgba(251, 191, 36, 0.14);
  --alert: #f87171;
  --alert-bg: rgba(248, 113, 113, 0.16);
  --shadow: 0 8px 24px rgba(0, 0, 0, 0.45);
}

body.skin-BURGUNDY_PLATINUM {
  --royal-start: #3c0a1b;
  --royal-end: #671732;
  --royal-gold: #d4a373;
  --royal-gold-soft: rgba(212, 163, 115, 0.16);
  --bg: #faf6f5;
  --primary: #4a0e22;
  --border: #e4d6d2;
}

body.skin-ARCTIC_COBALT {
  --royal-start: #141d2c;
  --royal-end: #223552;
  --royal-gold: #3b82f6;
  --royal-gold-soft: rgba(59, 130, 246, 0.15);
  --bg: #f3f7fc;
  --primary: #1d4ed8;
  --border: #d4dfee;
}

body.skin-SANDSTONE_BRONZE {
  --royal-start: #321f17;
  --royal-end: #563526;
  --royal-gold: #d97706;
  --royal-gold-soft: rgba(217, 119, 6, 0.15);
  --bg: #faf5ec;
  --primary: #5b341e;
  --border: #e5d8c5;
}

* { box-sizing: border-box; }
html, body {
  margin: 0;
  padding: 0;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, Arial, sans-serif;
  background: var(--bg);
  color: var(--text);
  line-height: 1.45;
  -webkit-font-smoothing: antialiased;
}

.app-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}

/* Header */
.topbar {
  background: linear-gradient(135deg, var(--royal-start), var(--royal-end));
  color: #fff;
  border-bottom: 2px solid var(--royal-gold);
  padding: 10px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  position: sticky;
  top: 0;
  z-index: 40;
}
.brand-row {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}
.brand-logo {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  border: 1.5px solid var(--royal-gold);
  background: #f8f5ee;
  object-fit: cover;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #101d3b;
  font-weight: 800;
  font-size: 13px;
}
.brand-titles { min-width: 0; }
.brand-name {
  font-weight: 800;
  font-size: 16px;
  letter-spacing: 0.4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.brand-sub {
  font-size: 11.5px;
  color: var(--royal-gold);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.topbar-controls {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.viewport-pill-group {
  display: inline-flex;
  background: rgba(255,255,255,0.12);
  border: 1px solid rgba(255,255,255,0.22);
  border-radius: 999px;
  padding: 2px;
  gap: 2px;
}
.vp-btn {
  border: none;
  background: transparent;
  color: rgba(255,255,255,0.86);
  font-size: 11.5px;
  font-weight: 600;
  padding: 5px 10px;
  border-radius: 999px;
  cursor: pointer;
  min-height: 30px;
}
.vp-btn.active {
  background: var(--royal-gold);
  color: #0e1a33;
}
.top-action-btn {
  border: 1px solid var(--royal-gold);
  background: rgba(212,168,78,0.18);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  padding: 6px 12px;
  border-radius: 999px;
  cursor: pointer;
  min-height: 34px;
}
.top-action-btn:hover { background: var(--royal-gold); color: #0e1a33; }

/* Workspace Frame */
.workspace-body {
  display: flex;
  flex: 1;
  min-height: 0;
}

/* Desktop Sidebar Rail */
.side-rail {
  width: var(--rail-w);
  flex-shrink: 0;
  background: var(--surface);
  border-right: 1px solid var(--border);
  padding: 14px 10px;
  display: none;
  flex-direction: column;
  gap: 6px;
}
.rail-section-label {
  font-size: 10.5px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.7px;
  color: var(--text-muted);
  padding: 6px 10px 4px;
}
.nav-item {
  border: 1px solid transparent;
  background: transparent;
  color: var(--text);
  border-radius: 11px;
  padding: 11px 12px;
  font-size: 13.5px;
  font-weight: 600;
  text-align: left;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 44px;
  transition: background 0.15s ease, border-color 0.15s ease;
}
.nav-item:hover { background: var(--surface-alt); }
.nav-item.active {
  background: var(--royal-gold-soft);
  border-color: var(--royal-gold);
  color: var(--primary);
}
.rail-badge {
  margin-top: auto;
  padding: 10px;
  border-radius: 10px;
  background: var(--surface-alt);
  border: 1px solid var(--border);
  font-size: 11.5px;
  color: var(--text-muted);
}

/* Main Content */
.main-content {
  flex: 1;
  min-width: 0;
  padding: 16px;
  padding-bottom: 84px;
  max-width: 1320px;
  margin: 0 auto;
  width: 100%;
}

/* Mobile Bottom Nav */
.bottom-nav {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 45;
  background: var(--surface);
  border-top: 1px solid var(--border);
  display: flex;
  justify-content: space-around;
  padding: 4px 4px calc(6px + env(safe-area-inset-bottom));
}
.bnav-btn {
  flex: 1;
  border: none;
  background: transparent;
  color: var(--text-muted);
  font-size: 11px;
  font-weight: 700;
  padding: 8px 4px;
  min-height: 48px;
  border-radius: 10px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
}
.bnav-btn.active {
  background: var(--royal-gold-soft);
  color: var(--primary);
}

/* Cards & Grids */
.hero-banner {
  background: linear-gradient(135deg, var(--royal-start), var(--royal-end));
  color: #fff;
  border: 1.5px solid var(--royal-gold);
  border-radius: var(--radius);
  padding: 16px;
  margin-bottom: 14px;
  box-shadow: var(--shadow);
}
.hero-tag {
  color: var(--royal-gold);
  font-size: 11px;
  font-weight: 800;
  letter-spacing: 0.8px;
  text-transform: uppercase;
}
.hero-title { font-size: 20px; font-weight: 800; margin: 4px 0; }
.hero-sub { font-size: 13px; opacity: 0.9; }

.card {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: var(--radius);
  padding: 15px;
  margin-bottom: 14px;
  box-shadow: var(--shadow);
}
.card-title {
  font-size: 15px;
  font-weight: 800;
  color: var(--primary);
  margin: 0 0 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 12px;
}
.kpi-box {
  background: var(--surface-alt);
  border: 1px solid var(--border);
  border-radius: 11px;
  padding: 10px 12px;
}
.kpi-label { font-size: 11px; font-weight: 700; color: var(--text-muted); text-transform: uppercase; }
.kpi-value { font-size: 18px; font-weight: 800; color: var(--primary); margin-top: 2px; font-variant-numeric: tabular-nums; }
.kpi-sub { font-size: 11.5px; color: var(--text-muted); margin-top: 2px; }

.studio-split {
  display: grid;
  grid-template-columns: 1fr;
  gap: 14px;
  align-items: start;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr;
  gap: 10px;
}

label.field {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
  font-weight: 700;
  color: var(--text-muted);
}
input[type="text"], input[type="number"], select {
  width: 100%;
  min-height: 40px;
  padding: 8px 10px;
  border-radius: 9px;
  border: 1px solid var(--border);
  background: var(--surface-alt);
  color: var(--text);
  font-size: 13.5px;
  font-weight: 600;
}
input[type="range"] { width: 100%; accent-color: var(--primary); }

.chip-row { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 6px; }
.chip {
  border: 1px solid var(--border);
  background: var(--surface-alt);
  color: var(--text);
  padding: 7px 11px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  min-height: 36px;
}
.chip.active {
  background: var(--royal-gold-soft);
  border-color: var(--royal-gold);
  color: var(--primary);
  font-weight: 800;
}

.btn {
  border: 1px solid var(--primary);
  background: var(--primary);
  color: #fff;
  border-radius: 10px;
  padding: 9px 14px;
  font-size: 13px;
  font-weight: 700;
  cursor: pointer;
  min-height: 42px;
}
.btn-outline {
  border: 1px solid var(--border);
  background: var(--surface-alt);
  color: var(--text);
}

.badge {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 700;
}
.badge-pass { background: var(--pass-bg); color: var(--pass); }
.badge-warn { background: var(--warn-bg); color: var(--warn); }
.badge-alert { background: var(--alert-bg); color: var(--alert); }

.alert-box {
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 12px;
  border: 1.5px solid var(--warn);
  background: var(--warn-bg);
}
.alert-box.danger {
  border-color: var(--alert);
  background: var(--alert-bg);
}
.alert-box h4 { margin: 0 0 6px; font-size: 14px; }
.alert-box ul { margin: 6px 0; padding-left: 18px; font-size: 12.5px; }

.table-wrap { overflow-x: auto; }
table.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 12.5px;
}
table.data-table th {
  background: var(--primary);
  color: #fff;
  text-align: left;
  padding: 8px 10px;
  font-weight: 700;
  white-space: nowrap;
}
table.data-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--border);
  vertical-align: top;
}
table.data-table tr.row-highlight td {
  background: var(--royal-gold-soft);
  font-weight: 700;
}

.kv-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 0;
  border-bottom: 1px dashed var(--border);
  font-size: 12.5px;
}
.kv-row:last-child { border-bottom: none; }
.kv-k { color: var(--text-muted); font-weight: 600; }
.kv-v { font-weight: 700; text-align: right; }

.svg-schematic {
  width: 100%;
  height: auto;
  border-radius: 12px;
  border: 1px solid var(--border);
  background: #0d162c;
}

.tab-panel { display: none; }
.tab-panel.active { display: block; }

/* Automatic Responsive Breakpoints: Computer (>= 900px) vs Mobile (< 900px) */
@media (min-width: 900px) {
  body:not(.force-mobile) .side-rail { display: flex; }
  body:not(.force-mobile) .bottom-nav { display: none; }
  body:not(.force-mobile) .main-content { padding: 20px 24px 32px; }
  body:not(.force-mobile) .kpi-grid { grid-template-columns: repeat(4, minmax(0, 1fr)); }
  body:not(.force-mobile) .form-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  body:not(.force-mobile) .studio-split { grid-template-columns: 1.05fr 0.95fr; }
}

/* Explicit User Override Modes */
body.force-desktop .side-rail { display: flex !important; }
body.force-desktop .bottom-nav { display: none !important; }
body.force-desktop .main-content { padding: 20px 24px 32px !important; }
body.force-desktop .kpi-grid { grid-template-columns: repeat(4, minmax(0, 1fr)) !important; }
body.force-desktop .form-grid { grid-template-columns: repeat(2, minmax(0, 1fr)) !important; }
body.force-desktop .studio-split { grid-template-columns: 1.05fr 0.95fr !important; }

body.force-mobile .app-shell {
  max-width: 430px;
  margin: 0 auto;
  border-left: 1px solid var(--border);
  border-right: 1px solid var(--border);
  background: var(--bg);
}
body.force-mobile .side-rail { display: none !important; }
body.force-mobile .bottom-nav { display: flex !important; max-width: 430px; left: 50%; transform: translateX(-50%); }
body.force-mobile .main-content { padding: 14px 12px 84px !important; }
body.force-mobile .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)) !important; }
body.force-mobile .form-grid { grid-template-columns: 1fr !important; }
body.force-mobile .studio-split { grid-template-columns: 1fr !important; }

@media print {
  .topbar, .side-rail, .bottom-nav, .no-print { display: none !important; }
  .main-content { padding: 0 !important; max-width: 100% !important; }
  .tab-panel { display: block !important; }
  #tab-codex, #tab-about { display: none !important; }
  .card { box-shadow: none !important; break-inside: avoid; }
}
""".trimIndent()
}
