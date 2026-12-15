package com.example.domain

import java.util.UUID

const val APP_CREATOR_NAME = "Sham Haris"
const val CREATOR_BETA_LABEL = "Creator of Beta App: $APP_CREATOR_NAME"

const val CREATOR_SAFETY_DISCLAIMER =
    "Creator Safety & Liability Notice ($CREATOR_BETA_LABEL): The creator of this Beta application (HoodFlow) makes no representations or warranties of any kind, express or implied, regarding the completeness, accuracy, reliability, or suitability of any calculation, hood sizing, supply air recommendation, DCV estimate, or contractor scope of works. All commercial kitchen ventilation designs, fire suppression interlocks, duct velocities, and structural supports must be independently verified, stamped by a qualified licensed Mechanical/MEP Engineer, and approved by the local Authority Having Jurisdiction (AHJ) / Civil Defence / Fire Marshal prior to procurement, fabrication, or installation."

val GENERAL_REPORT_NOTES: List<String> = listOf(
    "Use the Project Hub Print PDF, Export PDF, or Export Excel (.xlsx) controls to generate print-ready engineering documentation.",
    "This calculator is intended solely for general information and educational purposes, and is provided to help decrease the learning curve for those inexperienced in the Commercial Kitchen Ventilation field and to give more experienced users additional reference tools.",
    "The calculator provided is not intended in any way as engineering advice or service, or as a solicitation for any engineering product or service. Any results from use of this calculator may not be applicable or accurate with regard to the individual circumstances, cannot be relied upon for anything, including, without limitation, engineering designs or decisions, and should not be the basis for any action or inaction on your part."
)

enum class AppExperienceMode(
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    USER(
        label = "USER / KEC Mode (Quick Sizing)",
        shortLabel = "USER / KEC",
        subtitle = "Kitchen Equipment Contractor (KEC) & User quick airflow sizing, hood selection, thermal plume check, PCU & Save/Load/Discard."
    ),
    CONSULTANT(
        label = "CONSULTANT Mode (Full Engineering Suite)",
        shortLabel = "CONSULTANT",
        subtitle = "Full MEP engineering suite with Project Hub, 5 Codes & 37 Countries, Duct/Pressure Drop, Thermal CFD, PCU/BMS & Reports."
    )
}

enum class WorkspaceViewMode(val label: String, val shortLabel: String) {
    SCROLL_DOWN("Scroll Down (with Quick Jump)", "Scroll Down"),
    PAGED_SLIDING("Next / Back Sliding Pages", "Paged Sliding")
}

