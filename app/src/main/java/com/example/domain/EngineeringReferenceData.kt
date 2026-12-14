package com.example.domain

/**
 * Structured, read-only engineering specifications for:
 * 1. All Commercial Kitchen Hoods, Condensate Canopies, Ventilated Ceilings & Treatment Stages
 * 2. Marine Galley Hoods & Shipboard Kitchen Regulations (US & Europe / Global IMO SOLAS)
 * 3. Airline & Flight Catering Commercial Kitchens (e.g. Emirates Flight Catering / Mega-Hubs)
 */

enum class FacilitySector(
    val title: String,
    val shortLabel: String,
    val subtitle: String
) {
    COMMERCIAL_KITCHEN(
        title = "Commercial Kitchens",
        shortLabel = "Commercial",
        subtitle = "Restaurants, Hotels, Cloud Kitchens, Malls & Open Show Kitchens"
    ),
    MARINE_GALLEY(
        title = "Marine Galley Kitchens",
        shortLabel = "Marine Galley",
        subtitle = "Cruise Ships, Ferries, Offshore Platforms & Merchant Vessels (US & Europe)"
    ),
    FLIGHT_CATERING(
        title = "Flight Catering Centers",
        shortLabel = "Flight Catering",
        subtitle = "Airline Mega-Hubs (e.g. Emirates Flight Catering / EKFC, SATS, Gate Gourmet)"
    ),
    ALL_FACILITIES(
        title = "All Facility Sectors",
        shortLabel = "All Sectors",
        subtitle = "View Combined Commercial, Marine Galley & Flight Catering Codes"
    )
}

data class HoodSystemReferenceSpec(
    val hoodType: HoodType,
    val ulNsfClass: String,
    val recommendedApplications: String,
    val overhangAndHeightRule: String,
    val faceVelocityRange: String,
    val constructionAndFiltration: String,
    val exclusionsAndNotes: String,
    val howItWorks: String = "",
    val bestFor: String = "",
    val facilityFit: String = ""
)

data class RegulationStandardSpec(
    val codeTitle: String,
    val region: String,
    val authority: String,
    val scopeAndRequirements: List<String>
)

data class MarineTechnicalSpecBlock(
    val categoryTitle: String,
    val specs: List<String>
)

data class FlightCateringSystemBlock(
    val systemTitle: String,
    val subtitle: String,
    val technicalSpecs: List<String>
)

data class SpecialFacilityEquipmentSpec(
    val equipmentName: String,
    val thermalPowerRange: String,
    val typicalDimensionsMm: String,
    val recommendedCoeff: String,
    val hoodAndExhaustRequirement: String
)

object EngineeringReferenceData {

