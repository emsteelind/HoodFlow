package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.local.AppPreferencesRepository
import com.example.domain.AppExperienceMode
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

enum class AuthMode(val label: String) {
    LOCAL_GUEST("Not Signed In"),
    ONLINE_ASSIGNED_USER("Online Verified User"),
    ONLINE_ADMIN("Online Owner / Admin"),
    OFFLINE_SUPER_USER("Offline Super-User")
}

enum class AccessApprovalStatus(val label: String) {
    UNAUTHENTICATED("Sign-In Required"),
    PENDING_APPROVAL("Pending Owner Approval"),
    APPROVED("Owner Approved"),
    ADMIN("Owner / Administrator"),
    OFFLINE_SUPER("Offline Super-User")
}

data class AssignedUserRecord(
    val email: String,
    val assignedRole: AppExperienceMode,
    val active: Boolean
)

data class PendingAccessRequest(
    val email: String,
    val uid: String,
    val displayName: String,
    val status: String
)

data class AuthSession(
    val mode: AuthMode = AuthMode.LOCAL_GUEST,
    val uid: String? = null,
    val email: String? = null,
    val displayName: String = "Guest Engineer",
    val assignedRole: AppExperienceMode? = null,
    val isAuthorizedOnline: Boolean = false,
    val approvalStatus: AccessApprovalStatus = AccessApprovalStatus.UNAUTHENTICATED,
    val statusNote: String = "Sign in with Google for owner-approved USER / KEC or CONSULTANT access."
) {
    val isSuperUser: Boolean
        get() = mode == AuthMode.OFFLINE_SUPER_USER || mode == AuthMode.ONLINE_ADMIN

    val isOfflineSuperMode: Boolean
        get() = mode == AuthMode.OFFLINE_SUPER_USER

    val canEnterWorkspace: Boolean
        get() = mode == AuthMode.OFFLINE_SUPER_USER || isAuthorizedOnline
}

