package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.auth.AuthRepository
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.AppPreferencesSnapshot
import com.example.data.local.ProjectDatabase
import com.example.data.local.ProjectRepository
import com.example.data.local.ProjectSnapshotPayload
import com.example.domain.AppExperienceMode
import com.example.domain.DuctShape
import com.example.domain.EngineeringToolsCalculator
import com.example.domain.HoodCalculationInput
import com.example.domain.KitchenHoodCalculator
import com.example.domain.MultiKitchenProjectConfig
import com.example.domain.ReportDetailLevel
import com.example.domain.ReportSectionSelection
import com.example.domain.UserInterventionNote
import com.example.domain.WorkspaceViewMode
import com.example.report.ExcelWorkbookGenerator
import com.example.report.PdfReportGenerator
import com.example.ui.theme.AppThemeSkin
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProjectPersistenceAndAuthTest {

    private lateinit var context: Context
    private lateinit var db: ProjectDatabase
    private lateinit var projectRepository: ProjectRepository
    private lateinit var prefsRepository: AppPreferencesRepository
    private lateinit var authRepository: AuthRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ProjectDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        projectRepository = ProjectRepository(
            context = context,
            projectDao = db.projectDao(),
            firestoreProvider = { null },
            authProvider = { null }
        )
        prefsRepository = AppPreferencesRepository(context)
        authRepository = AuthRepository(
            context = context,
            prefsRepository = prefsRepository
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `room database save load and delete project preserves inputs and user interventions`() = runBlocking {
        val input = HoodCalculationInput(
            projectName = "Grand Palace Banquet",
            clientName = "Royal Hospitality",
            ductShape = DuctShape.CIRCULAR,
            ductDiameterMm = 450.0
        )
        val notes = listOf(
            UserInterventionNote(
                section = "Duct Sizing",
                parameterLabel = "Exhaust Duct Velocity",
                previousValue = "7.6 m/s",
                newValue = "8.8 m/s",
                engineeringImpact = "Duct resized to maintain velocity and recalculated friction loss."
            )
        )
        val baseBundle = KitchenHoodCalculator.calculateAll(input)
        val enriched = EngineeringToolsCalculator.enrichBundle(
            baseBundle = baseBundle,
            userInterventionNotes = notes
        )
        val payload = ProjectSnapshotPayload(
            input = input,
            multiKitchenConfig = MultiKitchenProjectConfig(),
            experienceMode = AppExperienceMode.CONSULTANT,
            userInterventionNotes = notes
        )

        val saved = projectRepository.saveProjectLocallyAndSyncCloud(
            projectId = null,
            payload = payload,
            bundle = enriched,
            ownerEmail = "superadmin@local"
        ).getOrThrow()

        val listAfterSave = projectRepository.observeSavedProjects().first()
        assertEquals(1, listAfterSave.size)
        assertEquals("Grand Palace Banquet", listAfterSave.first().projectName)
        assertEquals("Royal Hospitality", listAfterSave.first().clientName)

        val (_, loadedPayload) = projectRepository.loadProject(saved.id).getOrThrow()
        assertEquals("Grand Palace Banquet", loadedPayload.input.projectName)
        assertEquals(DuctShape.CIRCULAR, loadedPayload.input.ductShape)
        assertEquals(1, loadedPayload.userInterventionNotes.size)
        assertEquals("Exhaust Duct Velocity", loadedPayload.userInterventionNotes.first().parameterLabel)

        projectRepository.deleteProject(saved.id).getOrThrow()
        assertTrue(projectRepository.observeSavedProjects().first().isEmpty())
    }

    @Test
    fun `offline superuser login credential rotation and datastore theme preferences work without network`() = runBlocking {
        // Default credentials superadmin / 2026
        val badAttempt = authRepository.signInOfflineSuperUser("superadmin", "0000")
        assertTrue(badAttempt.isFailure)

        val okSession = authRepository.signInOfflineSuperUser(
            AppPreferencesSnapshot.DEFAULT_SUPER_USER,
            AppPreferencesSnapshot.DEFAULT_SUPER_PIN
        ).getOrThrow()
        assertTrue(okSession.isSuperUser)
        assertTrue(okSession.isOfflineSuperMode)
        assertFalse(okSession.isAuthorizedOnline)

        // Update offline super-user PIN and verify old fails while new succeeds
        prefsRepository.updateOfflineSuperUserCredentials("chief_mep", "8899")
        assertFalse(prefsRepository.verifyOfflineSuperUser("superadmin", "2026"))
        assertTrue(prefsRepository.verifyOfflineSuperUser("chief_mep", "8899"))

        // Preferences round-trip for Theme, Edition, and Layout
        prefsRepository.saveThemeSkin(AppThemeSkin.WHITE_BLACK_GOLD)
        prefsRepository.saveExperienceMode(AppExperienceMode.USER)
        prefsRepository.saveWorkspaceViewMode(WorkspaceViewMode.PAGED_SLIDING)
        val snap = prefsRepository.preferencesFlow.first()
        assertEquals(AppThemeSkin.WHITE_BLACK_GOLD, snap.themeSkin)
        assertEquals(AppExperienceMode.USER, snap.experienceMode)
        assertEquals(WorkspaceViewMode.PAGED_SLIDING, snap.workspaceViewMode)
    }

    @Test
    fun `pdf and excel exports include highlighted user interventions and thermal plume cfd section`() {
        val input = HoodCalculationInput(projectName = "Palace Show Kitchen")
        val notes = listOf(
            UserInterventionNote(
                section = "Duct Sizing",
                parameterLabel = "Manual Duct Dimensions",
                previousValue = "Velocity Driven",
                newValue = "600x400 mm (8.2 m/s)",
                engineeringImpact = "Manual override validated against grease transport minimum."
            )
        )
        val enriched = EngineeringToolsCalculator.enrichBundle(
            baseBundle = KitchenHoodCalculator.calculateAll(input),
            userInterventionNotes = notes
        )

        assertEquals("HoodFlow_Palace_Show_Kitchen_POS-01_Detailed.pdf", PdfReportGenerator.suggestedFileName(enriched, ReportDetailLevel.DETAILED))
        assertTrue(enriched.userInterventionNotes.isNotEmpty())
        assertTrue((enriched.thermalPlumeCfd?.zones?.size ?: 0) > 0)

        val xlsxOut = ByteArrayOutputStream()
        ExcelWorkbookGenerator.writeWorkbookToStream(
            bundle = enriched,
            outputStream = xlsxOut,
            detailLevel = ReportDetailLevel.DETAILED,
            sectionSelection = ReportSectionSelection(includeCrossComparison = false)
        )
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(xlsxOut.toByteArray())).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                entries[entry.name] = zin.readBytes().toString(Charsets.UTF_8)
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }
        val sheet3 = entries.getValue("xl/worksheets/sheet3.xml")
        val sheet4 = entries.getValue("xl/worksheets/sheet4.xml")
        assertTrue(sheet3.contains("THERMAL PLUME MINI-CFD ANALYSIS"))
        assertTrue(sheet4.contains("HIGHLIGHTED USER INTERVENTIONS"))
        assertTrue(sheet4.contains("Manual Duct Dimensions"))
    }

    @Test
    fun `online auth session allows owner-approved user and consultant entry directly without 2fa`() = runBlocking {
        val pendingApproval = com.example.data.auth.AuthSession(
            mode = com.example.data.auth.AuthMode.LOCAL_GUEST,
            isAuthorizedOnline = false,
            approvalStatus = com.example.data.auth.AccessApprovalStatus.PENDING_APPROVAL
        )
        assertFalse(pendingApproval.canEnterWorkspace)

        val approvedKecUser = com.example.data.auth.AuthSession(
            mode = com.example.data.auth.AuthMode.ONLINE_ASSIGNED_USER,
            uid = "u-1",
            email = "kec@example.com",
            assignedRole = AppExperienceMode.USER,
            isAuthorizedOnline = true,
            approvalStatus = com.example.data.auth.AccessApprovalStatus.APPROVED
        )
        assertTrue("Owner-approved USER / KEC should enter workspace directly without 2FA", approvedKecUser.canEnterWorkspace)
        assertEquals("USER / KEC", AppExperienceMode.USER.shortLabel)

        val approvedConsultant = approvedKecUser.copy(
            mode = com.example.data.auth.AuthMode.ONLINE_ASSIGNED_USER,
            assignedRole = AppExperienceMode.CONSULTANT
        )
        assertTrue(approvedConsultant.canEnterWorkspace)

        prefsRepository.saveThemeSkin(AppThemeSkin.ROYAL_PEARL_WHITE_GOLD)
        assertEquals(AppThemeSkin.ROYAL_PEARL_WHITE_GOLD, prefsRepository.preferencesFlow.first().themeSkin)
    }
}