data class UserInterventionNote(
    val id: String = UUID.randomUUID().toString(),
    val section: String,
    val parameterLabel: String,
    val previousValue: String,
    val newValue: String,
    val engineeringImpact: String,
    val isCodeClamped: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AppliancePlumeZone(
    val applianceId: String,
    val applianceName: String,
    val fuelLabel: String,
    val duty: CookingDuty,
    val startXFraction: Float,
    val widthFraction: Float,
    val powerKw: Double,
    val convectiveKw: Double,
    val peakPlumeTempC: Double,
    val centerlineVelocityMs: Double,
    val heatFluxKwM2: Double
)

data class ThermalPlumeCfdResult(
    val zones: List<AppliancePlumeZone> = emptyList(),
    val maxPlumeVelocityMs: Double = 0.0,
    val minPlumeVelocityMs: Double = 0.0,
    val maxPlumeTempC: Double = 24.0,
    val minPlumeTempC: Double = 24.0,
    val totalConvectiveLoadKw: Double = 0.0,
    val hoodFaceVelocityMs: Double = 0.0,
    val captureEfficiencyPct: Int = 98,
    val spillageRiskLabel: String = "Contained",
    val isSpillageSafe: Boolean = true,
    val openSidesExposureLabel: String = "3 open sides (Wall-Backed)",
    val openSidesFactor: Double = 1.00,
    val openSidesCount: Int = 3,
    val cfdSummaryNotes: List<String> = emptyList()
)

enum class CalculationStandard(
    val shortName: String,
    val fullTitle: String,
    val editionLabel: String,
    val region: String,
    val summary: String,
    val formulaSummary: String
) {
    DW172(
        shortName = "DW172",
        fullTitle = "BESA DW/172 Kitchen Ventilation",
        editionLabel = "2018 Latest Edition",
        region = "UK & International",
        summary = "Combines appliance thermal convection plume demand with canopy face velocity minimums and mechanical make-up air balance.",
        formulaSummary = "Q = max(180 · Q_c^(1/3) · (H + 1.7·d_h)^(5/3) · f_hood, V_face · L · W · 3600)"
    ),
    ASTM(
        shortName = "ASTM",
        fullTitle = "ASTM F1704 / F2474 & ASHRAE",
        editionLabel = "Latest Edition",
        region = "North America / Global",
        summary = "Uses capture & containment linear exhaust rates (CFM/ft) scaled by duty class, hood geometry, and mounting height correction above 1.22 m (4 ft).",
        formulaSummary = "Q = L_ft · R_linear(duty, hood) · f_height · 1.69901 [m³/h]"
    ),
    VDI_2052(
        shortName = "VDI 2052",
        fullTitle = "German VDI 2052 / DIN EN 16282",
        editionLabel = "VDI 2052:2017",
        region = "Germany & EU",
        summary = "Thermal plume balance equation using sensible convective appliance load, hydraulic diameter, simultaneity factor, fuel combustion factor, and hood positioning factor.",
        formulaSummary = "V̇ = 180 · (P · f_conv · φ)^(1/3) · (H + 1.7·d_h)^(5/3) · a_hood · f_fuel"
    ),
    SS_53(
        shortName = "SS 53 / 553",
        fullTitle = "Singapore SS 553 / SS 53 & SCDF",
        editionLabel = "SS 553:2016 + SCDF Fire Code 2023",
        region = "Singapore & ASEAN",
        summary = "Determines canopy extraction from mandatory face velocity across plan area (0.25–0.50 m/s) with island multipliers and SCDF Fire Code 2023 perimeter capture checks.",
        formulaSummary = "Q = max(V_face · L · W, V_cap · P_open · H) · f_island · 3600"
    ),
    NFPA_96(
        shortName = "NFPA 96",
        fullTitle = "NFPA 96 Commercial Cooking Exhaust",
        editionLabel = "2024 Latest Edition",
        region = "USA / GCC / International Fire Code",
        summary = "Enforces open-curtain capture velocity and UL-listed linear duty rates alongside mandatory ≥ 2.54 m/s (500 fpm) minimum exhaust duct velocity.",
        formulaSummary = "Q = max(V_curtain · P_open · H · 3600, Q_linear) | V_duct ≥ 2.54 m/s"
    )
}

enum class CountryJurisdiction(
    val countryName: String,
    val shortCode: String,
    val regionGroup: String,
    val governingCodes: String,
    val calculationMethodTitle: String,
    val formulaSummary: String,
    val mappedStandard: CalculationStandard,
    val minDuctVelocityMs: Double,
    val recommendedDuctVelocityMs: Double,
    val maxDuctVelocityMs: Double,
    val minFaceVelocityMs: Double,
    val recommendedMakeUpAirRatio: Double,
    val regulatoryHighlights: List<String>
) {
    UNITED_STATES(
        countryName = "United States",
        shortCode = "US",
        regionGroup = "North America",
        governingCodes = "IMC (Ch. 5), ASHRAE Standard 154, NFPA 96, ASHRAE 62.1 / 90.1",
        calculationMethodTitle = "IMC §507.12 / ASHRAE Std 154 Linear & NFPA 96 Capture",
        formulaSummary = "Q = max(L_ft · R_ASHRAE154 · f_H, V_curtain · A_open) | Duct ≥ 2.54 m/s (500 fpm); ASHRAE 90.1 DCV if > 5,000 CFM",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 11.18,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "IMC Ch. 5 (§506–§509): Type I continuous liquid-tight welded grease ducts (≥ 16 ga carbon steel / 18 ga SS), 450 mm clearance or 2-hr shaft.",
            "NFPA 96: Mandatory ≥ 2.54 m/s (500 fpm) minimum grease duct velocity, UL 300 suppression interlock, and bolted cleanouts every ≤ 3.6 m.",
            "ASHRAE Std 154 & F1704: Capture & containment linear exhaust rates (CFM/ft) by hood type and cooking duty with height correction > 1.22 m (4 ft).",
            "ASHRAE 62.1 / 90.1: Requires ≥ 50% conditioned MUA limits, ≥ 50% DCV/transfer air compliance on hoods > 5,000 CFM, and dining negative pressure."
        )
    ),
    CANADA(
        countryName = "Canada",
        shortCode = "CA",
        regionGroup = "North America",
        governingCodes = "National Building Code of Canada (NBC via provincial codes), ASHRAE 154, ASHRAE 62.1, NFPA 96",
        calculationMethodTitle = "NBC Part 6 / ASHRAE 154 & 62.1 + NFPA 96 Envelope",
        formulaSummary = "Q = max(Q_ASHRAE154, Q_NFPA96_capture, 0.70 CFM/ft²_floor) | Cold-climate tempered MUA & ULC-S1254.6",
        mappedStandard = CalculationStandard.NFPA_96,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.67,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.88,
        regulatoryHighlights = listOf(
            "National Building Code of Canada (NBC Part 6 via provincial amendments): Requires compliance with NFPA 96 & ASHRAE 62.1 for commercial cooking.",
            "ASHRAE 154 & 62.1: Tempered make-up air (heat-recovery strongly recommended for winter ΔT) maintaining slight kitchen negative pressure.",
            "NFPA 96 / ULC Listing: Type I exhaust hoods (ULC-S646 / UL 710), grease filters (ULC-S649), and wet-chemical suppression (ULC/ORD-C1254.6).",
            "Provincial Fire & Gas Safety: Exhaust proving switch interlocks natural gas/propane solenoid and electric shunt-trip breakers."
        )
    ),
    CHINA(
        countryName = "China",
        shortCode = "CN",
        regionGroup = "East Asia",
        governingCodes = "GB 50736 (Civil HVAC Design Code), GB 17713 (Range Hoods & Cooking Fume Extractors), GB 18483 & Local Norms",
        calculationMethodTitle = "GB 50736-2012 §6.3 Face Capture Velocity & Fume Control",
        formulaSummary = "Q = max(V_face_GB50736 · L · W, V_open · P_open · H) · 3600 | V_face 0.50–0.80 m/s; Duct 8–12 m/s; GB 18483 Fume ≤ 1.0–2.0 mg/m³",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 6.00,
        recommendedDuctVelocityMs = 9.00,
        maxDuctVelocityMs = 12.00,
        minFaceVelocityMs = 0.50,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "GB 50736-2012 (§6.3.9–§6.3.13): Hood face/opening velocity ≥ 0.50 m/s (0.50–0.80 m/s typical for Chinese high-heat wok lines) and kitchen 40–60 ACH reference.",
            "GB 17713 & GB 18483 (Cooking Fume Emission): Mandatory oil-fume purification (ESP / UV-C / PCU) achieving ≤ 1.0–2.0 mg/m³ emission depending on city/scale.",
            "GB 50016 (Fire Protection Code): Kitchen exhaust risers segregated from residential shafts, steel duct ≥ 1.5 mm, non-combustible insulation.",
            "Make-Up Air Balance: Supply 80–90% mechanical MUA (partially tempered + hooded/ceiling laminar) keeping kitchen negative pressure vs dining hall."
        )
    ),
    RUSSIA(
        countryName = "Russia",
        shortCode = "RU",
        regionGroup = "Eurasia",
        governingCodes = "SP 60.13330 (Heating, Ventilation & Air Conditioning), SanPiN Sanitary & SP 7.13130 Fire Norms",
        calculationMethodTitle = "SP 60.13330 Convective Plume & Local Exhaust Suction Method",
        formulaSummary = "L = max(180 · Q_conv^(1/3) · (H + 1.7·d_h)^(5/3) · a, 3600 · v_open · F_open) | Class P welded EI 60–120 duct",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 11.00,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "SP 60.13330 (updated SNiP 41-01-2003): Local exhaust hoods calculated from convective heat plume above equipment and open-plane suction velocity (0.30–0.50 m/s).",
            "SP 7.13130 Fire Safety: Grease exhaust ducts require welded Class P (tightness) steel construction with fire resistance rating (EI 30–EI 120) outside kitchen.",
            "SanPiN 2.3/2.4.3590 Hygiene Rules: Separate exhaust systems for thermal cooking lines vs dishwashing/washing zones; washable grease arrestors.",
            "Thermal Balance: Compensated tempered supply air (≥ 80–90% of extract) preventing cold drafts in winter climates and preserving negative balance."
        )
    ),
    INDIA(
        countryName = "India",
        shortCode = "IN",
        regionGroup = "South Asia",
        governingCodes = "National Building Code of India (NBC), IS 3103 (Industrial Ventilation), IS 18271 (Commercial Kitchen Fire Safety), ASHRAE / IMC",
        calculationMethodTitle = "NBC India / IS 3103 Face Capture + IS 18271 / ASHRAE Method",
        formulaSummary = "Q = max(V_face_IS3103 · L · W · 3600, Q_ASHRAE_linear) | V_duct ≥ 7.5 m/s transport; IS 18271 Class K / UL 300 protection",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.60,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "IS 18271 (Fire Safety in Commercial Kitchen — Guidelines): Mandates dedicated Type I welded steel ducts (≥ 1.6 mm MS / 1.2 mm SS), baffle grease filters, and kitchen hood suppression.",
            "NBC India (Part 4 Fire & Life Safety, Part 8 §3 HVAC): Requires fire-compartmented kitchen exhaust shafts, accessible cleanouts, and gas/power shutoff interlocks.",
            "IS 3103 & ASHRAE / IMC Practice: Canopy face velocity 0.25–0.50 m/s paired with linear capture check and tempered/evaporative-cooled MUA (80–85%).",
            "Tandoor & High-Heat Solid Fuel: Dedicated spark-arrestor/water-wash filtration and segregated flue exhaust per IS 18271."
        )
    ),
    BRAZIL(
        countryName = "Brazil",
        shortCode = "BR",
        regionGroup = "South America",
        governingCodes = "ABNT NBR 16401 (HVAC Systems), ABNT NBR 17037 (Indoor Air Quality), Municipal & Fire Codes (NBR 14518 / IT-38), ASHRAE / IMC",
        calculationMethodTitle = "ABNT NBR 16401 / NBR 14518 & ASHRAE / IMC Capture Method",
        formulaSummary = "Q = max(V_face_NBR · L · W · 3600, Q_ASHRAE154) | Duct 7.5–11.0 m/s (≥ 2.54 m/s min); NBR 17037 IAQ compliance",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 11.00,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "ABNT NBR 14518 & Corpo de Bombeiros (e.g., IT-38): Requires continuous-welded ≥ 1.52 mm carbon steel / 1.21 mm SS ducts, fire dampers only where listed, and fixed fire suppression.",
            "ABNT NBR 16401 (Parts 1–3): Governs thermal comfort, air distribution, filtration stages, and energy balance for kitchen make-up air systems.",
            "ABNT NBR 17037 (IAQ in Non-Residential Spaces): Enforces indoor air quality thresholds, CO₂/particulate limits, and clean separation from dining occupancy.",
            "Pollution Control (PCU): Municipal environmental codes frequently require inertial baffles + ESP / carbon odour control on street-level or mall discharges."
        )
    ),
    EUROPEAN_UNION(
        countryName = "European Union (General)",
        shortCode = "EU",
        regionGroup = "Europe",
        governingCodes = "EN 16282 Series (Commercial Kitchen Ventilation Components, incl. 2026 updates)",
        calculationMethodTitle = "EN 16282-1 / EN 16282-2 (2026) Thermal Plume Balance",
        formulaSummary = "V̇ = 180 · (P · f_conv · φ)^(1/3) · (H + 1.7·d_h)^(5/3) · a · f_fuel | EN 16282-6 Aerosol Sep. & EN 16282-8 Fire",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "EN 16282-1 & EN 16282-2 (incl. 2026 updates): Harmonized European thermal-plume airflow calculation for canopies and ventilated ceilings (EN 16282-3).",
            "EN 16282-6 & EN 16282-7: Specifies aerosol separator efficiency (flamed-retardant baffle/cyclone ≥ 95% @ >10 µm) and fire extinguishing integration.",
            "EN 16282-8 (Fire Protection & Ducts): Mandates grease-tight welded ductwork, cleanout hatches, and automatic fuel shutoff on suppression or fan loss.",
            "Supply Air & Ecodesign (ErP): Low-impulse displacement / laminar ceiling MUA (≤ 0.25–0.30 m/s) with heat recovery / VFD DCV energy optimization."
        )
    ),
    SOUTH_AFRICA(
        countryName = "South Africa",
        shortCode = "ZA",
        regionGroup = "Southern Africa",
        governingCodes = "SANS 10400 (Part O Lighting/Ventilation & Part T Fire Protection), SANS 1850 (Commercial Kitchen Ventilation), NFPA 96",
        calculationMethodTitle = "SANS 1850 Face/Capture Velocity + SANS 10400-T / NFPA 96",
        formulaSummary = "Q = max(V_face_SANS1850 · L · W · 3600, V_open · P_open · H · 3600) | 150–300 mm overhang; Duct ≥ 2.54 m/s (target 7.5 m/s)",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "SANS 1850 (Commercial Kitchen Extraction Systems): Prescribes canopy overhang, SS 304 construction, baffle grease filters, and capture/face velocities.",
            "SANS 10400-O (Lighting & Ventilation): Requires mechanical exhaust and balanced filtered make-up air maintaining hygienic negative kitchen pressure.",
            "SANS 10400-T (Fire Protection) & NFPA 96: Enforces fire-rated duct enclosures, continuous welded grease ducts, cleanouts, and automatic fire suppression.",
            "Municipal Fire Clearance: High-heat grills and solid fuel appliances require dedicated spark arrestor / water-mist protection and roof discharge clearance."
        )
    ),
    KENYA_EAST_AFRICA(
        countryName = "Kenya & East Africa",
        shortCode = "KE / EA",
        regionGroup = "East Africa",
        governingCodes = "County/Municipal Building & Fire Authorities referencing NFPA 96 alongside ASHRAE / EN 16282 / DW/172",
        calculationMethodTitle = "NFPA 96 Fire-Capture + DW/172 / EN Thermal Plume Envelope",
        formulaSummary = "Q = max(Q_NFPA96_capture, Q_DW172_plume) | Mandatory NFPA 96 Duct ≥ 2.54 m/s (7.5 m/s design) + UL 300 suppression",
        mappedStandard = CalculationStandard.NFPA_96,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "County / Municipal Fire & Building Approvals (Nairobi, Mombasa, Kampala, Kigali, Dar es Salaam): Commonly mandate NFPA 96 grease-duct fire safety compliance.",
            "Airflow Basis (ASHRAE / EN / DW/172): Governing airflow selected as the conservative maximum of NFPA 96 curtain capture and DW/172 thermal convection plume.",
            "Public Health & NEMA Environmental Rules: Food-grade SS 304 canopy hygiene, grease trap drainage, and PCU/ESP/carbon filtration for urban discharges.",
            "Charcoal / Wood Grills (Nyama Choma / Josper): Exclusive Water Mist spark arrestor + dedicated black-iron welded duct required."
        )
    ),
    OTHER_AFRICA(
        countryName = "Other African Markets (N/W/S Africa)",
        shortCode = "AF",
        regionGroup = "North, West & Southern Africa",
        governingCodes = "Local Municipal Building/Fire Codes, Public Health/Hygiene Rules + Project-Adopted Standards (NFPA 96, ASHRAE 154, EN 16282, DW/172)",
        calculationMethodTitle = "Multi-Code Conservative Envelope (NFPA 96 / ASHRAE 154 / EN 16282 / DW172)",
        formulaSummary = "Q = max(Q_DW172, Q_ASHRAE154, Q_NFPA96) | Duct ≥ 2.54 m/s min (6.5–10.0 m/s optimal) + ≥ 85% filtered MUA",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Regional Harmonization: Applies strictest envelope of NFPA 96 (fire/duct safety), ASHRAE 154 (linear capture), EN 16282 (EU plume), or BESA DW/172.",
            "Local Municipal & Civil Protection Fire Codes: Welded steel Type I risers, 2-hr fire-rated shafts, cleanout doors, and UL 300 / EN 16282-7 suppression.",
            "Public Health & Hygiene Regulations: NSF/EN food-contact SS 304 surfaces, sloped Type II condensate drains, and washable/baffle filtration.",
            "Hot-Climate Make-Up Air: High-ambient filtered/tempered MUA (85–90%) recommended to prevent negative-pressure hot-air ingress through service doors."
        )
    ),
    GCC(
        countryName = "GCC (UAE, KSA, Qatar, Kuwait, Bahrain, Oman)",
        shortCode = "GCC",
        regionGroup = "Middle East (GCC)",
        governingCodes = "UAE Fire & Life Safety Code (Kitchens), Saudi Building Code (SBC 501 / 801), QCDD / QCS, ASHRAE 154, NFPA 96 (Latest Ed.), BESA DW/172",
        calculationMethodTitle = "GCC Civil Defence Envelope (NFPA 96 + ASHRAE 154 + BESA DW/172)",
        formulaSummary = "Q = max(Q_DW172_plume, Q_ASHRAE154, Q_NFPA96_capture) | Duct ≥ 2.54 m/s (target 7.6–10.5 m/s) + Cooled MUA & Ecology PCU",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.88,
        regulatoryHighlights = listOf(
            "UAE Fire & Life Safety Code (DCD / ADCD) & Saudi SBC 501/801 / QCDD: Mandates NFPA 96 welded Type I grease ducts, 2-hr fire-rated enclosures, and UL 300 wet-chemical suppression.",
            "Ecology Unit (PCU) Compliance: Dubai/Abu Dhabi/Riyadh/Doha municipalities typically require multi-stage ESP + Bag/HEPA + Carbon + UV-C odour abatement on commercial discharges.",
            "Gas & LPG Safety Interlock: Civil Defence requires UL-listed airflow proving switch interlocked with kitchen LPG/NG solenoid and electrical shunt-trip.",
            "High-Ambient Cooled MUA (46–50 °C): Supply 85–90% cooled, dehumidified make-up air preserving -10 to -15 Pa kitchen negative pressure."
        )
    ),
    UNITED_KINGDOM(
        countryName = "Britain / UK (DW172)",
        shortCode = "UK",
        regionGroup = "United Kingdom",
        governingCodes = "BESA DW/172 (2018 Latest Ed.), BS 6173 (Gas Safety Interlock), BESA TR/19 Grease, CIBSE Guide B2, UK Building Regs Parts B & F",
        calculationMethodTitle = "BESA DW/172 (2018) Thermal Convection Plume & Face Velocity Method",
        formulaSummary = "Q = max(180 · Q_c^(1/3) · (H + 1.7·d_h)^(5/3) · f_hood · f_fuel, V_face · L · W · 3600) | BS 6173 Interlock + TR/19 Grease",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "BESA DW/172 (2018 Latest Edition): Governing UK thermal plume and canopy face velocity design guide with appliance-specific overhang (150–300 mm).",
            "BS 6173 (Gas Appliances in Catering): Mandatory fail-safe airflow proving interlock on both extract and supply fans before gas solenoid valve energizes.",
            "BESA TR/19 Grease & Building Regs Part B: Liquid-tight stainless/welded ducts with fire-rated cleanout doors every ≤ 3.0 m for periodic wet-film thickness cleaning.",
            "HSE Catering Sheet 23 & Part F: Supply 85% tempered mechanical make-up air via perforated ceiling/displacement plenums maintaining slight negative pressure."
        )
    ),
    AUSTRALIA(
        countryName = "Australia",
        shortCode = "AU",
        regionGroup = "Oceania",
        governingCodes = "NCC (Vol. 1 Part F6 & Fire), AS 1668.2-2024 (Latest Edition Mechanical Ventilation), AS 1668.1-2015 (Fire & Smoke Control), AS 3772",
        calculationMethodTitle = "AS 1668.2-2024 §3.4 Kitchen Exhaust Capture & Thermal Plume Check",
        formulaSummary = "Q = max(V_cap_AS1668.2 · P_open · H · 3600, V_face · L · W · 3600, Q_plume) | AS 1668.1 Welded Duct ≥ 5.0 m/s",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "AS 1668.2-2024 (Latest Edition §3.4): Defines mandatory kitchen exhaust airflow for Type I grease hoods and Type II vapour canopies based on open perimeter capture & appliance duty.",
            "AS 1668.1-2015 & NCC Fire Safety: Requires ≥ 1.2 mm SS / 1.6 mm MS continuously welded grease ductwork, 2-hr fire-rated enclosures, and zero fire dampers inside grease ducts.",
            "Cleanouts & Maintenance (AS 1668.2 / AS 1851): Gasketed bolted access panels at ≤ 3.0 m centres and every change of direction, with sloped grease drainage.",
            "EPA Odour & Smoke Abatement: Urban/mixed-use exhaust discharges require ESP + Carbon filtration and roof discharge separation ≥ 6.0 m from outside air intakes."
        )
    ),
    NEW_ZEALAND(
        countryName = "New Zealand",
        shortCode = "NZ",
        regionGroup = "Oceania",
        governingCodes = "NZBC Clause G4 (Ventilation / G4-VM1) & Clauses C1–C6 (Fire), AS 1668.2 (NZ Modifications), AS 1668.1, NZS 4512",
        calculationMethodTitle = "NZBC G4/VM1 & AS 1668.2 (NZ Modified) Kitchen Capture & Fire Safety",
        formulaSummary = "Q = max(Q_AS1668.2_NZ, Q_DW172_plume) | NZBC C1–C6 Fire-Rated Shaft + Tempered MUA & Fuel Interlock",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "NZBC Clause G4 / G4-VM1 & AS 1668.2: Requires mechanical hood capture sized to remove heat, steam, and cooking aerosols without migration to dining zones.",
            "NZBC Clauses C1–C6 & AS 1668.1: Mandates continuous liquid-tight welded steel kitchen exhaust risers, fire-rated shaft protection, and roof discharge clearances.",
            "Fire Suppression & Fuel Shutoff (AS 3772 / UL 300): Wet-chemical hood suppression interlocked to gas and electrical cooking appliances with extract bypass.",
            "Temperate-Climate MUA: Filtered and tempered mechanical make-up air (85%) at ≤ 0.30 m/s terminal velocity to prevent cold drafts across cooking hobs."
        )
    ),
    SINGAPORE(
        countryName = "Singapore",
        shortCode = "SG",
        regionGroup = "Southeast Asia",
        governingCodes = "SS 553:2016 + Amd (ACMV, ex-SS 53 / CP 13), SCDF Fire Code 2023 (Latest Edition Ch. 7), NEA COP Environmental Health",
        calculationMethodTitle = "SS 553:2016 Canopy Face Velocity & SCDF Fire Code 2023 Capture",
        formulaSummary = "Q = max(V_face_SS553 · L · W · f_island, V_SCDF · P_open · H) · 3600 | SCDF 2023 Welded Duct & UL 300",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "SS 553:2016 (ex-SS 53 / CP 13 ACMV): Enforces canopy face velocity 0.25–0.50 m/s with island multipliers (1.25×) and balanced conditioned make-up air.",
            "SCDF Fire Code 2023 (Ch. 7 Kitchen Exhaust): Mandates continuous welded steel duct (≥ 1.6 mm MS / 1.2 mm SS), 2-hr fire-rated enclosure, no fire dampers inside grease ducts, and UL 300 suppression.",
            "PUB / NEA Environmental Compliance: Urban hawker/restaurant discharges require multi-stage ESP + Carbon PCU air cleaners and grease traps on hood drains.",
            "Automatic Gas/Power Interlock: Extract airflow loss or UL 300 activation must immediately shut off gas supply and electrical cooking circuits per SCDF 2023."
        )
    ),
    GERMANY(
        countryName = "Germany",
        shortCode = "DE",
        regionGroup = "Europe",
        governingCodes = "VDI 2052 (Latest Ed.), DIN EN 16282 (2026), DIN 18869 Series, ASR A3.6 / ArbStättV, MBO / MLüAR Fire Safety",
        calculationMethodTitle = "VDI 2052 / DIN EN 16282 Thermal Convection Plume & DIN 18869",
        formulaSummary = "V̇ = 180 · (P · f_conv · φ)^(1/3) · (H + 1.7·d_h)^(5/3) · a · f_fuel | DIN 18869-5 Aerosol Sep. + MLüAR L90",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "VDI 2052 & DIN EN 16282 (2026): Binding German plume heat-load method balancing appliance convective output, hydraulic diameter, and simultaneity factor φ.",
            "DIN 18869-5 & -7: Mandates flame-arresting cyclone/baffle aerosol separators tested per DIN EN 16282-6 and grease-tight drainage.",
            "MLüAR (Muster-Lüftungsanlagen-Richtlinie): Requires L90 fire-rated shafts for kitchen grease risers outside the kitchen fire compartment.",
            "ASR A3.6 / ArbStättV Workplace Safety: Limits draft velocities at chef stations (≤ 0.20–0.25 m/s) and mandates balanced heat-recovered supply."
        )
    ),
    FRANCE(
        countryName = "France",
        shortCode = "FR",
        regionGroup = "Europe",
        governingCodes = "Règlement de Sécurité ERP (Articles GC 1 à GC 22 — Grandes Cuisines), NF EN 16282 (2026), RSDT Art. 63–66",
        calculationMethodTitle = "French ERP Articles GC 10–11 Smoke/Heat & NF EN 16282 Plume",
        formulaSummary = "Q = max(Q_EN16282_plume, Q_ERP_GC) | Duct Fire-Rated 400°C/2h Fan (F400-120) + 1h Shaft (EI 60)",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.50,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Arrêté du 25 Juin 1980 (Articles GC 1–22 Grandes Cuisines > 20 kW): Governs open vs isolated kitchen compartments, fire dampers, and grease extraction.",
            "Article GC 10–11: Extract fan MUST be rated 400°C / 2 hours (F400-120) with emergency fireman switch and non-combustible ≥ 1.0 mm steel ducts.",
            "NF EN 16282 (2026): European thermal-plume airflow sizing for hoods and ventilated ceilings with tested flame-arresting grease filters.",
            "RSDT (Règlement Sanitaire Départemental Type): Enforces hygienic fresh-air supply rates and negative pressure isolation from dining rooms."
        )
    ),
    ITALY(
        countryName = "Italy",
        shortCode = "IT",
        regionGroup = "Europe",
        governingCodes = "DM 12/04/1996 & DM 08/11/2019 (VVF Gas Kitchen Fire Prevention), UNI 10339, UNI EN 16282 (2026), UNI 8723",
        calculationMethodTitle = "UNI EN 16282 / UNI 10339 Plume + DM 08/11/2019 VVF Safety",
        formulaSummary = "Q = max(Q_UNI_EN16282, V_face_UNI10339 · L · W · 3600) | VVF Gas Interlock & EI 60/120 Duct",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "DM 08/11/2019 (Vigili del Fuoco — Gas Thermal Plants > 35 kW): Mandates permanent kitchen ventilation, gas solenoid interlock on extract fan failure, and REI 60/120 compartments.",
            "UNI EN 16282 & UNI 10339: Defines thermal-plume exhaust flow and minimum air changes per occupant/kitchen class.",
            "UNI 8723 (Gas Catering Appliances): Prescribes interlocked hood evacuation for commercial gas cooklines.",
            "Municipal ASL Hygiene & Acoustic Rules: Requires stainless steel baffle filtration, rooftop stack dispersion, and odour abatement in historic centres."
        )
    ),
    SPAIN(
        countryName = "Spain",
        shortCode = "ES",
        regionGroup = "Europe",
        governingCodes = "CTE DB-SI (Seguridad en caso de Incendio §SI-1 Cocinas Riesgo Especial), RITE (IT 1.1.4.2), UNE-EN 16282 (2026), UNE 100165",
        calculationMethodTitle = "UNE 100165 / UNE-EN 16282 Plume & CTE DB-SI Cocina Riesgo Especial",
        formulaSummary = "Q = max(Q_UNE_EN16282, Q_UNE100165) | Duct 400°C/90min Fan (F400) + EI 60–120 + Suppression > 50 kW",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "CTE DB-SI (§SI-1 Locales de Riesgo Especial): Classifies kitchens > 20/30/50 kW; requires EI 60/90/120 fire separation and automatic hood extinguishing > 50 kW.",
            "UNE 100165 (Climatización de Cocinas) & UNE-EN 16282: Mandates F400-90 exhaust fans, ≥ 0.8 m/s capture zones, and 1.2 mm welded ducts.",
            "RITE (Reglamento de Instalaciones Térmicas en los Edificios): Enforces heat recovery and IDA-class air filtration for make-up air.",
            "Fire Damper Prohibition: CTE DB-SI prohibits fusible-link fire dampers inside Type I grease ducts; shafts must maintain continuous fire rating."
        )
    ),
    NETHERLANDS(
        countryName = "Netherlands",
        shortCode = "NL",
        regionGroup = "Europe",
        governingCodes = "Bbl (Besluit bouwwerken leefomgeving), NEN-EN 16282 (2026), ISSO-publicatie 55, NEN 1087 & Fire Safety WBDBO 60",
        calculationMethodTitle = "NEN-EN 16282 (2026) & ISSO 55 Plume + Bbl 60-Min Fire Shaft",
        formulaSummary = "Q = max(Q_NEN_EN16282, V_face · L · W · 3600) | WBDBO 60 min + Bal. Heat-Recovered MUA",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Bbl (ex-Bouwbesluit) & Brandveiligheid: Requires 60-minute fire-resistant WBDBO shaft separation for commercial grease ducts.",
            "NEN-EN 16282 (2026) & ISSO 55: Standardizes convective heat plume calculations, ventilated ceilings, and flame-arresting grease separators.",
            "Milieubeheer (Activiteitenbesluit / Omgevingswet): Mandates odour/aerosol abatement (ESP / UV-C / Carbon) when discharging near residential windows.",
            "Arbowet Chef Comfort: Low-draft displacement make-up air (≤ 0.20 m/s) with heat recovery required for continuous commercial kitchens."
        )
    ),
    SWITZERLAND(
        countryName = "Switzerland",
        shortCode = "CH",
        regionGroup = "Europe",
        governingCodes = "VKF / AEAI Fire Protection Guideline 24-15 (Commercial Kitchens), SIA 382/1, SN EN 16282 (2026), SUVA Hygiene",
        calculationMethodTitle = "SIA 382/1 & SN EN 16282 Thermal Plume + VKF 24-15 Fire Code",
        formulaSummary = "Q = max(Q_SN_EN16282, V_face · L · W · 3600) | VKF EI 60–90 Grease Duct & SIA 382/1 Heat Recovery",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "VKF / AEAI Guideline 24-15: Mandates non-combustible RF1 welded grease ducts, EI 60/90 enclosures, and automatic suppression for deep fryers/grills.",
            "SIA 382/1 & SN EN 16282 (2026): Governs convective plume calculation, ventilated ceilings, and high-efficiency heat recovery on MUA.",
            "SUVA Occupational Hygiene: Enforces low-draft tempered supply air and capture containment preventing carcinogen cooking-fume exposure.",
            "Cleanout Access: VKF requires liquid-tight inspection openings at ≤ 3.0 m intervals and all bends."
        )
    ),
    NORDICS(
        countryName = "Nordic Countries (SE, NO, FI, DK)",
        shortCode = "NORDIC",
        regionGroup = "Northern Europe",
        governingCodes = "Boverket BBR (SE), TEK17 (NO), Ympäristöministeriön Asetus (FI), BR18 (DK), AMA VVS & Kyla, EN 16282 (2026)",
        calculationMethodTitle = "Nordic AMA VVS / EN 16282 Plume & Cold-Climate Heat Recovery",
        formulaSummary = "Q = max(Q_EN16282_plume, V_face · L · W · 3600) | EI 60–120 Welded Imkanal + ≥ 75% HRU MUA",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.50,
        maxDuctVelocityMs = 10.00,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.88,
        regulatoryHighlights = listOf(
            "BBR (Sweden) / TEK17 (Norway) / BR18 (Denmark) / YM (Finland): Strict EI 60/EI 120 fire-compartmented grease ducts ('Imkanal') without internal fire dampers.",
            "AMA VVS & Kyla + EN 16282 (2026): Combines thermal plume extraction with mandatory Demand Control Ventilation (DCV) and grease separation ≥ 95%.",
            "Sub-Zero Heat Recovery Mandate: Run-around/glycol or rotary heat recovery pre-heats MUA to prevent cold drafts and condensation.",
            "Work Environment Authorities (Arbetsmiljöverket / Arbeidstilsynet): Requires draft-free ≤ 0.20 m/s chef-zone supply and acoustic limits ≤ 55 dB(A)."
        )
    ),
    TURKEY(
        countryName = "Turkey",
        shortCode = "TR",
        regionGroup = "Europe / Middle East",
        governingCodes = "Turkish Fire Protection Regulation §57 (Binaların Yangından Korunması Hakkında Yönetmelik), TS EN 16282 (2026), ASHRAE 154 / NFPA 96",
        calculationMethodTitle = "TS EN 16282 Thermal Plume & Turkish Fire Reg §57 Envelope",
        formulaSummary = "Q = max(Q_TS_EN16282, Q_NFPA96_capture) | §57 Automatic Hood Suppression + 2-hr Fire Shaft",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.60,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Turkish Fire Protection Reg. §57: Mandates automatic wet-chemical hood extinguishing, gas/power shutoff interlock, and fire-rated grease shafts.",
            "TS EN 16282 (2026): Harmonized Turkish standard for commercial kitchen thermal-plume airflow and aerosol separators.",
            "Charcoal Ocakbaşı / Mangal Grills: Dedicated black-iron welded duct (min 1.5 mm) + Water Mist spark arrestor & ESP + Carbon odour control.",
            "Municipal Environmental (Çevre ve Şehircilik): Mall and street-level discharges require multi-stage ESP + Carbon PCU abatement."
        )
    ),
    JAPAN(
        countryName = "Japan",
        shortCode = "JP",
        regionGroup = "East Asia",
        governingCodes = "Building Standards Act (BSL Art. 28 & Order Art. 20-3 / 112), SHASE-S 102, Fire Service Act (Shōbōhō) Kitchen Ducts",
        calculationMethodTitle = "Japan BSL Q = 20–40·K·Fuel + SHASE-S 102 Face Capture Method",
        formulaSummary = "Q = max(V_face_SHASE · L · W · 3600, Q_BSL_fuel_plume) | Shōbōhō Grease Filter, Fire Damper (FD > 1.5mm) & 100mm Insul.",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Building Standards Act (BSL Art. 28 / Order Art. 20-3): Calculates mandatory kitchen exhaust from theoretical combustion waste-gas rate (20–40 × K) or hood face velocity (0.30–0.50 m/s).",
            "Fire Service Act (Shōbōhō) & Fire Prevention Ordinance: Prescribes 1.5 mm stainless/steel grease ducts, ≥ 100 mm rockwool clearance insulation, and listed fire-extinguishing hoods.",
            "SHASE-S 102 (Society of Heating, Air-Conditioning & Sanitary Engineers): Defines grease filter velocity (≤ 1.5 m/s) and make-up air balance (80–90%).",
            "Automatic Suppression & Seismic Support: Requires seismic bracing on suspended canopies/PCUs and interlocked gas shutoff."
        )
    ),
    SOUTH_KOREA(
        countryName = "South Korea",
        shortCode = "KR",
        regionGroup = "East Asia",
        governingCodes = "Korean Building Act & Mechanical Equipment Standards, KOSHA Kitchen Ventilation Guide (OHS Act), NFPC 101 Fire Safety",
        calculationMethodTitle = "KOSHA Capture Velocity (0.50–0.70 m/s) & Korean Mechanical Standards",
        formulaSummary = "Q = max(V_face_KOSHA · L · W · f_hood, V_cap · P_open · H) · 3600 | KOSHA Carcinogen-Fume Control + NFPC Fire Hood",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 11.00,
        minFaceVelocityMs = 0.45,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "KOSHA (Korea Occupational Safety & Health Agency — School & Commercial Kitchen Guide): Mandates 0.50–0.70 m/s capture velocity at cooking surfaces to prevent cooking-fume lung exposure.",
            "Korean Mechanical Equipment Technical Standards: Requires balanced filtered make-up air (80–90%), stainless grease baffles, and VFD flow verification.",
            "NFPC 101 / Fire Safety Standards (Commercial Kitchens): Mandates Type K automatic kitchen hood fire extinguishing over fryers/ranges and welded steel ducts.",
            "High-Heat Gas & Soup Kettles: Dedicated deep-skirt canopies with ≤ 150 mm rear gaps and side screens recommended by KOSHA."
        )
    ),
    HONG_KONG(
        countryName = "Hong Kong",
        shortCode = "HK",
        regionGroup = "East Asia",
        governingCodes = "Cap. 123F Building (Ventilating Systems) Regs, FSD COP Fire Service Installations, FEHD Cap. 132X Hygiene, EPD Air Pollution",
        calculationMethodTitle = "HK FSD / FEHD Canopy Face Capture & Cap. 123F Exhaust Method",
        formulaSummary = "Q = max(V_face_FEHD · L · W · f_island, V_FSD · P_open · H) · 3600 | Cap. 123F + EPD Hydro-Vent / ESP + Carbon",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.35,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Buildings Dept Cap. 123F & FSD COP: Enforces fire-rated compartmented grease ducts (2-hr FRP or 1.6 mm MS / 1.2 mm SS), fire-rated dampers per FSD approval, and UL 300 suppression.",
            "FEHD Restaurant Licensing (Cap. 132X): Requires ≥ 17 m³/h per seat fresh air plus ≥ 0.35–0.55 m/s canopy face capture velocity and cleanable baffle filters.",
            "EPD (Environmental Protection Dept): Urban restaurant discharges must pass through Hydro-Vent water wash or ESP + Activated Carbon PCU removing ≥ 90% smoke/odour.",
            "FSD Annual Inspection: Requires accessible fire-rated cleanout doors and interlock proving airflow prior to Town Gas / LPG valve opening."
        )
    ),
    TAIWAN(
        countryName = "Taiwan",
        shortCode = "TW",
        regionGroup = "East Asia",
        governingCodes = "Building Technical Regulations (§43–45), CNS Standards, Fire Services Act Kitchen Exhaust, EPA Catering Air Pollution Control",
        calculationMethodTitle = "Taiwan Building Tech Regs / CNS Face Capture + EPA Fume Method",
        formulaSummary = "Q = max(V_face_CNS · L · W · f_island, V_open · P_open · H) · 3600 | EPA Catering Particulate/Odour ≥ 80–90%",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 5.00,
        recommendedDuctVelocityMs = 8.00,
        maxDuctVelocityMs = 11.00,
        minFaceVelocityMs = 0.40,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Taiwan EPA Catering Air Pollution Control Regulation: Commercial kitchens ≥ threshold area/seats must install ESP / Wet Scrubber + Carbon odour control with maintenance logs.",
            "Building Technical Regulations (§43–45): Specifies canopy capture ≥ 0.40–0.60 m/s for high-heat Chinese stir-fry/wok lines and welded steel risers.",
            "Fire Services Act: Mandates automatic hood extinguishing systems, stainless grease arrestors, and 1-hr/2-hr fire-rated shaft enclosures.",
            "Make-Up Air Balance: Tempered/cooled MUA (85%) delivered away from wok flames to prevent plume spillover."
        )
    ),
    MALAYSIA(
        countryName = "Malaysia",
        shortCode = "MY",
        regionGroup = "Southeast Asia",
        governingCodes = "UBBL 1984 (2021 Amd), MS 1525 (Energy Efficiency & ACMV), Bomba (JBPM) Fire Safety Guidelines, NFPA 96 / ASHRAE 154",
        calculationMethodTitle = "MS 1525 / UBBL Face Capture & Bomba NFPA 96 Envelope",
        formulaSummary = "Q = max(Q_SS553_face, Q_NFPA96_capture) | Bomba Welded Duct + UL 300 + Kitchen 20–40 ACH Check",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "UBBL 1984 (2021 Amd) & MS 1525: Requires mechanical kitchen extraction maintaining negative pressure and cooled/dehumidified tropical make-up air.",
            "JBPM (Bomba) Fire Requirements: Enforces NFPA 96 welded ≥ 1.6 mm MS / 1.2 mm SS grease ducts, 2-hr fire-rated shafts, and UL 300 kitchen hood suppression.",
            "Municipal DBKL / MBSA Hygiene & DOSH: Mandates SS 304 canopies, baffle filters, grease traps, and ESP + Carbon PCU in malls/shophouses.",
            "Gas Commission (Suruhanjaya Tenaga): Requires airflow proving interlock on LPG/NG manifolds."
        )
    ),
    INDONESIA(
        countryName = "Indonesia",
        shortCode = "ID",
        regionGroup = "Southeast Asia",
        governingCodes = "SNI 03-6572-2001 (Building Ventilation & AC), Permen PUPR Fire Safety, NFPA 96, ASHRAE 154",
        calculationMethodTitle = "SNI 03-6572-2001 Kitchen Face Velocity & NFPA 96 Envelope",
        formulaSummary = "Q = max(V_face_SNI · L · W · f_island, Q_NFPA96_capture) | SNI 20–30 ACH + NFPA 96 Welded Duct",
        mappedStandard = CalculationStandard.SS_53,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.60,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "SNI 03-6572-2001 (Tata Cara Perancangan Sistem Ventilasi & Pengkondisian Udara): Prescribes kitchen exhaust ≥ 20–30 ACH / 0.25–0.50 m/s hood face capture.",
            "Permen PUPR / Damkar Fire Safety & NFPA 96: Requires welded liquid-tight steel ducts, fire-rated vertical shafts, and UL 300 hood fire suppression.",
            "Mall & Commercial High-Rise Practice: Multi-stage ESP + Carbon ecology units required for facade/lower-roof discharges.",
            "Tropical Humidity Control: Conditioned/dehumidified MUA (85%) prevents canopy sweating in 75–92% RH Jakarta/Bali climates."
        )
    ),
    THAILAND(
        countryName = "Thailand",
        shortCode = "TH",
        regionGroup = "Southeast Asia",
        governingCodes = "EIT Standard (Engineering Institute of Thailand — HVAC), Ministerial Reg. No. 39 (Building Control Act), NFPA 96, ASHRAE 154",
        calculationMethodTitle = "EIT HVAC Kitchen Capture & ASHRAE 154 / NFPA 96 Envelope",
        formulaSummary = "Q = max(Q_EIT_ASHRAE154, Q_NFPA96_capture) | Duct ≥ 2.54 m/s (target 7.6 m/s) + UL 300 & LPG Interlock",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "EIT (Engineering Institute of Thailand) HVAC Code & ASHRAE 154: Sizes Type I canopy linear capture for high-heat Thai wok/grill lines.",
            "Ministerial Regulation No. 39 & NFPA 96: Mandates welded steel ducts, 2-hr fire shafts, bolted cleanouts, and UL 300 wet-chemical extinguishing.",
            "BMA / Pollution Control Dept: Shopping malls and dense urban kitchens require ESP + Carbon PCU grease/odour control.",
            "Department of Energy Business (LPG/NG): Requires airflow switch interlocked to gas solenoid shutoff."
        )
    ),
    PHILIPPINES(
        countryName = "Philippines",
        shortCode = "PH",
        regionGroup = "Southeast Asia",
        governingCodes = "RA 9514 Revised Fire Code of the Philippines (IRR §10.2.7.5), Philippine Mechanical Engineering Code (PMEC), IMC / NFPA 96",
        calculationMethodTitle = "RA 9514 §10.2.7.5 / PMEC & NFPA 96 Capture Method",
        formulaSummary = "Q = max(Q_ASHRAE154_PMEC, Q_NFPA96_capture) | RA 9514 Welded ≥ 16 ga Duct + UL 300 Suppression",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "RA 9514 IRR §10.2.7.5 (BFP Fire Code): Explicitly enforces NFPA 96 commercial kitchen hood construction, welded steel ducts, and UL 300 automatic fire suppression.",
            "PMEC (Philippine Mechanical Engineering Code): Governs ASHRAE-aligned linear capture rates, make-up air balance, and fan static verification.",
            "BFP Cleanout & Interlock Inspection: Demands gasketed cleanouts every ≤ 3.6 m and automatic LPG/NG + breaker shunt-trip.",
            "DENR / Mall PCU Requirements: ESP + Carbon filtration mandatory for commercial mall food courts and high-rises."
        )
    ),
    VIETNAM(
        countryName = "Vietnam",
        shortCode = "VN",
        regionGroup = "Southeast Asia",
        governingCodes = "QCVN 06:2022/BXD (National Fire Safety Regulation), TCVN 5687:2024 (Ventilation & AC Design), ASHRAE 154 / NFPA 96",
        calculationMethodTitle = "TCVN 5687:2024 Thermal Plume & QCVN 06:2022/BXD Fire Code",
        formulaSummary = "Q = max(Q_TCVN5687_plume, Q_NFPA96_capture) | QCVN 06 EI 60–120 Grease Duct + Gas/Fire Interlock",
        mappedStandard = CalculationStandard.VDI_2052,
        minDuctVelocityMs = 4.00,
        recommendedDuctVelocityMs = 7.60,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "QCVN 06:2022/BXD (Ministry of Construction Fire Safety): Strictly enforces EI 60–EI 120 fire-resistant kitchen exhaust ducts and compartmentalized shafts.",
            "TCVN 5687:2024 (Latest Ventilation & AC Standard): Uses convective heat-plume balance (VDI/EN-aligned) and mandates negative kitchen pressure balance.",
            "Fire Police (PCCC) Approval: Requires UL 300 / automatic hood extinguishing, 1.5 mm welded steel ducts, and fuel shutoff interlock.",
            "Tropical Humid MUA: Pre-cooled, dehumidified MUA recommended for Hanoi summer and HCMC year-round humidity."
        )
    ),
    MEXICO(
        countryName = "Mexico",
        shortCode = "MX",
        regionGroup = "North / Latin America",
        governingCodes = "CDMX NTC-Instalaciones / Reglamento de Construcciones, NOM-002-STPS Fire Safety, NOM-001-STPS, ASHRAE 154 / IMC / NFPA 96",
        calculationMethodTitle = "Mexico NTC / ASHRAE 154 Linear & NFPA 96 Capture Method",
        formulaSummary = "Q = max(Q_ASHRAE154, Q_NFPA96_capture) | NOM-002-STPS + NFPA 96 Duct ≥ 2.54 m/s & UL 300",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.80,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "NOM-002-STPS & Protección Civil: Enforces NFPA 96 Type I welded steel ducts, cleanout hatches, and UL 300 wet-chemical suppression.",
            "NTC-CDMX & ASHRAE Std 154: Uses linear capture rates (CFM/ft) and low-velocity tempered MUA protecting chef thermal comfort.",
            "NOM-026 / Gas LP & Natural Rules: Mandatory gas solenoid interlock tied to exhaust airflow proving switch.",
            "Environmental SEMARNAT / SEDEMA: High-density commercial districts require grease/smoke ESP + Carbon abatement."
        )
    ),
    CHILE_ANDEAN(
        countryName = "Chile, Colombia & Andean Region",
        shortCode = "CL / CO",
        regionGroup = "South America",
        governingCodes = "OGUC / SEC DS 66 (Chile), NSR-10 Título J/K (Colombia), RNE (Peru), ASHRAE 154 / IMC / NFPA 96",
        calculationMethodTitle = "OGUC / NSR-10 + ASHRAE 154 / NFPA 96 Linear & Capture",
        formulaSummary = "Q = max(Q_ASHRAE154, Q_NFPA96_capture) | SEC DS 66 / NSR-10 Welded Duct + Seismic Bracing",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.80,
        minFaceVelocityMs = 0.25,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "OGUC & SEC DS 66 (Chile) / NSR-10 (Colombia) / RNE EM.030 (Peru): Require mechanical kitchen extraction, fire-rated risers, and gas-hood interlocks.",
            "ASHRAE 154 & NFPA 96 Practice: Continuous welded steel grease ducts ≥ 2.54 m/s (target 7.6 m/s) with UL 300 extinguishing.",
            "Seismic Restraint: High seismic zones along the Andes require seismic bracing on suspended hoods, risers, and rooftop fans.",
            "Altitude Density Correction: High-altitude cities (Bogotá 2,640 m / Quito 2,850 m / La Paz) require fan static pressure density correction."
        )
    ),
    EGYPT_LEVANT(
        countryName = "Egypt & Levant (EG, JO, LB)",
        shortCode = "EG / LEV",
        regionGroup = "Middle East & North Africa",
        governingCodes = "ECP 304 (Egyptian HVAC Code), Egyptian Civil Protection Fire Code, Jordanian/Lebanese Civil Defence, NFPA 96 / ASHRAE 154",
        calculationMethodTitle = "ECP 304 / Civil Defence Envelope (NFPA 96 + ASHRAE 154 + DW/172)",
        formulaSummary = "Q = max(Q_DW172_plume, Q_ASHRAE154, Q_NFPA96) | Welded 1.6mm Duct + Cooled Summer MUA",
        mappedStandard = CalculationStandard.DW172,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "ECP 304 (Egyptian Code for HVAC) & Civil Defence (EG/JO/LB): Adopt NFPA 96 & ASHRAE 154 for welded Type I ducts, 2-hr shafts, and UL 300 suppression.",
            "High-Heat Charcoal Grill Tradition: Shawarma/kebab/charcoal grills require Water Mist spark arrestor + dedicated welded riser.",
            "Urban Hotel & Mall Ecology Units: Require ESP + Bag + Carbon + UV-C filtration to meet municipal nuisance-odour ordinances.",
            "Summer Sandstorm & Heat Protection: Sand-trap intake louvers + pre-cooled FAHU MUA protect chefs in 38–44 °C summers."
        )
    ),
    ISRAEL(
        countryName = "Israel",
        shortCode = "IL",
        regionGroup = "Middle East",
        governingCodes = "TI 1001 Part 6 (Israeli Standard for Commercial Kitchen Smoke & Fire Safety), Planning & Building Regs, NFPA 96",
        calculationMethodTitle = "Israel Standard TI 1001 Part 6 & NFPA 96 / ASHRAE 154 Envelope",
        formulaSummary = "Q = max(Q_NFPA96_capture, Q_ASHRAE154) | TI 1001-6 Welded Duct, UL 300 & Fire Authority Sign-Off",
        mappedStandard = CalculationStandard.NFPA_96,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.28,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Israeli Standard TI 1001 Part 6: Directly adapts NFPA 96 for Type I continuous welded ducts (≥ 1.5 mm black steel / 1.2 mm SS), clearances, and cleanouts.",
            "Fire & Rescue Authority (Kaba'ut): Mandates UL 300 wet-chemical suppression, airflow-interlocked gas/electric shutoff, and 2-hr fire-rated enclosures.",
            "Ministry of Health & Environment: Requires kosher/hygienic SS 304 separation where specified and ESP + Carbon odour control on urban roofs.",
            "Mediterranean & Desert Summer Cooling: Pre-cooled 21–24 °C MUA required for chef comfort in Tel Aviv humidity or Eilat/Negev heat."
        )
    ),
    PAKISTAN(
        countryName = "Pakistan",
        shortCode = "PK",
        regionGroup = "South Asia",
        governingCodes = "Building Code of Pakistan (BCP Fire Safety Provisions 2016), PEC HVAC Guidelines, NFPA 96 / ASHRAE 154",
        calculationMethodTitle = "BCP Fire Safety 2016 & ASHRAE 154 / NFPA 96 Capture Envelope",
        formulaSummary = "Q = max(Q_ASHRAE154, Q_NFPA96_capture) | BCP 2016 Welded Grease Duct + UL 300 + Tandem BBQ Protection",
        mappedStandard = CalculationStandard.ASTM,
        minDuctVelocityMs = 2.54,
        recommendedDuctVelocityMs = 7.62,
        maxDuctVelocityMs = 10.50,
        minFaceVelocityMs = 0.30,
        recommendedMakeUpAirRatio = 0.85,
        regulatoryHighlights = listOf(
            "Building Code of Pakistan (BCP Fire Safety Provisions 2016): Mandates NFPA 96 compliance for commercial cooking hoods, welded ducts, and UL 300 extinguishing.",
            "PEC Mechanical Guidelines & ASHRAE 154: Uses duty-based linear exhaust rates paired with filtered, cooled/evaporative MUA.",
            "Charcoal BBQ / Tandoor Lines: Require dedicated spark-arresting Water Mist canopy + thick welded black-iron riser.",
            "Extreme Heat & Monsoon Care: Lahore/Karachi/Islamabad peak 45 °C summers demand cooled chef-zone MUA for workplace safety."
        )
    );

    val weatherSupplyProfile: CountryWeatherSupplyProfile
        get() = when (this) {
            UNITED_STATES -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Multi-Zone (ASHRAE Zones 1A–7: Humid South to Cold North)",
                typicalWeatherRange = "Summer 32–44 °C (50–85% RH Gulf/East) | Winter -20 to +10 °C",
                countrySupplyAirStrategy = "ASHRAE 90.1 / IMC §508: Deliver ≥ 80–85% conditioned MUA (20–24 °C) to chef standing zone; untreated outdoor air through hoods is restricted in humid/cold ASHRAE zones and must never discharge inside the canopy cavity.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "14–27 °C (57–80 °F) tempered perimeter laminar",
                intakeFiltrationSpec = "MERV 8 pre-filter + MERV 13 (F7) fine particulate & insect mesh",
                chefComfortAndSafetyNotes = listOf(
                    "In humid Gulf/Southeast states (ASHRAE 1A–3A), pre-cool and dehumidify hood induction air to prevent canopy condensation dripping onto food.",
                    "In northern winter states (Zones 5–7), temper induction air ≥ 14 °C so cold downdrafts do not chill chefs or congeal grease inside baffles."
                )
            )
            CANADA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Sub-Arctic & Cold Continental (ASHRAE Zones 5–8)",
                typicalWeatherRange = "Winter -35 to -5 °C | Summer 24–33 °C (45–75% RH)",
                countrySupplyAirStrategy = "NBC Part 6 / ASHRAE 62.1: Sub-zero outdoor air MUST NOT be blown untreated into kitchen hoods — it causes severe cold-air waterfalls on chefs, thermal shock, and grease solidifying on filters. Use heat-recovery / tempered MUA.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "≥ 15 °C (59 °F) frost-protected tempered air",
                intakeFiltrationSpec = "MERV 8 + MERV 13 with freeze-stat & glycol/heat-recovery coil",
                chefComfortAndSafetyNotes = listOf(
                    "Winter safety: Unheated winter hood induction drops below dew/frost point, creating slippery floor condensation and cold drafts on chefs' backs.",
                    "Pair heat-recovery MUA with 85% conditioned chef-zone displacement diffusers (20–22 °C) and ≤ 15% tempered front-face laminar induction."
                )
            )
            CHINA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Subtropical Humid South to Cold North + High Urban PM2.5",
                typicalWeatherRange = "Summer 33–41 °C (70–90% RH South) | Winter -15 to +10 °C North",
                countrySupplyAirStrategy = "GB 50736: High-heat Chinese wok ranges radiate intense heat; supply ≥ 85% filtered & cooled/tempered MUA (20–25 °C) at chef standing positions. Raw humid/dusty induction air worsens wok steam fog and chef heat stress.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "18–26 °C F7-filtered & summer pre-cooled",
                intakeFiltrationSpec = "G4 washable + F7 / F8 fine PM2.5 particulate filtration",
                chefComfortAndSafetyNotes = listOf(
                    "For high-capacity wok stations, deliver conditioned air gently behind chefs (≤ 0.30 m/s) rather than blowing raw outdoor air near open wok flames.",
                    "F7/F8 intake filtration is essential in urban areas so raw outdoor soot/PM2.5 is not drawn directly over plated food."
                )
            )
            RUSSIA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Severe Continental & Sub-Arctic Winter",
                typicalWeatherRange = "Winter -40 to -10 °C | Summer 22–32 °C",
                countrySupplyAirStrategy = "SP 60.13330 & SanPiN: Strictly prohibit untreated sub-zero hood air; cold air collapses buoyant thermal plumes, freezes grease condensate, and violates SanPiN workplace thermal comfort for chefs.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "≥ 16 °C heated & filtered (SP 60.13330)",
                intakeFiltrationSpec = "G4 + F7 winterized intake louver with frost protection & air heater",
                chefComfortAndSafetyNotes = listOf(
                    "SanPiN occupational safety prohibits cold drafts (< 16 °C) at chef workstations; always heat supply air before hood or room discharge.",
                    "Keep ≥ 88% of MUA as heated, low-velocity kitchen displacement supply so hood capture efficiency stays stable in deep winter."
                )
            )
            INDIA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Tropical Monsoon & Extreme Hot Summer",
                typicalWeatherRange = "Summer 38–47 °C Dry | Monsoon 30–36 °C (75–95% RH)",
                countrySupplyAirStrategy = "NBC India / IS 3103: Raw 42–47 °C peak summer or 90% RH monsoon air creates extreme chef heat exhaustion and canopy condensation. Supply 85–90% two-stage evaporative or DX-cooled chef-zone MUA (22–26 °C).",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "22–27 °C pre-cooled / treated air only",
                intakeFiltrationSpec = "Sand/dust louver + G4 + F7 urban particulate filtration",
                chefComfortAndSafetyNotes = listOf(
                    "Avoid untreated hood air during April–June heatwaves (> 40 °C) and monsoon months (> 80% RH) to protect chefs from radiant + convective heat stress.",
                    "For tandoor/charcoal zones, keep untreated hood induction at 0% and supply cooled air strictly behind the cookline."
                )
            )
            BRAZIL -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Tropical Coastal Humid & Subtropical Highland",
                typicalWeatherRange = "24–38 °C | 65–90% RH year-round coastal",
                countrySupplyAirStrategy = "ABNT NBR 16401 / 17037: High coastal enthalpy makes raw outdoor hood induction muggy and prone to stainless-steel canopy sweating. Deliver dehumidified/cooled MUA (21–25 °C) via ceiling laminar panels.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "20–26 °C dehumidified / pre-cooled",
                intakeFiltrationSpec = "G4 + M5/F7 coastal corrosion-resistant intake",
                chefComfortAndSafetyNotes = listOf(
                    "Maintain supply air dewpoint below canopy surface temperature (NBR 16401) to stop condensate dripping onto hot oil fryers.",
                    "Keep conditioned chef-zone supply ≥ 85% behind chefs to remove radiant heat safely without disturbing gas burner stability."
                )
            )
            EUROPEAN_UNION -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Temperate Maritime to Mediterranean & Alpine",
                typicalWeatherRange = "Winter -8 to +8 °C | Summer 22–36 °C (45–75% RH)",
                countrySupplyAirStrategy = "EN 16282 & ErP Ecodesign: Front-face perforated laminar hood induction (≤ 20% of extract) is suitable when paired with heat recovery & winter tempering (≥ 15 °C); deliver remaining 65–80% as displacement chef-zone MUA.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 20,
                recommendedInductionTempRange = "15–25 °C (ErP heat-recovered / tempered)",
                intakeFiltrationSpec = "ISO Coarse 60% (G4) + ePM1 55% (F7)",
                chefComfortAndSafetyNotes = listOf(
                    "Comply with EN 16282-2 / ErP Ecodesign: keep front-face laminar induction gentle (≤ 0.22 m/s) so chefs experience zero draft discomfort.",
                    "In Mediterranean peak summer (> 32 °C), add adiabatic or DX pre-cooling on the chef-zone MUA AHU for thermal comfort."
                )
            )
            SOUTH_AFRICA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Highveld Temperate Dry vs Humid Subtropical Coast (KZN)",
                typicalWeatherRange = "Summer 28–38 °C (35–85% RH) | Winter 2–20 °C",
                countrySupplyAirStrategy = "SANS 10400-O / SANS 1850: Highveld dry climates support filtered/evaporatively tempered hood perimeter induction (≤ 18%), whereas humid coastal zones (Durban) require pre-cooled/dehumidified MUA.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 18,
                recommendedInductionTempRange = "16–26 °C filtered / evaporatively tempered",
                intakeFiltrationSpec = "G4 + F7 dust & coastal salt-mist filter",
                chefComfortAndSafetyNotes = listOf(
                    "Maintain slight negative pressure (-10 to -15 Pa) per SANS 10400-O while keeping air speeds ≤ 0.30 m/s around chefs.",
                    "Coastal KZN kitchens should dehumidify supply air before hood perimeter slots to eliminate canopy moisture condensation."
                )
            )
            KENYA_EAST_AFRICA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Equatorial Highland Temperate (Nairobi) vs Hot Humid Coast (Mombasa)",
                typicalWeatherRange = "Highland 12–27 °C (50–75% RH) | Coastal 26–35 °C (75–90% RH)",
                countrySupplyAirStrategy = "Mild highland ambient (Nairobi/Kigali) supports ≤ 20% filtered perimeter laminar hood induction; hot humid coastal sites (Mombasa/Dar es Salaam) must pre-cool/dehumidify MUA for chef safety & comfort.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 20,
                recommendedInductionTempRange = "16–26 °C (Highland fresh / Coastal pre-cooled)",
                intakeFiltrationSpec = "Bird/insect mesh + G4 + F7 red-dust pre-filter",
                chefComfortAndSafetyNotes = listOf(
                    "Nairobi/Kampala highland kitchens can utilize filtered cool night/morning outdoor air for ≤ 20% perimeter induction without chilling chefs.",
                    "For charcoal Nyama Choma / Josper grills, hood induction is strictly 0% to prevent ember flare-ups."
                )
            )
            OTHER_AFRICA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Hot Arid Saharan / Sahelian & Equatorial Humid Zones",
                typicalWeatherRange = "30–46 °C Hot-Arid Dust | 26–34 °C (75–92% RH) Equatorial",
                countrySupplyAirStrategy = "Severe solar heat, Harmattan/desert dust storms, or equatorial humidity make raw outdoor hood induction unsafe for chefs. Use sand-trap + F7 filtration and cooled/dehumidified MUA behind the cookline.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "20–26 °C pre-cooled & sand-filtered",
                intakeFiltrationSpec = "Sand-trap louver + G4 washable + F7 fine dust filter",
                chefComfortAndSafetyNotes = listOf(
                    "Protect chefs from dusty hot air ingress by maintaining conditioned positive chef-zone supply balanced to -10 Pa kitchen negative pressure.",
                    "Never omit sand-trap & G4/F7 intake filtration in North/West African hot-arid markets."
                )
            )
            GCC -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Extreme Hot Arid Desert & High-Dewpoint Coastal (45–50 °C, Sandstorms)",
                typicalWeatherRange = "Summer 42–50 °C (Coastal 45–88% RH, Dewpoint > 28 °C) | Winter 14–26 °C",
                countrySupplyAirStrategy = "GCC Civil Defence / ASHRAE 154: NEVER supply raw 45–50 °C or high-humidity coastal outdoor air through kitchen hoods — causes severe chef heat exhaustion, plume collapse, and heavy canopy condensation. Use FAHU pre-cooled MUA (22–24 °C); limit perimeter hood air to winter-tempered/pre-cooled ≤ 10%.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "20–25 °C (FAHU Pre-Cooled — NO raw 48 °C air)",
                intakeFiltrationSpec = "Sand-trap louver + G4 washable + F7/F8 fine dust stage",
                chefComfortAndSafetyNotes = listOf(
                    "CRITICAL GCC HEAT SAFETY: Supplying raw 46–50 °C outdoor air at chef head height causes acute thermal stress; always route ≥ 90% MUA via chilled-water/DX FAHU (22–24 °C).",
                    "Coastal UAE/Qatar/Bahrain/Kuwait (> 28 °C summer dewpoint): Raw humid air condenses immediately on AC-cooled kitchens & SS canopies; keep untreated induction 0% in peak summer."
                )
            )
            UNITED_KINGDOM -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Cool Temperate Maritime (Mild Summers, Cool Damp Winters)",
                typicalWeatherRange = "Winter -2 to +10 °C | Summer 18–29 °C (60–80% RH)",
                countrySupplyAirStrategy = "BESA DW/172 §6 & BS 6173: Temperate UK climate permits up to 22% filtered front-face laminar hood induction when tempered ≥ 15 °C in winter via heat recovery, paired with 63–78% conditioned MUA behind chefs.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 22,
                recommendedInductionTempRange = "15–24 °C (Winter tempered ≥ 15 °C per DW/172)",
                intakeFiltrationSpec = "G4 + F7 (ePM1) weatherproof intake louver",
                chefComfortAndSafetyNotes = listOf(
                    "DW/172 & HSE Catering Sheet 23: Maintain 16–22 °C tempered air at chef standing positions so winter winds do not blow across cooking hobs.",
                    "Ensure BS 6173 gas safety interlock proves BOTH extract and supply/induction fans before gas valves energize."
                )
            )
            AUSTRALIA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Temperate South (Sydney/Melbourne) vs Tropical North (Brisbane/Darwin)",
                typicalWeatherRange = "Summer 28–43 °C (40–85% RH North) | Winter 5–20 °C",
                countrySupplyAirStrategy = "AS 1668.2-2024: Temperate southern states allow ≤ 18% filtered, tempered perimeter induction outside heatwaves; tropical northern & humid coastal kitchens must pre-cool and dehumidify MUA (20–24 °C).",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 18,
                recommendedInductionTempRange = "16–25 °C (Dehumidified in North/Coastal AU)",
                intakeFiltrationSpec = "Weather louver + G4 + F7 bushfire-smoke/dust option",
                chefComfortAndSafetyNotes = listOf(
                    "During Australian summer heatwaves (> 38 °C) or tropical wet seasons, bypass raw induction to conditioned chef-zone MUA to prevent chef heat strain.",
                    "Keep intake ≥ 6.0 m clear of Type I exhaust discharges per AS 1668.2-2024."
                )
            )
            NEW_ZEALAND -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Cool-to-Mild Oceanic Maritime (High Wind / Coastal Moisture)",
                typicalWeatherRange = "Winter 2–13 °C | Summer 19–28 °C (65–85% RH)",
                countrySupplyAirStrategy = "NZBC G4/VM1 & AS 1668.2: Mild oceanic climate supports ≤ 22% filtered perimeter laminar hood induction with winter tempering (≥ 15 °C), paired with ≥ 63% low-velocity conditioned chef-zone supply.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 22,
                recommendedInductionTempRange = "15–24 °C (Winter heat-recovery tempered)",
                intakeFiltrationSpec = "Salt-mist eliminator + G4 + F7 intake filters",
                chefComfortAndSafetyNotes = listOf(
                    "Coastal NZ kitchens should include marine-grade salt-mist eliminators on outdoor MUA intakes to protect SS canopies & coils.",
                    "Keep supply slot velocity ≤ 0.22 m/s downward at hood face so cool marine drafts never spill onto chefs."
                )
            )
            SINGAPORE -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Equatorial Tropical Maritime (Year-Round Heat & 75–92% RH)",
                typicalWeatherRange = "26–34 °C Daily | 75–92% RH (Dewpoint 24–27 °C year-round)",
                countrySupplyAirStrategy = "SS 553:2016: High year-round dewpoint causes raw outdoor hood induction to sweat on AC-cooled SS canopies, drip condensate onto food, and trap muggy heat around chefs. Deliver 85% chilled/dehumidified ACMV MUA (21–24 °C); limit raw hood air ≤ 10% (prefer 0% raw).",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "21–24 °C dehumidified (above canopy dewpoint)",
                intakeFiltrationSpec = "Weather louver + MERV 8 + MERV 13 (SS 553)",
                chefComfortAndSafetyNotes = listOf(
                    "SS 553 DEWPOINT SAFETY: Unconditioned tropical air (27 °C dewpoint) creates continuous condensation droplets inside canopies near AC dining spaces.",
                    "Deliver cool, dehumidified 21–24 °C air gently behind chefs (≤ 0.25–0.30 m/s) for maximum comfort without disturbing wok/burner plumes."
                )
            )
            GERMANY -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Central European Temperate & Continental Winter",
                typicalWeatherRange = "Winter -12 to +8 °C | Summer 20–34 °C (50–75% RH)",
                countrySupplyAirStrategy = "VDI 2052 & ASR A3.6: Mild-to-cool German climate permits ≤ 20% front-face perforated laminar hood induction when heat-recovered & tempered ≥ 16 °C in winter; deliver 65–80% conditioned displacement MUA at chef standing zone.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 20,
                recommendedInductionTempRange = "16–24 °C (VDI 2052 heat-recovered)",
                intakeFiltrationSpec = "ISO ePM1 55% (F7) + ISO Coarse 60% (G4)",
                chefComfortAndSafetyNotes = listOf(
                    "ASR A3.6 thermal comfort: Prevent winter cold drafts < 16 °C at chef shoulders; keep displacement terminal speed ≤ 0.20 m/s.",
                    "Integrate enthalpy/plate heat recovery between exhaust PCU and MUA AHU."
                )
            )
            FRANCE -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Atlantic Maritime to Mediterranean & Alpine",
                typicalWeatherRange = "Winter -5 to +10 °C | Summer 22–38 °C (45–75% RH)",
                countrySupplyAirStrategy = "ERP Art. GC & NF EN 16282: Filtered, tempered front-face laminar hood induction (≤ 20%) is feasible in temperate regions; southern Mediterranean sites require summer pre-cooling to keep chefs comfortable.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 20,
                recommendedInductionTempRange = "15–25 °C (Winter tempered ≥ 15 °C)",
                intakeFiltrationSpec = "G4 + F7 (ePM1) weatherproof louver",
                chefComfortAndSafetyNotes = listOf(
                    "Maintain ERP GC separation: supply air MUST shut down automatically upon kitchen fire/suppression activation.",
                    "Keep ≤ 0.22 m/s laminar slot velocity so gas piano flames are never disturbed."
                )
            )
            ITALY -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Mediterranean Warm Summer & Alpine North Winter",
                typicalWeatherRange = "Winter -6 to +10 °C | Summer 26–39 °C (50–80% RH)",
                countrySupplyAirStrategy = "UNI EN 16282 / DM 08/11/2019: Seasonal summer heat & coastal humidity require pre-cooled chef-zone MUA (21–25 °C) behind cooklines; hood perimeter induction capped at ≤ 18% tempered outdoor air.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 18,
                recommendedInductionTempRange = "16–25 °C (Pre-cooled in peak summer)",
                intakeFiltrationSpec = "G4 + F7 urban & coastal dust filter",
                chefComfortAndSafetyNotes = listOf(
                    "In humid coastal cities (Naples, Genoa, Venice), avoid raw summer outdoor hood air to stop canopy condensation.",
                    "Maintain permanent gas-interlocked ventilation airflow per DM 08/11/2019."
                )
            )
            SPAIN -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Mediterranean Coast to Hot Arid Interior (Madrid/Seville)",
                typicalWeatherRange = "Summer 30–44 °C | Winter 0–14 °C",
                countrySupplyAirStrategy = "RITE / UNE 100165: High interior summer temperatures (38–44 °C) and humid Mediterranean coasts restrict untreated hood air; supply ≥ 85% cooled/heat-recovered MUA (20–24 °C) to chef zone.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "16–25 °C (RITE heat-recovered / cooled)",
                intakeFiltrationSpec = "G4 + F7 (RITE IDA-2 / IDA-3 filtration)",
                chefComfortAndSafetyNotes = listOf(
                    "Peak Spanish summer heatwaves (> 38 °C) demand bypassed cooled MUA behind planchas and fryers to protect chefs.",
                    "Observe CTE DB-SI fire-compartment shutoff on MUA dampers."
                )
            )
            NETHERLANDS -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Cool Damp Maritime (North Sea Coastal)",
                typicalWeatherRange = "Winter -2 to +9 °C | Summer 18–29 °C (65–85% RH)",
                countrySupplyAirStrategy = "NEN-EN 16282 & ISSO 55: Mild Dutch weather allows up to 22% filtered front-face laminar hood induction when tempered ≥ 15 °C via heat recovery, paired with 63–78% conditioned chef-zone MUA.",
                baseInductionVerdict = UntreatedInductionVerdict.SUITABLE_WITH_CONTROLS,
                maxSafeUntreatedInductionPct = 22,
                recommendedInductionTempRange = "15–24 °C (Winter tempered ≥ 15 °C)",
                intakeFiltrationSpec = "G4 + F7 coastal moisture eliminator",
                chefComfortAndSafetyNotes = listOf(
                    "Avoid cold damp raw air (< 15 °C) during North Sea winters to stop grease condensation and chef chill.",
                    "Keep kitchen at -10 to -15 Pa relative to restaurant seating."
                )
            )
            SWITZERLAND -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Alpine & Central European Continental",
                typicalWeatherRange = "Winter -15 to +5 °C | Summer 20–32 °C",
                countrySupplyAirStrategy = "SIA 382/1 & SUVA: Cold Alpine winters prohibit untreated raw outdoor hood induction; use ≥ 75% heat-recovery tempered supply (≥ 16 °C) with ≤ 15% tempered front-face induction.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "≥ 16 °C SIA 382/1 heat-recovered",
                intakeFiltrationSpec = "F7 + G4 with frost-protection coil",
                chefComfortAndSafetyNotes = listOf(
                    "Sub-zero Alpine air creates cold drafts on chefs and freezes grease trap lines; pre-heating is mandatory.",
                    "Keep displacement supply velocity ≤ 0.20 m/s for SUVA workplace comfort."
                )
            )
            NORDICS -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Sub-Arctic & Nordic Cold Maritime / Continental",
                typicalWeatherRange = "Winter -30 to +2 °C | Summer 17–28 °C",
                countrySupplyAirStrategy = "BBR / TEK17 / BR18 / AMA VVS: Strictly forbid untreated sub-zero hood induction; mandate high-efficiency heat recovery warming MUA to 17–21 °C for chef safety and plume stability.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "≥ 17 °C frost-protected heat recovery",
                intakeFiltrationSpec = "G4 + F7 winterized snow-hood intake",
                chefComfortAndSafetyNotes = listOf(
                    "Nordic work-environment law requires draft-free 17–22 °C kitchen supply; unheated winter hood air is unsafe.",
                    "Install snow/ice-eliminating intake louvers and glycol run-around heat recovery."
                )
            )
            TURKEY -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Mediterranean Warm Coast to Anatolian Continental",
                typicalWeatherRange = "Summer 30–42 °C (Coastal 60–80% RH) | Winter -10 to +8 °C",
                countrySupplyAirStrategy = "TS EN 16282: Seasonal extremes (cold Anatolian winters and hot humid coastal summers) require tempered/pre-cooled chef-zone MUA (20–24 °C); cap untreated hood induction ≤ 15% (0% over charcoal Ocakbaşı).",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "16–25 °C winter tempered / summer cooled",
                intakeFiltrationSpec = "G4 + F7 dust & pollen filtration",
                chefComfortAndSafetyNotes = listOf(
                    "For charcoal Ocakbaşı / Mangal lines, keep hood induction strictly 0% to prevent spark migration.",
                    "Deliver cooled MUA behind chefs to offset high radiant grill heat."
                )
            )
            JAPAN -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Humid Subtropical Summer & Cold Northern Winter (Typhoon Coast)",
                typicalWeatherRange = "Summer 30–38 °C (70–90% RH) | Winter -5 to +10 °C",
                countrySupplyAirStrategy = "SHASE-S 102 / BSL: Muggy Japanese summer dewpoints (up to 26 °C) cause raw hood air to condense on SS canopies and overwork chefs; deliver conditioned 20–24 °C MUA (85%) with ≤ 15% tempered hood laminar flow.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 15,
                recommendedInductionTempRange = "18–25 °C dehumidified & winter tempered",
                intakeFiltrationSpec = "Typhoon louver + G4 + F7 medium efficiency",
                chefComfortAndSafetyNotes = listOf(
                    "Rainy season (Tsuyu) & peak August humidity require dehumidified MUA to keep SS baffles dry and hygienic.",
                    "Ensure seismic flexible connectors on MUA/exhaust spigots per Building Standards Act."
                )
            )
            SOUTH_KOREA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "East Asian Monsoon Summer & Freezing Continental Winter + Fine Dust",
                typicalWeatherRange = "Summer 29–37 °C (75–90% RH) | Winter -15 to +5 °C",
                countrySupplyAirStrategy = "KOSHA / Mechanical Standards: Freezing winters (-15 °C), humid monsoon summers, and spring PM2.5 fine dust demand F7/F8-filtered, tempered/cooled MUA (20–24 °C) behind chefs; avoid raw outdoor hood air.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "18–24 °C pre-heated / summer cooled",
                intakeFiltrationSpec = "MERV 13 / F8 (PM2.5 yellow-dust filtration) + G4",
                chefComfortAndSafetyNotes = listOf(
                    "KOSHA cooking-fume safety: Supply conditioned air gently behind chefs (≤ 0.25 m/s) so carcinogenic aerosols sweep smoothly into the hood.",
                    "Mandatory winter pre-heating prevents frozen steam-kettle fogging."
                )
            )
            HONG_KONG -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Subtropical Monsoon Coastal (Hot Humid 8 Months/Yr)",
                typicalWeatherRange = "Summer 29–35 °C (78–95% RH) | Mild Winter 13–22 °C",
                countrySupplyAirStrategy = "FEHD / FSD COP: Persistent 80–95% RH makes untreated outdoor hood induction sweaty and oppressive for wok chefs. Supply chilled/dehumidified PAU make-up air (21–24 °C) behind cooklines; keep raw hood air ≤ 10%.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "20–24 °C PAU dehumidified",
                intakeFiltrationSpec = "Weather louver + G4 + F7 (MERV 13)",
                chefComfortAndSafetyNotes = listOf(
                    "High Cantonese wok heat + 90% RH causes severe chef heat fatigue unless MUA is pre-cooled and dehumidified.",
                    "Coordinate Town Gas interlock on both exhaust and PAU supply fans."
                )
            )
            TAIWAN -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Subtropical / Tropical Island Maritime (High Summer Humidity)",
                typicalWeatherRange = "Summer 30–37 °C (75–92% RH) | Winter 13–22 °C",
                countrySupplyAirStrategy = "Building Tech Regs / CNS: High enthalpy and humidity year-round in south/central Taiwan require pre-cooled/dehumidified chef-zone MUA (21–25 °C); cap raw hood induction ≤ 12%.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "20–25 °C dehumidified / pre-cooled",
                intakeFiltrationSpec = "Typhoon louver + G4 + F7",
                chefComfortAndSafetyNotes = listOf(
                    "Keep air speed at stir-fry woks ≤ 0.25 m/s to avoid blowing open gas flames while cooling chefs from behind.",
                    "Prevent dewpoint condensation dripping inside hoods near AC dining rooms."
                )
            )
            MALAYSIA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Equatorial Tropical Rainforest (Hot & Humid Year-Round)",
                typicalWeatherRange = "25–35 °C Daily | 75–92% RH (Dewpoint 24–26 °C)",
                countrySupplyAirStrategy = "MS 1525 / UBBL: Year-round tropical humidity causes raw outdoor hood induction to sweat on cold canopies and distress chefs. Deliver 85% chilled/dehumidified ACMV MUA (21–24 °C) behind cooklines; limit raw hood air ≤ 10%.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "21–24 °C dehumidified (ACMV PAU)",
                intakeFiltrationSpec = "Weather louver + MERV 8 + MERV 13",
                chefComfortAndSafetyNotes = listOf(
                    "Avoid untreated outdoor air above 25 °C dewpoint near cooled dining pass-throughs to eliminate canopy dripping.",
                    "Maintain Bomba gas/power interlock across exhaust and MUA fans."
                )
            )
            INDONESIA -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Equatorial Tropical Maritime & Monsoon",
                typicalWeatherRange = "25–35 °C | 75–93% RH year-round",
                countrySupplyAirStrategy = "SNI 03-6572-2001: Continuously high humidity requires pre-cooled, dehumidified MUA (21–25 °C) at chef standing zones; avoid unconditioned outdoor hood induction (> 10%) to stop sweat & condensation.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "21–25 °C dehumidified / pre-cooled",
                intakeFiltrationSpec = "Weather louver + G4 + F7 urban particulate filter",
                chefComfortAndSafetyNotes = listOf(
                    "High RH causes rapid fungal/grease slime on cold wet surfaces if raw humid air hits cooled hoods.",
                    "Deliver low-velocity (≤ 0.25 m/s) conditioned air behind chefs."
                )
            )
            THAILAND -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Tropical Savanna & Monsoon Heat",
                typicalWeatherRange = "Hot Season 34–41 °C | Monsoon 27–35 °C (75–90% RH)",
                countrySupplyAirStrategy = "EIT HVAC Standard: Extreme March–May heat (up to 41 °C) and 85% RH monsoons make untreated hood air hazardous to chef comfort; deliver pre-cooled/dehumidified MUA (21–24 °C) behind woks and grills.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "21–25 °C pre-cooled & dehumidified",
                intakeFiltrationSpec = "G4 + F7 (PM2.5 dry-season haze protection)",
                chefComfortAndSafetyNotes = listOf(
                    "Northern/Bangkok dry-season haze demands F7/MERV 13 intake filtration so outdoor PM2.5 does not enter food prep zones.",
                    "Keep ≥ 90% of MUA cooled behind chefs rather than raw outdoor air."
                )
            )
            PHILIPPINES -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Tropical Maritime & Typhoon Monsoon",
                typicalWeatherRange = "26–37 °C | 72–90% RH year-round",
                countrySupplyAirStrategy = "PMEC / RA 9514: Warm humid year-round tropical weather requires pre-cooled/dehumidified MUA (21–25 °C) behind cooklines; cap raw hood air at ≤ 10% to avoid sweat-drip and chef heat fatigue.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "21–25 °C dehumidified PAU",
                intakeFiltrationSpec = "Typhoon storm louver + G4 + F7",
                chefComfortAndSafetyNotes = listOf(
                    "Protect kitchens from wind-driven typhoon rain ingress via storm-rated MUA louvers and drain pans.",
                    "Keep kitchen at -10 to -15 Pa relative to mall corridors."
                )
            )
            VIETNAM -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Tropical Monsoon South & Humid Subtropical North",
                typicalWeatherRange = "Summer 30–40 °C (75–92% RH) | North Winter 10–18 °C",
                countrySupplyAirStrategy = "TCVN 5687:2024: High humidity and summer heatwaves require pre-cooled/dehumidified chef-zone MUA (21–25 °C); limit untreated hood induction ≤ 12% to prevent condensation and chef heat stress.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "20–25 °C pre-cooled / dehumidified",
                intakeFiltrationSpec = "Weather louver + G4 + F7 urban dust filter",
                chefComfortAndSafetyNotes = listOf(
                    "Hanoi humid spring ('nồm') causes severe surface condensation if unconditioned air hits chilled stainless steel.",
                    "Deliver low-velocity MUA behind chefs preserving QCVN 06 fire compartment integrity."
                )
            )
            MEXICO -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Highland Temperate (CDMX) to Hot Humid Coast & Arid North",
                typicalWeatherRange = "Highland 10–28 °C | Coastal 28–38 °C (75% RH) | North 35–45 °C",
                countrySupplyAirStrategy = "NTC / ASHRAE 154: Temperate highland valleys permit ≤ 18% filtered perimeter laminar induction, whereas hot northern deserts & humid coasts (Cancun/Monterrey) require cooled/dehumidified MUA.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 18,
                recommendedInductionTempRange = "16–25 °C (Cooled in Coastal/North MX)",
                intakeFiltrationSpec = "G4 + F7 dust & volcanic/urban particulate filter",
                chefComfortAndSafetyNotes = listOf(
                    "At CDMX altitude (2,240 m), adjust volumetric fan selection for lower air density (~0.94 kg/m³).",
                    "In humid coastal resorts, dehumidify MUA to protect chefs and prevent canopy sweat."
                )
            )
            CHILE_ANDEAN -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Mediterranean Central Chile to High-Altitude Andean & Tropical Coast",
                typicalWeatherRange = "Santiago/Bogotá 5–31 °C | Tropical Coast 26–36 °C (80% RH)",
                countrySupplyAirStrategy = "OGUC / NSR-10 / ASHRAE 154: Mild Andean plateaus support ≤ 18% filtered & winter-tempered hood perimeter induction, while humid coastal kitchens require pre-cooling & dehumidification.",
                baseInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
                maxSafeUntreatedInductionPct = 18,
                recommendedInductionTempRange = "16–25 °C (Tempered in Andes / Cooled on Coast)",
                intakeFiltrationSpec = "G4 + F7 urban & mountain dust filter",
                chefComfortAndSafetyNotes = listOf(
                    "High-altitude Andean kitchens (Bogotá/Quito) must verify fan mass-flow and thermal plume buoyancy at altitude.",
                    "Avoid chilly night air (< 15 °C) spilling onto chefs from unheated hood slots."
                )
            )
            EGYPT_LEVANT -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Hot Arid Desert & Warm Mediterranean / Red Sea Coast",
                typicalWeatherRange = "Summer 34–45 °C (Coastal 55–80% RH, Khamasin Dust) | Winter 8–20 °C",
                countrySupplyAirStrategy = "ECP 304 / Civil Defence: Intense summer heat and spring Khamasin sandstorms prohibit untreated raw hood air in summer; use sand-trap + F7 filtration and FAHU cooled chef-zone MUA (21–24 °C).",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "20–25 °C pre-cooled & sand-filtered",
                intakeFiltrationSpec = "Sand-trap louver + G4 washable + F7 fine dust stage",
                chefComfortAndSafetyNotes = listOf(
                    "During 40–45 °C summers and Khamasin dust storms, keep untreated hood induction at 0% and supply cooled FAHU air behind chefs.",
                    "Keep charcoal grill hoods at 0% induction air to prevent ember flare-ups."
                )
            )
            ISRAEL -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Hot Dry Summer Interior / Negev & Humid Mediterranean Coast",
                typicalWeatherRange = "Summer 30–43 °C (Coast 65–82% RH) | Winter 8–20 °C",
                countrySupplyAirStrategy = "TI 1001-6 / ASHRAE 154: Humid Tel Aviv summers and extreme Negev/Dead Sea heat make untreated outdoor hood induction unsafe/uncomfortable; deliver cooled & dehumidified MUA (21–24 °C) behind cooklines.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 12,
                recommendedInductionTempRange = "20–24 °C pre-cooled & dehumidified",
                intakeFiltrationSpec = "Sand/dust louver + G4 + F7 (Sharav dust protection)",
                chefComfortAndSafetyNotes = listOf(
                    "During Sharav heatwaves (> 40 °C) and humid coastal evenings, raw outdoor hood air causes severe chef thermal stress.",
                    "Verify gas & electric interlock compliance under TI 1001 Part 6."
                )
            )
            PAKISTAN -> CountryWeatherSupplyProfile(
                climateZoneTitle = "Extreme Hot Continental Summer, Monsoon & Urban Dust",
                typicalWeatherRange = "Summer 38–48 °C Dry | Monsoon 30–37 °C (75–90% RH)",
                countrySupplyAirStrategy = "BCP 2016 / ASHRAE 154: Peak 44–48 °C summers and monsoon humidity create acute chef heat-stress risks if raw air enters hoods; provide ≥ 90% cooled/evaporative MUA (22–26 °C) behind chefs with sand/dust filtration.",
                baseInductionVerdict = UntreatedInductionVerdict.PRECOOL_DEHUMIDIFY_REQUIRED,
                maxSafeUntreatedInductionPct = 10,
                recommendedInductionTempRange = "22–26 °C pre-cooled / treated air only",
                intakeFiltrationSpec = "Sand-trap louver + G4 + F7 particulate filtration",
                chefComfortAndSafetyNotes = listOf(
                    "NEVER use raw 45 °C outdoor air at chef standing height; provide cooled MUA strictly behind the cookline.",
                    "Tandoor and charcoal BBQ lines require 0% untreated hood induction air for fire safety."
                )
            )
        }
}

