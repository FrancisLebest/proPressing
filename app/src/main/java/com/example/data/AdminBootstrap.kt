package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.R
import com.example.core.FirebaseAuthInitializer
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val ADMIN_BOOTSTRAP_TAG = "AdminBootstrap"

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "SUPER_ADMIN",
    val active: Boolean = true,
    val provider: String = "CLIENT_DEBUG_BOOTSTRAP",
    val bootstrapSource: String = "android_debug_bootstrap",
    val createdByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

sealed interface AdminRecordBootstrapResult {
    data class Created(
        val documentId: String,
        val email: String,
        val accountProvisioned: Boolean = false
    ) : AdminRecordBootstrapResult

    data class AlreadyExists(val documentId: String, val email: String) : AdminRecordBootstrapResult
    data object SkippedInProductionBuild : AdminRecordBootstrapResult
    data object SkippedUnauthorizedSession : AdminRecordBootstrapResult
    data object SkippedMissingDebugCredentials : AdminRecordBootstrapResult
    data class ProviderDisabledInConsole(val detail: String) : AdminRecordBootstrapResult
    data class Error(val message: String) : AdminRecordBootstrapResult
}

/**
 * Debug-only Super-Admin bootstrapper for `lebest2london@gmail.com`.
 *
 * Security invariants:
 * 1. Strictly gated by [BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP] (compiled as `false` in release
 *    builds) so production binaries never execute client-side admin creation.
 * 2. Never embeds hardcoded plaintext passwords in source code; optional debug account provisioning
 *    reads credentials strictly from environment-injected [AdminBootstrapCredentialSource].
 * 3. Always targets the named Firestore database (`R.string.firestore_database_id`), never `(default)`.
 * 4. Checks the Firestore `admins` collection for `lebest2london@gmail.com` and creates the document
 *    with server timestamps (`FieldValue.serverTimestamp()`) and audit metadata when missing.
 * 5. If a temporary debug Auth account is created during unauthenticated startup, signs out inside
 *    a `NonCancellable` block so the app's authentication gate remains enforced.
 */
object AdminBootstrap {
    const val ADMINS_COLLECTION = "admins"
    const val TARGET_ADMIN_EMAIL = "lebest2london@gmail.com"
    const val TARGET_ADMIN_DOC_ID = "lebest2london_gmail_com"
    private const val DEFAULT_DISPLAY_NAME = "Super-Admin Gestion Pro Africa"

    private val mutex = Mutex()

    /**
     * Pure pre-flight policy check for authenticated debug admin document verification.
     */
    fun evaluatePreFlightGuard(
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        currentUserUid: String?,
        currentUserEmail: String?
    ): AdminRecordBootstrapResult? {
        if (!allowClientBootstrap) {
            return AdminRecordBootstrapResult.SkippedInProductionBuild
        }
        if (currentUserUid.isNullOrBlank() ||
            !PlatformSuperAdminConfig.isPlatformSuperAdminEmail(currentUserEmail)
        ) {
            return AdminRecordBootstrapResult.SkippedUnauthorizedSession
        }
        return null
    }

    /**
     * Pure pre-flight policy check for unauthenticated debug account + document initialization.
     */
    fun evaluateAccountInitializationGuard(
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        credentialSource: AdminBootstrapCredentialSource = BuildConfigAdminCredentialSource
    ): AdminRecordBootstrapResult? {
        if (!allowClientBootstrap || !credentialSource.isClientBootstrapAllowed()) {
            return AdminRecordBootstrapResult.SkippedInProductionBuild
        }
        val configuredPassword = credentialSource.superAdminPassword()
        if (configuredPassword.isBlank()) {
            return AdminRecordBootstrapResult.SkippedMissingDebugCredentials
        }
        val configuredEmail = credentialSource.superAdminEmail().trim().lowercase()
        if (configuredEmail.isNotBlank() && !PlatformSuperAdminConfig.isPlatformSuperAdminEmail(configuredEmail)) {
            return AdminRecordBootstrapResult.SkippedUnauthorizedSession
        }
        if (!AuthInputValidator.evaluatePassword(configuredPassword).isAcceptable) {
            return AdminRecordBootstrapResult.Error(
                "Mot de passe de provisioning debug trop faible pour $TARGET_ADMIN_EMAIL."
            )
        }
        return null
    }

