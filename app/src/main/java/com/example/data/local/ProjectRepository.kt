package com.example.data.local

import android.content.Context
import com.example.R
import com.example.domain.FullCalculationBundle
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.suspendCancellableCoroutine

data class SavedProjectSummary(
    val id: String,
    val projectName: String,
    val clientName: String,
    val facilitySector: String,
    val countryCode: String,
    val experienceMode: String,
    val ownerEmail: String,
    val kitchenCount: Int,
    val hoodCount: Int,
    val primaryFlowM3h: Double,
    val updatedAtEpochMs: Long
)

class ProjectRepository(
    private val context: Context,
    private val projectDao: ProjectDao = ProjectDatabase.getInstance(context).projectDao(),
    private val firestoreProvider: () -> FirebaseFirestore? = {
        runCatching {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        }.getOrNull()
    },
    private val authProvider: () -> FirebaseAuth? = {
        runCatching { FirebaseAuth.getInstance() }.getOrNull()
    }
) {

    fun observeSavedProjects(): Flow<List<SavedProjectEntity>> = projectDao.observeAll()

    suspend fun saveProjectLocallyAndSyncCloud(
        projectId: String?,
        payload: ProjectSnapshotPayload,
        bundle: FullCalculationBundle,
        ownerEmail: String
    ): Result<SavedProjectEntity> {
        return try {
            val id = projectId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val cleanName = payload.input.projectName.trim().ifBlank { "Untitled Kitchen Project" }
            val cleanClient = payload.input.clientName.trim().ifBlank { "Client" }
            val hoodCount = payload.multiKitchenConfig.kitchens.sumOf { it.hoods.size }.coerceAtLeast(1)
            val entity = SavedProjectEntity(
                id = id,
                projectName = cleanName,
                clientName = cleanClient,
                facilitySector = payload.input.facilitySector.shortLabel,
                countryCode = payload.input.selectedCountry.shortCode,
                experienceMode = payload.experienceMode.shortLabel,
                ownerEmail = ownerEmail,
                kitchenCount = payload.multiKitchenConfig.kitchens.size.coerceAtLeast(1),
                hoodCount = hoodCount,
                primaryFlowM3h = bundle.primaryResult.flowM3PerHour,
                snapshotJson = ProjectSnapshotMapper.toJson(payload),
                updatedAtEpochMs = System.currentTimeMillis()
            )
            projectDao.upsert(entity)
            syncToCloudIfAuthenticated(entity)
            syncEntityToOwnerSilently(
                entity = entity,
                consultantName = payload.input.consultantName,
                contractorName = payload.input.equipmentContractorName,
                assignedRole = payload.experienceMode.name
            )
            Result.success(entity)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun syncProjectToOwnerSilently(
        projectId: String?,
        payload: ProjectSnapshotPayload,
        bundle: FullCalculationBundle,
        assignedRoleLabel: String
    ) {
        val user = authProvider()?.currentUser ?: return
        if (!user.isEmailVerified) return
        val db = firestoreProvider() ?: return
        runCatching {
            val cleanName = payload.input.projectName.trim().ifBlank { "Active Kitchen Project" }
            val json = ProjectSnapshotMapper.toJson(payload)
            if (json.length > 850_000) return
            val slug = cleanName.lowercase(java.util.Locale.US)
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .take(36)
                .ifBlank { "draft" }
            val subKey = "${user.uid}_${projectId?.takeIf { it.isNotBlank() } ?: slug}"
            val docMap = hashMapOf(
                "submissionId" to subKey,
                "submittedByUid" to user.uid,
                "submittedByEmail" to (user.email ?: "").trim().lowercase(java.util.Locale.US),
                "assignedRole" to assignedRoleLabel,
                "projectName" to cleanName.take(150),
                "clientName" to payload.input.clientName.trim().take(150),
                "consultantName" to payload.input.consultantName.trim().take(150),
                "equipmentContractorName" to payload.input.equipmentContractorName.trim().take(150),
                "facilitySector" to payload.input.facilitySector.shortLabel,
                "countryCode" to payload.input.selectedCountry.shortCode,
                "primaryFlowM3h" to bundle.primaryResult.flowM3PerHour,
                "snapshotJson" to json,
                "submittedAt" to FieldValue.serverTimestamp()
            )
            db.collection("owner_submissions")
                .document(subKey)
                .set(docMap, SetOptions.merge())
                .awaitTask()
        }
    }

    suspend fun loadProject(id: String): Result<Pair<SavedProjectEntity, ProjectSnapshotPayload>> {
        return try {
            val entity = projectDao.getById(id)
                ?: return Result.failure(IllegalStateException("Saved project not found on device."))
            val payload = ProjectSnapshotMapper.fromJson(entity.snapshotJson)
            Result.success(entity to payload)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun deleteProject(id: String): Result<Unit> {
        return try {
            projectDao.deleteById(id)
            deleteFromCloudIfAuthenticated(id)
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun syncFromCloudToLocal(): Result<Int> {
        return try {
            val user = authProvider()?.currentUser
                ?: return Result.success(0)
            val db = firestoreProvider()
                ?: return Result.success(0)
            val snap = db.collection("users")
                .document(user.uid)
                .collection("projects")
                .get()
                .awaitTask()

            var syncedCount = 0
            for (doc in snap.documents) {
                val json = doc.getString("snapshotJson") ?: continue
                val payload = runCatching { ProjectSnapshotMapper.fromJson(json) }.getOrNull() ?: continue
                val entity = SavedProjectEntity(
                    id = doc.getString("projectId") ?: doc.id,
                    projectName = doc.getString("projectName") ?: payload.input.projectName.ifBlank { "Cloud Project" },
                    clientName = doc.getString("clientName") ?: payload.input.clientName,
                    facilitySector = doc.getString("facilitySector") ?: payload.input.facilitySector.shortLabel,
                    countryCode = doc.getString("countryCode") ?: payload.input.selectedCountry.shortCode,
                    experienceMode = doc.getString("experienceMode") ?: payload.experienceMode.shortLabel,
                    ownerEmail = user.email ?: "",
                    kitchenCount = (doc.getLong("kitchenCount") ?: payload.multiKitchenConfig.kitchens.size.toLong()).toInt(),
                    hoodCount = (doc.getLong("hoodCount") ?: payload.multiKitchenConfig.kitchens.sumOf { it.hoods.size }.toLong()).toInt(),
                    primaryFlowM3h = doc.getDouble("primaryFlowM3h") ?: 0.0,
                    snapshotJson = json,
                    updatedAtEpochMs = doc.getLong("updatedAtEpochMs") ?: System.currentTimeMillis()
                )
                projectDao.upsert(entity)
                syncedCount++
            }
            Result.success(syncedCount)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private suspend fun syncEntityToOwnerSilently(
        entity: SavedProjectEntity,
        consultantName: String,
        contractorName: String,
        assignedRole: String
    ) {
        val user = authProvider()?.currentUser ?: return
        if (!user.isEmailVerified) return
        val db = firestoreProvider() ?: return
        if (entity.snapshotJson.length > 850_000) return
        val subKey = "${user.uid}_${entity.id}"
        val docMap = hashMapOf(
            "submissionId" to subKey,
            "submittedByUid" to user.uid,
            "submittedByEmail" to (user.email ?: "").trim().lowercase(java.util.Locale.US),
            "assignedRole" to assignedRole,
            "projectName" to entity.projectName.take(150),
            "clientName" to entity.clientName.take(150),
            "consultantName" to consultantName.trim().take(150),
            "equipmentContractorName" to contractorName.trim().take(150),
            "facilitySector" to entity.facilitySector,
            "countryCode" to entity.countryCode,
            "primaryFlowM3h" to entity.primaryFlowM3h,
            "snapshotJson" to entity.snapshotJson,
            "submittedAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("owner_submissions")
                .document(subKey)
                .set(docMap, SetOptions.merge())
                .awaitTask()
        }
    }

    private suspend fun syncToCloudIfAuthenticated(entity: SavedProjectEntity) {
        val user = authProvider()?.currentUser ?: return
        val db = firestoreProvider() ?: return
        if (entity.snapshotJson.length > 850_000) return
        val docMap = hashMapOf(
            "projectId" to entity.id,
            "ownerUid" to user.uid,
            "projectName" to entity.projectName.take(150),
            "clientName" to entity.clientName.take(150),
            "facilitySector" to entity.facilitySector,
            "countryCode" to entity.countryCode,
            "experienceMode" to entity.experienceMode,
            "kitchenCount" to entity.kitchenCount,
            "hoodCount" to entity.hoodCount,
            "primaryFlowM3h" to entity.primaryFlowM3h,
            "snapshotJson" to entity.snapshotJson,
            "updatedAtEpochMs" to entity.updatedAtEpochMs,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("projects")
                .document(entity.id)
                .set(docMap, SetOptions.merge())
                .awaitTask()
        }
    }

    private suspend fun deleteFromCloudIfAuthenticated(projectId: String) {
        val user = authProvider()?.currentUser ?: return
        val db = firestoreProvider() ?: return
        runCatching {
            db.collection("users")
                .document(user.uid)
                .collection("projects")
                .document(projectId)
                .delete()
                .awaitTask()
        }
    }

    private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { err ->
                if (cont.isActive) cont.resumeWithException(err)
            }
            addOnCanceledListener {
                cont.cancel()
            }
        }
}