enum class UntreatedInductionVerdict(
    val label: String,
    val shortLabel: String
) {
    SUITABLE_WITH_CONTROLS(
        label = "Suitable with Controls (Perimeter Laminar Only)",
        shortLabel = "Permitted w/ Limits"
    ),
    SEASONAL_TEMPERED_ONLY(
        label = "Tempered / Heat-Recovered Only (Freeze & Heat Protection)",
        shortLabel = "Tempered Only"
    ),
    PRECOOL_DEHUMIDIFY_REQUIRED(
        label = "Do Not Supply Untreated — Pre-Cool / Dehumidify Required",
        shortLabel = "Pre-Cool / Dehumidify"
    ),
    NOT_PERMITTED_APPLIANCE(
        label = "Not Permitted (0% — Solid Fuel Fire Risk or Type II Condensate)",
        shortLabel = "0% Prohibited"
    )
}

data class CountryWeatherSupplyProfile(
    val climateZoneTitle: String,
    val typicalWeatherRange: String,
    val countrySupplyAirStrategy: String,
    val baseInductionVerdict: UntreatedInductionVerdict,
    val maxSafeUntreatedInductionPct: Int,
    val recommendedInductionTempRange: String,
    val intakeFiltrationSpec: String,
    val chefComfortAndSafetyNotes: List<String>
)