    /**
     * Builds the canonical Firestore payload aligned 1:1 with `firestore.rules` `/admins/{adminId}`.
     */
    fun buildAdminDocumentPayload(
        createdByUid: String,
        email: String = TARGET_ADMIN_EMAIL,
        provider: String = "CLIENT_DEBUG_BOOTSTRAP"
    ): Map<String, Any> = mapOf(
        "email" to email.trim().lowercase(),
        "displayName" to DEFAULT_DISPLAY_NAME,
        "role" to "SUPER_ADMIN",
        "active" to true,
        "provider" to provider,
        "bootstrapSource" to "android_debug_bootstrap",
        "createdByUid" to createdByUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    /**
     * Ensures the `lebest2london@gmail.com` Super-Admin account and Firestore `admins` document exist
     * when running in debug builds ([BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP] == true).
     */
    suspend fun ensureAdminExists(
        context: Context,
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        credentialSource: AdminBootstrapCredentialSource = BuildConfigAdminCredentialSource
    ): AdminRecordBootstrapResult {
        if (!allowClientBootstrap) {
            return AdminRecordBootstrapResult.SkippedInProductionBuild
        }
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(databaseId)
        return ensureAdminExists(
            firestore = firestore,
            auth = Firebase.auth,
            allowClientBootstrap = allowClientBootstrap,
            credentialSource = credentialSource
        )
    }

    /**
     * Overload accepting explicit [FirebaseFirestore], [FirebaseAuth], and [AdminBootstrapCredentialSource].
     */
    suspend fun ensureAdminExists(
        firestore: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth,
        allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
        credentialSource: AdminBootstrapCredentialSource = BuildConfigAdminCredentialSource
    ): AdminRecordBootstrapResult {
        if (!allowClientBootstrap) {
            return AdminRecordBootstrapResult.SkippedInProductionBuild
        }

        return mutex.withLock {
            val existingUser = auth.currentUser
            if (existingUser != null) {
                val guard = evaluatePreFlightGuard(
                    allowClientBootstrap = allowClientBootstrap,
                    currentUserUid = existingUser.uid,
                    currentUserEmail = existingUser.email
                )
                if (guard != null) {
                    return@withLock guard
                }
                return@withLock ensureFirestoreAdminDocument(
                    firestore = firestore,
                    actorUid = existingUser.uid,
                    provider = "CLIENT_DEBUG_BOOTSTRAP",
                    accountProvisioned = false
                )
            }

            // Unauthenticated debug startup path: initialize the Auth account (using env-injected
            // debug credentials only) and immediately seed the Firestore `admins` document if missing.
            val initGuard = evaluateAccountInitializationGuard(
                allowClientBootstrap = allowClientBootstrap,
                credentialSource = credentialSource
            )
            if (initGuard != null) {
                return@withLock initGuard
            }

            if (!FirebaseAuthInitializer.isEmailPasswordServerEnabled()) {
                return@withLock AdminRecordBootstrapResult.ProviderDisabledInConsole(
                    AuthErrorMapper.mapFirebaseErrorCode("ERROR_OPERATION_NOT_ALLOWED")
                )
            }

            val debugPassword = credentialSource.superAdminPassword()
            var createdBootstrapSession = false
            try {
                val authResult = auth.createUserWithEmailAndPassword(
                    TARGET_ADMIN_EMAIL,
                    debugPassword
                ).await()
                val createdUser = authResult.user
                    ?: return@withLock AdminRecordBootstrapResult.Error(
                        "Compte $TARGET_ADMIN_EMAIL créé sans identifiant UID."
                    )
                createdBootstrapSession = true

                runCatching {
                    val profileReq = UserProfileChangeRequest.Builder()
                        .setDisplayName(DEFAULT_DISPLAY_NAME)
                        .build()
                    createdUser.updateProfile(profileReq).await()
                }
                FirebaseAuthInitializer.markEmailPasswordVerifiedEnabled()

                ensureFirestoreAdminDocument(
                    firestore = firestore,
                    actorUid = createdUser.uid,
                    provider = "EMAIL_PASSWORD",
                    accountProvisioned = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: FirebaseAuthUserCollisionException) {
                FirebaseAuthInitializer.markEmailPasswordVerifiedEnabled()
                Log.d(
                    ADMIN_BOOTSTRAP_TAG,
                    "Auth account $TARGET_ADMIN_EMAIL already exists; Firestore admins doc will be verified on Super-Admin sign-in."
                )
                AdminRecordBootstrapResult.AlreadyExists(
                    documentId = TARGET_ADMIN_DOC_ID,
                    email = TARGET_ADMIN_EMAIL
                )
            } catch (e: FirebaseAuthException) {
                when (e.errorCode) {
                    "ERROR_EMAIL_ALREADY_IN_USE" -> {
                        FirebaseAuthInitializer.markEmailPasswordVerifiedEnabled()
                        AdminRecordBootstrapResult.AlreadyExists(
                            documentId = TARGET_ADMIN_DOC_ID,
                            email = TARGET_ADMIN_EMAIL
                        )
                    }
                    "ERROR_OPERATION_NOT_ALLOWED" -> {
                        FirebaseAuthInitializer.markEmailPasswordDisabledInConsole()
                        AdminRecordBootstrapResult.ProviderDisabledInConsole(
                            AuthErrorMapper.mapFirebaseErrorCode("ERROR_OPERATION_NOT_ALLOWED")
                        )
                    }
                    else -> {
                        Log.w(ADMIN_BOOTSTRAP_TAG, "Admin account bootstrap failed: code=${e.errorCode}")
                        AdminRecordBootstrapResult.Error(AuthErrorMapper.mapFirebaseErrorCode(e.errorCode))
                    }
                }
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                    msg.contains("provider is disabled", ignoreCase = true)
                ) {
                    FirebaseAuthInitializer.markEmailPasswordDisabledInConsole()
                    AdminRecordBootstrapResult.ProviderDisabledInConsole(
                        AuthErrorMapper.mapFirebaseErrorCode("ERROR_OPERATION_NOT_ALLOWED")
                    )
                } else {
                    Log.w(ADMIN_BOOTSTRAP_TAG, "Admin bootstrap failed: ${e.javaClass.simpleName}")
                    AdminRecordBootstrapResult.Error(
                        e.localizedMessage ?: "Échec de l'initialisation debug Super-Admin."
                    )
                }
            } finally {
                if (createdBootstrapSession) {
                    withContext(NonCancellable) {
                        runCatching { auth.signOut() }
                    }
                }
            }
        }
    }

    private suspend fun ensureFirestoreAdminDocument(
        firestore: FirebaseFirestore,
        actorUid: String,
        provider: String,
        accountProvisioned: Boolean
    ): AdminRecordBootstrapResult {
        val path = "$ADMINS_COLLECTION/$TARGET_ADMIN_DOC_ID"
        return try {
            val adminsRef = firestore.collection(ADMINS_COLLECTION)

            // 1. Check deterministic document ID first
            val directDocRef = adminsRef.document(TARGET_ADMIN_DOC_ID)
            val directSnap = directDocRef.get().await()
            if (directSnap.exists()) {
                Log.d(ADMIN_BOOTSTRAP_TAG, "Super-Admin record already present at $path")
                return AdminRecordBootstrapResult.AlreadyExists(
                    documentId = directSnap.id,
                    email = TARGET_ADMIN_EMAIL
                )
            }

            // 2. Also query by email in case an admin record was created under a custom UID
            val querySnap = adminsRef
                .whereEqualTo("email", TARGET_ADMIN_EMAIL)
                .limit(1)
                .get()
                .await()
            if (!querySnap.isEmpty) {
                val existingDoc = querySnap.documents.first()
                Log.d(ADMIN_BOOTSTRAP_TAG, "Super-Admin record found via query: ${existingDoc.id}")
                return AdminRecordBootstrapResult.AlreadyExists(
                    documentId = existingDoc.id,
                    email = TARGET_ADMIN_EMAIL
                )
            }

            // 3. Create the Firestore document with full metadata & server timestamps
            val payload = buildAdminDocumentPayload(
                createdByUid = actorUid,
                email = TARGET_ADMIN_EMAIL,
                provider = provider
            )
            directDocRef.set(payload).await()
            Log.i(ADMIN_BOOTSTRAP_TAG, "Created Super-Admin Firestore document at $path")
            AdminRecordBootstrapResult.Created(
                documentId = TARGET_ADMIN_DOC_ID,
                email = TARGET_ADMIN_EMAIL,
                accountProvisioned = accountProvisioned
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            AdminRecordBootstrapResult.Error(
                e.localizedMessage ?: "Failed to verify or create Super-Admin document in admins."
            )
        }
    }
}

/**
 * Top-level convenience entry point delegating to [AdminBootstrap.ensureAdminExists].
 */
suspend fun ensureAdminExists(
    context: Context,
    allowClientBootstrap: Boolean = BuildConfig.ALLOW_CLIENT_ADMIN_BOOTSTRAP,
    credentialSource: AdminBootstrapCredentialSource = BuildConfigAdminCredentialSource
): AdminRecordBootstrapResult = AdminBootstrap.ensureAdminExists(
    context = context,
    allowClientBootstrap = allowClientBootstrap,
    credentialSource = credentialSource
)