    val commercialKitchenCodes: List<RegulationStandardSpec> = listOf(
        RegulationStandardSpec(
            codeTitle = "BESA DW/172 (2018 Latest Edition) & TR/19 Grease Hygiene",
            region = "United Kingdom, GCC & International",
            authority = "Building Engineering Services Association (BESA)",
            scopeAndRequirements = listOf(
                "Thermal Plume & Face Velocity Method: Calculates extract from appliance convective plume Q = 180·Q_c^(1/3)·(H + 1.7·d_h)^(5/3)·f_hood checked against minimum canopy face velocity (0.25–0.55 m/s by duty).",
                "DW/172 Canopy Overhangs: Minimum 150 mm (light/medium), 250 mm (heavy chargrill/wok), 300 mm (solid fuel), 200 mm (standard dishwasher), and 350–400 mm (HP steam pot/tray/trolley washers).",
                "Supply Air & Gas Safety (BS 6173): Maintain 80–90% mechanical MUA tempered ≥ 15 °C in winter; gas solenoid valve MUST interlock to prove both extract and supply airflow.",
                "TR/19 Grease Access & Duct Velocity: Recommends 6.0–9.0 m/s grease-duct transport velocity with liquid-tight bolted access doors every ≤ 3.0 m and at all bends."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "ASHRAE Standard 154 (2022) & ASHRAE 62.1 / 90.1",
            region = "United States, Canada, GCC & Global",
            authority = "ASHRAE (American Society of Heating, Refrigerating and Air-Conditioning Engineers)",
            scopeAndRequirements = listOf(
                "ASHRAE Std 154 Exhaust Rates: Defines Type I & Type II hood linear exhaust rates (CFM/ft) across Light, Medium, Heavy, and Extra-Heavy duty for wall, island, double-island, and backshelf canopies.",
                "ASHRAE 90.1 Energy & DCV: Requires Demand Control Ventilation (DCV) / heat recovery / transfer air limits on kitchen exhaust systems > 5,000 CFM (~8,500 m³/h) and caps raw untreated replacement air.",
                "ASHRAE 62.1 IAQ & Pressure Balance: Maintains kitchen slightly negative (−5 to −15 Pa) relative to dining spaces with filtered, conditioned make-up air (≤ 0.25–0.35 m/s near hood capture plane)."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "IMC Chapter 5 (§506–§509) & NFPA 96 (2024 Latest Edition)",
            region = "United States, Middle East (GCC Civil Defence) & Global Fire Codes",
            authority = "International Code Council (ICC) & NFPA",
            scopeAndRequirements = listOf(
                "IMC §507 & NFPA 96 Type I vs Type II: Grease/smoke cooking requires Type I UL 710 canopies; non-grease steam/warewashers use Type II Condensate Hoods with sloped gutter & indirect drain (§507.3).",
                "Minimum Grease Duct Velocity: NFPA 96 §8.2.2 enforces ≥ 2.54 m/s (500 fpm) minimum transport velocity inside liquid-tight welded carbon steel (≥ 16 ga / 1.37 mm) or stainless (≥ 18 ga / 1.09 mm) ducts.",
                "Clearances & Enclosures: Minimum 450 mm (18 in) clearance to combustibles or 1-hr/2-hr fire-rated shaft; zero internal fusible-link fire dampers permitted inside grease ducts.",
                "Solid Fuel Isolation (NFPA 96 Ch. 14): Charcoal/wood equipment requires dedicated welded exhaust risers, spark-arrestor baffles + Water Mist cooling, and zero shared non-solid-fuel plenums."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "EN 16282 Series (Parts 1–8, 2026) & German VDI 2052 / DIN 18869",
            region = "European Union, UK, Germany, Switzerland & Nordics",
            authority = "CEN (European Committee for Standardization) & VDI",
            scopeAndRequirements = listOf(
                "Thermal Plume & Moisture Calculation (VDI 2052 / EN 16282-1): V̇ = 180·(P·f_conv·φ)^(1/3)·(H + 1.7·d_h)^(5/3)·a_hood·f_fuel using connected kW, convective share, simultaneity factor φ, and fuel combustion boost.",
                "Ventilated Ceilings (EN 16282-3): Governs modular stainless extract/supply ceiling plenums, height correction H = Ceiling − 0.90 m, and minimum 300 mm zone overlap beyond appliance footprints.",
                "Aerosol & Flame Separators (EN 16282-6 / DIN 18869-5): Certifies Type A/B flame-arresting cyclone & baffle grease separators ≥ 95% efficiency and UV-C / Ozone / Water-Wash safety interlocks.",
                "ErP Ecodesign Heat Recovery & Workplace Comfort: Mandates high-efficiency EC/VFD fan controls, plate/glycol heat recovery, and low-draft displacement MUA (≤ 0.20–0.25 m/s)."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "ASTM F1704 / F2474 / F2519 — Capture & Containment Performance",
            region = "North America & International Testing",
            authority = "ASTM International",
            scopeAndRequirements = listOf(
                "ASTM F1704 Flow Visualization: Establishes threshold capture & containment exhaust airflow rates using Schlieren optics and tracer plume testing across cooking duty classes.",
                "Height Correction Factor: Applies mounting-height correction multiplier when hood face exceeds 1.22 m (4 ft) above the cooking surface or under high ventilated ceilings.",
                "ASTM F2519 Grease Extraction: Quantifies fractional particulate grease capture efficiency of baffles, cyclones, ESPs, and multi-stage filtration."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "Singapore SS 53 / SS 553:2016 & SCDF Fire Code 2023",
            region = "Singapore & ASEAN Markets",
            authority = "Enterprise Singapore & Singapore Civil Defence Force (SCDF)",
            scopeAndRequirements = listOf(
                "SS 53 / SS 553 Face & Perimeter Capture: Computes design flow from canopy plan velocity (0.25–0.50 m/s) checked against open perimeter capture velocity, multiplied by island/ceiling position factors.",
                "SCDF Fire Code 2023 Compliance: Prohibits fire dampers inside kitchen grease ducts, mandates 2-hr fire-rated shaft construction, dedicated F400 extract fans, and UL 300 hood extinguishing interlocks.",
                "Tropical Dewpoint Supply Rule: Requires chilled/dehumidified ACMV make-up air (21–24 °C, MERV 8 + MERV 13) to stop tropical condensation droplets inside AC-adjacent canopies."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "UL 710 / UL 1046 / UL 300 & NSF/ANSI 2 Equipment & Fire Listing",
            region = "Global Listing & Public Health Certification",
            authority = "Underwriters Laboratories (UL) & NSF International",
            scopeAndRequirements = listOf(
                "UL 710 Exhaust Hoods: Safety listing for commercial cooking canopies, perimeter tolerances, light fixtures, and integrated UV-C / Water Wash manifolds.",
                "UL 1046 Grease Filters & Spark Arrestors: Tests flame-barrier resistance preventing grease-fire penetration into exhaust plenums (mesh filters banned).",
                "UL 300 Fire Extinguishing: Wet-chemical suppression engineered specifically for high-efficiency vegetable-oil fryers and modern cooking appliances, interlocked to gas & electric shunt-trip.",
                "NSF/ANSI 2 Food Equipment Hygiene: Mandates food-grade SS 304/316 construction, smooth radiused cleanable gutters, and non-drip geometry over cooking surfaces."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "Regional & National Codes (37 Countries Covered in App)",
            region = "Americas, Europe, GCC, Africa & Asia-Pacific",
            authority = "National Building & Civil Defence Authorities",
            scopeAndRequirements = listOf(
                "GCC & Middle East: UAE Fire & Life Safety Code, SBC 501, QCDD, Kuwait/Oman/Bahrain Civil Defence, Egypt ECP 304, Israel TI 1001 Part 6 — require Ecology PCUs (ESP + UV-C + Carbon) and FAHU pre-cooled MUA.",
                "Asia-Pacific: Australia NCC / AS 1668.2-2024, New Zealand NZBC G4, India NBC / IS 3103 / IS 18271, China GB 50736 / GB 17713, Japan BSL & SHASE-S 102, South Korea KOSHA, Hong Kong Cap. 123F / FSD / EPD.",
                "Europe & Russia: France ERP Art. GC 1–22, Italy DM 08/11/2019 & UNI 10339, Spain CTE DB-SI & UNE 100165, Netherlands Bbl & ISSO 55, Switzerland VKF 24-15, Nordics BBR/TEK17, Turkey §57, Russia SP 60.13330.",
                "Americas & Africa: Canada NBC, Brazil ABNT NBR 16401 / 17037, Mexico CDMX NTC, Chile OGUC / Colombia NSR-10, South Africa SANS 10400-O/T & SANS 1850, Kenya & Regional Municipal Fire Codes."
            )
        )
    )

    val flightCateringCodes: List<RegulationStandardSpec> = listOf(
        RegulationStandardSpec(
            codeTitle = "ISO 22000 / HACCP / Dubai Municipality & Airport Food Safety Air Cascade",
            region = "Global Aviation Catering Hubs (e.g. Dubai EKFC, Singapore SATS, Europe)",
            authority = "ISO / Municipal Food Control & Civil Aviation Food Safety",
            scopeAndRequirements = listOf(
                "Multi-Zone Pressure Cascade: High-Care Cold Meal Assembly (+15 Pa) → Blast-Chiller / Cook-Chill Corridor (+5 Pa) → Hot Bulk Cooking Zone (−10 Pa) → Dishwash & Atlas Trolley Wash Bay (−20 Pa).",
                "Zero Cross-Contamination: Hygienic separation prevents cooking oil aerosols, steam, and raw warewash mist from migrating toward airline tray assembly lines.",
                "Sanitary Finish & Access: Continuous seamless stainless steel 304/316L ceilings and canopies, IP65/IP66 wash-down luminaires, and crevice-free cleanable drain channels."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "BESA DW/172 §8, EN 16282-3 & VDI 2052 — Mega-Hub Ventilated Ceilings",
            region = "International Central Production & Flight Kitchens",
            authority = "BESA / CEN / VDI",
            scopeAndRequirements = listOf(
                "High-Bay Ventilated Ceiling Plenums (2.8–3.5 m AFFL): Removes overhead canopy obstructions for automated guided vehicles (AGVs), 40-tray roll-in racks, and Atlas cart trains.",
                "Automated UV-C + Hot-Water Wash Integration: Scheduled nightly detergent wash-down plus continuous UV-C photolysis inside extract plenums keeps long mega-hub duct runs grease-free.",
                "Plume Entrainment Compensation: Applies ceiling height calculation H = Ceiling − 0.90 m with ≥ 300–450 mm extract cassette zone overlap and integrated laminar supply cassettes."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "IMC §507.3, ASHRAE 154 & NFPA 96 — Type I Production & Type II Warewash Tunnels",
            region = "Global Aviation Catering Fire & Mechanical Compliance",
            authority = "ICC / ASHRAE / NFPA / Local Civil Defence",
            scopeAndRequirements = listOf(
                "Trolley Cart Washer & Flight Dishwasher Containment (Type II): Dedicated 316L Condensate Hoods with ≥ 400–450 mm entry/exit overhangs, chevron moisture demisters, direct Ø200–300 mm pigtail spigots, and VFD purge boost.",
                "Multi-Tank Heat Recovery: Flight dishwashers (4,000–8,000 trays/hr) mandate condensing economizers + ≥ 2% sloped welded SS risers drained to floor/trough grease-lint traps.",
                "Type I Hot Line Fire Protection: Dedicated welded risers (≥ 2.54 m/s min, 6.5–8.5 m/s target), UL 300 suppression, and Water Mist isolation for any ethnic charcoal/tandoor lines."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "GCC / Tropical Hub FAHU Conditioning & Multi-Stage Ecology PCU Compliance",
            region = "UAE (Dubai DXB / EKFC), Qatar, Saudi Arabia, Singapore & Major Hubs",
            authority = "UAE Fire & Life Safety Code / SCDF / Airport Environmental Authorities",
            scopeAndRequirements = listOf(
                "100% Conditioned / Dehumidified MUA (21–24 °C): Raw 45–50 °C desert air or 85% RH tropical air is NEVER introduced untreated; FAHU pre-cooled MERV 13/F8 air stops ceiling condensation and chef heat stress.",
                "Centralized Roof/Mezzanine Ecology PCUs: Washable G4 Pre-Filter + Bag + UV-C + Dual-Pass ESP + V-Bank/Cylindrical Activated Carbon + VFD EC/Plug Fan Arrays monitored via BMS/SCADA & DCV sensors."
            )
        )
    )

    val hoodSystemSpecs: List<HoodSystemReferenceSpec> = listOf(
        HoodSystemReferenceSpec(
            hoodType = HoodType.WALL_CANOPY,
            ulNsfClass = "UL 710 Type I / DW172 Canopy / EN 16282-2",
            recommendedApplications = "Wall-backed cooking lines: gas/electric ranges, fryers, charbroilers, woks, tilting bratt pans, and solid-fuel grills.",
            overhangAndHeightRule = "150 mm (light/medium), 250 mm (heavy chargrill/wok), 300 mm (solid fuel) on front + both ends; bottom lip 2.0–2.1 m AFFL (clearance H = 1.0–1.25 m).",
            faceVelocityRange = "0.25–0.55 m/s (DW172) | 0.25–0.50 m/s (SS 53) | 300–550 CFM/ft (ASTM)",
            constructionAndFiltration = "1.2 mm (18-ga) AISI 304/316 stainless steel continuously liquid-tight welded seams, 45° UL 1046 stainless baffle filters, deep grease troughs, UL 300 wet-chemical nozzles.",
            exclusionsAndNotes = "If Solid Fuel / Charcoal is used, Water Mist hood treatment and dedicated welded black-iron riser are mandatory.",
            howItWorks = "Mounted against a structural rear wall above cooking lines; uses listed UL 1046 grease filters, deep grease troughs, and integrated UL 300 fire suppression.",
            bestFor = "Linear cooklines (fryers, griddles, ranges, charbroilers, woks)",
            facilityFit = "Restaurants, QSRs, Palaces, Hotels"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.ISLAND_SINGLE,
            ulNsfClass = "UL 710 Island Type I / DW172 Central Canopy",
            recommendedApplications = "Open-kitchen show suites and central single-bank island cooking lines exposed to cross-drafts on all 4 sides.",
            overhangAndHeightRule = "200–300 mm overhang on all 4 open sides (DW172 factor 1.25×, VDI 1.30×); keep HVAC diffusers ≥ 1.5 m clear of perimeter.",
            faceVelocityRange = "0.35–0.55 m/s across full open canopy face + 0.30–0.51 m/s curtain capture",
            constructionAndFiltration = "Double-skin insulated perimeter skirt (min 500 mm deep), central V-bank UL 1046 baffles, structural ceiling tie-rod suspension, high-temperature LED vapor-tight luminaires.",
            exclusionsAndNotes = "Avoid raw untreated high-velocity perimeter supply air; keep open-kitchen room diffusers ≤ 0.25 m/s.",
            howItWorks = "Suspended over a freestanding cookline open on all 4 sides; requires wider perimeter overhang and higher capture airflow to resist room cross-drafts.",
            bestFor = "Central or open-kitchen live cooking stations",
            facilityFit = "Hotels, Palaces, Live/Show Kitchens"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.DOUBLE_ISLAND,
            ulNsfClass = "UL 710 Back-to-Back Island Type I",
            recommendedApplications = "High-output hotel, banquet, and central production cooking suites arranged back-to-back over central service spines.",
            overhangAndHeightRule = "150–300 mm overhang on all 4 open perimeter sides; dual central exhaust plenums or shared center-divider baffle bank.",
            faceVelocityRange = "0.35–0.50 m/s (DW172 factor 1.20×, VDI 1.25×)",
            constructionAndFiltration = "Back-to-back sloped stainless baffle plenums with full-length grease trough, dual exhaust spigots balanced with volume dampers.",
            exclusionsAndNotes = "Ensure central service spine accommodates gas/water risers, wet-chemical piping, and wash-down manifolds without blocking filter removal.",
            howItWorks = "Suspended over back-to-back cooking lines; handles dual opposing thermal plumes and high simultaneous thermal loads.",
            bestFor = "Large banquets or high-output central kitchen lines",
            facilityFit = "Hotels, Palaces, Mass / Central Kitchens"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.BACKSHELF,
            ulNsfClass = "UL 710 Low-Proximity Backshelf / Pass-Over",
            recommendedApplications = "Light/medium counterlines, salamanders, griddles, and fryers under low structural ceilings (≤ 2.4 m).",
            overhangAndHeightRule = "Low clearance (H = 0.55–0.90 m above hob); front hood edge may set back 150–250 mm behind front burner edge per UL 710 listing.",
            faceVelocityRange = "High-slot capture velocity (0.50–0.75 m/s at rear slot; 0.90× overall volume vs full canopy)",
            constructionAndFiltration = "Reinforced rear pass-over shelf (stainless structural gussets), heavy-duty rear vertical baffle bank, recessed grease tray.",
            exclusionsAndNotes = "PROHIBITED over chargrills, wok ranges, or solid-fuel/wood equipment due to tall radiant plumes spilling past front edge.",
            howItWorks = "Low-profile hood mounted close to appliances and closed at the rear; captures cooking plumes early with lower exhaust airflow than tall canopies.",
            bestFor = "Tight ceiling heights or compact line stations",
            facilityFit = "QSRs, Hotels, Space-Constrained Kitchens"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.EYEBROW,
            ulNsfClass = "UL 710 / IMC §507 Door-Capture Eyebrow Canopy",
            recommendedApplications = "Directly above combi-oven, deck-oven, pizza-oven, and rack-washer / pass-through dishwasher doors.",
            overhangAndHeightRule = "Extend 150–300 mm beyond door width and 450–700 mm front projection above upper door lip (low face clearance above door top).",
            faceVelocityRange = "0.35–0.55 m/s at door-capture face (intermittent flash heat & steam burst capture)",
            constructionAndFiltration = "Compact welded SS 304/316 overhang hood with angled baffle or demister plate (non-grease oven/washer) and condensation gutter.",
            exclusionsAndNotes = "Not rated for open-top fryers, ranges, or freestanding charbroilers; ensure door swing clears hood underside.",
            howItWorks = "Compact canopy mounted directly above an oven or dishwasher door to intercept intermittent heat and flash steam bursts the instant the door opens.",
            bestFor = "Combi/deck ovens and dishwashing doors",
            facilityFit = "Hotels, Hospitals, Restaurants"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.PASSOVER,
            ulNsfClass = "UL 710 / NSF 2 Dual-Face Passover Counter Canopy",
            recommendedApplications = "Counter-height plating counters, salamander passes, carving stations, and expediting pass-through lines.",
            overhangAndHeightRule = "150–250 mm overhang on both open kitchen and dining pass faces; keep pass counter airflow balanced to avoid cooling plated dishes.",
            faceVelocityRange = "0.28–0.42 m/s across pass-through capture aperture (low noise ≤ NC 42)",
            constructionAndFiltration = "Double-sided stainless pass-through canopy with recessed baffle bank, integral food-safe heat lamp/gantry rail, and clear acoustic fascia.",
            exclusionsAndNotes = "Keep kitchen negative (-5 to -10 Pa vs dining) and prevent HVAC supply jets from blowing horizontally through the open pass.",
            howItWorks = "Configured over counter-height pass-through stations with two open faces so chefs and servers can transfer plated food safely between cooking and service sides.",
            bestFor = "Plating counters and server pass-through lines",
            facilityFit = "Restaurants, Hotels, Palaces"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.VENTILATED_CEILING,
            ulNsfClass = "DW172 §8 / VDI 2052 / EN 16282-3 Ventilated Ceiling",
            recommendedApplications = "Open-plan show kitchens, large central production blocks, culinary academies, and flight catering kitchens needing unobstructed headroom.",
            overhangAndHeightRule = "Ceiling installation height (2.10–4.00 m AFFL) governs plume rise H = Ceiling − 0.90 m; extend extract cassettes ≥ 300–450 mm past equipment footprint.",
            faceVelocityRange = "0.28–0.45 m/s across extract cassette zone (1.30–1.35× plume entrainment factor)",
            constructionAndFiltration = "Continuous wall-to-wall AISI 304 stainless steel ceiling plenum: alternating cyclone/baffle extract cassettes, UV-C / Water Wash manifolds, perforated laminar supply cassettes, sealed 500+ lux LED panels.",
            exclusionsAndNotes = "Higher ceiling heights exponentially increase entrainment airflow; NOT recommended directly over open solid-fuel wood/charcoal fires without a local UL 710 capture shroud.",
            howItWorks = "Continuous ceiling-plane exhaust grid with integrated grease/vapor filter plenums and ductwork instead of low hanging canopies.",
            bestFor = "Large, open, or reconfigurable production rooms",
            facilityFit = "Hotels, Palaces, Hospitals, Mass Kitchens"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.CONDENSATE_HOOD,
            ulNsfClass = "IMC §507.3 Type II Moisture / Condensate Canopy",
            recommendedApplications = "Exclusively for Warewashers: pass-through dishwashers, conveyor/flight dishwashers, high-pressure pot washers, and trolley/cart washers.",
            overhangAndHeightRule = "200 mm (standard dishwasher), 350 mm (HP pot/tray washer), ≥ 400 mm (walk-in trolley/cart washer) overhang; minimum 450–600 mm deep front apron.",
            faceVelocityRange = "0.35 m/s (standard) to 0.55–0.65 m/s (HP steam trolley/pot door-open purge)",
            constructionAndFiltration = "Baffle-FREE stainless Type 304/316L canopy with 4-sided sloped perimeter condensate trough, 25 mm indirect floor drain (≥ 2% slope), and chevron moisture demisters.",
            exclusionsAndNotes = "STRICT MUTUAL EXCLUSION: Grease-producing cooking equipment is strictly prohibited under Type II Condensate Hoods.",
            howItWorks = "Captures steam and moisture using internal condensation baffles/channels and drains condensed water safely to indirect floor waste; not rated for heavy grease.",
            bestFor = "Dishwashers, steam kettles, steamers",
            facilityFit = "Hospitals, Hotels, Institutional Kitchens"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.TYPE_II_HEAT_EXHAUST,
            ulNsfClass = "IMC §507.3 / ASHRAE 154 Type II Heat & Exhaust-Only Canopy",
            recommendedApplications = "Non-grease electric/gas deck ovens, proofing/holding cabinets, steam tables, espresso/beverage bars, and dry sensible-heat zones.",
            overhangAndHeightRule = "150–200 mm front and side overhang; bottom rim 2.00–2.10 m AFFL (no heavy grease baffle pressure drop).",
            faceVelocityRange = "0.25–0.35 m/s canopy face capture (150–325 CFM/ft)",
            constructionAndFiltration = "Welded/sealed SS 304/316L Type II exhaust plenum without grease baffle banks; optional stainless demister vanes if light steam is present.",
            exclusionsAndNotes = "STRICTLY PROHIBITED over fryers, griddles, charbroilers, woks, or any grease/smoke-producing cooking equipment (requires Type I UL 710 hood).",
            howItWorks = "Removes sensible heat, light fumes, or steam from non-grease or low-grease equipment without heavy grease baffle filters.",
            bestFor = "Non-grease ovens, warmers, general heat zones",
            facilityFit = "Hospitals, Hotels, Cafeterias"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.WATER_MIST_WASH_HOOD,
            ulNsfClass = "UL 710 / NFPA 96 Ch. 14 Water-Mist & Wash-Down Type I Canopy",
            recommendedApplications = "Solid-fuel wood/charcoal grills, Josper ovens, clay/charcoal tandoors, open-flame rotisseries, and 24/7 heavy grease cooklines.",
            overhangAndHeightRule = "≥ 250–300 mm front & side overhang; dedicate welded 1.6 mm black-iron or 1.2 mm SS riser for solid fuel.",
            faceVelocityRange = "0.45–0.55 m/s (DW172 Heavy/Extra-Heavy) + continuous water-mist spray bar cooling",
            constructionAndFiltration = "Heavy-duty UL 1046 spark-arrestor baffles, high-pressure stainless mist/wash nozzles (2–4 bar), sloped self-draining plenum to grease interceptor, automatic wash control panel.",
            exclusionsAndNotes = "Requires hot/cold potable water supply, backflow preventer, and trapped floor/grease-interceptor drain; keep water mist active whenever charcoal/wood embers burn.",
            howItWorks = "Uses fine water mist/spray inside the plenum to cool hot exhaust gases, quench flying sparks/grease ignition, and automate grease wash-down.",
            bestFor = "Solid fuel, charcoal, wood, or high-heat tandoors",
            facilityFit = "Hotels, Palaces, Specialty Restaurants"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.ADVANCED_FILTRATION_HOOD,
            ulNsfClass = "UL 710 / EN 16282-6 UV-C / Ozone / ESP / Carbon Filtration Hood",
            recommendedApplications = "Dense urban podiums, high-rise restaurants, hotel show kitchens, and sensitive residential/heritage discharges with strict odor/grease abatement limits.",
            overhangAndHeightRule = "150–250 mm overhang per cooking duty; leave removable cartridge access clearance on front/ends.",
            faceVelocityRange = "0.30–0.50 m/s tuned to UV-C/ESP residence time (≥ 0.25 s UV dwell inside plenum)",
            constructionAndFiltration = "Primary UL 1046 cyclone/baffle grease arrestor → integrated 254 nm/185 nm UV-C photolysis lamps, ozone or dual-stage ESP ionizer cells, and/or activated carbon odor modules with pressure & door interlocks.",
            exclusionsAndNotes = "UV-C/Ozone lamps and ESP high-voltage cells MUST interlock to baffle-presence switches and airflow differential switches (never use UV-C alone over live solid-fuel sparks without water-mist arrest).",
            howItWorks = "Integrates ultraviolet light (UV-C), ozone, electrostatic precipitation (ESP), or activated carbon directly inside the hood to break down grease aerosol and odors.",
            bestFor = "Strict odor limits, high-rise discharge, or dense urban sites",
            facilityFit = "Hotels, High-Rise Restaurants, Palaces"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.VENTLESS_RECIRCULATING,
            ulNsfClass = "UL 710B / NFPA 96 §14.4 Self-Contained Ventless (Recirculating) Hood",
            recommendedApplications = "Mall kiosks, airport concourses, heritage retrofits, food courts, and pop-up QSR stations lacking exterior exhaust duct shafts (ELECTRIC APPLIANCES ONLY).",
            overhangAndHeightRule = "Strict factory UL 710B canopy envelope & height clearance; high internal static pressure (650–900+ Pa across multi-stage filters).",
            faceVelocityRange = "0.30–0.45 m/s capture across electric cookline (no exterior grease riser)",
            constructionAndFiltration = "Self-contained 4-stage filtration (UL 1046 Baffle/Mesh → Electrostatic/MERV → H13 HEPA → Pelletized Activated Carbon) + FACTORY-INBUILT UL 300/300A automatic wet-chemical fire suppression + filter-presence & DP lockout switches.",
            exclusionsAndNotes = "GAS & SOLID FUEL PROHIBITED: CO, NO₂ & flue heat pass straight through HEPA/carbon filters and risk carbon ignition. Inbuilt UL 300 suppression is MANDATORY.",
            howItWorks = "Self-contained multi-stage filtration (baffle/mesh, HEPA/particulate, charcoal/odor) with factory-interlocked inbuilt UL 300 suppression; recirculates filtered air where ductwork isn't feasible.",
            bestFor = "Locations without exterior duct routes, subject to local code and electric appliance limits",
            facilityFit = "QSRs, Kiosks, Mall/Retrofit Units"
        ),
        HoodSystemReferenceSpec(
            hoodType = HoodType.OUTDOOR_PATIO,
            ulNsfClass = "UL 710 Outdoor / Marine-Grade AISI 316L Patio Exhaust Canopy",
            recommendedApplications = "Covered outdoor resort terraces, poolside grill stations, pizza/tandoor patios, and beachfront hospitality venues.",
            overhangAndHeightRule = "≥ 250–350 mm enlarged overhang on all exposed sides + perimeter drop-curtain / wind-shield side cheeks (+32–35% airflow margin for crosswinds).",
            faceVelocityRange = "0.40–0.60 m/s high-capture velocity to overcome ambient breeze turbulence",
            constructionAndFiltration = "Corrosion-resistant AISI 316L marine-grade stainless steel, IP65/NEMA 4X weather-sealed fan/lighting electricals, UL 1046 baffles, deep grease containment, and weatherproof outdoor UL 300 suppression enclosure.",
            exclusionsAndNotes = "Standard 430/304 mild outdoor finishes corrode quickly near salt air/pools; avoid open uncovered installations without overhead rain canopy protection.",
            howItWorks = "Corrosion-resistant stainless-steel exhaust hood built for covered outdoor cooking zones exposed to weather, salt air, and crosswind gusts.",
            bestFor = "Outdoor grills, pizza ovens, covered patio stations",
            facilityFit = "Resorts, Hotels, Casual Restaurants"
        )
    )

    // =========================================================================
    // MARINE GALLEY HOODS & KITCHEN STANDARDS (US, EUROPE & GLOBAL MARITIME)
    // =========================================================================

    val marineUsAndEuropeRegulations: List<RegulationStandardSpec> = listOf(
        RegulationStandardSpec(
            codeTitle = "IMO SOLAS Chapter II-2, Regulation 9.7.5 (Galley Exhaust Ducts)",
            region = "Global / Europe / International Flag States",
            authority = "International Maritime Organization (IMO)",
            scopeAndRequirements = listOf(
                "Mandatory A-60 class fire-insulated structural enclosures where galley exhaust ducts pass through accommodation spaces, service spaces, or spaces containing combustible materials.",
                "Ductwork fabricated from minimum 1.5 mm–2.0 mm thick welded steel (or AISI 316L marine stainless) with liquid-tight continuous welds.",
                "Requires TWO remote-controlled fire/smoke dampers: one fitted near the lower inlet (hood collar) and one at the upper end/machinery boundary, both operable from outside the galley and bridge/safety center.",
                "Grease trap fitted inside hood/lower duct, easily removable cleanout hatches at ≤ 3.0 m intervals & every change of direction, and fixed internal fire-extinguishing inside hood & duct.",
                "Exhaust fan control MUST have remote shutdown switches located immediately outside galley exits."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "USPHS / CDC Vessel Sanitation Program (VSP 2025 Manual) & FDA Marine Food Code",
            region = "United States (Cruise, Ferry & Foreign-Flag Calling US Ports)",
            authority = "U.S. Public Health Service / Centers for Disease Control",
            scopeAndRequirements = listOf(
                "Strict marine food-hygiene compliance: all galley hoods, ventilated ceilings, and filters must be smooth, non-absorbent, corrosion-resistant (304/316L stainless), free of exposed bolts, open seams, or crevices.",
                "Internal hood seams and condensate troughs must have continuous cove radii (≥ 6 mm / 1/4\") polished to #4 sanitary finish for swab-clean inspection.",
                "Grease filters/baffles must be easily removable without tools, machine-washable, and angled ≥ 45° draining into removable collection cups—mesh filters are strictly prohibited.",
                "Hood fire-suppression piping/nozzles must be stainless steel chrome-plated or recessed behind smooth cleanable shrouds with zero drip risk over exposed food."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "USCG 46 CFR Subchapters H, J & T + NFPA 301 / 302 + NFPA 96 (Marine)",
            region = "United States (US-Flagged Vessels & Offshore Platforms)",
            authority = "U.S. Coast Guard & National Fire Protection Association",
            scopeAndRequirements = listOf(
                "46 CFR §72.05 & §76 / NFPA 301: Enforces A-60 fire-boundary duct routing, USCG Type-Approved A-60 marine fire dampers, and emergency shutoff of fuel gas/electric cookline upon extinguishing discharge.",
                "UL 710 Marine & UL 300: Automatic wet-chemical or fixed fine water-mist fire suppression system protecting hood plenum, filters, cooking surfaces, and exhaust riser.",
                "ABS (American Bureau of Shipping) Steel Vessel Rules Part 4-6-4 / 4-7-2: Requires flameproof watertight dampers, marine-grade fan motors (IEEE 45 / IP56), and grease duct drain slopes away from electrical panels."
            )
        ),
        RegulationStandardSpec(
            codeTitle = "EU Marine Equipment Directive (MED 2014/90/EU — Wheelmark) & EN 16282",
            region = "Europe (EU / EEA Flag Vessels, Cruise Ships & Yachts)",
            authority = "European Maritime Safety Agency (EMSA) / Notified Bodies",
            scopeAndRequirements = listOf(
                "MED Wheelmark Certification: Galley fire dampers (A-60 rated), duct insulation blankets, fire-detection heads, and fixed hood/duct water-mist or foam extinguishing nozzles MUST carry the EU Wheelmark.",
                "Classification Society Rules — DNV (RU-SHIP Pt.4 Ch.6), Lloyd's Register (Pt.5 Ch.14), Bureau Veritas (NR467 Pt.C): Mandate independent dedicated galley exhaust fans separated from accommodation ventilation.",
                "UK MCA (Maritime & Coastguard Agency MGN 614 / MSN 1666) & EN 16282 (2026): Combines thermal-plume airflow sizing with heat-recovery energy efficiency and crew thermal-comfort limits (≤ 26–28 °C ambient at galley range line)."
            )
        )
    )

    val marineGalleyTechnicalSpecs: List<MarineTechnicalSpecBlock> = listOf(
        MarineTechnicalSpecBlock(
            categoryTitle = "1. Marine Metallurgy, Hygiene & Anti-Roll Construction",
            specs = listOf(
                "Casing Material: Heavy-gauge AISI 316L (1.4404) marine stainless steel (1.5 mm canopy shell / 2.0 mm plenum & spigots) resisting chloride salt-mist corrosion.",
                "Sanitary Finish (USPHS VSP): #4 satin grain, continuous TIG welds ground flush, coved internal corners (≥ 6 mm radius), silicone/mastic prohibited inside food/grease zones.",
                "Dynamic Roll/Pitch Geometry (15°–22.5° Heel): Deep 450–500 mm perimeter capture skirt and 200–300 mm open-side overhang prevent buoyant plumes escaping when vessel rolls.",
                "Anti-Slosh Grease & Condensate Troughs: Perimeter 50×50 mm welded gutter fitted with spring-check / lockable ball-valve drains (≥ 25 mm 316L pipe) routed to deck-level grease trap."
            )
        ),
        MarineTechnicalSpecBlock(
            categoryTitle = "2. Filtration, Fire Suppression & A-60 Boundary Dampers",
            specs = listOf(
                "Grease Separators: UL 1046 / EN 16282-6 marine-locked stainless baffle or cyclone cartridges with spring-tension anti-vibration latches (tested 5–50 Hz shipboard vibration).",
                "Fixed Extinguishing (SOLAS / UL 300 / MED): Integrated dual-agent Water Mist or Wet Chemical manifold protecting plenum, filter face, duct collar, and each fryer/range/griddle; automatic electric/gas shunt-trip interlock.",
                "Water-Wash & UV-C Marine Option: Hot fresh-water + biodegradable detergent plenum wash-down manifold (scheduled nightly at sea) reduces manual duct scraping and grease fire load.",
                "Dual Remote Fire Dampers: Two SOLAS-compliant A-60 fire/smoke dampers (hood inlet + upper boundary) with pneumatic/electric actuators, thermal fusible links (72–141 °C), and Bridge Mimic Panel open/closed limit switches."
            )
        ),
        MarineTechnicalSpecBlock(
            categoryTitle = "3. Marine Airflow, Ductwork & Galley Pressure Balance",
            specs = listOf(
                "Design Capture & Face Velocity: 0.45–0.65 m/s across hood face (15–20% higher than land equivalents to resist cabin A/C cross-drafts and vessel motion).",
                "Welded Risers & Velocity: Dedicated 2.0 mm black-steel or 316L liquid-tight welded duct; design transport velocity 7.0–9.5 m/s; wrapped in 50–100 mm certified A-60 marine mineral wool.",
                "Marine Extraction Fans: Spark-resistant non-ferrous aluminum/316L impeller, IP56 / IEEE 45 marine-duty motor mounted out-of-airstream or in protected weatherdeck fan house (F400 high-temp option).",
                "Supply / Make-Up Air Balance: 80–85% pre-cooled dehumidified marine FAHU air (with salt-mist demister louvers at intake) maintaining −15 to −25 Pa negative pressure vs passenger mess/corridors; ≤ 20% gentle front-face perforated supply where marine overhead height is restricted."
            )
        ),
        MarineTechnicalSpecBlock(
            categoryTitle = "4. Special Marine Galley Appliances (Low-Ceiling & Motion-Safe)",
            specs = listOf(
                "Storm-Rail Induction Ranges & Griddles: Fitted with adjustable stainless sea-rails/pot-fiddles and high-efficiency heat output reducing radiant galley heat by 40%.",
                "Marine Latch-Lock Combi Steamers & Convection Ovens: Heavy-duty positive-latch doors preventing steam bursts during vessel pitch; dedicated Condensate Hood / direct condenser vent.",
                "Marine Deep Fat Fryers & Tilting Braising Pans: Equipped with sealed splash lids, automatic tilt locks, low-oil/232 °C thermal safety trip, and integrated dump valves.",
                "Marine Dishwashers & Pot Washers: High-pressure 82–85 °C sanitization under Type II 316L Condensate Hood with chevron mist-eliminators and direct scupper drain."
            )
        )
    )

    // =========================================================================
    // AIRLINE & FLIGHT CATERING KITCHENS (e.g. EMIRATES FLIGHT CATERING / EKFC)
    // =========================================================================

    val flightCateringSystemBlocks: List<FlightCateringSystemBlock> = listOf(
        FlightCateringSystemBlock(
            systemTitle = "1. Flight-Hub Ventilated Ceiling & Zoning Architecture (EKFC Standard)",
            subtitle = "Mega-scale central production (100,000–250,000+ meals/day) • Zero-obstruction overhead clearance for AGVs & Atlas galley carts",
            technicalSpecs = listOf(
                "Full-Zone Stainless Ventilated Ceiling (2.8–3.5 m AFFL): Eliminates low-hanging canopy drops so automated guided vehicles (AGVs), tall 40-tray oven racks, and flight cart trains pass freely without collision.",
                "Automated UV-C + Hot-Water Wash Ceiling Cassettes: Modular 304/316L ceiling extract plenums with cyclone grease cartridges, UV-C photolysis lamps (breaking down vapour aerosols inside duct runs), and nightly automated detergent wash cycles.",
                "Strict ISO 22000 / HACCP / Dubai Municipality Pressure Cascade: High-Care Cold Plating / Meal Assembly (+15 Pa) → Blast-Chill Corridor (+5 Pa) → Hot Production Kitchen (−10 Pa) → Dishwash & Trolley Cart Wash Bay (−20 Pa).",
                "GCC / Tropical Hub FAHU Pre-Cooling: In 45–50 °C desert hubs (e.g., Dubai DXB EKFC) or humid Asian hubs (Singapore SATS), supply 100% chilled, dehumidified, MERV 13/F8-filtered MUA (21–24 °C) through perforated ceiling supply panels at ≤ 0.22 m/s—never raw outdoor air.",
                "Centralized Ecology PCUs &BMS/SCADA Integration: Roof/mezzanine Pollution Control Units (Washable Pre-Filter + Bag + UV-C + Dual-Pass ESP + V-Bank/Cylindrical Carbon + VFD Plug Array) linked to DCV thermal/optical sensors."
            )
        ),
        FlightCateringSystemBlock(
            systemTitle = "2. Industrial Dishwashing, Flight Warewashing & Trolley / Cart Washers",
            subtitle = "Continuous 24/7 sanitization at 82–90 °C • Zero-spillage pressurized steam containment",
            technicalSpecs = listOf(
                "Automated Airline Trolley / Atlas Cart Washer Tunnels (60–180 Carts/Hr): Walk-in / conveyor-driven tunnels blasting full-size & half-size Atlas galley carts with 3–6 bar recirculated detergent jets and 85–90 °C live steam + high-velocity air-knife blow-off dryers.",
                "Trolley Cart Washer Hood & Spillage Control: Dedicated Type II AISI 316L Condensate Canopy with ≥ 400–450 mm entry/exit overhangs, 500–600 mm deep capture aprons, automated rapid-roll steam-lock doors or air curtains, chevron moisture demisters, and VFD purge boost (0.55–0.65 m/s face capture).",
                "Direct Machine Pigtail Exhaust + Heat-Recovery Economizers: Connect Ø200–300 mm stainless machine venturi spigots directly to welded liquid-tight Type II risers (sloped ≥ 2% back to trench drains) capturing latent steam before doorway opening.",
                "Multi-Tank Flight Dishwashers (4,000–8,000 Trays/Hr): Casserole, porcelain, and rotable tray washers equipped with condensing steam heat-recovery coils pre-heating incoming cold rinse water and reducing exhaust plume moisture load by 35–45%.",
                "High-Pressure Pot, Crate & Utensil Sanitization Washers: 2.5–4.0 bar wash chambers with automatic hood-interlocked VFD boost ramps (+40% exhaust speed 3 s prior to cycle end / door lift) eliminating flash-steam condensation on facility ceilings."
            )
        ),
        FlightCateringSystemBlock(
            systemTitle = "3. Flight Catering Culinary Production Ventilation Zones",
            subtitle = "Multi-cuisine First/Business/Economy bulk cooking & rapid cook-chill thermal transfer",
            technicalSpecs = listOf(
                "40-Tray Roll-In Combi-Oven & Atlas Rack Banks: Heavy steam/grease release on rack roll-out; install ≥ 350 mm front hood overhang (or ventilated ceiling high-capture plenum) with stainless drain gutter.",
                "Steam-Jacketed Boiling Kettles (150–500 L) & Automated Sauce Cookers: Continuous high-moisture steam plumes; specify baffle-free demister or high-flow Type I/II plenum with floor trench drain directly beneath pivot spout.",
                "Continuous Belt Sear Grills, Industrial Bratt Pans & Fryer Lines: Heavy convective oil aerosol load; protect with UL 1046 cyclone extract cassettes + UV-C + Water Wash to prevent grease buildup inside high-bay ceiling plenums.",
                "Multi-Regional Carrier Specialties (Emirates / Global Routes): Dedicated heavy-duty zones for High-Pressure Jet Wok batteries (Asian routes), Clay/Gas Tandoors & Dum Biryani Bhattis, Indian Automatic Chappathi Conveyor machines, and Charcoal/Gas Robata grills (Water Mist + dedicated black-iron riser for solid fuel).",
                "Blast-Chiller & Cook-Chill Interfaces: Place thermal air-lock vestibules between 85 °C cooking lines and +3 °C blast chillers so humid cooking exhaust is never drawn into refrigeration evaporator coils."
            )
        )
    )

    val marineGalleyEquipmentList: List<SpecialFacilityEquipmentSpec> = listOf(
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Storm-Rail Induction Range (4/6-Zone, 440V 3Ph)",
            thermalPowerRange = "18–32 kW",
            typicalDimensionsMm = "900 × 850 mm",
            recommendedCoeff = "1.15×",
            hoodAndExhaustRequirement = "AISI 316L UL 710 Marine Canopy, ≥ 0.45 m/s face velocity, anti-vibration locked UL 1046 baffles, UL 300 nozzle."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Latch-Lock Combi Steamer Oven (10/20-GN)",
            thermalPowerRange = "19–37 kW",
            typicalDimensionsMm = "950 × 850 mm",
            recommendedCoeff = "1.30×",
            hoodAndExhaustRequirement = "316L canopy w/ 300 mm front overhang, sloped anti-slosh gutter, lockable 25 mm drain valve + USPHS coved welds."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Deep Fat Fryer w/ High-Limit 232°C Trip & Splash Lid",
            thermalPowerRange = "16–24 kW",
            typicalDimensionsMm = "600 × 850 mm",
            recommendedCoeff = "1.30×",
            hoodAndExhaustRequirement = "Dedicated UL 300 / MED wet-chemical nozzle, ≥ 0.50 m/s capture, A-60 insulated welded riser & dual remote dampers."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Tilting Braising / Bratt Pan (316L Anti-Slosh Lock)",
            thermalPowerRange = "14–22 kW",
            typicalDimensionsMm = "1000 × 900 mm",
            recommendedCoeff = "1.20×",
            hoodAndExhaustRequirement = "316L canopy w/ ≥ 250 mm overhang, condensate drain trough, F400 / IP56 marine extraction fan."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Griddle / Hotplate w/ Perimeter Splash Guard",
            thermalPowerRange = "12–18 kW",
            typicalDimensionsMm = "800 × 850 mm",
            recommendedCoeff = "1.20×",
            hoodAndExhaustRequirement = "Marine Type I canopy with UV-C / Water Wash option and grease interceptor drain."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Marine Galley High-Temp Warewasher (USPHS 82°C Rinse)",
            thermalPowerRange = "18–30 kW",
            typicalDimensionsMm = "800–2200 × 850 mm",
            recommendedCoeff = "1.45× (HP Steam)",
            hoodAndExhaustRequirement = "Type II 316L Condensate Canopy, ≥ 350 mm overhang, chevron demister vanes, direct pigtail + 25 mm scupper drain."
        )
    )

    val flightCateringEquipmentList: List<SpecialFacilityEquipmentSpec> = listOf(
        SpecialFacilityEquipmentSpec(
            equipmentName = "Automated Airline Trolley / Atlas Cart Washer Tunnel (60–180 carts/hr)",
            thermalPowerRange = "55–95 kW + Steam",
            typicalDimensionsMm = "3600–6500 × 1500 mm",
            recommendedCoeff = "1.70× (HP Steam)",
            hoodAndExhaustRequirement = "Type II 316L portal canopies (≥ 450 mm overhang), direct roof pigtails, chevron demisters, motorized steam-lock doors, VFD purge boost."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Flight-Type Multi-Tank Conveyor Dishwasher (4,000–8,000 trays/hr)",
            thermalPowerRange = "45–85 kW",
            typicalDimensionsMm = "4200–7500 × 1100 mm",
            recommendedCoeff = "1.55× (HP Steam)",
            hoodAndExhaustRequirement = "Integrated economizer condenser + Ø250 mm end-cowl pigtail risers into welded 316L Type II ducting; ≥ 350 mm end skirts."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Flight-Hub Industrial Crate, Casserole & Utensil Washer (3–4 bar HP Steam)",
            thermalPowerRange = "32–48 kW",
            typicalDimensionsMm = "2400 × 1050 mm",
            recommendedCoeff = "1.55× (HP Steam)",
            hoodAndExhaustRequirement = "350 mm overhang Type II Condensate Hood, demister vanes, 2% sloped floor/trough drain, interlocked VFD purge."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "40-Tray Roll-In Atlas Rack Combi-Oven Bank",
            thermalPowerRange = "45–68 kW",
            typicalDimensionsMm = "1250 × 1150 mm",
            recommendedCoeff = "1.35×",
            hoodAndExhaustRequirement = "Ventilated ceiling high-capture cassette or 350 mm overhang Type I/II canopy handling heavy rack-pullout steam burst."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "300L–500L Industrial Steam-Jacketed Boiling Kettle Battery",
            thermalPowerRange = "36–60 kW",
            typicalDimensionsMm = "1500 × 1250 mm",
            recommendedCoeff = "1.35×",
            hoodAndExhaustRequirement = "Continuous open-boil moisture hood / ventilated ceiling cassette + FAHU dehumidified MUA to stop ceiling sweat."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Continuous Belt Sear Grill & Industrial Tilting Bratt Line",
            thermalPowerRange = "48–85 kW",
            typicalDimensionsMm = "2200 × 1100 mm",
            recommendedCoeff = "1.40×",
            hoodAndExhaustRequirement = "Ventilated ceiling cyclone cassettes + UV-C + Automated Water Wash routed to multi-stage Ecology PCU (ESP + Carbon)."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Automated Flight-Catering Rice Cooker & Pasta Boiler Line",
            thermalPowerRange = "24–42 kW",
            typicalDimensionsMm = "1600 × 950 mm",
            recommendedCoeff = "1.30×",
            hoodAndExhaustRequirement = "Dedicated steam-moisture capture cassette with anti-condensation heated/insulated plenum & drain."
        ),
        SpecialFacilityEquipmentSpec(
            equipmentName = "Multi-Regional Ethnic Line (Jet Wok, Tandoor, Automatic Chappathi)",
            thermalPowerRange = "28–72 kW",
            typicalDimensionsMm = "1200–1800 × 950 mm",
            recommendedCoeff = "1.40–1.55×",
            hoodAndExhaustRequirement = "Heavy-duty Type I canopy with Water Mist (if solid fuel/charcoal) or UV-C + Water Wash + dedicated grease riser."
        )
    )

    fun codesForSector(sector: FacilitySector): List<RegulationStandardSpec> = when (sector) {
        FacilitySector.COMMERCIAL_KITCHEN -> commercialKitchenCodes
        FacilitySector.MARINE_GALLEY -> marineUsAndEuropeRegulations
        FacilitySector.FLIGHT_CATERING -> flightCateringCodes
        FacilitySector.ALL_FACILITIES -> commercialKitchenCodes + marineUsAndEuropeRegulations + flightCateringCodes
    }

    fun compliancePackFor(
        sector: FacilitySector,
        country: CountryJurisdiction
    ): FacilityCompliancePack = when (sector) {
        FacilitySector.MARINE_GALLEY -> FacilityCompliancePack(
            sector = FacilitySector.MARINE_GALLEY,
            facilityTypeTitle = "Marine Galley Kitchens (Yachts, Cruise & Offshore Oil Rigs)",
            applicableSpacesSubtitle = "Superyachts, Offshore Accommodation/Oil Rig Galleys, Cruise Ships, Ferries & Merchant Vessels",
            governingCodesList = marineUsAndEuropeRegulations,
            hoodDesignRules = listOf(
                "Canopy Alloy & Finish: AISI 316L stainless steel (1.5–2.0 mm min) polished #4 finish, continuous sanitary TIG welds, ≥ 6 mm internal coved radii, zero exposed screw heads or silicone caulking (USPHS VSP).",
                "Vessel Roll & Pitch Grease Containment: Fit anti-slosh deep perimeter gutters with spring-locked UL 1046 baffle/cyclone filters (mesh filters strictly prohibited) and lockable grease drain valves to deck traps.",
                "Capture Velocity & Hood Overhang: Maintain 0.45–0.65 m/s capture velocity with ≥ 200–300 mm overhangs so cooking fumes stay contained under 15–22.5° vessel roll and offshore platform pitch.",
                "SOLAS II-2 / USCG A-60 Ducts & Dual Dampers: Construct welded ≥ 2.0 mm steel grease ducts wrapped in A-60 fire insulation; provide TWO remote-actuated A-60 fire/smoke dampers (lower hood collar + upper machinery boundary) wired to Bridge mimic panels.",
                "Emergency Isolation & Suppression: Wire external emergency fan shutdown switches outside every galley exit, interlocked to fixed UL 300 / ISO 15371 wet-chemical or Water Mist hood suppression.",
                "Galley Negative Pressure & MUA: Maintain −15 to −25 Pa galley negative pressure relative to mess decks/cabins using marine-grade demisted, pre-cooled, dehumidified FAHU make-up air."
            ),
            dos = listOf(
                "Fabricate all galley hoods in 1.5–2.0 mm AISI 316L with anti-slosh baffles, spring-locked filter latches, and lockable ball-valve grease drains.",
                "Install dual remote-actuated A-60 fire/smoke dampers and automatic fixed extinguishing (UL 300 / ISO 15371) interlocked with galley fuel/power trip and Bridge alarms.",
                "Specify storm-rail induction ranges aboard yachts/offshore rigs where feasible to slash radiant deckhead heat gain by 35–45%.",
                "Provide marine IP56 wash-down motors outside the grease airstream and hinged bolted access hatches at every bend and vertical offset."
            ),
            donts = listOf(
                "Never install wire-mesh grease filters, exposed pop-rivets, unsealed lap seams, or silicone sealants inside USPHS VSP / EU SHIPSAN marine galleys.",
                "Never omit dual SOLAS A-60 fire dampers or bridge fan-stop overrides — unlike land kitchens, SOLAS requires extract fans to stop and A-60 dampers to close on galley fire trip.",
                "Never allow untreated high-salinity humid marine air into galley supply without marine mist eliminators and corrosion-resistant coils."
            )
        )

        FacilitySector.FLIGHT_CATERING -> FacilityCompliancePack(
            sector = FacilitySector.FLIGHT_CATERING,
            facilityTypeTitle = "Flight Catering / Bulk Catering Centers",
            applicableSpacesSubtitle = "Airline Catering Mega-Hubs (e.g., Emirates Flight Catering / EKFC), Bulk Commissaries & High-Capacity Warewash",
            governingCodesList = flightCateringCodes,
            hoodDesignRules = listOf(
                "ISO 22000 / HACCP Multi-Zone Pressure Cascade: High-Care Cold Plating (+15 Pa) → Blast Chill / Assembly (+5 Pa) → Hot Bulk Production (−10 Pa) → Atlas Trolley / Crate Wash Bay (−20 Pa).",
                "High-Bay Ventilated Ceilings (2.8–3.5 m AFFL): Preferred over low drop canopies in bulk flight halls so 40-tray roll-in racks and AGVs travel freely; calculate plume H = Ceiling − 0.90 m with ≥ 350 mm zone overlap.",
                "Atlas Trolley & Flight Dishwasher Type II Hoods: Dedicated 316L baffle-free Condensate Hoods with ≥ 400–450 mm entry/exit overhangs, chevron moisture demisters, 2% sloped gutters, direct pigtail spigots, and VFD door-open purge boost.",
                "100% Conditioned & Dehumidified FAHU MUA: Pre-cool/dehumidify supply air to 21–24 °C (MERV 8 + MERV 13) through ≤ 0.22 m/s laminar ceiling cassettes; prevent ceiling sweat condensation strictly.",
                "Centralized Redundant Ecology PCUs (N+1): Pre-Filter + Bag + UV-C + Dual-Pass ESP + V-Bank/Cylindrical Carbon + VFD Plug Fan Arrays monitored 24/7 via BMS & SCADA."
            ),
            dos = listOf(
                "Segregate Type II steam/warewash tunnels on sloped 2% welded 316L risers with condensing heat-recovery economizers completely separate from Type I grease ESP headers.",
                "Specify automated nightly Water Wash + UV-C inside high-bay ventilated ceilings and continuous-cooking cassettes to run 24/7 with minimal downtime.",
                "Provide air-lock vestibules between hot production / trolley-wash bays and +3 °C cold blast-chiller / plating rooms.",
                "Size dedicated or shared FAHU + PCU banks for continuous peak utilization (φ = 0.85–1.0) with BMS dirty-filter ΔP alarms."
            ),
            donts = listOf(
                "Never introduce raw desert (45–50 °C) or tropical monsoon (>85% RH) outdoor air untreated into flight catering ventilated ceilings—instant condensation violates HACCP.",
                "Never route saturated 85 °C trolley-washer flash steam through dry ESP collector cells or standard carbon beds (causes electrical arcing and carbon blinding).",
                "Never install low canopies that collide with 40-tray roll-in oven racks or tall Atlas catering carts."
            )
        )

        FacilitySector.COMMERCIAL_KITCHEN, FacilitySector.ALL_FACILITIES -> FacilityCompliancePack(
            sector = FacilitySector.COMMERCIAL_KITCHEN,
            facilityTypeTitle = "Commercial Kitchens (Hotels, Restaurants, Hospitals, QSR, Cloud / Dark Kitchens)",
            applicableSpacesSubtitle = "Hotels, Show Kitchens, Restaurants, Hospital Dietary, QSR, Food Courts & Dark / Cloud Kitchen Pods",
            governingCodesList = commercialKitchenCodes,
            hoodDesignRules = listOf(
                "Active Jurisdiction Enforcement: Apply ${country.countryName} (${country.shortCode}) codes — ${country.governingCodes} (Min Face ≥ ${String.format(java.util.Locale.US, "%.2f", country.minFaceVelocityMs)} m/s, Duct ${String.format(java.util.Locale.US, "%.2f", country.minDuctVelocityMs)}–${String.format(java.util.Locale.US, "%.2f", country.maxDuctVelocityMs)} m/s, MUA ${(country.recommendedMakeUpAirRatio * 100).toInt()}%).",
                "DW/172 & IMC Canopy Separation: Type I UL 710 welded SS canopies (1.2 mm SS / 1.5 mm CS) for grease/smoke; Type II Condensate Hoods strictly for non-grease dishwashers/pot/tray washers; dedicated black-iron riser + Water Mist for any solid-fuel/charcoal.",
                "Canopy Overhangs & Height: Min 150 mm (light/medium), 250 mm (heavy chargrill/wok), 300 mm (solid fuel), 200–400 mm (warewashers) at 2.0–2.1 m AFFL bottom lip (plume H = 1.0–1.25 m).",
                "Zero Internal Grease Duct Dampers & Fire Shafts: Never install fusible-link fire dampers in grease ducts (IMC §506.3 / NFPA 96); maintain ≥ 2.54 m/s min transport velocity (6.0–9.0 m/s target) inside 2-hr rated shaft or 450 mm clearance with F400 extract fans.",
                "Supply Air, Diffusers & Pressure Balance: Maintain −5 to −15 Pa negative pressure via 80–90% tempered/conditioned MUA (≤ 0.22–0.25 m/s laminar/displacement diffusers ≥ 1.2 m clear of hood lip) + BS 6173 / NFPA 96 airflow-to-gas proving interlock + UL 300 wet-chemical suppression."
            ),
            dos = listOf(
                "Provide UL 1046 listed stainless baffle or cyclone filters (never wire mesh) and leave cleanable bolted grease-tight access doors every ≤ 3.0 m and at all bends.",
                "Use pre-cooled/tempered FAHU make-up air (20–24 °C) via perforated laminar plenums or displacement diffusers, limiting raw untreated hood induction strictly per outdoor climate.",
                "Group heavy-duty chargrills, woks, and fryers away from pass-through hatches and swinging doors; keep Backshelf hoods strictly off chargrills, woks, and charcoal.",
                "Install full multi-stage Ecology PCUs (G4 + Bag + UV-C + Dual ESP + Carbon) for mall podiums, dark/cloud kitchens, and urban ground-floor outlets."
            ),
            donts = listOf(
                "Never discharge high-velocity 4-way ceiling swirl diffusers or AC jet grilles directly toward any open canopy face (shears thermal plume and spills smoke).",
                "Never combine charcoal/wood solid-fuel exhaust into a shared plenum with standard gas/electric fryers or Type II condensate ducts.",
                "Never let VFD DCV turndown drop grease-duct transport velocity below 2.54 m/s (500 fpm) or allow staff to bypass gas-proving / UL 300 fire-trip interlocks."
            )
        )
    }
}

data class FacilityCompliancePack(
    val sector: FacilitySector,
    val facilityTypeTitle: String,
    val applicableSpacesSubtitle: String,
    val governingCodesList: List<RegulationStandardSpec>,
    val hoodDesignRules: List<String>,
    val dos: List<String>,
    val donts: List<String>
)