data class CountryCalculationResult(
    val jurisdiction: CountryJurisdiction,
    val flowM3PerHour: Double,
    val flowCfm: Double,
    val flowLitersPerSec: Double,
    val flowM3PerSec: Double,
    val faceVelocityMs: Double,
    val captureVelocityMs: Double,
    val ductVelocityMs: Double,
    val ductVelocityFpm: Double,
    val makeUpAirM3PerHour: Double,
    val makeUpAirCfm: Double,
    val meetsCountryMinDuctVelocity: Boolean,
    val exceedsCountryMaxDuctVelocity: Boolean,
    val governingBasis: String,
    val formulaBreakdown: List<String>,
    val regulatoryNotes: List<String>
)

enum class HoodType(
    val label: String,
    val shortLabel: String,
    val openSidesDescription: String,
    val vdiPositionFactor: Double,
    val dw172Factor: Double,
    val ss53Factor: Double
) {
    WALL_CANOPY("Type I Wall Canopy Hood", "Wall", "3 open sides (front + left + right overhang)", 1.00, 1.00, 1.00),
    ISLAND_SINGLE("Type I Single-Island Canopy Hood", "Island", "4 open sides (front + rear + left + right overhang)", 1.30, 1.25, 1.25),
    DOUBLE_ISLAND("Type I Double-Island Canopy Hood", "Dbl Island", "4 open sides (back-to-back overhang)", 1.25, 1.20, 1.25),
    BACKSHELF("Back-Shelf / Proximity Hood", "Backshelf", "Compact low-clearance capture (side overhang)", 0.90, 0.90, 0.90),
    EYEBROW("Eyebrow Hood (Oven / Washer Door)", "Eyebrow", "Compact door-top front capture (oven / dishwasher door)", 0.88, 0.88, 0.88),
    PASSOVER("Passover Counter Hood", "Passover", "2 open pass-through faces + 2 ends over plating counter", 1.10, 1.08, 1.10),
    VENTILATED_CEILING("Ventilated Ceiling (Architectural Plenum)", "Vent. Ceiling", "Continuous ceiling-plane extract & supply plenums", 1.35, 1.30, 1.30),
    CONDENSATE_HOOD("Type II Condensate Hood (Dishwasher)", "Condensate", "Type II vapour canopy with sloped perimeter gutter & drain", 1.00, 1.00, 1.00),
    TYPE_II_HEAT_EXHAUST("Type II Heat Removal / Exhaust-Only Hood", "Type II Heat", "3 open sides (non-grease sensible heat, light fumes & steam)", 1.00, 1.00, 1.00),
    WATER_MIST_WASH_HOOD("Water-Mist / Wash-Down Type I Hood", "Mist/Wash", "3 open sides (cooling water spray, spark arrest & wash-down)", 1.05, 1.05, 1.05),
    ADVANCED_FILTRATION_HOOD("UV-C / Ozone / ESP / Carbon Filtration Hood", "UV-C/ESP", "3 open sides (integrated UV-C, ozone, ESP or carbon filtration)", 1.02, 1.02, 1.02),
    VENTLESS_RECIRCULATING("Ventless (Recirculating) Hood", "Ventless", "Self-contained baffle/HEPA/carbon recirculation + inbuilt UL 300 (no exterior duct)", 1.00, 1.00, 1.00),
    OUTDOOR_PATIO("Outdoor / Covered Patio Hood", "Outdoor Patio", "Covered outdoor 316L canopy exposed to weather & wind (+wind margin)", 1.35, 1.32, 1.32)
}

