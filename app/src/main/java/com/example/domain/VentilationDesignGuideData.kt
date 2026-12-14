package com.example.domain

/**
 * Comprehensive read-only engineering guide:
 * "Commercial Kitchen Ventilation Design: A Step-by-Step Guide"
 * covering workflow steps, facility playbooks (Hotels, Central Kitchens, Dark/Cloud Kitchens,
 * Marine Galley Kitchens, Flight Catering Centers), Supply Air Diffusers, and Doors / Air Curtains,
 * complete with Pros, Cons, Do's, and Don'ts.
 */

data class DesignStepGuide(
    val stepNumber: Int,
    val title: String,
    val subtitle: String,
    val keyActions: List<String>,
    val dos: List<String>,
    val donts: List<String>
)

data class ProsConsDosDontsItem(
    val title: String,
    val categoryBadge: String,
    val summarySpec: String,
    val pros: List<String>,
    val cons: List<String>,
    val dos: List<String>,
    val donts: List<String>
)

object VentilationDesignGuideData {

    val stepByStepDesignWorkflow: List<DesignStepGuide> = listOf(
        DesignStepGuide(
            stepNumber = 1,
            title = "Step 1: Facility Classification, Menu Audit & Thermal Load Schedule",
            subtitle = "Establish appliance thermal kW/BTU, fuel type, steam intensity, and duty separation",
            keyActions = listOf(
                "Compile a certified kitchen equipment schedule listing connected power (kW / BTU/hr), dimensions (L × D × H), fuel (Electric, Induction, Natural/LPG Gas, or Solid Fuel), and simultaneity factor φ (0.65–1.0).",
                "Segregate equipment into 3 independent exhaust streams: (A) Type I Standard Grease Cooking, (B) Dedicated Solid-Fuel Charcoal/Wood Risers (Water Mist mandatory), and (C) Type II Non-Grease Condensate / High-Pressure Warewashing.",
                "Identify regional heavy-plume appliances early (e.g., high-pressure jet woks, clay/gas tandoors, wood-fired smokers, rotary chain charbroilers, chappathi conveyors, 4-bar trolley/pot washers)."
            ),
            dos = listOf(
                "Group heavy-duty equipment (chargrills, woks, fryers) together at the center/rear of the canopy away from doors and walkways.",
                "Specify induction or electric combi-ovens wherever possible to cut convective sensible heat gain by 35–45% and lower make-up air cooling tonnage.",
                "Maintain a strict mutual exclusion: never place grease cooking appliances beneath a baffle-free Type II Condensate Hood."
            ),
            donts = listOf(
                "Never connect charcoal/wood solid-fuel broilers or smokers into the same plenum or riser as standard gas/electric fryers or ranges (creosote/ember ignition risk per NFPA 96 Ch. 14).",
                "Never size a commercial kitchen solely on flat air-changes-per-hour (ACH) without checking appliance thermal plume and canopy face velocity."
            )
        ),
        DesignStepGuide(
            stepNumber = 2,
            title = "Step 2: Jurisdiction Code Mapping & Outdoor Climate Assessment",
            subtitle = "Lock governing mechanical/fire standards and outdoor dewpoint strategy",
            keyActions = listOf(
                "Select governing authority codes: UK/GCC (DW/172, BS 6173, UAE/QCDD/SBC), North America (IMC Ch. 5, ASHRAE 154/62.1/90.1, NFPA 96), Europe (EN 16282, VDI 2052), Singapore (SS 53/553, SCDF), Australia/NZ (AS 1668.2, NZBC G4), or Marine (SOLAS II-2, USPHS VSP, USCG, EU MED).",
                "Check summer dry-bulb / wet-bulb / dewpoint and winter minimum temperatures before deciding make-up air tempering or FAHU cooling requirements.",
                "Confirm environmental discharge limits for grease particulates, smoke opacity, and cooking odor (especially dense urban podiums, malls, hotels, and flight hubs)."
            ),
            dos = listOf(
                "Verify local Civil Defence / Fire Marshal approval rules on zero internal fire dampers in grease ducts and mandatory F400 (400 °C / 2 hr) rated extract fans.",
                "Use pre-cooled, dehumidified FAHU make-up air (21–24 °C) in tropical (Singapore, SE Asia) and desert-coastal GCC summers to stop hood condensation dripping."
            ),
            donts = listOf(
                "Never rely on raw, untreated outdoor make-up air at 45–50 °C (GCC) or >85% RH (tropical monsoon) or <10 °C (northern winter) at >10–15% of flow—it causes chef heatstroke, condensation droplets, or frozen coils.",
                "Never install fusible-link fire dampers inside land-based commercial grease ducts (explicitly prohibited by IMC §506.3, NFPA 96, and SCDF; dual remote A-60 dampers apply strictly to Marine SOLAS ducts)."
            )
        ),
        DesignStepGuide(
            stepNumber = 3,
            title = "Step 3: Canopy / Ventilated Ceiling Selection & Geometry Sizing",
            subtitle = "Determine overhangs, installation height H, and capture perimeter",
            keyActions = listOf(
                "Select canopy topology: Wall Canopy (1.0×), Back-to-Back Double Island (1.20×), Single Island (1.25–1.30×), Low-Proximity Backshelf (0.90×), Type II Condensate Hood, or Ventilated Ceiling.",
                "Set overhangs per duty: 150 mm (light/medium), 250 mm (heavy chargrill/wok), 300 mm (solid fuel), 200 mm (standard dishwasher), 350 mm (HP pot/tray washer), 400–450 mm (walk-in trolley/cart washer).",
                "For Ventilated Ceilings, fix finished ceiling installation height (typically 2.60–3.30 m AFFL) and compute plume rise H = Ceiling − 0.90 m to capture high-elevation plume expansion."
            ),
            dos = listOf(
                "Extend canopy depth and width so every burner/fry-pot edge stays completely inside the baffle capture projection.",
                "Keep bottom lip of standard canopies at 2.00–2.10 m AFFL (plume height H = 1.10–1.25 m above 0.90 m hob) to minimize required airflow while preserving headroom.",
                "Provide ≥ 450–600 mm deep capture aprons on Condensate Hoods with 4-sided sloped gutters and ≥ 25 mm indirect trench drains."
            ),
            donts = listOf(
                "Never install a low-proximity Backshelf hood over chargrills, wok ranges, or solid-fuel ovens—tall radiant flames and sparks bypass the front edge.",
                "Never specify a Ventilated Ceiling without locking the exact finished ceiling height first; every 0.30 m rise in ceiling height sharply amplifies thermal plume entrainment flow."
            )
        ),
        DesignStepGuide(
            stepNumber = 4,
            title = "Step 4: Exhaust Airflow Calculation, Spigot Count & Duct Velocity Sizing",
            subtitle = "Take the governing maximum of Thermal Plume vs Face Velocity vs Linear Rate",
            keyActions = listOf(
                "Calculate design exhaust volume under DW/172 / VDI 2052 convective plume + hood face capture + national code (ASHRAE/ASTM/SS 53) checks, then apply the maximum governing equipment coefficient.",
                "Size circular or rectangular hood spigots for an optimum collar/neck velocity of 5.5–7.5 m/s (use 2–4 balanced spigots for canopies > 2.4 m long to avoid dead end zones).",
                "Size main grease ductwork for transport velocity 6.0–9.0 m/s (minimum ≥ 2.54 m/s per NFPA 96 to prevent grease settling; keep ≤ 10.5 m/s to limit regenerated noise & static loss)."
            ),
            dos = listOf(
                "Maintain ≤ 1.8 m spacing between spigots on long island/wall canopies and fit opposed-blade balancing dampers or venturi collars.",
                "Weld all horizontal grease ducts liquid-tight (1.5–1.6 mm carbon steel or 1.2–1.5 mm 304/316L stainless) sloped ≥ 2% back toward drains, with bolted grease-tight access doors every ≤ 3.0 m and at every elbow."
            ),
            donts = listOf(
                "Never allow duct velocity to drop below 2.54 m/s (500 fpm) at minimum VFD turndown—liquid grease puddles and becomes an extreme duct-fire fuel load.",
                "Never connect round/rectangular spigots on top of a canopy without leaving ≥ 1.0–1.5× equivalent duct diameter of straight plenum entry before sharp 90° elbows."
            )
        ),
        DesignStepGuide(
            stepNumber = 5,
            title = "Step 5: Make-Up Air (MUA), Diffusers, Doors & Negative Pressure Balance",
            subtitle = "Replace 80–90% of extract gently without disturbing thermal plumes",
            keyActions = listOf(
                "Provide 80–90% mechanical Make-Up Air (MUA), allowing only 10–20% transfer air from adjacent dining/corridors so kitchen remains −5 to −15 Pa negative (or −15 to −25 Pa in Marine / Flight Wash bays).",
                "Deliver MUA at ≤ 0.20–0.25 m/s terminal velocity via low-velocity perforated laminar ceiling plenums or low-level displacement diffusers positioned 1.2–2.0 m clear of canopy openings.",
                "Check all door clearances, pass-through counters, air curtains, and barometric pressure-relief dampers so sudden door openings never reverse kitchen airflow."
            ),
            dos = listOf(
                "Keep room supply temperature between 20–24 °C (tempered ≥ 15 °C in winter; FAHU dehumidified in summer/tropics) with MERV 8 + MERV 13 filtration.",
                "Install self-closing doors with perimeter seals and transfer grilles fitted with balancing dampers between dining and prep/hot zones."
            ),
            donts = listOf(
                "Never discharge high-velocity 4-way ceiling swirl diffusers or wall jet registers toward an open hood face—cross-drafts > 0.35 m/s shear the rising plume and force smoke into the kitchen.",
                "Never let kitchen negative pressure exceed −25 to −30 Pa; doors become hard to open, gas pilot flames lift off, and water traps dry out or suck sewer odors."
            )
        ),
        DesignStepGuide(
            stepNumber = 6,
            title = "Step 6: Hood Treatment Stage & Ecology PCU Selection / Fan Sizing",
            subtitle = "Account for hood ΔP (120–480 Pa), multi-stage PCU losses, and VFD headroom",
            keyActions = listOf(
                "Assign exact hood ΔP: 120 Pa (Baffle only), 200 Pa (UV-C), 400 Pa (Water Mist solid-fuel or Water Wash), or 480 Pa (Combined UV-C / Water Wash / Mist).",
                "Build Ecology Pollution Control Unit (PCU) train: Washable/Disposable Pre-filter (G4) → Bag Filter (F7/F8) → UV-C → Dual-Pass ESP → HEPA (if required) → Activated Carbon (V-Bank Box for low ΔP/compact depth or Cylindrical Canisters for longest dwell time) → Fan + VFD.",
                "Compute Fan External Static Pressure (ESP = Hood ΔP + Ductwork/Silencer/Louvre ΔP) and Total Static Pressure (TSP = ESP + PCU Internal Filter Dirty ΔP) to size motor kW & VFD rating."
            ),
            dos = listOf(
                "Always size fans and VFDs using DIRTY/LOADED filter pressure drops (typically +450 to +750 Pa across PCU stages) rather than clean-filter catalog figures.",
                "Install differential pressure transmitters (magnehelic/BMS transducers) across every pre-filter, bag, ESP, and carbon stage to alert maintenance before airflow collapses."
            ),
            donts = listOf(
                "Never expose Electrostatic Precipitator (ESP) collector cells or Carbon beds directly to saturated steam plumes or >65 °C exhaust without pre-cooling, UV-C/demister, and grease pre-filtration (arcing & carbon blinding risk).",
                "Never locate an Ecology PCU without ≥ 900–1,200 mm clear side-access pull space for ESP cells, bag filters, and heavy carbon canisters."
            )
        ),
        DesignStepGuide(
            stepNumber = 7,
            title = "Step 7: Fire Suppression, Gas/Electric Interlocks & DCV Controls",
            subtitle = "Fail-safe UL 300 / BS 6173 interlocks and energy-saving VFD turndown",
            keyActions = listOf(
                "Install UL 300 / EN 16282 wet-chemical or fixed Water Mist suppression covering hood plenum, behind filters, duct collar, and each fryer/range/griddle hazard.",
                "Interlock exhaust + supply fan airflow proving switches (BS 6173 / NFPA 96) with main gas solenoid valve and electric shunt-trip breaker.",
                "Integrate Demand Control Ventilation (DCV — infrared appliance/plume temperature + optical smoke sensors) driving VFD speed down to 45–60% during idle prep periods."
            ),
            dos = listOf(
                "Configure UL 300 fire-trip sequence so gas & appliance power trip OFF instantly while the exhaust fan keeps running (per NFPA 96) to clear smoke, UNLESS local marine/SOLAS rules mandate fan stop + A-60 damper closure.",
                "Provide manual emergency break-glass gas/power shutoff and fire-suppression pull station along the path of egress 3.0–6.0 m from the hood."
            ),
            donts = listOf(
                "Never allow kitchen staff to override gas proving interlocks or wedge fire-suppression pull pins; verify fail-closed solenoid operation during commissioning.",
                "Never place UV-C lamps without door-microswitch and airflow interlocks—UV-C must power down instantaneously if any filter is pulled or extract stops."
            )
        ),
        DesignStepGuide(
            stepNumber = 8,
            title = "Step 8: Testing, Balancing, Commissioning (TAB) & Hygiene Maintenance",
            subtitle = "Verify zero plume spillage, pressure cascade, noise NC, and cleaning access",
            keyActions = listOf(
                "Perform calibrated duct pitot-tube / hot-wire traverse confirming design exhaust and make-up flows within ±5–10% across every hood spigot.",
                "Run full-load thermal smoke-candle / theatrical fog capture test with all adjacent kitchen doors cycling and HVAC supply active.",
                "Hand over as-built O&M manual defining filter wash schedules (daily/weekly baffles, monthly ESP cells, 6–12 mo carbon) and TR/19 / NFPA 96 duct cleaning intervals."
            ),
            dos = listOf(
                "Record clean vs dirty static pressure baselines on the PCU commissioning sheet and verify acoustic levels in open dining rooms (≤ NC-40).",
                "Test automatic Water Wash / Water Mist spray nozzles, solenoid drain traps, and UV-C hour meters under witness."
            ),
            donts = listOf(
                "Never sign off commissioning with smoke curling out of the front canopy lip or doors slamming/whistling from over-pressurization."
            )
        )
    )

