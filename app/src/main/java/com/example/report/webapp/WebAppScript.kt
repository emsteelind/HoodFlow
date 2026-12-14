package com.example.report.webapp

object WebAppScript {

    fun buildJs(): String = """
(function() {
  const DATA = JSON.parse(document.getElementById('hoodflow-bootstrap').textContent);
  const state = {
    tab: 'project',
    viewportMode: 'auto', // 'auto' | 'desktop' | 'mobile'
    showComparison: false,
    codexQuery: '',
    codexFilter: 'ALL',
    printMode: 'DETAILED',
    themeSkin: DATA.themeSkin || 'ROYAL_NAVY_GOLD',
    input: JSON.parse(JSON.stringify(DATA.input))
  };

  function fmt0(n) { return Math.round(n || 0).toLocaleString('en-US'); }
  function fmt1(n) { return (Number(n) || 0).toFixed(1); }
  function fmt2(n) { return (Number(n) || 0).toFixed(2); }
  function esc(s) {
    return String(s == null ? '' : s)
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
  }

  function applyTheme(skin) {
    state.themeSkin = skin;
    document.body.className = document.body.className.replace(/\bskin-\S+/g, '').trim();
    document.body.classList.add('skin-' + skin);
    applyViewportClass();
  }

  function effectiveViewportLabel() {
    if (state.viewportMode === 'desktop') return 'Computer View (Locked)';
    if (state.viewportMode === 'mobile') return 'Mobile View (Locked)';
    return window.innerWidth >= 900 ? 'Auto: Computer (' + window.innerWidth + 'px)' : 'Auto: Mobile (' + window.innerWidth + 'px)';
  }

  function applyViewportClass() {
    document.body.classList.remove('force-desktop', 'force-mobile');
    if (state.viewportMode === 'desktop') document.body.classList.add('force-desktop');
    if (state.viewportMode === 'mobile') document.body.classList.add('force-mobile');
    document.querySelectorAll('[data-vp-mode]').forEach(function(btn) {
      btn.classList.toggle('active', btn.getAttribute('data-vp-mode') === state.viewportMode);
    });
    const lbl = document.getElementById('vp-status-label');
    if (lbl) lbl.textContent = effectiveViewportLabel();
  }

  window.setViewportMode = function(mode) {
    state.viewportMode = mode;
    applyViewportClass();
  };

  function isWallHood(type) {
    return ['WALL_CANOPY','BACKSHELF','EYEBROW','CONDENSATE_HOOD','TYPE_II_HEAT_EXHAUST','WATER_MIST_WASH_HOOD','ADVANCED_FILTRATION_HOOD','VENTLESS_RECIRCULATING'].indexOf(type) >= 0;
  }

  function getCountry() {
    return DATA.countries.find(c => c.id === state.input.selectedCountry) || DATA.countries[0];
  }

  function getHoodMeta(id) {
    return DATA.hoodTypes.find(h => h.id === (id || state.input.hoodType)) || DATA.hoodTypes[0];
  }

  function getDuty(id) {
    return DATA.duties.find(d => d.id === (id || state.input.duty)) || DATA.duties[1];
  }

  function getFuel(id) {
    return DATA.fuels.find(f => f.id === (id || state.input.fuelType)) || DATA.fuels[1];
  }

  function getTreatment(id) {
    return DATA.treatments.find(t => t.id === (id || state.input.treatmentOption)) || DATA.treatments[0];
  }

  function computeCalculation() {
    const inp = state.input;
    const apps = inp.useApplianceSchedule && inp.appliances.length ? inp.appliances : [];
    const totalKw = apps.length
      ? Math.max(1, apps.reduce((s, a) => s + a.powerKw * (a.quantity || 1), 0))
      : Math.max(1, Number(inp.manualTotalKw) || 40);

    const hasSolidFuel = inp.fuelType === 'SOLID_FUEL' || apps.some(a => a.fuelType === 'SOLID_FUEL' || a.duty === 'EXTRA_HEAVY');
    const hasGas = inp.fuelType === 'GAS' || apps.some(a => a.fuelType === 'GAS');
    const maxCoeff = apps.length ? Math.max(...apps.map(a => a.airflowCoefficient || 1.0)) : 1.0;

    let equipLenMm = apps.length ? Math.max(400, apps.reduce((s, a) => s + a.lengthMm * (a.quantity || 1), 0)) : Math.max(800, inp.hoodLengthM * 1000 - 2 * inp.overhangM * 1000);
    let maxEquipDepMm = apps.length ? Math.max(400, Math.max(...apps.map(a => a.depthMm))) : Math.max(500, inp.hoodDepthM * 1000 - inp.overhangM * 1000);

    const recOverhangMm = hasSolidFuel ? 300 : (inp.duty === 'HEAVY' || apps.some(a => a.duty === 'HEAVY')) ? 250 : (apps.some(a => a.isSteamOrVapourOnly) ? 200 : 150);
    const ohM = inp.autoSizeHoodFromEquipment ? recOverhangMm / 1000 : inp.overhangM;

    let L = inp.hoodLengthM;
    let W = inp.hoodDepthM;
    if (inp.autoSizeHoodFromEquipment) {
      L = inp.hoodType === 'DOUBLE_ISLAND' ? Math.max(1.0, equipLenMm / 2000) + 2 * ohM : equipLenMm / 1000 + 2 * ohM;
      if (inp.hoodType === 'VENTILATED_CEILING') L = equipLenMm / 1000 + 2 * Math.max(0.30, ohM);
      if (inp.hoodType === 'ISLAND_SINGLE' || inp.hoodType === 'PASSOVER') W = maxEquipDepMm / 1000 + 2 * ohM;
      else if (inp.hoodType === 'OUTDOOR_PATIO') W = maxEquipDepMm / 1000 + 2 * Math.max(0.25, ohM);
      else if (inp.hoodType === 'DOUBLE_ISLAND') W = (maxEquipDepMm * 2) / 1000 + 2 * ohM;
      else if (inp.hoodType === 'BACKSHELF') W = Math.max(0.55, (maxEquipDepMm / 1000) * 0.85);
      else if (inp.hoodType === 'EYEBROW') W = Math.max(0.45, (maxEquipDepMm / 1000) * 0.55);
      else if (inp.hoodType === 'VENTILATED_CEILING') W = maxEquipDepMm / 1000 + 2 * Math.max(0.30, ohM);
      else W = maxEquipDepMm / 1000 + ohM;
    }
    L = Math.max(0.8, L);
    W = Math.max(0.45, W);

    const H = Math.max(0.45, inp.clearanceHeightM);
    const hoodMeta = getHoodMeta(inp.hoodType);
    const duty = getDuty(inp.duty);
    const fuel = getFuel(inp.fuelType);
    const country = getCountry();
    const tr = getTreatment(inp.treatmentOption);
    const sim = Math.min(1.0, Math.max(0.35, inp.simultaneityFactor || 0.75));
    const Qc = totalKw * duty.convShare * fuel.dwBoost * sim;

    let openPerim = 2 * W + L;
    if (inp.hoodType === 'ISLAND_SINGLE' || inp.hoodType === 'DOUBLE_ISLAND' || inp.hoodType === 'VENTILATED_CEILING' || inp.hoodType === 'OUTDOOR_PATIO') openPerim = 2 * (L + W);
    else if (inp.hoodType === 'PASSOVER') openPerim = 2 * L;
    else if (inp.hoodType === 'EYEBROW') openPerim = L + W;

    const appDepth = (inp.hoodType === 'ISLAND_SINGLE' || inp.hoodType === 'DOUBLE_ISLAND') ? Math.max(0.6, W - 0.3) : Math.max(0.5, W - 0.15);
    const dh = (2 * L * appDepth) / (L + appDepth);
    const plumeBase = 180 * Math.pow(Math.max(1, Qc), 1/3) * Math.pow(H + 1.7 * dh, 5/3);

    const qDw172 = Math.max(plumeBase * hoodMeta.dw172Factor, duty.dwFace * L * W * 3600) * maxCoeff;
    const astmLinear = ({ LIGHT: 200, MEDIUM: 250, HEAVY: 350, EXTRA_HEAVY: 450 }[inp.duty] || 250)
      * (inp.hoodType === 'ISLAND_SINGLE' || inp.hoodType === 'DOUBLE_ISLAND' ? 1.25 : (inp.hoodType === 'BACKSHELF' || inp.hoodType === 'EYEBROW' ? 0.85 : 1.0));
    const qAstm = (L / 0.3048) * astmLinear * (H > 1.22 ? 1 + (H - 1.22) * 0.25 : 1) * 1.69901 * Math.max(1.0, maxCoeff * 0.95);
    const qVdi = Math.max(180 * Math.pow(Math.max(1, totalKw * 0.35 * sim), 1/3) * Math.pow(H + 1.7 * dh, 5/3) * hoodMeta.vdiFactor * fuel.vdiFactor, duty.vdiFace * L * W * 3600) * maxCoeff;
    const qSs53 = Math.max(duty.ssFace * L * W * 3600, 0.25 * openPerim * H * 3600) * hoodMeta.ss53Factor * maxCoeff;
    const qNfpa = Math.max(duty.nfpaVel * openPerim * H * 3600, 0.254 * L * W * 3600) * Math.max(1.0, maxCoeff * 0.95);

    const stdMap = {
      DW172: { name: 'DW/172 (2018)', flow: qDw172 },
      ASTM: { name: 'ASTM F1704', flow: qAstm },
      VDI_2052: { name: 'VDI 2052 / EN 16282', flow: qVdi },
      SS_53: { name: 'SS 553 / SS 53', flow: qSs53 },
      NFPA_96: { name: 'NFPA 96 (2024)', flow: qNfpa }
    };

    const primary = stdMap[inp.selectedStandard] || stdMap.DW172;
    const countryStd = stdMap[country.standard] || stdMap.DW172;
    const ductArea = inp.ductShape === 'CIRCULAR'
      ? Math.PI * Math.pow((inp.ductDiameterMm || 500) / 2000, 2)
      : ((inp.ductWidthMm || 600) / 1000) * ((inp.ductHeightMm || 400) / 1000);
    const ductVel = (primary.flow / 3600) / Math.max(0.02, ductArea);
    const faceVel = (primary.flow / 3600) / Math.max(0.2, L * W);
    const capVel = (primary.flow / 3600) / Math.max(0.2, openPerim * H);
    const muaRatio = inp.makeUpAirRatio || country.muaRatio || 0.85;
    const muaM3h = primary.flow * muaRatio;
    const hoodDpPa = inp.hoodType === 'VENTLESS_RECIRCULATING' ? Math.max(tr.dp, 650)
      : (inp.hoodType === 'CONDENSATE_HOOD' || inp.hoodType === 'TYPE_II_HEAT_EXHAUST') ? 85 : tr.dp;
    const dcvTurndown = inp.dcvEnabled ? (inp.dcvIdleTurndownRatio || 0.5) : 1.0;
    const idleFlow = primary.flow * dcvTurndown;
    const spigotCount = Math.max(1, Math.min(4, Math.ceil(L / 2.2)));
    const flowPerSpigot = primary.flow / spigotCount;
    const targetSpigotVel = 8.0;
    const stdDias = [150, 200, 250, 300, 315, 355, 400, 450, 500, 560, 630, 710, 800, 900];
    const reqDiaMm = Math.sqrt((4 * (flowPerSpigot / 3600)) / (Math.PI * targetSpigotVel)) * 1000;
    const spigotDiaMm = stdDias.find(d => d >= reqDiaMm) || 900;

    return {
      L, W, H, totalKw, maxCoeff, equipLenMm, maxEquipDepMm, recOverhangMm, openPerim,
      hasGas, hasSolidFuel, hoodMeta, country, stdMap, primary, countryStd,
      ductArea, ductVel, faceVel, capVel, muaRatio, muaM3h, hoodDpPa,
      idleFlow, spigotCount, spigotDiaMm,
      botAfflM: 0.90 + H,
      topAfflM: 0.90 + H + (inp.hoodBodyHeightMm || 550) / 1000,
      rcpAfflM: inp.rcpCeilingHeightM || 2.70
    };
  }

  function renderSchematicSvg(c) {
    const isWall = isWallHood(state.input.hoodType);
    const isVentless = state.input.hoodType === 'VENTLESS_RECIRCULATING';
    const isEyebrow = state.input.hoodType === 'EYEBROW';
    const isVentCeil = state.input.hoodType === 'VENTILATED_CEILING';
    const isTypeII = state.input.hoodType === 'CONDENSATE_HOOD' || state.input.hoodType === 'TYPE_II_HEAT_EXHAUST';
    const slabH = Math.max(3.3, c.topAfflM + 0.45, c.rcpAfflM + 0.35);
    const floorY = 232, slabY = 26;
    const py = m => (floorY - (m / slabH) * (floorY - slabY)).toFixed(1);
    const hobY = py(0.90), botY = py(c.botAfflM), topY = py(c.topAfflM), rcpY = py(c.rcpAfflM);
    const hoodX = isWall ? 54 : 112;
    const hoodW = isVentCeil ? 185 : (isEyebrow ? 104 : 148);
    const hoodR = hoodX + hoodW;
    const rcpSkirt = Number(topY) > Number(rcpY) + 2;

    return `
<svg class="svg-schematic" viewBox="0 0 640 270" xmlns="http://www.w3.org/2000/svg">
  <rect x="0" y="0" width="640" height="270" fill="#0d162c"/>
  <text x="16" y="18" fill="#d4a84e" font-size="11" font-weight="700">ELEVATION &amp; INSTALLATION (@@{esc(c.hoodMeta.shortLabel)})</text>
  <text x="355" y="18" fill="#d4a84e" font-size="11" font-weight="700">RCP CEILING PLAN VIEW</text>
  <line x1="336" y1="10" x2="336" y2="255" stroke="#2c3e66" stroke-width="1"/>
  <!-- Slab & FFL -->
  <line x1="16" y1="@@{slabY}" x2="322" y2="@@{slabY}" stroke="#94a3b8" stroke-width="2"/>
  <text x="235" y="@@{slabY - 5}" fill="#94a3b8" font-size="9">SLAB @@{fmt2(slabH)}m</text>
  <line x1="16" y1="@@{floorY}" x2="322" y2="@@{floorY}" stroke="#cbd5e1" stroke-width="2"/>
  <text x="16" y="@@{floorY + 13}" fill="#cbd5e1" font-size="9">0.00 FFL</text>
  @@{isWall ? `<line x1="50" y1="@@{slabY}" x2="50" y2="@@{floorY}" stroke="#d4a84e" stroke-width="3"/>` : ''}
  <!-- RCP dashed line -->
  <line x1="@@{isWall ? 50 : 16}" y1="@@{rcpY}" x2="322" y2="@@{rcpY}" stroke="#38bdf8" stroke-width="1.4" stroke-dasharray="5,4"/>
  <text x="232" y="@@{Number(rcpY) - 4}" fill="#38bdf8" font-size="9">RCP @@{fmt2(c.rcpAfflM)}m</text>
  @@{rcpSkirt ? `<rect x="@@{hoodX}" y="@@{rcpY}" width="@@{hoodW}" height="@@{(Number(topY) - Number(rcpY)).toFixed(1)}" fill="rgba(56,189,248,0.16)" stroke="#38bdf8" stroke-dasharray="3,2"/>` : ''}
  <!-- Drop rods -->
  @@{!isWall ? `<line x1="@@{hoodX + 10}" y1="@@{slabY}" x2="@@{hoodX + 10}" y2="@@{topY}" stroke="#94a3b8" stroke-width="1.3"/>` : ''}
  <line x1="@@{hoodR - 10}" y1="@@{slabY}" x2="@@{hoodR - 10}" y2="@@{topY}" stroke="#94a3b8" stroke-width="1.3"/>
  <!-- Riser or Ventless Grille -->
  @@{isVentless
    ? `<rect x="@@{hoodX + hoodW * 0.18}" y="@@{Number(topY) - 13}" width="@@{hoodW * 0.64}" height="13" fill="#23375d" stroke="#d4a84e" stroke-width="1.4"/>
       <text x="@@{hoodX + hoodW * 0.21}" y="@@{Number(topY) - 17}" fill="#fbbf24" font-size="9" font-weight="700">RECIRC GRILLE + UL300</text>`
    : `<rect x="@@{hoodX + hoodW * 0.38}" y="@@{slabY}" width="26" height="@@{(Number(topY) - slabY).toFixed(1)}" fill="#1e3a5f" stroke="@@{isTypeII ? '#38bdf8' : '#d4a84e'}" stroke-width="1.4"/>`}
  <!-- Canopy Profile -->
  @@{isVentCeil
    ? `<rect x="@@{hoodX}" y="@@{topY}" width="@@{hoodW}" height="@@{(Number(botY) - Number(topY)).toFixed(1)}" fill="#264073" stroke="#e2e8f0" stroke-width="1.6"/>`
    : `<polygon points="@@{hoodX},@@{botY} @@{hoodR},@@{botY} @@{hoodR - (isEyebrow ? 18 : 10)},@@{topY} @@{hoodX + (isWall ? 0 : 10)},@@{topY}" fill="#264073" stroke="#e2e8f0" stroke-width="1.6"/>`}
  <!-- Equipment -->
  <rect x="@@{hoodX + 6}" y="@@{hobY}" width="@@{hoodW - 18}" height="@@{(floorY - Number(hobY)).toFixed(1)}" fill="#334155" stroke="#d4a84e" stroke-width="1.5"/>
  <text x="@@{hoodX + 14}" y="@@{(Number(hobY) + 22)}" fill="#f8fafc" font-size="10" font-weight="700">@@{fmt1(c.totalKw)} kW Load</text>
  <!-- Dimension Callouts -->
  <line x1="@@{hoodR + 8}" y1="@@{botY}" x2="@@{hoodR + 8}" y2="@@{hobY}" stroke="#d4a84e" stroke-width="1.5"/>
  <text x="@@{hoodR + 13}" y="@@{((Number(botY) + Number(hobY)) / 2 + 3).toFixed(1)}" fill="#d4a84e" font-size="9.5" font-weight="700">H = @@{fmt2(c.H)}m</text>
  <text x="@@{hoodR + 13}" y="@@{Number(botY) + 4}" fill="#e2e8f0" font-size="9">Bot @@{fmt2(c.botAfflM)}m AFFL</text>
  <text x="16" y="258" fill="#d4a84e" font-size="10" font-weight="700">Hood: @@{fmt2(c.L)}m × @@{fmt2(c.W)}m × @@{state.input.hoodBodyHeightMm}mm  |  Spigots: @@{isVentless ? 'Ventless (No Riser)' : c.spigotCount + '×Ø' + c.spigotDiaMm + 'mm'}</text>

  <!-- Right Plan View -->
  <rect x="355" y="32" width="265" height="190" fill="#132142" stroke="#475569" stroke-width="1.2" rx="6"/>
  <rect x="384" y="64" width="206" height="126" fill="rgba(56,189,248,0.14)" stroke="#38bdf8" stroke-dasharray="5,3"/>
  <rect x="394" y="74" width="186" height="106" fill="rgba(38,64,115,0.85)" stroke="#e2e8f0" stroke-width="1.5"/>
  <rect x="412" y="92" width="150" height="70" fill="rgba(212,168,78,0.2)" stroke="#d4a84e" stroke-width="1.5"/>
  <circle cx="487" cy="127" r="10" fill="@@{isVentless ? '#fbbf24' : '#38bdf8'}" opacity="0.85"/>
  <text x="394" y="212" fill="#cbd5e1" font-size="9.5">Equip @@{fmt0(c.equipLenMm)}×@@{fmt0(c.maxEquipDepMm)}mm inside @@{fmt0(c.L*1000)}×@@{fmt0(c.W*1000)}mm Canopy</text>
</svg>`;
  }

  function renderVentlessCard(c) {
    if (state.input.hoodType !== 'VENTLESS_RECIRCULATING') return '';
    const danger = c.hasSolidFuel || c.hasGas;
    return `
<div class="alert-box @@{danger ? 'danger' : ''}">
  <h4>@@{c.hasSolidFuel
    ? 'PROHIBITED: Solid Fuel Assigned to Ventless (Recirculating) Hood!'
    : c.hasGas
      ? 'CRITICAL GAS WARNING: Gas Equipment Must NOT Be Used on Ventless Recirculating Hood!'
      : 'Ventless (Recirculating) Hood — Mandatory Inbuilt UL 300 Suppression & Electric-Only Rules'}</h4>
  <p style="margin:4px 0;font-size:12.5px"><strong>Mandatory Inbuilt Fire Suppression:</strong> Ventless hoods MUST have a factory-integrated UL 300 / UL 300A wet-chemical fire suppression system protecting the plenum, upstream of HEPA/carbon cartridges, and cooking appliances (interlocked to shut power off instantly).</p>
  <p style="margin:4px 0;font-size:12.5px"><strong>Why Gas Cooking Must NOT Be Used:</strong> HEPA, baffle, and activated carbon filters cannot remove toxic Carbon Monoxide (CO), Nitrogen Dioxide (NO₂), CO₂, or unburned LPG/methane. Hot 200–400 °C flue gases also desorb captured VOCs and risk igniting grease-loaded carbon beds (prohibited by UL 710B, NFPA 96 §14.4, IMC §507.2 &amp; BS 6173).</p>
  <strong>Precautions ONLY If Client Insists Under Formal AHJ Written Variance:</strong>
  <ul>
    <li>Require signed Authority Having Jurisdiction / Civil Defence variance before procurement.</li>
    <li>Install dedicated outdoor make-up dilution + exhaust purge ≥ 40–60 L/s per kW of gas input.</li>
    <li>Install dual-alarm CO (&lt; 25 ppm) &amp; NO₂ sensors hardwired to solenoid gas shutoff valve.</li>
    <li>Place high-temp flue heat-exchanger / spark arrestor ahead of UL 300 protected filter bay.</li>
  </ul>
</div>`;
  }

  function renderAll() {
    const c = computeCalculation();
    const inp = state.input;
    const isImp = inp.unitSystem === 'IMPERIAL';
    const flowStr = isImp ? fmt0(c.primary.flow / 1.69901) + ' CFM' : fmt0(c.primary.flow) + ' m³/h';
    const ctyFlowStr = isImp ? fmt0(c.countryStd.flow / 1.69901) + ' CFM' : fmt0(c.countryStd.flow) + ' m³/h';
    const muaStr = isImp ? fmt0(c.muaM3h / 1.69901) + ' CFM' : fmt0(c.muaM3h) + ' m³/h';
    const pack = DATA.compliancePacks[inp.facilitySector] || DATA.compliancePacks.COMMERCIAL_KITCHEN;

    // Header Subtext
    const topSub = document.getElementById('topbar-sub');
    if (topSub) topSub.textContent = c.country.code + ' • ' + c.primary.name + ' • ' + (isImp ? 'IMPERIAL' : 'METRIC');

    // Sync active tabs
    document.querySelectorAll('[data-tab]').forEach(el => {
      el.classList.toggle('active', el.getAttribute('data-tab') === state.tab);
    });
    document.querySelectorAll('.tab-panel').forEach(el => {
      el.classList.toggle('active', el.id === 'tab-' + state.tab);
    });

    // PROJECT TAB
    document.getElementById('tab-project').innerHTML = `
      <div class="hero-banner">
        <div class="hero-tag">@@{esc(pack.title)}</div>
        <div class="hero-title">@@{esc(inp.projectName || 'Commercial Kitchen Project')}</div>
        <div class="hero-sub">Client: @@{esc(inp.clientName || 'Not Specified')} • @@{esc(c.country.name)} (@@{esc(c.country.code)}) • @@{DATA.multiKitchen.kitchenCount} Kitchen(s) / @@{DATA.multiKitchen.totalHoodCount} Hood(s)</div>
      </div>

      <div class="kpi-grid">
        <div class="kpi-box"><div class="kpi-label">Design Extract Flow</div><div class="kpi-value">@@{flowStr}</div><div class="kpi-sub">@@{esc(c.primary.name)}</div></div>
        <div class="kpi-box"><div class="kpi-label">@@{esc(c.country.code)} Country Check</div><div class="kpi-value">@@{ctyFlowStr}</div><div class="kpi-sub">@@{fmt2(c.faceVel)} m/s Face Vel</div></div>
        <div class="kpi-box"><div class="kpi-label">Supply / Make-Up Air</div><div class="kpi-value">@@{muaStr}</div><div class="kpi-sub">@@{Math.round(c.muaRatio * 100)}% of Extract</div></div>
        <div class="kpi-box"><div class="kpi-label">Hood ΔP / Duct Vel</div><div class="kpi-value">@@{c.hoodDpPa} Pa</div><div class="kpi-sub">@@{fmt2(c.ductVel)} m/s Duct</div></div>
      </div>

      @@{renderVentlessCard(c)}

      <div class="card no-print">
        <div class="card-title">Project Information &amp; Report Actions</div>
        <div class="form-grid">
          <label class="field">Facility Type
            <select id="p-sector">
              <option value="COMMERCIAL_KITCHEN" @@{inp.facilitySector==='COMMERCIAL_KITCHEN'?'selected':''}>Commercial Kitchen (Hotels, QSR, Hospitals)</option>
              <option value="FLIGHT_CATERING" @@{inp.facilitySector==='FLIGHT_CATERING'?'selected':''}>Flight Catering / Bulk Catering Hub</option>
              <option value="MARINE_GALLEY" @@{inp.facilitySector==='MARINE_GALLEY'?'selected':''}>Marine Galley (Yachts, Ships, Offshore Rigs)</option>
            </select>
          </label>
          <label class="field">Project Name <input type="text" id="p-name" value="@@{esc(inp.projectName)}"></label>
          <label class="field">Client Name <input type="text" id="p-client" value="@@{esc(inp.clientName)}"></label>
          <label class="field">Kitchen Design Consultant <input type="text" id="p-consultant" value="@@{esc(inp.consultantName)}"></label>
          <label class="field">Kitchen Equipment Contractor (KEC) <input type="text" id="p-kec" value="@@{esc(inp.equipmentContractorName)}"></label>
          <label class="field">Active Hood Position / Tag <input type="text" id="p-pos" value="@@{esc(inp.hoodPositionNumber)}"></label>
        </div>
        <div class="chip-row" style="margin-top:12px">
          <button class="btn" onclick="window.print()">Print / Save Browser PDF</button>
          <button class="btn btn-outline" id="btn-export-json">Download Project JSON</button>
        </div>
      </div>

      <div class="card">
        <div class="card-title">Entered Equipment Schedule (@@{inp.appliances.length} Units • @@{fmt1(c.totalKw)} kW)</div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>#</th><th>Equipment Name</th><th>Fuel</th><th>Qty</th><th>Size (L×D mm)</th><th>Power</th><th>Coeff</th></tr></thead>
            <tbody>
              @@{inp.appliances.map((a, idx) => `
                <tr>
                  <td>@@{idx + 1}</td>
                  <td>@@{esc(a.name)}<br><small style="color:var(--text-muted)">@@{esc(a.dw172Badge || 'DW/172')}</small></td>
                  <td>@@{esc(a.fuelType)}</td>
                  <td>@@{a.quantity || 1}</td>
                  <td>@@{fmt0(a.lengthMm)} × @@{fmt0(a.depthMm)}</td>
                  <td>@@{fmt1(a.powerKw * (a.quantity || 1))} kW</td>
                  <td>@@{fmt2(a.airflowCoefficient)}×</td>
                </tr>`).join('')}
            </tbody>
          </table>
        </div>
      </div>

      <div class="card">
        <div class="card-title">Hood Dimensions, Elevation &amp; RCP Intersection</div>
        @@{renderSchematicSvg(c)}
      </div>

      <div class="card">
        <div class="card-title">Applicable Codes, Rules, Do's &amp; Don'ts (@@{esc(pack.title)})</div>
        <p style="font-size:12.5px;margin-top:0"><strong>Applicable Spaces:</strong> @@{esc(pack.spaces)}</p>
        <div class="form-grid">
          <div>
            <strong style="color:var(--pass);font-size:12.5px">ENGINEERING DO'S</strong>
            <ul style="font-size:12.5px;padding-left:18px">@@{pack.dos.map(d => `<li>@@{esc(d)}</li>`).join('')}</ul>
          </div>
          <div>
            <strong style="color:var(--alert);font-size:12.5px">ENGINEERING DON'TS</strong>
            <ul style="font-size:12.5px;padding-left:18px">@@{pack.donts.map(d => `<li>@@{esc(d)}</li>`).join('')}</ul>
          </div>
        </div>
      </div>
    `;

    // STUDIO TAB
    document.getElementById('tab-studio').innerHTML = `
      <div class="studio-split">
        <div>
          <div class="card">
            <div class="card-title">Hood, Jurisdiction &amp; Thermal Controls</div>
            <div class="form-grid">
              <label class="field">Country Jurisdiction (37 Codes)
                <select id="s-country">@@{DATA.countries.map(ct => `<option value="@@{ct.id}" @@{ct.id===inp.selectedCountry?'selected':''}>@@{esc(ct.name)} (@@{ct.code})</option>`).join('')}</select>
              </label>
              <label class="field">Primary Calculation Standard
                <select id="s-std">
                  <option value="DW172" @@{inp.selectedStandard==='DW172'?'selected':''}>DW/172 (2018)</option>
                  <option value="ASTM" @@{inp.selectedStandard==='ASTM'?'selected':''}>ASTM F1704 / ASHRAE</option>
                  <option value="VDI_2052" @@{inp.selectedStandard==='VDI_2052'?'selected':''}>VDI 2052 / EN 16282</option>
                  <option value="SS_53" @@{inp.selectedStandard==='SS_53'?'selected':''}>SS 553 / SS 53</option>
                  <option value="NFPA_96" @@{inp.selectedStandard==='NFPA_96'?'selected':''}>NFPA 96 (2024)</option>
                </select>
              </label>
              <label class="field">Hood / Ventilated Ceiling Type (All 13 Types)
                <select id="s-hood">@@{DATA.hoodTypes.map(h => `<option value="@@{h.id}" @@{h.id===inp.hoodType?'selected':''}>@@{esc(h.label)}</option>`).join('')}</select>
              </label>
              <label class="field">Cooking Duty
                <select id="s-duty">@@{DATA.duties.map(d => `<option value="@@{d.id}" @@{d.id===inp.duty?'selected':''}>@@{esc(d.label)}</option>`).join('')}</select>
              </label>
              <label class="field">Operational Fuel
                <select id="s-fuel">@@{DATA.fuels.map(f => `<option value="@@{f.id}" @@{f.id===inp.fuelType?'selected':''}>@@{esc(f.label)}</option>`).join('')}</select>
              </label>
              <label class="field">Plenum Treatment Option
                <select id="s-treat">@@{DATA.treatments.map(t => `<option value="@@{t.id}" @@{t.id===inp.treatmentOption?'selected':''}>@@{esc(t.label)} (@@{t.dp} Pa)</option>`).join('')}</select>
              </label>
              <label class="field">Unit System
                <select id="s-unit">
                  <option value="METRIC" @@{inp.unitSystem==='METRIC'?'selected':''}>Metric (m / mm / m³/h)</option>
                  <option value="IMPERIAL" @@{inp.unitSystem==='IMPERIAL'?'selected':''}>Imperial (ft / in / CFM)</option>
                </select>
              </label>
              <label class="field">Kitchen Layout
                <select id="s-layout">
                  <option value="BACK_OF_HOUSE" @@{inp.kitchenLayout==='BACK_OF_HOUSE'?'selected':''}>Back of House (BOH)</option>
                  <option value="OPEN_KITCHEN" @@{inp.kitchenLayout==='OPEN_KITCHEN'?'selected':''}>Open / Show Kitchen</option>
                </select>
              </label>
              <label class="field">Clearance Height H (@@{fmt2(c.H)} m)
                <input type="range" id="s-clear" min="0.55" max="1.90" step="0.05" value="@@{c.H}">
              </label>
              <label class="field">RCP Ceiling Height (@@{fmt2(c.rcpAfflM)} m AFFL)
                <input type="range" id="s-rcp" min="2.20" max="3.80" step="0.05" value="@@{c.rcpAfflM}">
              </label>
              <label class="field">Make-Up Air Ratio (@@{Math.round(c.muaRatio*100)}%)
                <input type="range" id="s-mua" min="0.60" max="1.05" step="0.05" value="@@{c.muaRatio}">
              </label>
              <label class="field">Simultaneity Factor φ (@@{fmt2(inp.simultaneityFactor)})
                <input type="range" id="s-sim" min="0.40" max="1.00" step="0.05" value="@@{inp.simultaneityFactor}">
              </label>
            </div>
            <div class="chip-row" style="margin-top:10px">
              <button class="chip @@{inp.autoSizeHoodFromEquipment?'active':''}" id="toggle-autosize">@@{inp.autoSizeHoodFromEquipment?'✓ Auto-Size Hood from Equipment':'Manual Hood Size'}</button>
              <button class="chip @@{state.showComparison?'active':''}" id="toggle-compare">@@{state.showComparison?'✓ Showing 5-Std Comparison':'Compare All 5 Standards'}</button>
              <button class="chip @@{inp.dcvEnabled?'active':''}" id="toggle-dcv">@@{inp.dcvEnabled?'✓ DCV Enabled (Idle ' + fmt0(c.idleFlow) + ' m³/h)':'DCV Off'}</button>
            </div>
          </div>

          <div class="card">
            <div class="card-title">Add Equipment from DW/172 &amp; Special Catalogue</div>
            <div style="display:flex;gap:8px;flex-wrap:wrap">
              <select id="add-equip-select" style="flex:1;min-width:220px">
                @@{DATA.catalogue.map((a, idx) => `<option value="@@{idx}">@@{esc(a.name)} (@@{fmt1(a.kw)} kW • @@{a.fuel} • @@{a.coeff}×)</option>`).join('')}
              </select>
              <button class="btn" id="btn-add-equip">+ Add Appliance</button>
            </div>
            <div class="table-wrap" style="margin-top:10px">
              <table class="data-table">
                <thead><tr><th>Appliance</th><th>Fuel</th><th>Qty</th><th>kW</th><th>Remove</th></tr></thead>
                <tbody>
                  @@{inp.appliances.map((a, i) => `
                    <tr>
                      <td>@@{esc(a.name)}</td>
                      <td>
                        <select data-app-fuel="@@{i}">
                          <option value="ELECTRIC" @@{a.fuelType==='ELECTRIC'?'selected':''}>Electric</option>
                          <option value="GAS" @@{a.fuelType==='GAS'?'selected':''}>Gas</option>
                          <option value="SOLID_FUEL" @@{a.fuelType==='SOLID_FUEL'?'selected':''}>Solid Fuel</option>
                        </select>
                      </td>
                      <td><input type="number" min="1" max="20" value="@@{a.quantity||1}" data-app-qty="@@{i}" style="width:62px"></td>
                      <td><input type="number" min="0.5" max="150" step="0.5" value="@@{a.powerKw}" data-app-kw="@@{i}" style="width:76px"></td>
                      <td><button class="btn btn-outline" data-app-del="@@{i}" style="min-height:34px;padding:4px 10px">✕</button></td>
                    </tr>`).join('')}
                </tbody>
              </table>
            </div>
          </div>
        </div>

        <div>
          @@{renderVentlessCard(c)}
          <div class="card">
            <div class="card-title">Live Output &amp; Canopy Geometry</div>
            <div class="kv-row"><span class="kv-k">Primary Extract Flow</span><span class="kv-v">@@{flowStr} (@@{fmt0(c.primary.flow/3.6)} L/s)</span></div>
            <div class="kv-row"><span class="kv-k">Canopy Size (L × W × H)</span><span class="kv-v">@@{fmt2(c.L)}m × @@{fmt2(c.W)}m × @@{inp.hoodBodyHeightMm}mm</span></div>
            <div class="kv-row"><span class="kv-k">Face / Capture / Duct Velocity</span><span class="kv-v">@@{fmt2(c.faceVel)} / @@{fmt2(c.capVel)} / @@{fmt2(c.ductVel)} m/s</span></div>
            <div class="kv-row"><span class="kv-k">Spigot Sizing</span><span class="kv-v">@@{inp.hoodType==='VENTLESS_RECIRCULATING'?'Ventless Self-Contained':c.spigotCount + '× Ø' + c.spigotDiaMm + ' mm'}</span></div>
            <div class="kv-row"><span class="kv-k">Make-Up Supply Air</span><span class="kv-v">@@{muaStr} (@@{Math.round(c.muaRatio*100)}%)</span></div>
            <div class="kv-row"><span class="kv-k">Max Equipment Coefficient</span><span class="kv-v">@@{fmt2(c.maxCoeff)}×</span></div>
            <div style="margin-top:10px">@@{renderSchematicSvg(c)}</div>
          </div>

          @@{state.showComparison ? `
          <div class="card">
            <div class="card-title">5-Standard Comparison Matrix</div>
            <div class="table-wrap">
              <table class="data-table">
                <thead><tr><th>Standard</th><th>m³/h</th><th>CFM</th><th>Face m/s</th></tr></thead>
                <tbody>
                  @@{Object.keys(c.stdMap).map(k => {
                    const row = c.stdMap[k];
                    const hl = k === inp.selectedStandard ? 'row-highlight' : '';
                    return `<tr class="@@{hl}"><td>@@{esc(row.name)}</td><td>@@{fmt0(row.flow)}</td><td>@@{fmt0(row.flow/1.69901)}</td><td>@@{fmt2((row.flow/3600)/(c.L*c.W))}</td></tr>`;
                  }).join('')}
                </tbody>
              </table>
            </div>
          </div>` : ''}
        </div>
      </div>
    `;

    // CODEX TAB
    const cq = state.codexQuery.trim().toLowerCase();
    const hoodsMatched = DATA.hoodTypes.filter(h => !cq || (h.label + h.howItWorks + h.bestFor + h.facilityFit).toLowerCase().includes(cq));
    const countriesMatched = DATA.countries.filter(ct => !cq || (ct.name + ct.code + ct.codes).toLowerCase().includes(cq));
    document.getElementById('tab-codex').innerHTML = `
      <div class="card">
        <div class="card-title">Design Codex — 13 Hood Types, Ventless Safety &amp; 37 Country Codes</div>
        <input type="text" id="codex-search" placeholder="Search hoods, ventless UL 300, countries, NFPA, DW/172..." value="@@{esc(state.codexQuery)}">
        <div class="chip-row">
          <button class="chip @@{state.codexFilter==='ALL'?'active':''}" data-cf="ALL">All</button>
          <button class="chip @@{state.codexFilter==='HOODS'?'active':''}" data-cf="HOODS">13 Hood Types</button>
          <button class="chip @@{state.codexFilter==='VENTLESS'?'active':''}" data-cf="VENTLESS">Ventless &amp; Specialty Rules</button>
          <button class="chip @@{state.codexFilter==='COUNTRIES'?'active':''}" data-cf="COUNTRIES">37 Country Codes</button>
        </div>
      </div>

      @@{(state.codexFilter==='ALL'||state.codexFilter==='HOODS') ? `
      <div class="card">
        <div class="card-title">Complete Commercial Kitchen Ventilation &amp; Hood Catalogue (@@{hoodsMatched.length})</div>
        <div class="form-grid">
          @@{hoodsMatched.map(h => `
            <div class="kpi-box">
              <div style="font-weight:800;color:var(--primary)">@@{esc(h.label)}</div>
              <div style="font-size:11.5px;color:var(--warn);font-weight:700;margin:2px 0">@@{esc(h.ulClass)}</div>
              <div style="font-size:12px;margin:4px 0"><strong>How It Works:</strong> @@{esc(h.howItWorks)}</div>
              <div style="font-size:12px"><strong>Best For:</strong> @@{esc(h.bestFor)} | <strong>Fit:</strong> @@{esc(h.facilityFit)}</div>
              <div style="font-size:11.5px;color:var(--alert);margin-top:4px">@@{esc(h.restrictions)}</div>
            </div>`).join('')}
        </div>
      </div>` : ''}

      @@{(state.codexFilter==='ALL'||state.codexFilter==='VENTLESS') ? `
      <div class="card">
        <div class="card-title">Ventless (Recirculating) Hood &amp; Specialty Canopy Guides</div>
        @@{DATA.ventlessGuides.map(g => `
          <div class="kpi-box" style="margin-bottom:10px">
            <div style="font-weight:800;color:var(--primary)">@@{esc(g.title)}</div>
            <div style="font-size:11.5px;color:var(--warn);font-weight:700">@@{esc(g.badge)}</div>
            <p style="font-size:12px;margin:6px 0">@@{esc(g.summary)}</p>
            <strong style="font-size:12px;color:var(--pass)">PROS:</strong><ul style="font-size:12px;margin:4px 0">@@{g.pros.map(x=>`<li>@@{esc(x)}</li>`).join('')}</ul>
            <strong style="font-size:12px;color:var(--warn)">CONS:</strong><ul style="font-size:12px;margin:4px 0">@@{g.cons.map(x=>`<li>@@{esc(x)}</li>`).join('')}</ul>
            <strong style="font-size:12px;color:var(--pass)">DO'S:</strong><ul style="font-size:12px;margin:4px 0">@@{g.dos.map(x=>`<li>@@{esc(x)}</li>`).join('')}</ul>
            <strong style="font-size:12px;color:var(--alert)">DON'TS:</strong><ul style="font-size:12px;margin:4px 0">@@{g.donts.map(x=>`<li>@@{esc(x)}</li>`).join('')}</ul>
          </div>`).join('')}
      </div>` : ''}

      @@{(state.codexFilter==='ALL'||state.codexFilter==='COUNTRIES') ? `
      <div class="card">
        <div class="card-title">37 Country Jurisdiction Standards (@@{countriesMatched.length})</div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Country</th><th>Region</th><th>Governing Codes</th><th>Min–Max Duct Vel</th><th>MUA %</th></tr></thead>
            <tbody>
              @@{countriesMatched.map(ct => `
                <tr class="@@{ct.id===inp.selectedCountry?'row-highlight':''}">
                  <td><strong>@@{esc(ct.name)}</strong> (@@{ct.code})</td>
                  <td>@@{esc(ct.region)}</td>
                  <td>@@{esc(ct.codes)}</td>
                  <td>@@{fmt1(ct.minVel)}–@@{fmt1(ct.maxVel)} m/s</td>
                  <td>@@{Math.round(ct.muaRatio*100)}%</td>
                </tr>`).join('')}
            </tbody>
          </table>
        </div>
      </div>` : ''}
    `;

    // PCU & BMS TAB
    const mkr = DATA.multiKitchenResult;
    document.getElementById('tab-scope_dcv').innerHTML = `
      <div class="card">
        <div class="card-title">Multi-Kitchen PCU, FAHU &amp; BMS / Fire Code Matrix</div>
        @@{mkr ? `
          <div class="kpi-grid">
            <div class="kpi-box"><div class="kpi-label">Active Kitchen Extract</div><div class="kpi-value">@@{fmt0(mkr.activeKitchenExtractM3h)} m³/h</div><div class="kpi-sub">@@{esc(mkr.activeKitchenName)}</div></div>
            <div class="kpi-box"><div class="kpi-label">Dedicated PCU TSP</div><div class="kpi-value">@@{mkr.dedicatedPcuTspPa} Pa</div><div class="kpi-sub">Multi-stage Ecology Unit</div></div>
            <div class="kpi-box"><div class="kpi-label">Dedicated Kitchen FAHU</div><div class="kpi-value">@@{fmt0(mkr.dedicatedFahuM3h)} m³/h</div><div class="kpi-sub">@@{fmt1(mkr.dedicatedFahuTr)} TR Cooling</div></div>
            <div class="kpi-box"><div class="kpi-label">Shared Building FAHU</div><div class="kpi-value">@@{fmt0(mkr.sharedFahuDiversifiedM3h)} m³/h</div><div class="kpi-sub">@@{fmt1(mkr.sharedFahuTr)} TR Diversified</div></div>
          </div>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>Tag</th><th>Type</th><th>Point Name</th><th>BMS / Fire Sequence</th><th>Code Reference</th></tr></thead>
              <tbody>
                @@{mkr.bmsIo.map(pt => `
                  <tr>
                    <td><strong>@@{esc(pt.tag)}</strong></td>
                    <td>@@{esc(pt.cat)}@@{pt.hardwired ? ' <span class="badge badge-alert">HARDWIRED</span>' : ''}</td>
                    <td>@@{esc(pt.name)}</td>
                    <td>@@{esc(pt.action)}</td>
                    <td>@@{esc(pt.code)}</td>
                  </tr>`).join('')}
              </tbody>
            </table>
          </div>` : '<p>Single-hood active scope configured.</p>'}
      </div>
    `;

    // ABOUT TAB
    document.getElementById('tab-about').innerHTML = `
      <div class="card">
        <div class="card-title">Appearance — Color Themes &amp; Skins</div>
        <div class="chip-row">
          @@{DATA.themes.map(th => `<button class="chip @@{th.id===state.themeSkin?'active':''}" data-theme-id="@@{th.id}">@@{esc(th.label)}</button>`).join('')}
        </div>
      </div>
      <div class="card">
        <div class="card-title">About HoodFlow Self-Contained Web App</div>
        <p style="font-size:13px"><strong>@@{esc(DATA.creatorLabel)}</strong></p>
        <p style="font-size:12.5px;color:var(--text-muted)">This self-contained HTML5 engineering application runs completely offline in any desktop or mobile browser and automatically adapts layout between Desktop/Computer Sidebar Mode (≥ 900px) and Mobile Bottom-Navigation Mode (&lt; 900px).</p>
        <p style="font-size:12px;color:var(--warn)">@@{esc(DATA.disclaimer)}</p>
      </div>
    `;

    bindEvents(c);
  }

  function bindEvents(c) {
    const bind = (id, fn) => { const el = document.getElementById(id); if (el) el.onchange = fn; };
    const bindInput = (id, fn) => { const el = document.getElementById(id); if (el) el.oninput = fn; };

    bind('p-sector', e => { state.input.facilitySector = e.target.value; renderAll(); });
    bindInput('p-name', e => { state.input.projectName = e.target.value; });
    bindInput('p-client', e => { state.input.clientName = e.target.value; });
    bindInput('p-consultant', e => { state.input.consultantName = e.target.value; });
    bindInput('p-kec', e => { state.input.equipmentContractorName = e.target.value; });
    bindInput('p-pos', e => { state.input.hoodPositionNumber = e.target.value; });

    bind('s-country', e => {
      state.input.selectedCountry = e.target.value;
      const cty = getCountry();
      state.input.selectedStandard = cty.standard;
      state.input.makeUpAirRatio = cty.muaRatio;
      renderAll();
    });
    bind('s-std', e => { state.input.selectedStandard = e.target.value; renderAll(); });
    bind('s-hood', e => { state.input.hoodType = e.target.value; renderAll(); });
    bind('s-duty', e => { state.input.duty = e.target.value; renderAll(); });
    bind('s-fuel', e => { state.input.fuelType = e.target.value; renderAll(); });
    bind('s-treat', e => { state.input.treatmentOption = e.target.value; renderAll(); });
    bind('s-unit', e => { state.input.unitSystem = e.target.value; renderAll(); });
    bind('s-layout', e => { state.input.kitchenLayout = e.target.value; renderAll(); });
    bind('s-clear', e => { state.input.clearanceHeightM = Number(e.target.value); renderAll(); });
    bind('s-rcp', e => { state.input.rcpCeilingHeightM = Number(e.target.value); renderAll(); });
    bind('s-mua', e => { state.input.makeUpAirRatio = Number(e.target.value); renderAll(); });
    bind('s-sim', e => { state.input.simultaneityFactor = Number(e.target.value); renderAll(); });

    const autoBtn = document.getElementById('toggle-autosize');
    if (autoBtn) autoBtn.onclick = () => { state.input.autoSizeHoodFromEquipment = !state.input.autoSizeHoodFromEquipment; renderAll(); };
    const cmpBtn = document.getElementById('toggle-compare');
    if (cmpBtn) cmpBtn.onclick = () => { state.showComparison = !state.showComparison; renderAll(); };
    const dcvBtn = document.getElementById('toggle-dcv');
    if (dcvBtn) dcvBtn.onclick = () => { state.input.dcvEnabled = !state.input.dcvEnabled; renderAll(); };

    const addBtn = document.getElementById('btn-add-equip');
    if (addBtn) addBtn.onclick = () => {
      const sel = document.getElementById('add-equip-select');
      const item = DATA.catalogue[Number(sel.value) || 0];
      if (item) {
        state.input.appliances.push({
          id: 'app-' + Date.now(), name: item.name, powerKw: item.kw, lengthMm: item.len, depthMm: item.dep,
          quantity: 1, duty: item.duty, fuelType: item.fuel, airflowCoefficient: item.coeff,
          isSteamOrVapourOnly: item.isSteam, dw172Badge: item.badge
        });
        renderAll();
      }
    };

    document.querySelectorAll('[data-app-fuel]').forEach(el => {
      el.onchange = () => { state.input.appliances[Number(el.getAttribute('data-app-fuel'))].fuelType = el.value; renderAll(); };
    });
    document.querySelectorAll('[data-app-qty]').forEach(el => {
      el.onchange = () => { state.input.appliances[Number(el.getAttribute('data-app-qty'))].quantity = Math.max(1, Number(el.value) || 1); renderAll(); };
    });
    document.querySelectorAll('[data-app-kw]').forEach(el => {
      el.onchange = () => { state.input.appliances[Number(el.getAttribute('data-app-kw'))].powerKw = Math.max(0.5, Number(el.value) || 1); renderAll(); };
    });
    document.querySelectorAll('[data-app-del]').forEach(el => {
      el.onclick = () => { state.input.appliances.splice(Number(el.getAttribute('data-app-del')), 1); renderAll(); };
    });

    const cs = document.getElementById('codex-search');
    if (cs) cs.oninput = e => { state.codexQuery = e.target.value; renderAll(); const n = document.getElementById('codex-search'); if (n) { n.focus(); n.setSelectionRange(n.value.length, n.value.length); } };
    document.querySelectorAll('[data-cf]').forEach(el => { el.onclick = () => { state.codexFilter = el.getAttribute('data-cf'); renderAll(); }; });
    document.querySelectorAll('[data-theme-id]').forEach(el => { el.onclick = () => { applyTheme(el.getAttribute('data-theme-id')); renderAll(); }; });

    const jsonBtn = document.getElementById('btn-export-json');
    if (jsonBtn) jsonBtn.onclick = () => {
      const payload = JSON.stringify({ project: state.input, calculated: c }, null, 2);
      const blob = new Blob([payload], { type: 'application/json' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = (state.input.projectName || 'HoodFlow_Project').replace(/[^A-Za-z0-9_-]/g, '_') + '.json';
      a.click();
    };
  }

  document.querySelectorAll('[data-tab]').forEach(el => {
    el.addEventListener('click', () => { state.tab = el.getAttribute('data-tab'); renderAll(); });
  });
  document.querySelectorAll('[data-vp-mode]').forEach(el => {
    el.addEventListener('click', () => { window.setViewportMode(el.getAttribute('data-vp-mode')); });
  });
  window.addEventListener('resize', applyViewportClass);

  applyTheme(state.themeSkin);
  renderAll();
})();
""".trimIndent().replace("@@{", '$' + "{")
}