enum class HoodOpenSidesMethod(
    val label: String,
    val shortLabel: String,
    val summary: String,
    val airflowFactor: Double
) {
    AUTO_FROM_HOOD_TYPE(
        label = "Auto (From Hood Mounting Type)",
        shortLabel = "Auto (Hood Type)",
        summary = "Uses standard open perimeter and exposure factor defined by the selected hood mounting type.",
        airflowFactor = 1.00
    ),
    SINGLE_SIDE_OPEN(
        label = "Single-Side Open (Front Only — 3 Walls)",
        shortLabel = "1-Side Open",
        summary = "Enclosed at rear + both ends; only the front cooking face is open (P_open = L, 0.90× containment benefit).",
        airflowFactor = 0.90
    ),
    TWO_SIDES_ADJACENT_CORNER(
        label = "Two-Sides Open (Corner Wall Canopy)",
        shortLabel = "2-Side Corner",
        summary = "Rear and one side against walls; front + one end open to kitchen drafts (P_open = L + W, 0.96× factor).",
        airflowFactor = 0.96
    ),
    BOTH_SIDES_OPEN(
        label = "Both-Sides Open (Front & Rear Pass-Through)",
        shortLabel = "2-Side Open (F/R)",
        summary = "Open on both front and rear sides with ends closed/wall-bounded (P_open = 2L, 1.15× cross-draft factor).",
        airflowFactor = 1.15
    ),
    THREE_SIDES_OPEN(
        label = "Three-Sides Open (Standard Wall-Backed)",
        shortLabel = "3-Sides Open",
        summary = "Rear backed against wall; front, left & right ends open (P_open = L + 2W, 1.00× baseline).",
        airflowFactor = 1.00
    ),
    ALL_FOUR_SIDES_OPEN(
        label = "All 4 Sides Open (Island / Free-Standing)",
        shortLabel = "4-Sides Open",
        summary = "Completely freestanding on all 4 sides (P_open = 2L + 2W, 1.25× open-plume factor).",
        airflowFactor = 1.25
    )
}