    val facilityPlaybooks: List<ProsConsDosDontsItem> = listOf(
        ProsConsDosDontsItem(
            title = "Hotels, Resorts & Fine-Dining Show Kitchens",
            categoryBadge = "Hospitality • Open & BOH",
            summarySpec = "All-day dining buffets, open live-cooking theatres, banquet finishing kitchens & specialty ethnic outlets • Target -5 to -10 Pa vs dining, ≤ NC-38/42 noise, zero odor discharge",
            pros = listOf(
                "Open show kitchens boost guest theatre when fitted with slim-profile canopies or seamless ventilated ceilings.",
                "Centralized multi-zone FAHU + DCV slashes 24-hour hotel energy waste between breakfast, lunch, and banquet peaks.",
                "Full Ecology PCUs (ESP + UV-C + Carbon) permit podium/façade discharge without odor complaints in guest rooms."
            ),
            cons = listOf(
                "Open live-cooking stations are acutely sensitive to dining room HVAC swirl diffusers and entrance lobby drafts.",
                "Long vertical risers through 10–40 story hotel cores require expensive 2-hr fire-rated shafts and vibration isolators.",
                "Specialty restaurants (charcoal robata, tandoor, wok) demand separate risers from standard banquet hoods."
            ),
            dos = listOf(
                "Install acoustic attenuators/silencers (packless/cleanable hygienic type) and low-tip-speed backward-curved fans to protect guest rooms from 63–250 Hz rumble.",
                "Provide dedicated laminar air curtains or displacement MUA strips framing open show counters so chef heat stays inside the island footprint.",
                "Size solid-fuel specialty outlets (wood pizza, yakitori, tandoor) with Water Mist canopies and dedicated welded black-iron risers."
            ),
            donts = listOf(
                "Never discharge hotel kitchen exhaust near outdoor pool decks, guest balconies, or fresh-air AHU intakes.",
                "Never allow dining room supply diffusers within 1.5–2.0 m of an open show canopy lip—warm grease odor will immediately drift over buffet tables."
            )
        ),
        ProsConsDosDontsItem(
            title = "Central Production Kitchens & Commissaries",
            categoryBadge = "Industrial Bulk • Cook-Chill",
            summarySpec = "High-output kettles, bratt pans, roll-in rack ovens, continuous fryers & blast-chill zones • 85–95% FAHU MUA, segregated steam vs grease plenums, heavy DCV recovery",
            pros = listOf(
                "High appliance utilization (φ = 0.85–1.0) allows compact heat-recovery coils & large modular VFD fan arrays with fast ROI.",
                "Single-level industrial roofs simplify rooftop Ecology PCU placement, crane maintenance, and straight welded vertical stacks.",
                "Clear separation between bulk hot prep, cook-chill/blast-chiller packaging, and central pot/crate warewash bays."
            ),
            cons = listOf(
                "Massive concurrent steam release from boiling kettles and 20/40-GN combis causes ceiling condensation if MUA is under-dehumidified.",
                "Heavy floor wash-down water & grease load rapidly fouls low-grade filters if daily baffle/grease-trap routines slip."
            ),
            dos = listOf(
                "Use Ventilated Ceilings or extra-deep high-capture canopies (250–350 mm overhang) over kettle batteries and tilting bratt pans.",
                "Maintain strict hygiene pressure zoning: Positive (+10 Pa) in cold packing/portioning vs Negative (-10 Pa) in hot bulk cooking.",
                "Specify automated nightly Water Wash + UV-C canopies to eliminate manual ladder scraping across wide production lines."
            ),
            donts = listOf(
                "Never route steam-saturated kettle exhaust through dry ESP collector banks without moisture separators or separate Type II risers.",
                "Never place unsealed standard drywall ceilings inside bulk cook-chill washdown rooms—use insulated food-grade FRP or stainless panels."
            )
        ),
        ProsConsDosDontsItem(
            title = "Dark / Cloud Kitchens (Multi-Brand Pod Bays)",
            categoryBadge = "High-Density Pods • Rapid Build",
            summarySpec = "6–24 compact high-output kitchen pods sharing a building shell • Extremely high kW/m², frequent tenant menu swaps, shared vs metered shaft constraints",
            pros = listOf(
                "Modular pod canopy layout lets operators stack multiple cuisine brands within low commercial rent footprints.",
                "Per-pod VFD + sub-header damper balancing allows unused late-night pods to ramp down without starving busy pods."
            ),
            cons = listOf(
                "Extreme connected thermal density (often > 1.5–2.5 kW/m²) leads to unbearable heat (>38 °C) if make-up air is undersized.",
                "Shared main exhaust headers create severe cross-fire & back-drafting hazards when Tenant A shuts down or switches to charcoal/wok.",
                "Street-level urban retail conversions face strict municipal odor/smoke complaints from upper-floor apartments."
            ),
            dos = listOf(
                "Design every pod with at least 85–90% mechanical conditioned MUA delivered via gentle laminar ceiling panels directly in front of each cookline.",
                "Install motorized shutoff/balancing dampers with pressure-independent VFD static control on shared risers (or dedicated risers per pod where possible).",
                "Include full 5-stage Ecology PCUs (Pre-filter + Bag + UV-C + Dual ESP + V-Bank/Cylindrical Carbon) for zero neighborhood odor."
            ),
            donts = listOf(
                "Never allow a tenant pod to install charcoal/wood grills into a shared Type I header serving electric/gas pods.",
                "Never rely on open delivery-rider pickup doors for kitchen make-up air—rider door traffic wrecks hood capture and floods pods with dust/heat."
            )
        ),
        ProsConsDosDontsItem(
            title = "Marine Galley Kitchens (Cruise, Ferries, Offshore & Yachts)",
            categoryBadge = "USCG / USPHS VSP • SOLAS / MED",
            summarySpec = "AISI 316L stainless, A-60 insulated ducts, dual remote SOLAS dampers, 0.45–0.65 m/s capture against 15–22.5° vessel roll/pitch, zero-crevice #4 VSP hygiene",
            pros = listOf(
                "Heavy 316L construction with anti-slosh perimeter gutters and spring-locked baffles keeps grease safely contained even in heavy seas.",
                "Compact storm-rail induction ranges dramatically slash radiant galley heat vs open gas burners aboard sealed steel decks.",
                "Automated nightly hot-water wash + fixed water-mist suppression cuts fire load far from shore firefighting support."
            ),
            cons = listOf(
                "Severe deckhead clearance constraints (often 2.15–2.40 m clear) complicate duct offsets and A-60 insulation thickness.",
                "Salt-laden humid marine intake air corrodes mild steel rapidly and requires marine-grade demister louvers and 316L/epoxy fans.",
                "Stringent dual-regulation (USPHS VSP sanitation + SOLAS/USCG/MED A-60 fire) rejects any exposed bolts, seams, or silicone caulk."
            ),
            dos = listOf(
                "Fabricate canopies in 1.5–2.0 mm AISI 316L with #4 finish, ≥ 6 mm continuous coved internal radii, and lockable ball-valve drains to deck grease traps.",
                "Install TWO remote-actuated A-60 fire/smoke dampers (lower hood collar + upper machinery boundary) wired to Bridge status mimic panels.",
                "Maintain −15 to −25 Pa galley negative pressure relative to crew/passenger mess decks using pre-cooled, dehumidified FAHU air."
            ),
            donts = listOf(
                "Never use mesh grease filters, exposed rivets, pop-riveted seams, or silicone sealants inside USPHS VSP marine galleys.",
                "Never install non-marine IP20 motors in the airstream or omit external emergency fan shutdown switches outside every galley exit."
            )
        ),
        ProsConsDosDontsItem(
            title = "Flight Catering Centers (Airline Mega-Hubs e.g. Emirates EKFC)",
            categoryBadge = "ISO 22000 / HACCP • 24/7 Mega-Hub",
            summarySpec = "100,000–250,000+ meals/day • 2.8–3.5 m high-bay ventilated ceilings for AGVs & Atlas carts, -20 Pa Atlas trolley wash bays, +15 Pa high-care plating cascade",
            pros = listOf(
                "Wall-to-wall UV-C + Water-Wash Ventilated Ceilings allow tall 40-tray roll-in racks and AGVs to circulate freely with zero overhead hood collisions.",
                "Multi-zone ISO 22000 pressure cascade guarantees hot cooking grease & trolley-wash steam never cross into high-care cold airline meal assembly.",
                "Centralized rooftop Ecology PCUs with BMS/SCADA monitoring deliver continuous 24/7 operation with N+1 fan redundancy."
            ),
            cons = listOf(
                "High-bay ventilated ceilings (3.0–3.5 m AFFL) demand substantially higher extract volumes than 2.1 m low canopies.",
                "Automated Atlas trolley cart washers (3–6 bar jets, 85–90 °C live steam) erupt with massive flash-steam plumes when tunnel doors cycle.",
                "Massive FAHU dehumidification cooling loads in 45–50 °C desert hubs (Dubai DXB) or humid hubs (Singapore) require chilled-water heat recovery."
            ),
            dos = listOf(
                "Fit automated Atlas trolley/cart washer portals with ≥ 400–450 mm Type II 316L canopies, chevron demisters, rapid steam-lock doors, and VFD pre-open purge boost (+40%).",
                "Run 100% chilled, F8/MERV-13 filtered MUA (21–24 °C) through perforated ceiling supply cassettes at ≤ 0.22 m/s.",
                "Segregate warewash tunnels on ≥ 2% sloped welded 316L risers with condensing economizers recovering steam heat into incoming rinse water."
            ),
            donts = listOf(
                "Never introduce raw desert (48 °C) or tropical monsoon (85% RH) outdoor air into flight-hub ceilings—instant ceiling sweat violates HACCP food safety.",
                "Never connect trolley wash steam tunnels to Type I grease ESP headers or omit air-lock vestibules before +3 °C blast chillers."
            )
        )
    )