class AuthRepository(
    private val context: Context,
    private val prefsRepository: AppPreferencesRepository
) {

    private val auth: FirebaseAuth?
        get() = runCatching { FirebaseAuth.getInstance() }.getOrNull()

    private val firestore: FirebaseFirestore?
        get() = runCatching {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        }.getOrNull()

    suspend fun restoreOnlineSessionIfSignedIn(): Result<AuthSession> {
        val currentUser = auth?.currentUser ?: return Result.success(AuthSession())
        return resolveAndValidateOnlineUser(currentUser)
    }

    suspend fun signInWithGoogleOnline(activityContext: Context): Result<AuthSession> {
        return try {
            val activity = activityContext.findActivity()
                ?: return Result.failure(IllegalStateException("Google Sign-In requires an active screen context."))

            val serverClientId = runCatching {
                context.getString(R.string.default_web_client_id)
            }.getOrNull().orEmpty()
            if (serverClientId.isBlank()) {
                return Result.failure(IllegalStateException("Google OAuth web client ID is missing in configuration."))
            }

            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()

            val credentialResponse = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = credentialResponse.credential
            if (credential !is CustomCredential ||
                credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                return Result.failure(IllegalStateException("Unsupported credential returned by Google Sign-In."))
            }

            val googleIdCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCred = GoogleAuthProvider.getCredential(googleIdCredential.idToken, null)
            val firebaseAuth = auth
                ?: return Result.failure(IllegalStateException("Firebase Authentication is unavailable."))
            val authResult = firebaseAuth.signInWithCredential(firebaseCred).awaitTask()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Firebase sign-in returned no user."))

            resolveAndValidateOnlineUser(user)
        } catch (ce: CancellationException) {
            throw ce
        } catch (cancelled: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled", cancelled)
            Result.failure(
                IllegalStateException("Sign-in was cancelled. Please select your Google account to continue.")
            )
        } catch (noCred: NoCredentialException) {
            Log.w(TAG, "No Google credentials found on device", noCred)
            Result.failure(
                IllegalStateException("No Google account found on device. Add a Google account first.")
            )
        } catch (gce: GetCredentialException) {
            Log.w(TAG, "Credential Manager error during Google Sign-In", gce)
            Result.failure(IllegalStateException(gce.localizedMessage ?: "Google Sign-In failed."))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun switchUserOnline(activityContext: Context): Result<AuthSession> {
        signOut()
        return signInWithGoogleOnline(activityContext)
    }

    suspend fun signInOfflineSuperUser(username: String, pin: String): Result<AuthSession> {
        return try {
            val verified = prefsRepository.verifyOfflineSuperUser(username, pin)
            if (!verified) {
                Result.failure(IllegalArgumentException("Invalid Offline Super-User username or PIN."))
            } else {
                Result.success(
                    AuthSession(
                        mode = AuthMode.OFFLINE_SUPER_USER,
                        uid = "offline-super-user",
                        email = "${username.trim().lowercase(Locale.US)}@local.device",
                        displayName = "Offline Super-User (${username.trim()})",
                        assignedRole = AppExperienceMode.CONSULTANT,
                        isAuthorizedOnline = false,
                        approvalStatus = AccessApprovalStatus.OFFLINE_SUPER,
                        statusNote = "Verified Offline Super-User access unlocked (full Consultant & local DB privileges)."
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchAssignedUsersAllowlist(): Result<List<AssignedUserRecord>> {
        return try {
            val db = firestore
                ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
            val snap = db.collection("assigned_users").get().awaitTask()
            val list = snap.documents.mapNotNull { doc ->
                val email = doc.getString("email") ?: doc.id
                val roleRaw = doc.getString("assignedRole") ?: "USER"
                val role = if (roleRaw == AppExperienceMode.CONSULTANT.name) {
                    AppExperienceMode.CONSULTANT
                } else {
                    AppExperienceMode.USER
                }
                val active = doc.getBoolean("active") ?: true
                AssignedUserRecord(email = email, assignedRole = role, active = active)
            }.sortedBy { it.email }
            Result.success(list)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fse: FirebaseFirestoreException) {
            Result.failure(IllegalStateException(friendlyFirestoreError(fse)))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun fetchPendingAccessRequests(): Result<List<PendingAccessRequest>> {
        return try {
            val db = firestore
                ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
            val snap = db.collection("access_requests").get().awaitTask()
            val list = snap.documents.mapNotNull { doc ->
                val email = doc.getString("email") ?: doc.id
                val uid = doc.getString("uid") ?: ""
                val displayName = doc.getString("displayName") ?: email
                val status = doc.getString("status") ?: "PENDING"
                PendingAccessRequest(
                    email = email,
                    uid = uid,
                    displayName = displayName,
                    status = status
                )
            }.sortedBy { it.email }
            Result.success(list)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fse: FirebaseFirestoreException) {
            Result.failure(IllegalStateException(friendlyFirestoreError(fse)))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun approveAccessRequest(email: String, role: AppExperienceMode): Result<Unit> {
        return try {
            val cleanEmail = email.trim().lowercase(Locale.US)
            upsertAssignedUser(cleanEmail, role, active = true).getOrThrow()
            val db = firestore
            runCatching {
                db?.collection("access_requests")?.document(cleanEmail)?.delete()?.awaitTask()
            }
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun rejectAccessRequest(email: String): Result<Unit> {
        return try {
            val cleanEmail = email.trim().lowercase(Locale.US)
            val db = firestore
                ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
            db.collection("access_requests").document(cleanEmail).delete().awaitTask()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fse: FirebaseFirestoreException) {
            Result.failure(IllegalStateException(friendlyFirestoreError(fse)))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun upsertAssignedUser(
        email: String,
        role: AppExperienceMode,
        active: Boolean
    ): Result<Unit> {
        return try {
            val cleanEmail = email.trim().lowercase(Locale.US)
            if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                return Result.failure(IllegalArgumentException("Enter a valid email address."))
            }
            val db = firestore
                ?: return Result.failure(IllegalStateException("Cloud database unavailable."))
            val data = hashMapOf(
                "email" to cleanEmail,
                "assignedRole" to role.name,
                "active" to active,
                "assignedByUid" to (auth?.currentUser?.uid ?: ""),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("assigned_users").document(cleanEmail).set(data).awaitTask()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (fse: FirebaseFirestoreException) {
            Result.failure(IllegalStateException(friendlyFirestoreError(fse)))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun signOut(): Result<AuthSession> {
        return try {
            withContext(NonCancellable) {
                runCatching { auth?.signOut() }
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
            }
            Result.success(AuthSession())
        } catch (_: Throwable) {
            Result.success(AuthSession())
        }
    }

    private suspend fun resolveAndValidateOnlineUser(user: FirebaseUser): Result<AuthSession> {
        val db = firestore
            ?: return Result.success(
                AuthSession(
                    mode = AuthMode.ONLINE_ASSIGNED_USER,
                    uid = user.uid,
                    email = user.email,
                    displayName = user.displayName ?: user.email ?: "Online User",
                    assignedRole = AppExperienceMode.USER,
                    isAuthorizedOnline = false,
                    approvalStatus = AccessApprovalStatus.PENDING_APPROVAL,
                    statusNote = "Cloud validation unavailable. Check network connectivity."
                )
            )

        val emailLower = (user.email ?: "").trim().lowercase(Locale.US)
        val isBootstrappedAdmin = emailLower == ADMIN_EMAIL && user.isEmailVerified

        // Maintain /users/{uid} safely without self-escalating role
        try {
            val userDocRef = db.collection("users").document(user.uid)
            val existingUser = userDocRef.get().awaitTask()
            if (!existingUser.exists()) {
                val initRole = if (isBootstrappedAdmin) "admin" else "user"
                userDocRef.set(
                    hashMapOf(
                        "uid" to user.uid,
                        "email" to emailLower,
                        "displayName" to (user.displayName ?: emailLower),
                        "role" to initRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            } else {
                userDocRef.update(
                    mapOf(
                        "email" to emailLower,
                        "displayName" to (user.displayName ?: emailLower),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitTask()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Profile sync warning: ${e.message}")
        }

        if (isBootstrappedAdmin) {
            return Result.success(
                AuthSession(
                    mode = AuthMode.ONLINE_ADMIN,
                    uid = user.uid,
                    email = emailLower,
                    displayName = user.displayName ?: emailLower,
                    assignedRole = AppExperienceMode.CONSULTANT,
                    isAuthorizedOnline = true,
                    approvalStatus = AccessApprovalStatus.ADMIN,
                    statusNote = "Online Owner verified ($emailLower) — Full Admin & Edition Control."
                )
            )
        }

        if (emailLower.isBlank() || !user.isEmailVerified) {
            return Result.success(
                AuthSession(
                    mode = AuthMode.ONLINE_ASSIGNED_USER,
                    uid = user.uid,
                    email = emailLower.ifBlank { null },
                    displayName = user.displayName ?: "Google User",
                    assignedRole = AppExperienceMode.USER,
                    isAuthorizedOnline = false,
                    approvalStatus = AccessApprovalStatus.PENDING_APPROVAL,
                    statusNote = "Account requires a verified email before owner approval."
                )
            )
        }

        return try {
            val allowDoc = db.collection("assigned_users").document(emailLower).get().awaitTask()
            val isActive = allowDoc.exists() && (allowDoc.getBoolean("active") == true)
            if (isActive) {
                val roleStr = allowDoc.getString("assignedRole") ?: "USER"
                val assignedMode = if (roleStr == AppExperienceMode.CONSULTANT.name) {
                    AppExperienceMode.CONSULTANT
                } else {
                    AppExperienceMode.USER
                }
                Result.success(
                    AuthSession(
                        mode = AuthMode.ONLINE_ASSIGNED_USER,
                        uid = user.uid,
                        email = emailLower,
                        displayName = user.displayName ?: emailLower,
                        assignedRole = assignedMode,
                        isAuthorizedOnline = true,
                        approvalStatus = AccessApprovalStatus.APPROVED,
                        statusNote = "Owner-Approved ${assignedMode.shortLabel} Verified ($emailLower)."
                    )
                )
            } else {
                // Register pending approval request for owner review
                runCatching {
                    db.collection("access_requests").document(emailLower).set(
                        hashMapOf(
                            "email" to emailLower,
                            "uid" to user.uid,
                            "displayName" to (user.displayName ?: emailLower),
                            "status" to "PENDING",
                            "requestedAt" to FieldValue.serverTimestamp()
                        ),
                        SetOptions.merge()
                    ).awaitTask()
                }
                Result.success(
                    AuthSession(
                        mode = AuthMode.ONLINE_ASSIGNED_USER,
                        uid = user.uid,
                        email = emailLower,
                        displayName = user.displayName ?: emailLower,
                        assignedRole = null,
                        isAuthorizedOnline = false,
                        approvalStatus = AccessApprovalStatus.PENDING_APPROVAL,
                        statusNote = "Request submitted for $emailLower. Awaiting owner ($ADMIN_EMAIL) verification and edition assignment (USER / KEC or CONSULTANT)."
                    )
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (fse: FirebaseFirestoreException) {
            Result.success(
                AuthSession(
                    mode = AuthMode.ONLINE_ASSIGNED_USER,
                    uid = user.uid,
                    email = emailLower,
                    displayName = user.displayName ?: emailLower,
                    assignedRole = null,
                    isAuthorizedOnline = false,
                    approvalStatus = AccessApprovalStatus.PENDING_APPROVAL,
                    statusNote = "Online approval check failed (${friendlyFirestoreError(fse)})."
                )
            )
        }
    }

    private fun friendlyFirestoreError(fse: FirebaseFirestoreException): String = when (fse.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied by cloud security rules."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Network unavailable — check internet connection."
        else -> fse.localizedMessage ?: "Cloud validation error."
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
        addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
        addOnCanceledListener { cont.cancel() }
    }

    companion object {
        private const val TAG = "HoodFlowAuthRepo"
        const val ADMIN_EMAIL = "sales@emsteel.ae"
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