enum class CookingDuty(
    val label: String,
    val shortLabel: String,
    val examples: String,
    val dw172MinFaceVelocityMs: Double,
    val ss53FaceVelocityMs: Double,
    val vdiMinFaceVelocityMs: Double,
    val nfpaCurtainVelocityMs: Double,
    val defaultConvectiveShare: Double
) {
    LIGHT(
        label = "Light Duty",
        shortLabel = "Light",
        examples = "Combi ovens, steamers, kettles, bain-maries, dishwashers",
        dw172MinFaceVelocityMs = 0.25,
        ss53FaceVelocityMs = 0.25,
        vdiMinFaceVelocityMs = 0.22,
        nfpaCurtainVelocityMs = 0.254,
        defaultConvectiveShare = 0.25
    ),
    MEDIUM(
        label = "Medium Duty",
        shortLabel = "Medium",
        examples = "Gas/electric ranges, fryers, griddles, bratt pans",
        dw172MinFaceVelocityMs = 0.35,
        ss53FaceVelocityMs = 0.35,
        vdiMinFaceVelocityMs = 0.30,
        nfpaCurtainVelocityMs = 0.254,
        defaultConvectiveShare = 0.38
    ),
    HEAVY(
        label = "Heavy Duty",
        shortLabel = "Heavy",
        examples = "Charbroilers, high-output wok ranges, salamanders",
        dw172MinFaceVelocityMs = 0.45,
        ss53FaceVelocityMs = 0.45,
        vdiMinFaceVelocityMs = 0.35,
        nfpaCurtainVelocityMs = 0.381,
        defaultConvectiveShare = 0.48
    ),
    EXTRA_HEAVY(
        label = "Extra Heavy / Solid Fuel",
        shortLabel = "Solid Fuel",
        examples = "Charcoal/wood grills, Josper ovens, tandoor, open flame",
        dw172MinFaceVelocityMs = 0.55,
        ss53FaceVelocityMs = 0.50,
        vdiMinFaceVelocityMs = 0.42,
        nfpaCurtainVelocityMs = 0.508,
        defaultConvectiveShare = 0.58
    )
}