    val supplyDiffuserGuides: List<ProsConsDosDontsItem> = listOf(
        ProsConsDosDontsItem(
            title = "1. Perforated Ceiling Laminar / Displacement Plenums (Recommended)",
            categoryBadge = "Best Practice • 0.15–0.25 m/s",
            summarySpec = "Large low-velocity perforated stainless/aluminum ceiling panels mounted 1.2–2.0 m in front of canopy apron • Target face velocity ≤ 0.22 m/s",
            pros = listOf(
                "Delivers gentle, draft-free fresh air blanket right into the chef's breathing & working zone without disturbing thermal plumes.",
                "Maximizes hood capture & containment efficiency (often cutting required exhaust flow by 10–15% vs turbulent ceiling diffusers).",
                "Zero exposed fins or ledges when fabricated in flush perforated #4 stainless steel (easy sanitary wipe-down / NSF compliant)."
            ),
            cons = listOf(
                "Requires generous ceiling area and larger plenum boxes above finished ceiling.",
                "Higher initial fabrication cost than commodity aluminum ceiling louvers."
            ),
            dos = listOf(
                "Locate perforated supply plenums parallel to the front canopy edge, leaving at least 1.0–1.2 m clear buffer zone from the hood filter/lip.",
                "Filter MUA through MERV 8 + MERV 13 and condition to 20–24 °C (50–60% RH) before plenum discharge.",
                "Design plenum internal baffling/equalizer plates so face velocity stays uniform ≤ 0.25 m/s across the entire perforated plate."
            ),
            donts = listOf(
                "Never exceed 0.30 m/s terminal drop velocity from ceiling laminar panels directly onto the cooking surface.",
                "Never mount laminar supply panels directly touching the front upper hood lip angled inward toward the filters."
            )
        ),
        ProsConsDosDontsItem(
            title = "2. Low-Level Wall / Island-End Displacement Diffusers",
            categoryBadge = "Heavy Cooking & Show Kitchens • 0.15–0.25 m/s",
            summarySpec = "Columnar or perimeter floor/mid-wall displacement panels (0.3–1.8 m AFFL) flooding cool conditioned air smoothly across the kitchen floor",
            pros = listOf(
                "Takes advantage of thermal buoyancy: cool supply air pools around the cook's legs/torso and rises naturally with cooking heat straight into the canopy.",
                "Delivers superior thermal comfort for chefs standing in front of radiating charbroilers, woks, and pizza ovens.",
                "Prevents short-circuiting of conditioned air directly into ceiling return/exhaust ducts."
            ),
            cons = listOf(
                "Consumes precious wall/column perimeter space in tight cloud/galley kitchens.",
                "Must be protected from rolling equipment carts and floor mop-water splashes (stainless kick-plate ≥ 150 mm needed)."
            ),
            dos = listOf(
                "Place displacement units 1.5–3.0 m away from burners facing sideways or gently across the chef corridor at ≤ 0.20 m/s.",
                "Keep supply temperature between 19–22 °C (avoid dumping < 16 °C freezing air at ankle level)."
            ),
            donts = listOf(
                "Never aim low-level displacement grilles directly across open fryer oil baths or gas pilot lights at > 0.30 m/s.",
                "Never block displacement faces with stainless prep tables, trash bins, or rolling pot racks."
            )
        ),
        ProsConsDosDontsItem(
            title = "3. Hood-Integrated Front-Face Perforated Supply (Conditioned)",
            categoryBadge = "Tight Spaces • Max 15–25% of MUA",
            summarySpec = "Double-wall insulated front plenum discharging gentle conditioned air downward/outward at ≤ 0.25 m/s (capped at 15–25% of total MUA)",
            pros = listOf(
                "Saves ceiling footprint in ultra-tight marine galleys, backshelf bays, and narrow dark-kitchen corridors.",
                "Forms a cool comfort curtain directly at the chef's forehead/chest when properly conditioned & balanced."
            ),
            cons = listOf(
                "Exceeding 25–30% flow through hood face creates a high-velocity air blade that pushes grease plumes out into the chef's face.",
                "Adds weight, cost, and internal insulated double-skin depth to the canopy."
            ),
            dos = listOf(
                "Use ONLY tempered/conditioned air (18–24 °C) through hood-face perforated plenums and cap velocity ≤ 0.25 m/s.",
                "Supply the remaining 75–85% of kitchen MUA via ceiling laminar or room displacement diffusers."
            ),
            donts = listOf(
                "Never discharge air from inside the hood capture pocket directly onto the cooking surface ('internal short-circuit slot hoods' are banned or restricted by ASHRAE 154 / DW172 because they strip boundary capture)."
            )
        ),
        ProsConsDosDontsItem(
            title = "4. Untreated / Unconditioned Hood Induction Air (Climate Check)",
            categoryBadge = "High-Risk Strategy • Climate Dependent",
            summarySpec = "Direct raw outdoor air injected at/near hood to cut HVAC tonnage • Only safe at ≤ 20–30% in mild dry temperate climates; STRICTLY AVOID in extreme heat/humidity/frost",
            pros = listOf(
                "Reduces chiller/DX cooling plant capital and fan-coil operating cost in mild dry coastal/temperate zones (12–26 °C, < 60% RH).",
                "Maintains building envelope neutrality when properly filtered (MERV 8+) and directed into the upper hood capture buffer."
            ),
            cons = listOf(
                "Desert/GCC Summers (40–50 °C): Blasts oven-hot dusty air onto chefs and overheats kitchen ambient above safe wet-bulb limits.",
                "Tropical Humid Zones (Singapore, Mumbai, coastal Brazil/US Gulf): Hot moist raw air meeting cool AC room air creates heavy condensation dripping into open food (strict HACCP violation).",
                "Cold Winter Climates (< 5 °C): Freezes chef fingers, solidifies grease inside hood plenums, and triggers fire-suppression thermal shock."
            ),
            dos = listOf(
                "Consult the app's Country Climate & Supply Rule first: temper below 15 °C and pre-cool/dehumidify above 28 °C / 14 g/kg dewpoint.",
                "Keep untreated hood induction ≤ 20–25% max even in mild weather, and always pass through sand-trap + MERV 8/13 filtration."
            ),
            donts = listOf(
                "Never run 60–80% raw unconditioned outdoor air through a hood in GCC, Singapore, India Monsoon, or sub-zero winter kitchens."
            )
        ),
        ProsConsDosDontsItem(
            title = "5. Standard 4-Way Swirl / High-Induction Louver Ceiling Diffusers",
            categoryBadge = "Caution • Keep Clear of Hood",
            summarySpec = "Conventional office/retail 4-way ceiling diffusers throw high-speed horizontal Coanda jets (1.5–3.5 m/s neck, 0.5–1.0 m/s ceiling jet)",
            pros = listOf(
                "Inexpensive, readily available, and effective for cooling remote dry-storage, dish-return corridors, or dining rooms.",
                "Work safely in kitchens ONLY when kept well outside the hood capture influence zone."
            ),
            cons = listOf(
                "Major cause #1 of commercial kitchen smoke spillage: horizontal ceiling jets hit the hood front apron and dive downward, pulling cooking smoke straight out into the room."
            ),
            dos = listOf(
                "Maintain a mandatory minimum horizontal clearance of ≥ 1.5–2.0 m from any canopy perimeter edge (≥ 2.5 m for island hoods).",
                "If an existing swirl diffuser sits near a hood, install blank-off baffles on the side facing the canopy or replace it with a perforated laminar panel."
            ),
            donts = listOf(
                "Never center a 4-way ceiling diffuser directly above a chef standing at the hood line—turbulent downdrafts ruin capture efficiency by 30–50%."
            )
        )
    )