enum class FuelType(
    val label: String,
    val shortLabel: String,
    val vdiFuelFactor: Double,
    val dw172ConvectiveBoost: Double
) {
    ELECTRIC("Electricity", "Electric", 1.00, 1.00),
    GAS("Gas (Natural / LPG)", "Gas", 1.10, 1.12),
    SOLID_FUEL("Solid Fuel (Wood / Charcoal)", "Solid Fuel", 1.25, 1.25)
}

enum class KitchenLayoutType(
    val label: String,
    val shortLabel: String,
    val defaultMakeUpAirRatio: Double,
    val targetNegativePressurePa: String,
    val maxDiffuserVelocityMs: Double,
    val supplyDesignTempC: String,
    val engineeringGuidance: String
) {
    BACK_OF_HOUSE(
        label = "Back of House (BOH) Kitchen",
        shortLabel = "Back of House",
        defaultMakeUpAirRatio = 0.85,
        targetNegativePressurePa = "-10 to -20 Pa vs adjacent zones",
        maxDiffuserVelocityMs = 0.35,
        supplyDesignTempC = "20–24 °C (Tempered / Filtered MUA)",
        engineeringGuidance = "Enclosed BOH kitchen: supply 80–85% mechanical MUA via low-velocity ceiling diffusers or displacement plenums, allowing 15–20% transfer air from corridors/wash-up zones via undercut/transfer grilles."
    ),
    OPEN_KITCHEN(
        label = "Open / Front-of-House Kitchen",
        shortLabel = "Open Kitchen",
        defaultMakeUpAirRatio = 0.90,
        targetNegativePressurePa = "-5 to -10 Pa vs dining area",
        maxDiffuserVelocityMs = 0.25,
        supplyDesignTempC = "21–23 °C (Fully Conditioned & Dehumidified)",
        engineeringGuidance = "Open show kitchen: supply 88–95% fully conditioned MUA at ultra-low terminal velocity (≤ 0.25 m/s) ≥ 1.5 m clear of canopy lip, keeping only 5–12% inward dining transfer to prevent odour/smoke migration."
    )
}

enum class SupplyAirDeliveryMethod(
    val label: String,
    val shortLabel: String,
    val technicalNote: String
) {
    CEILING_LAMINAR(
        "Perforated Ceiling Laminar Diffusers",
        "Ceiling Laminar",
        "Distributed low-velocity perforated ceiling panels positioned ≥ 1.5 m from hood capture edge."
    ),
    DISPLACEMENT_PLENUM(
        "Low-Velocity Wall / Displacement Plenums",
        "Displacement",
        "Floor-to-mid-height displacement supply plenums minimizing thermal plume cross-draft disruption."
    ),
    HOOD_FRONT_PERFORATED(
        "Integrated Hood Front / Perimeter Make-Up Plenum",
        "Hood Integrated",
        "Supply plenum integrated at canopy face/perimeter (limit to ≤ 20% of total MUA to avoid short-circuiting)."
    ),
    SPLIT_CONDITIONED_TRANSFER(
        "Split Conditioned Supply + Adjacent Zone Transfer",
        "Split + Transfer",
        "Balanced mechanical supply paired with acoustic transfer grilles from conditioned dining/BOH spaces."
    )
}

enum class DuctShape(val label: String) {
    RECTANGULAR("Rectangular"),
    CIRCULAR("Circular")
}

enum class DimensionUnitSystem(val label: String, val lengthUnit: String) {
    METRIC("Metric (m / mm)", "m"),
    IMPERIAL("Imperial (ft / in)", "ft")
}

enum class DuctVelocityStatus(val label: String, val detail: String) {
    FAIL_NFPA_MIN(
        "Below NFPA 96 Minimum",
        "Under 2.54 m/s (500 fpm). Reduce duct size to prevent grease accumulation and meet NFPA 96 §8.2.2."
    ),
    LOW_GREASE_TRANSPORT(
        "Low Grease Transport",
        "Meets 2.54 m/s NFPA minimum, but below 6.0 m/s recommended self-scouring grease velocity."
    ),
    OPTIMAL(
        "Optimal Design Range",
        "Ideal 6.0–10.5 m/s grease transport velocity with balanced static pressure and acoustic performance."
    ),
    HIGH_VELOCITY(
        "High Velocity / Noise Alert",
        "Exceeds 10.5 m/s. Consider enlarging exhaust duct to reduce fan static pressure and noise."
    )
}

enum class Dw172EquipmentCategory(val label: String) {
    STEAM_VAPOUR("Steam / Vapour & Warewashing (DW172 Light)"),
    OVENS_WARMING("Ovens & Holding (DW172 Light)"),
    RANGES_FRYERS("Ranges, Fryers & Griddles (DW172 Medium)"),
    CHARGRILLS_WOKS("Chargrills & Wok Ranges (DW172 Heavy)"),
    SOLID_FUEL("Solid Fuel / Tandoor (DW172 Extra Heavy)")
}

enum class DcvTechnology(
    val label: String,
    val shortLabel: String,
    val sensorSummary: String
) {
    THERMAL_OPTICAL(
        "IR Thermal + Optical Plume Sensors (M.A.R.V.E.L. / Melink)",
        "Thermal + Optical",
        "Canopy-mounted infrared surface sensors + optical smoke/steam sensors modulate VFD fan speed & balancing dampers per cooking zone."
    ),
    DUCT_TEMPERATURE(
        "Duct & Canopy RTD Temperature Sensors",
        "Duct RTD Temp",
        "PT100/RTD temperature sensors inside exhaust plenum/duct collar ramp fan speed linearly based on ΔT above kitchen ambient."
    ),
    EQUIPMENT_INTERLOCK(
        "Appliance Power / Gas Solenoid Interlock + VFD",
        "Equipment Interlock",
        "Current transformers (CTs) and gas pressure switches detect active appliances and stage VFD extract & MUA between idle and peak."
    )
}

enum class HoodTreatmentOption(
    val label: String,
    val shortLabel: String,
    val description: String,
    val pressureDropPa: Int,
    val requiresSolidFuelOnly: Boolean = false
) {
    NO_OPTION(
        label = "NO OPTION",
        shortLabel = "NO OPTION",
        description = "Standard UL 1046 stainless steel baffle filtration only (no UV-C, water wash, or water mist).",
        pressureDropPa = 120
    ),
    UVC(
        label = "UVC",
        shortLabel = "UVC",
        description = "UV-C ultraviolet grease-vapour photolysis & odour control cassettes inside exhaust plenum.",
        pressureDropPa = 200
    ),
    WATER_MIST(
        label = "Water Mist",
        shortLabel = "Water Mist",
        description = "Continuous fine water-mist spark arrestor & flue cooling — mandatory exclusive option for Charcoal / Wood / Solid Fuel operation.",
        pressureDropPa = 400,
        requiresSolidFuelOnly = true
    ),
    WATER_WASH(
        label = "Water Wash",
        shortLabel = "Water Wash",
        description = "Automated hot-water & detergent wash-down manifold cycles inside canopy / ceiling plenum.",
        pressureDropPa = 400
    ),
    UVC_MISTY_COMBINED(
        label = "UVC Misty Combined",
        shortLabel = "UVC Misty Combined",
        description = "Combined UV-C grease photolysis paired with fine mist vapour/grease conditioning.",
        pressureDropPa = 480
    ),
    UVC_WATER_WASH(
        label = "UVC Water Wash",
        shortLabel = "UVC Water Wash",
        description = "UV-C grease oxidation combined with automated plenum water-wash cleaning.",
        pressureDropPa = 480
    ),
    WATER_WASH_MISTY(
        label = "Water Wash Misty",
        shortLabel = "Water Wash Misty",
        description = "Automated plenum water-wash combined with continuous mist grease/heat scrubbing.",
        pressureDropPa = 480
    ),
    UVC_WATER_WASH_MISTY(
        label = "UVC Water Wash Misty",
        shortLabel = "UVC Water Wash Misty",
        description = "Complete tri-stage UV-C photolysis + automated water-wash + mist scrubbing plenum system.",
        pressureDropPa = 480
    )
}

enum class PreFilterType(
    val label: String,
    val shortLabel: String,
    val pressureDropPa: Int,
    val note: String
) {
    NONE("No Pre-Filter", "None", 0, "No pre-filtration stage upstream of fine filters."),
    WASHABLE(
        "Washable Metallic Mesh (G4)",
        "Washable",
        65,
        "Cleanable multi-layer aluminum/SS mesh baffle pre-filter (EN 779 G4 / MERV 7)."
    ),
    DISPOSABLE(
        "Disposable Pleated Panel (G4)",
        "Disposable",
        110,
        "High-dust-holding disposable pleated cardboard/synthetic G4 panel pre-filter."
    )
}

enum class CarbonFilterType(
    val label: String,
    val shortLabel: String,
    val pressureDropPa: Int,
    val sectionLengthMm: Int,
    val note: String
) {
    NONE("No Carbon Filter", "None", 0, 0, "Activated carbon odour stage omitted."),
    V_BANK_BOX(
        "Carbon Filter — V-Bank Box Filters",
        "V-Bank Box",
        190,
        600,
        "Pleated V-bank granular activated carbon box cells (low ΔP, compact footprint)."
    ),
    CYLINDRICAL(
        "Carbon Filter — Cylindrical Cartridges",
        "Cylindrical",
        250,
        900,
        "Refillable heavy-duty cylindrical activated carbon canisters (high dwell time & odour capacity)."
    )
}

enum class PcuFanType(
    val label: String,
    val shortLabel: String,
    val totalEfficiency: Double,
    val sectionLengthMm: Int,
    val note: String
) {
    BACKWARD_CURVED_PLUG(
        "Backward-Curved Direct Plug Fan",
        "BC Plug Fan",
        0.72,
        1000,
        "Direct-drive backward-curved impeller inside acoustic plenum (high static capability, clean serviceability)."
    ),
    DIDW_CENTRIFUGAL(
        "DIDW Forward/Backward Centrifugal Fan",
        "DIDW Centrifugal",
        0.70,
        1150,
        "Double-inlet double-width belt/direct centrifugal scroll blower with isolation spring base."
    ),
    EC_PLUG_ARRAY(
        "EC High-Efficiency Plug Fan Array",
        "EC Plug Array",
        0.76,
        950,
        "Electronically commutated multi-fan wall array with built-in modulation & N+1 redundancy."
    ),
    HIGH_TEMP_BIFURCATED(
        "High-Temp Kitchen Exhaust Fan (400°C / 2h)",
        "High-Temp Exhaust",
        0.66,
        1100,
        "Motor-out-of-airstream F400 smoke/grease-rated high-temperature extraction blower."
    )
}

data class PcuInput(
    val numberOfHoodsConnected: Int = 1,
    val autoTotalFlowFromHoods: Boolean = true,
    val manualTotalFlowM3h: Double = 4500.0,
    val autoCalculateExternalStaticPressure: Boolean = true,
    val ductworkAndDischargeLossPa: Double = 250.0,
    val manualExternalStaticPressurePa: Double = 450.0,
    val preFilter: PreFilterType = PreFilterType.WASHABLE,
    val bagFilterEnabled: Boolean = true,
    val uvcFilterEnabled: Boolean = false,
    val espEnabled: Boolean = true,
    val hepaFilterEnabled: Boolean = false,
    val carbonFilter: CarbonFilterType = CarbonFilterType.V_BANK_BOX,
    val fanEnabled: Boolean = true,
    val fanType: PcuFanType = PcuFanType.BACKWARD_CURVED_PLUG,
    val vfdEnabled: Boolean = true
)

data class PcuStageDrop(
    val stageName: String,
    val specDetail: String,
    val pressureDropPa: Int,
    val sectionLengthMm: Int
)

data class PcuSizingResult(
    val numberOfHoodsConnected: Int,
    val perHoodFlowM3h: Double,
    val totalExtractionFlowM3h: Double,
    val totalExtractionFlowCfm: Double,
    val totalExtractionFlowLs: Double,
    val hoodPressureDropPa: Int,
    val ductworkAndDischargeLossPa: Int,
    val externalStaticPressurePa: Int,
    val pcuInternalStaticPressurePa: Int,
    val totalStaticPressurePa: Int,
    val stageBreakdown: List<PcuStageDrop>,
    val filterCellCount: Int,
    val gridColumns: Int,
    val gridRows: Int,
    val pcuFaceVelocityMs: Double,
    val cabinetLengthMm: Int,
    val cabinetWidthMm: Int,
    val cabinetHeightMm: Int,
    val estimatedShaftPowerKw: Double,
    val recommendedMotorKw: Double,
    val recommendedVfdKw: Double,
    val spigotDiameterMm: Int,
    val pcuComplianceNotes: List<String>
)

data class SpigotSizingResult(
    val exhaustSpigotCount: Int,
    val exhaustFlowPerSpigotM3h: Double,
    val exhaustCircularDiameterMm: Int,
    val exhaustCircularVelocityMs: Double,
    val exhaustRectWidthMm: Int,
    val exhaustRectHeightMm: Int,
    val exhaustRectVelocityMs: Double,
    val optimumExhaustSpigotVelocityMs: Double,
    val maxMainExhaustDuctVelocityMs: Double,
    val mainExhaustDuctExceedsMax: Boolean,
    val exhaustHoodDimensionFitOk: Boolean,
    val exhaustCrossCheckNote: String,
    val supplySpigotCount: Int,
    val supplyDesignFlowForSpigotM3h: Double,
    val supplySpigotSourceLabel: String,
    val supplyCircularDiameterMm: Int,
    val supplyCircularVelocityMs: Double,
    val supplyRectWidthMm: Int,
    val supplyRectHeightMm: Int,
    val supplyRectVelocityMs: Double,
    val optimumSupplySpigotVelocityMs: Double,
    val maxMainSupplyDuctVelocityMs: Double,
    val supplyHoodDimensionFitOk: Boolean,
    val supplyCrossCheckNote: String,
    val codeMinSpigotVelocityMs: Double = 5.5,
    val codeMaxSpigotVelocityMs: Double = 9.0,
    val optimumSpigotCodeBasis: String = "DW/172 (6.0–8.0 m/s) • ASHRAE 154 (7.6 m/s) • NFPA 96 ≥ 2.54 m/s",
    val spigotVelocityComplianceNote: String = ""
)

data class KitchenAppliance(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val powerKw: Double,
    val lengthMm: Double = 900.0,
    val depthMm: Double = 800.0,
    val quantity: Int = 1,
    val duty: CookingDuty = CookingDuty.MEDIUM,
    val category: Dw172EquipmentCategory = Dw172EquipmentCategory.RANGES_FRYERS,
    val fuelType: FuelType = FuelType.GAS,
    val dw172ExtractRateM3sPerKw: Double = 0.025,
    val airflowCoefficient: Double = 1.00,
    val originRegionTag: String = "Global / Standard",
    val highPressureSteam: Boolean = false,
    val equipmentNotes: String = "",
    val isSteamOrVapourOnly: Boolean = false,
    val isDishwasher: Boolean = false,
    val isSpecialNonDw172Equipment: Boolean = false,
    val specialEquipmentGroup: String = "DW/172:2018 Published Schedule",
    val dw172StatusBadge: String = "A — Published DW/172 2018",
    val dw172BasisAnalogue: String = "DW/172 Table 2",
    val supportedFuels: List<FuelType> = listOf(FuelType.GAS, FuelType.ELECTRIC),
    val gasCoeffM3sPerM2: Double? = null,
    val electricCoeffM3sPerM2: Double? = null,
    val solidFuelCoeffM3sPerM2: Double? = null,
    val requiresManufacturerData: Boolean = false
) {
    val isDishwasherEquipment: Boolean
        get() = isDishwasher ||
            highPressureSteam ||
            name.contains("Dishwasher", ignoreCase = true) ||
            name.contains("Pot Washer", ignoreCase = true) ||
            name.contains("Tray Washer", ignoreCase = true) ||
            name.contains("Trolley Washer", ignoreCase = true) ||
            name.contains("Warewasher", ignoreCase = true)

    fun activeDw172CoeffM3sPerM2(forFuel: FuelType = fuelType): Double? = when (forFuel) {
        FuelType.GAS -> gasCoeffM3sPerM2 ?: electricCoeffM3sPerM2
        FuelType.ELECTRIC -> electricCoeffM3sPerM2 ?: gasCoeffM3sPerM2
        FuelType.SOLID_FUEL -> solidFuelCoeffM3sPerM2
    }

    fun formattedFuelCoeffSummary(): String {
        val parts = buildList {
            gasCoeffM3sPerM2?.let { add("Gas ${String.format(java.util.Locale.US, "%.2f", it)}") }
            electricCoeffM3sPerM2?.let { add("Elec ${String.format(java.util.Locale.US, "%.2f", it)}") }
            solidFuelCoeffM3sPerM2?.let { add("Solid Fuel ${String.format(java.util.Locale.US, "%.2f", it)}") }
        }
        return when {
            requiresManufacturerData && parts.isEmpty() -> "Manufacturer Data Required (No generic DW/172)"
            parts.isEmpty() -> "Generic / Duty Factor (${String.format(java.util.Locale.US, "%.2f", airflowCoefficient)}×)"
            else -> "${parts.joinToString(" | ")} m³/s/m²"
        }
    }

    fun recommendedMultiplierForFuel(targetFuel: FuelType): Double {
        val fuelCoeff = activeDw172CoeffM3sPerM2(targetFuel)
        if (targetFuel == FuelType.SOLID_FUEL) {
            return when {
                (fuelCoeff ?: 0.0) >= 6.50 -> 1.55
                (fuelCoeff ?: 0.0) >= 6.00 -> 1.48
                (fuelCoeff ?: 0.0) >= 1.20 -> 1.42
                else -> 1.45
            }.coerceAtLeast(airflowCoefficient.coerceAtMost(1.60))
        }
        if (fuelCoeff == null) return airflowCoefficient
        val currentCoeff = activeDw172CoeffM3sPerM2(fuelType) ?: return airflowCoefficient
        if (currentCoeff <= 0.01) return airflowCoefficient
        val scaled = airflowCoefficient * (fuelCoeff / currentCoeff).coerceIn(0.75, 1.35)
        return kotlin.math.round(scaled.coerceIn(1.0, 2.0) * 100.0) / 100.0
    }
}