    val doorsAndEnvelopeGuides: List<ProsConsDosDontsItem> = listOf(
        ProsConsDosDontsItem(
            title = "1. Kitchen Perimeter & Corridor Fire-Rated Doors (Self-Closing + Sweeps)",
            categoryBadge = "Fire & Pressure Boundary • -5 to -15 Pa",
            summarySpec = "1–2 hr fire-rated stainless/hollow-metal doors connecting kitchen to BOH corridors, garbage rooms, and lift lobbies with automatic hydraulic closers",
            pros = listOf(
                "Maintains tight negative pressure containment (−5 to −15 Pa) so cooking odors and heat never bleed into hotel corridors or elevator shafts.",
                "Prevents cross-draft wind tunnels from sweeping across island canopies and hoods."
            ),
            cons = listOf(
                "If make-up air fans fail or lag (> −25 Pa suction), door opening force climbs above 65–100 N (ADA / safety hazard) and doors slam violently."
            ),
            dos = listOf(
                "Target door opening pull force ≤ 22–45 N by keeping differential pressure between −5 and −12 Pa (check ΔP = (F_latch / Area) balancing).",
                "Fit heavy-duty adjustable hydraulic closers, magnetic hold-opens tied to fire alarm, and neoprene/brush bottom door sweeps.",
                "Install wall-mounted barometric gravity transfer dampers or motorized bypass louvers if large pressure spikes occur when doors cycle."
            ),
            donts = listOf(
                "Never allow kitchen staff to prop fire doors open with wooden wedges or milk crates—destroys fire compartmentalization and air balance.",
                "Never put kitchen waste-corridor doors directly behind an open island chargrill line."
            )
        ),
        ProsConsDosDontsItem(
            title = "2. Dining-to-Kitchen Swinging Traffic Doors & Vestibules",
            categoryBadge = "Waitstaff Traffic • Transfer Air Path",
            summarySpec = "Double-acting stainless impact doors with clear polycarbonate vision windows (or staggered acoustic S-vestibule in fine dining)",
            pros = listOf(
                "Allows rapid hands-free tray transit while shielding diners from kitchen noise (10–15 dB attenuation) and bright BOH glare.",
                "Controlled undercut/louvre transfer (10–15% of total exhaust) ensures air always flows FROM dining INTO kitchen—never outward."
            ),
            cons = listOf(
                "Every swing pumps a 1–2 m³ puff of air; single un-vestibuled doors placed directly in front of a fryer/grill suck smoke out during rush hour.",
                "Poorly maintained hinge springs stay ajar 50–100 mm permanently."
            ),
            dos = listOf(
                "Keep at least 2.0–3.0 m clear buffer between dining traffic doors and the closest cooking canopy.",
                "Use an L-shaped or double-door vestibule for fine dining and high-wind coastal terraces so exterior gusts never reach the cookline.",
                "Size undercut or acoustic transfer grilles for ≤ 1.0–1.5 m/s air velocity to avoid annoying whistling sounds."
            ),
            donts = listOf(
                "Never run a dining room at NEGATIVE pressure relative to the kitchen—odor will migrate into guest seating immediately.",
                "Never install solid doors without clear upper/lower safety vision panels in bidirectional server lanes."
            )
        ),
        ProsConsDosDontsItem(
            title = "3. Open Pass-Through / Service Windows & Dumbwaiter Hatches",
            categoryBadge = "Transfer Aperture • Max 0.5–0.8 m/s",
            summarySpec = "Heated pass counters connecting kitchen to dining room • Governed by steady inward transfer velocity (0.25–0.50 m/s) across open pass area",
            pros = listOf(
                "Open pass-throughs make natural controlled transfer-air paths (10–15% make-up deficit) eliminating door-slam pressure transients.",
                "Connects chefs and front-of-house expediting teams visually."
            ),
            cons = listOf(
                "If kitchen MUA ratio is too low (< 70%), air rushes through the pass window at > 1.0 m/s, cooling plated food rapidly and blowing across open flame burners.",
                "If kitchen becomes accidentally positive (+2 to +5 Pa), hot grease haze pours straight across the pass into the dining room."
            ),
            dos = listOf(
                "Design pass-window free area so inward transfer velocity stays strictly between 0.25–0.50 m/s at peak exhaust.",
                "Keep gantry heat-lamps above pass counters well clear of plastic wrap and shield side passes from dining AC ceiling vents."
            ),
            donts = listOf(
                "Never place a high-output charbroiler or wok station directly opposite a wide pass-through hatch without ≥ 1.8 m aisle separation.",
                "Never treat an open dumbwaiter shaft as an intentional air path—fit self-closing fire-rated dumbwaiter doors to avoid chimney stack drafts."
            )
        ),
        ProsConsDosDontsItem(
            title = "4. Air Curtains (Loading Bays, Dishwash Portals & Walk-In Coolers)",
            categoryBadge = "Thermal & Steam Barrier",
            summarySpec = "Overhead laminar air-knife curtains at BOH receiving docks, flight-hub Atlas trolley wash tunnels, and high-traffic walk-in freezer/cooler doors",
            pros = listOf(
                "Blocks outdoor dust, flies/pests, and 45 °C outdoor heat ingress when receiving pallets or rolling trolley racks through open loading doors.",
                "At walk-in chillers/blast freezers, stops humid kitchen steam from icing up evaporator coils.",
                "On flight-catering Atlas cart washers, contains flash steam inside the Type II canopy portal."
            ),
            cons = listOf(
                "High-velocity air curtains mounted too close to a cooking canopy (< 3.0 m) generate violent room turbulence and force cooking plumes out of hoods.",
                "Noisy if oversized or poorly maintained."
            ),
            dos = listOf(
                "Use laminar vertical-slot air curtains interlocked with door limit switches so they run ONLY while doors open.",
                "Angle outdoor dock air curtains slightly outward (10–15°) to deflect wind and flying insects outward."
            ),
            donts = listOf(
                "Never mount an air curtain near a grease cooking hood or angle its jet inward toward cooking burners.",
                "Never use an air curtain as a substitute for a closed fire-rated boundary door where fire code requires physical closure."
            )
        ),
        ProsConsDosDontsItem(
            title = "5. Exterior Receiving / Back Doors & Openable Kitchen Windows",
            categoryBadge = "Strict Control • Never Uncontrolled MUA",
            summarySpec = "Exterior rear doors and operable windows subject to outdoor wind pressure (±20 to ±80 Pa gusts) and hygiene/pest-control regulations",
            pros = listOf(
                "Essential for safe emergency egress and palletized food/waste logistics."
            ),
            cons = listOf(
                "An open exterior door completely short-circuits mechanical MUA: wind gusts blow sideways through hoods, and insects/rodents enter immediately (instant health inspection failure).",
                "Waitstaff propping rear doors open for cooling drops FAHU/PCU balance and pulls dusty outdoor air straight over plated food."
            ),
            dos = listOf(
                "Install door-open buzzer alarms (> 60 s open) or automatic rapid-roll high-speed vestibules on busy central/flight-kitchen docks.",
                "Keep all kitchen exterior windows fixed/sealed (or screened + locked) in conditioned commercial facilities."
            ),
            donts = listOf(
                "Never count an openable window or propped rear door as design Make-Up Air in engineering calculations (explicitly rejected by DW/172, IMC, NFPA 96, VSP, and ISO 22000)."
            )
        )
    )