data class SteamCaptureGuidance(
    val hasAnyWarewasherOrSteam: Boolean = false,
    val hasHighPressureSteam: Boolean = false,
    val activeSteamEquipmentNames: List<String> = emptyList(),
    val recommendedOverhangMm: Int = 200,
    val recommendedFaceVelocityMs: Double = 0.35,
    val recommendedCaptureVelocityMs: Double = 0.35,
    val peakSteamSurgeMultiplier: Double = 1.15,
    val engineeringAssumptions: List<String> = emptyList(),
    val zeroSpillageSuggestions: List<String> = emptyList()
)

data class HoodRecommendation(
    val suggestedHoodType: HoodType,
    val canopyClassTitle: String,
    val filtrationSpec: String,
    val recommendedOverhangMm: Int,
    val totalEquipmentLengthMm: Double,
    val maxEquipmentDepthMm: Double,
    val autoCalculatedHoodLengthM: Double,
    val autoCalculatedHoodDepthM: Double,
    val rationale: String,
    val matchesCurrentSelection: Boolean,
    val warningIfMismatch: String?
)

data class SupplyAirResult(
    val kitchenLayout: KitchenLayoutType,
    val deliveryMethod: SupplyAirDeliveryMethod,
    val mechanicalSupplyM3h: Double,
    val mechanicalSupplyCfm: Double,
    val mechanicalSupplyLs: Double,
    val transferAirM3h: Double,
    val transferAirCfm: Double,
    val recommendedSupplyDuctAreaM2: Double,
    val supplyDuctVelocityMs: Double,
    val maxTerminalDiffuserVelocityMs: Double,
    val targetNegativePressurePa: String,
    val designTempC: String,
    val supplyNotes: List<String>,
    val supplyThroughHood: Boolean = false,
    val hoodIntegratedSupplyM3h: Double = 0.0,
    val hoodIntegratedSupplyCfm: Double = 0.0,
    val hoodIntegratedSupplyLs: Double = 0.0,
    val hoodIntegratedSlotVelocityMs: Double = 0.0,
    val hoodIntegratedSupplySharePct: Int = 0,
    val roomDiffuserRemainingSupplyM3h: Double = 0.0,
    val roomDiffuserRemainingSupplyCfm: Double = 0.0,
    val hoodSupplySizingNote: String = "",
    val countryName: String = "",
    val countryShortCode: String = "",
    val climateZoneTitle: String = "",
    val typicalWeatherRange: String = "",
    val countrySupplyAirStrategy: String = "",
    val untreatedInductionVerdict: UntreatedInductionVerdict = UntreatedInductionVerdict.SEASONAL_TEMPERED_ONLY,
    val maxSafeUntreatedInductionPct: Int = 15,
    val recommendedInductionTempRange: String = "",
    val intakeFiltrationSpec: String = "",
    val recommendedSafeInductionM3h: Double = 0.0,
    val recommendedSafeInductionCfm: Double = 0.0,
    val recommendedConditionedChefZoneM3h: Double = 0.0,
    val recommendedConditionedChefZoneCfm: Double = 0.0,
    val exceedsSafeUntreatedInductionLimit: Boolean = false,
    val chefComfortAndSafetyGuidance: List<String> = emptyList(),
    val transferAirLs: Double = transferAirM3h / 3.6,
    val mechanicalSupplyPct: Int = 85,
    val negativePressurePct: Int = 15,
    val isBohNegativePressure15Compliant: Boolean = true,
    val recommendedWorkAreaSupplyPct: Int = 85,
    val recommendedWorkAreaSupplyM3h: Double = mechanicalSupplyM3h,
    val recommendedWorkAreaSupplyCfm: Double = mechanicalSupplyCfm,
    val recommendedWorkAreaSupplyLs: Double = mechanicalSupplyLs,
    val recommendedDiningTransferAirPct: Int = 15,
    val recommendedDiningTransferAirM3h: Double = transferAirM3h,
    val recommendedDiningTransferAirCfm: Double = transferAirCfm,
    val recommendedDiningTransferAirLs: Double = transferAirM3h / 3.6,
    val airflowBalanceHeadline: String = "",
    val airflowBalanceGuidance: String = ""
)

data class DcvCalculationResult(
    val enabled: Boolean,
    val technology: DcvTechnology,
    val designFlowM3h: Double,
    val designFlowCfm: Double,
    val idleFlowM3h: Double,
    val idleFlowCfm: Double,
    val idleFaceVelocityMs: Double,
    val idleDuctVelocityMs: Double,
    val idleMeetsNfpaMinDuct: Boolean,
    val turndownPercent: Int,
    val estimatedFanEnergySavingsPercent: Int,
    val controlRequirements: List<String>
)

data class ContractorScopeItem(
    val tradeTitle: String,
    val tradeCode: String,
    val summary: String,
    val responsibilities: List<String>
)

data class ContractorDosAndDonts(
    val tradeTitle: String,
    val tradeCode: String,
    val governingStandards: String,
    val dos: List<String>,
    val donts: List<String>
)

enum class ReportDetailLevel(val label: String, val shortLabel: String) {
    DETAILED("Detailed Engineering Report", "Detailed"),
    SUMMARY("Executive Summary Report", "Summary")
}

data class ReportSectionSelection(
    val includeProjectInfo: Boolean = true,
    val includeKitchenSchedule: Boolean = true,
    val includeEquipmentAndDiagram: Boolean = true,
    val includeFacilityCompliance: Boolean = true,
    val includeCrossComparison: Boolean = false
)

data class HoodCalculationInput(
    val facilitySector: FacilitySector = FacilitySector.COMMERCIAL_KITCHEN,
    val projectName: String = "Main Commercial Kitchen",
    val hoodPositionNumber: String = "POS-01",
    val hoodTag: String = "KH-01",
    val engineerName: String = "",
    val clientName: String = "",
    val consultantName: String = "",
    val equipmentContractorName: String = "",
    val projectNotes: String = "",
    val selectedCountry: CountryJurisdiction = CountryJurisdiction.UNITED_STATES,
    val selectedStandard: CalculationStandard = CalculationStandard.DW172,
    val hoodType: HoodType = HoodType.WALL_CANOPY,
    val openSidesMethod: HoodOpenSidesMethod = HoodOpenSidesMethod.AUTO_FROM_HOOD_TYPE,
    val duty: CookingDuty = CookingDuty.MEDIUM,
    val fuelType: FuelType = FuelType.GAS,
    val kitchenLayout: KitchenLayoutType = KitchenLayoutType.BACK_OF_HOUSE,
    val supplyDeliveryMethod: SupplyAirDeliveryMethod = SupplyAirDeliveryMethod.CEILING_LAMINAR,
    val supplyThroughHood: Boolean = false,
    val treatmentOption: HoodTreatmentOption = HoodTreatmentOption.NO_OPTION,
    val autoSizeHoodFromEquipment: Boolean = true,
    val hoodLengthM: Double = 2.7,
    val hoodDepthM: Double = 1.05,
    val hoodBodyHeightMm: Int = 550,
    val rcpCeilingHeightM: Double = 2.70,
    val ventilatedCeilingHeightM: Double = 2.75,
    val clearanceHeightM: Double = 1.15,
    val overhangM: Double = 0.15,
    val useApplianceSchedule: Boolean = true,
    val appliances: List<KitchenAppliance> = defaultAppliances(),
    val manualTotalKw: Double = 60.0,
    val simultaneityFactor: Double = 0.75,
    val ductShape: DuctShape = DuctShape.RECTANGULAR,
    val ductWidthMm: Double = 600.0,
    val ductHeightMm: Double = 400.0,
    val ductDiameterMm: Double = 500.0,
    val makeUpAirRatio: Double = 0.85,
    val dcvEnabled: Boolean = true,
    val dcvTechnology: DcvTechnology = DcvTechnology.THERMAL_OPTICAL,
    val dcvIdleTurndownRatio: Double = 0.50,
    val dcvPeakOperatingShare: Double = 0.35,
    val pcuInput: PcuInput = PcuInput(),
    val unitSystem: DimensionUnitSystem = DimensionUnitSystem.METRIC
) {
    val effectiveConnectedKw: Double
        get() = if (useApplianceSchedule) {
            appliances.sumOf { it.powerKw * it.quantity }.coerceAtLeast(1.0)
        } else {
            manualTotalKw.coerceAtLeast(1.0)
        }
}

fun defaultAppliances(): List<KitchenAppliance> = listOf(
    KitchenAppliance(
        name = "6-Burner Gas Open Top Range",
        powerKw = 32.0,
        lengthMm = 900.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025,
        airflowCoefficient = 1.00,
        originRegionTag = "Global / Standard",
        supportedFuels = listOf(FuelType.GAS, FuelType.ELECTRIC),
        gasCoeffM3sPerM2 = 0.40,
        electricCoeffM3sPerM2 = 0.30
    ),
    KitchenAppliance(
        name = "Deep Fat Fryer (Twin Tank)",
        powerKw = 18.0,
        lengthMm = 700.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.028,
        airflowCoefficient = 1.00,
        originRegionTag = "Global / Standard",
        supportedFuels = listOf(FuelType.GAS, FuelType.ELECTRIC),
        gasCoeffM3sPerM2 = 0.50,
        electricCoeffM3sPerM2 = 0.45
    ),
    KitchenAppliance(
        name = "Commercial Griddle / Plancha",
        powerKw = 14.0,
        lengthMm = 800.0,
        depthMm = 850.0,
        quantity = 1,
        duty = CookingDuty.MEDIUM,
        category = Dw172EquipmentCategory.RANGES_FRYERS,
        fuelType = FuelType.GAS,
        dw172ExtractRateM3sPerKw = 0.025,
        airflowCoefficient = 1.00,
        originRegionTag = "Global / Standard",
        supportedFuels = listOf(FuelType.GAS, FuelType.ELECTRIC),
        gasCoeffM3sPerM2 = 0.45,
        electricCoeffM3sPerM2 = 0.40
    )
)

fun dw172EquipmentCatalogue(): List<KitchenAppliance> = Dw172AndSpecialEquipmentCatalogue.allCatalogue()


data class StandardCalculationResult(
    val standard: CalculationStandard,
    val flowM3PerHour: Double,
    val flowCfm: Double,
    val flowLitersPerSec: Double,
    val flowM3PerSec: Double,
    val faceVelocityMs: Double,
    val captureVelocityMs: Double,
    val ductVelocityMs: Double,
    val ductVelocityFpm: Double,
    val ductVelocityStatus: DuctVelocityStatus,
    val makeUpAirM3PerHour: Double,
    val makeUpAirCfm: Double,
    val canopyFaceAreaM2: Double,
    val openPerimeterM: Double,
    val openCurtainAreaM2: Double,
    val ductAreaM2: Double,
    val sensibleConvectiveKw: Double,
    val hydraulicDiameterM: Double,
    val maxEquipmentCoefficient: Double = 1.0,
    val governingCoefficientEquipment: String = "Standard",
    val baseFlowBeforeCoefficientM3h: Double = flowM3PerHour,
    val optimumDuctVelocityMs: Double = 7.6,
    val optimumDuctCodeBasis: String = "DW/172 (6.0–8.0 m/s) • ASHRAE 154 (7.6 m/s) • NFPA 96 ≥ 2.54 m/s",
    val governingBasis: String,
    val formulaBreakdown: List<String>,
    val complianceNotes: List<String>
)

enum class RcpIntersectionType(
    val label: String,
    val shortLabel: String
) {
    EXPOSED_SKIRT_INFILL_TO_RCP(
        label = "SS Vertical Infill Skirt to RCP + Sealed Duct Collar",
        shortLabel = "SS Infill Skirt to RCP"
    ),
    FLUSH_AT_RCP(
        label = "Flush Top Deck Alignment at RCP Plane (50×50 SS Trim)",
        shortLabel = "Flush @ RCP Plane"
    ),
    RECESSED_THROUGH_RCP(
        label = "Canopy Recessed Through RCP w/ 50×50 SS Trim Angle",
        shortLabel = "Recessed Through RCP"
    ),
    FLUSH_INTEGRAL_CEILING(
        label = "Integral Ventilated Ceiling Forming Flush RCP Plane",
        shortLabel = "Integral Flush RCP"
    )
}

data class HoodInstallationGeometry(
    val applianceWorkingHeightM: Double = 0.90,
    val clearanceHeightM: Double = 1.15,
    val installationHeightAfflM: Double = 2.05,
    val hoodBodyHeightM: Double = 0.55,
    val hoodTopElevationAfflM: Double = 2.60,
    val rcpCeilingHeightAfflM: Double = 2.70,
    val slabHeightAfflM: Double = 3.25,
    val infillSkirtHeightMm: Int = 100,
    val recessedIntoPlenumMm: Int = 0,
    val rcpIntersectionType: RcpIntersectionType = RcpIntersectionType.EXPOSED_SKIRT_INFILL_TO_RCP,
    val openSidesMethod: HoodOpenSidesMethod = HoodOpenSidesMethod.AUTO_FROM_HOOD_TYPE,
    val openSidesCount: Int = 3,
    val openSidesFactor: Double = 1.00,
    val openSidesSummary: String = "3 open sides (front + left + right)",
    val methodOfInstallationTitle: String = "Wall SS Z-Cleat + M10 Structural Slab Drop Rods",
    val rcpIntersectionDetail: String = "",
    val installationSteps: List<String> = emptyList()
)

data class VentlessRecirculationGuidance(
    val hasGasEquipmentWarning: Boolean,
    val hasSolidFuelHazard: Boolean,
    val inbuiltFireSuppressionMandatory: Boolean = true,
    val fireSuppressionSummary: String,
    val whyGasIsProhibitedSummary: String,
    val whyGasIsProhibitedReasons: List<String>,
    val insistedGasPrecautions: List<String>,
    val pros: List<String>,
    val cons: List<String>,
    val dos: List<String>,
    val donts: List<String>
)

data class FullCalculationBundle(
    val input: HoodCalculationInput,
    val effectiveInput: HoodCalculationInput,
    val primaryResult: StandardCalculationResult,
    val allStandardResults: List<StandardCalculationResult>,
    val hoodRecommendation: HoodRecommendation,
    val steamCaptureGuidance: SteamCaptureGuidance = SteamCaptureGuidance(),
    val supplyAirResult: SupplyAirResult,
    val dcvResult: DcvCalculationResult,
    val contractorScopes: List<ContractorScopeItem>,
    val generalRegulatoryNotes: List<String> = emptyList(),
    val contractorDosAndDonts: List<ContractorDosAndDonts> = emptyList(),
    val hoodPressureDropPa: Int,
    val spigotSizing: SpigotSizingResult,
    val pcuResult: PcuSizingResult,
    val activeCountryResult: CountryCalculationResult,
    val allCountryResults: List<CountryCalculationResult>,
    val installationGeometry: HoodInstallationGeometry = HoodInstallationGeometry(),
    val greaseFilterResult: GreaseFilterAnalysisResult? = null,
    val ductSizerResult: DuctSizerCalculationResult? = null,
    val spigotCalcResult: SpigotCalculatorResult? = null,
    val seismicHangingResult: SeismicHangingLoadResult? = null,
    val pressureDropResult: PressureDropResult? = null,
    val multiKitchenResult: MultiKitchenBundleResult? = null,
    val ventlessGuidance: VentlessRecirculationGuidance? = null,
    val thermalPlumeCfd: ThermalPlumeCfdResult? = null,
    val userInterventionNotes: List<UserInterventionNote> = emptyList()
)