    val hoodAndVentlessGuides: List<ProsConsDosDontsItem> = listOf(
        ProsConsDosDontsItem(
            title = "1. Ventless (Recirculating) Hoods — Gas Ban, Precautions & Inbuilt Suppression",
            categoryBadge = "UL 710B • NFPA 96 §14.4 • Electric Only (Inbuilt UL 300)",
            summarySpec = "Self-contained Baffle + ESP/HEPA + Activated Carbon recirculation with FACTORY-INBUILT UL 300/300A suppression • Gas cooking prohibited without strict AHJ variance & outdoor CO/NO₂ dilution",
            pros = listOf(
                "No exterior grease ductwork, roof penetration, or rooftop Ecology PCU required — viable in malls, airports, basements, heritage sites, and kiosks.",
                "Multi-stage internal filtration (UL 1046 Baffle → ESP/MERV → H13 HEPA → Pelletized Activated Carbon) strips ~99%+ grease mist and cooking odors.",
                "Fast modular deployment when electric/induction appliances match UL 710B listing limits."
            ),
            cons = listOf(
                "WHY GAS EQUIPMENT MUST NOT BE USED: HEPA, grease baffles, and carbon filters CANNOT remove Carbon Monoxide (CO), Nitrogen Dioxide (NO₂), CO₂, or unburned fuel — recirculating gas exhaust poisons room air, while 200–400 °C gas flue heat desorbs VOCs and risks igniting grease-laden carbon beds (violates UL 710B, IMC §507.2, NFPA 96 §14.4 & BS 6173).",
                "INBUILT FIRE SUPPRESSION MANDATORY: Must include factory-integrated UL 300/300A wet-chemical suppression inside the hood chassis protecting baffles, upstream of HEPA/carbon beds, and appliances (building sprinklers alone cannot protect internal filter bays).",
                "100% of cooking sensible heat & steam stays inside the kitchen, significantly increasing HVAC cooling & dehumidification tonnage plus frequent filter replacement cost."
            ),
            dos = listOf(
                "DO specify Electric / Induction appliances certified within the hood manufacturer's UL 710B listing (kW, fryer volume & clearance limits).",
                "DO mandate inbuilt UL 300 / UL 300A fire suppression wired to appliance shunt-trip, fan interlock, and egress manual pull station.",
                "IF CLIENT INSISTS ON GAS (AHJ Variance Only): (1) Provide a direct outside combustion flue OR BS 6173/ASHRAE 62.1 continuous mechanical outdoor CO/NO₂ dilution (never 100% sealed loop); (2) Fit hardwired CO (≤ 25 ppm), NO₂ & LEL gas detectors wired to a fail-closed main gas solenoid; (3) Wire filter-presence & DP saturation interlocks locking out gas valves; (4) Add a ≤ 110 °C plenum thermal cutoff ahead of activated carbon."
            ),
            donts = listOf(
                "DON'T connect gas burners, LPG ranges, gas woks, or charcoal/wood solid-fuel units under a closed-loop recirculating hood.",
                "DON'T omit or bypass differential-pressure / filter-presence interlocks — missing carbon or HEPA stages rapidly foul fans and create internal fire loads.",
                "DON'T forget extra kitchen HVAC cooling capacity and ASHRAE 62.1 outdoor ventilation air."
            )
        ),
        ProsConsDosDontsItem(
            title = "2. Water-Mist / Wash-Down vs UV-C / ESP / Carbon Filtration Hoods",
            categoryBadge = "Type I Advanced Containment • Solid Fuel & Urban Sites",
            summarySpec = "Internal hood plume conditioning: Water-Mist spark quenching for solid fuel/high heat vs UV-C photolysis / ESP / Carbon odor abatement for dense urban high-rise sites",
            pros = listOf(
                "Water-Mist / Wash-Down hoods cool flue temperatures, quench glowing charcoal/wood embers before duct entry, and cut manual plenum degreasing labor.",
                "UV-C / Ozone / ESP / Carbon hoods oxidize grease aerosol and odors at the hood source, protecting vertical multi-story shafts and urban neighbors."
            ),
            cons = listOf(
                "Higher hood static pressure drop (200–550 Pa) plus potable water/drain piping (Water Mist) or periodic UV-C lamp & ESP cell cleaning.",
                "UV-C tubes lose photolysis efficiency if exposed to raw grease without proper upstream baffle/cyclone velocity."
            ),
            dos = listOf(
                "Use Water-Mist continuously whenever charcoal, wood, or tandoor solid-fuel equipment operates on a dedicated welded riser.",
                "Interlock UV-C / Ozone / ESP power directly to baffle-filter presence switches and airflow proving differential switches."
            ),
            donts = listOf(
                "Never use UV-C without upstream spark arrestors / water mist over open solid-fuel wood or charcoal cooking.",
                "Never discharge untreated wash-down detergent effluent straight to storm drains — route via trapped grease interceptor."
            )
        ),
        ProsConsDosDontsItem(
            title = "3. Specialty Canopies: Eyebrow, Passover, Type II Heat & Outdoor Patio Hoods",
            categoryBadge = "Application-Matched Geometry",
            summarySpec = "Matching specialized hood profiles (door-front Eyebrow, dual-face Passover, non-grease Type II Heat Removal, and 316L Outdoor Patio) to exact cooking hazards",
            pros = listOf(
                "Eyebrow and Backshelf hoods capture intermittent oven/washer door steam or compact counterlines with up to 25–40% lower airflow than tall canopies.",
                "316L Outdoor Patio hoods prevent salt/chlorine corrosion and resist ambient breeze blowout via deep wind-shield aprons."
            ),
            cons = listOf(
                "Misapplying a Type II Heat/Condensate hood over grease fryers or charbroilers violates NFPA 96 / IMC §507 and creates severe duct fire hazards."
            ),
            dos = listOf(
                "Use Type II Heat Removal / Condensate hoods strictly for non-grease ovens, warmers, steamers, and warewashers.",
                "Increase outdoor patio exhaust margins (+32–35%) and specify AISI 316L stainless steel with IP65 electricals for resorts and terraces."
            ),
            donts = listOf(
                "Never mount an Eyebrow hood over freestanding open fryers or charbroilers, and never allow dining AC jets to blow through an open Passover counter."
            )
        )
    )
}
