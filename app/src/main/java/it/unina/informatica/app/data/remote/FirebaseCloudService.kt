package it.unina.informatica.app.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class GoogleAccountInfo(
    val uid: String,
    val email: String,
    val displayName: String,
)

class GoogleSignInCancelledException : Exception("Accesso Google annullato.")

/**
 * Servizio cloud Firebase Auth (Google Sign-In via Credential Manager) + Cloud Firestore
 * progettato per restare rigorosamente entro il piano gratuito Firebase Spark (0 €):
 * - 1 solo documento per utente: `users/{uid}`
 * - 1 lettura su ripristino, 1 scrittura completa `.set(...)` su sync (mai partial update)
 * - Schema rigorosamente allineato alle 5 chiavi di `firebase/firestore.rules`
 * - Zero crash in assenza di `google-services.json` (`isConfigured == false`)
 */
class FirebaseCloudService {

    private fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName,
        )
        if (resId == 0) return ""
        return runCatching { context.getString(resId).trim() }.getOrDefault("")
    }

    fun isConfigured(context: Context): Boolean {
        val hasApp = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        return hasApp && resolveWebClientId(context).isNotBlank()
    }

    fun currentAccount(context: Context): GoogleAccountInfo? {
        if (!isConfigured(context)) return null
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull() ?: return null
        if (user.isAnonymous || user.uid.isBlank()) return null
        return GoogleAccountInfo(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName.orEmpty(),
        )
    }

    suspend fun signInWithGoogle(activityContext: Context): Result<GoogleAccountInfo> {
        if (!isConfigured(activityContext)) {
            return Result.failure(
                IllegalStateException("Configurazione Firebase non presente in questa build."),
            )
        }
        val webClientId = resolveWebClientId(activityContext)
        val uiContext = activityContext.unwrapActivityContext()

        val idToken = try {
            val googleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()
            val response = withContext(Dispatchers.Main) {
                CredentialManager.create(uiContext).getCredential(
                    context = uiContext,
                    request = request,
                )
            }
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                return Result.failure(IllegalStateException("Credenziale Google non riconosciuta."))
            }
        } catch (_: GetCredentialCancellationException) {
            return Result.failure(GoogleSignInCancelledException())
        } catch (_: NoCredentialException) {
            return Result.failure(
                IllegalStateException("Nessun account Google disponibile su questo dispositivo."),
            )
        } catch (_: GoogleIdTokenParsingException) {
            return Result.failure(
                IllegalStateException("Token Google non valido. Riprova tra qualche secondo."),
            )
        } catch (err: GetCredentialException) {
            return Result.failure(
                IllegalStateException(
                    "Accesso Google non riuscito: ${err.errorMessage ?: err.message ?: "riprova."}",
                ),
            )
        } catch (err: Throwable) {
            return Result.failure(
                IllegalStateException("Errore durante l'accesso Google: ${err.message ?: "riprova."}"),
            )
        }

        return withContext(Dispatchers.IO) {
            runCatching {
                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = FirebaseAuth.getInstance()
                    .signInWithCredential(authCredential)
                    .await()
                val user = authResult.user
                    ?: throw IllegalStateException("Sessione Google non inizializzata.")
                if (user.isAnonymous || user.uid.isBlank()) {
                    throw IllegalStateException("Tipo di accesso non supportato.")
                }
                GoogleAccountInfo(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty(),
                )
            }
        }
    }

    suspend fun uploadBackup(
        context: Context,
        backupJson: String,
        appVersionCode: Int,
    ): Result<Long> = withContext(Dispatchers.IO) {
        if (!isConfigured(context)) {
            return@withContext Result.failure(
                IllegalStateException("Configurazione Firebase non presente in questa build."),
            )
        }
        val account = currentAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Accedi prima con Google."))

        runCatching {
            val nowMs = System.currentTimeMillis()
            val payload = buildBackupDocumentMap(
                backupJson = backupJson,
                appVersionCode = appVersionCode,
                nowMs = nowMs,
                serverTimestampValue = FieldValue.serverTimestamp(),
            )
            FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(account.uid)
                .set(payload)
                .await()
            nowMs
        }
    }

    suspend fun downloadBackup(context: Context): Result<String?> = withContext(Dispatchers.IO) {
        if (!isConfigured(context)) {
            return@withContext Result.failure(
                IllegalStateException("Configurazione Firebase non presente in questa build."),
            )
        }
        val account = currentAccount(context)
            ?: return@withContext Result.failure(IllegalStateException("Accedi prima con Google."))

        runCatching {
            val snap = FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(account.uid)
                .get()
                .await()
            if (!snap.exists()) return@runCatching null
            snap.getString(FIELD_BACKUP_JSON)?.takeIf { it.isNotBlank() }
        }
    }

    suspend fun signOut(context: Context) {
        if (isConfigured(context)) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
    }

    suspend fun deleteAccountAndCloudData(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured(context)) {
            return@withContext Result.failure(
                IllegalStateException("Configurazione Firebase non presente in questa build."),
            )
        }
        val user = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
        if (user == null || user.isAnonymous || user.uid.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Nessun account Google connesso."))
        }

        try {
            // 1. Elimina il documento cloud users/{uid} (idempotente se già assente)
            FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(user.uid)
                .delete()
                .await()
        } catch (err: Throwable) {
            return@withContext Result.failure(
                IllegalStateException("Impossibile eliminare i dati cloud: ${err.message ?: "riprova."}"),
            )
        }

        try {
            // 2. Elimina l'utente Firebase Auth
            user.delete().await()
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            return@withContext Result.failure(
                IllegalStateException(
                    "I dati cloud sono stati rimossi. Per sicurezza, accedi di nuovo con Google e ripeti l'eliminazione dell'account.",
                ),
            )
        } catch (err: Throwable) {
            return@withContext Result.failure(
                IllegalStateException("Impossibile eliminare l'account Google: ${err.message ?: "riprova."}"),
            )
        }

        runCatching { FirebaseAuth.getInstance().signOut() }
        runCatching {
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        }
        Result.success(Unit)
    }

    private fun Context.unwrapActivityContext(): Context {
        var cur: Context = this
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return this
    }

    companion object {
        const val USERS_COLLECTION = "users"
        const val SCHEMA_VERSION = 1
        const val MAX_BACKUP_UTF8_BYTES = 262_144
        const val MAX_UPDATED_AT_MS = 4_102_444_800_000L
        const val MIN_APP_VERSION_CODE = 10_000
        const val MAX_APP_VERSION_CODE = 99_999_999

        const val FIELD_SCHEMA_VERSION = "schemaVersion"
        const val FIELD_BACKUP_JSON = "backupJson"
        const val FIELD_UPDATED_AT_MS = "updatedAtMs"
        const val FIELD_UPDATED_AT = "updatedAt"
        const val FIELD_APP_VERSION_CODE = "appVersionCode"

        val REQUIRED_DOCUMENT_KEYS: Set<String> = setOf(
            FIELD_SCHEMA_VERSION,
            FIELD_BACKUP_JSON,
            FIELD_UPDATED_AT_MS,
            FIELD_UPDATED_AT,
            FIELD_APP_VERSION_CODE,
        )

        /**
         * Valida che `backupJson` non sia vuoto e rispetti il limite 256 KiB sia in lunghezza
         * sia in byte UTF-8 effettivi (coerente con `data.backupJson.toUtf8().size() <= 262144`
         * in `firebase/firestore.rules`). Restituisce la dimensione in byte UTF-8.
         */
        fun validateBackupUtf8Size(backupJson: String): Int {
            require(backupJson.isNotEmpty()) { "Il backup JSON non può essere vuoto." }
            require(backupJson.length <= MAX_BACKUP_UTF8_BYTES) {
                "Il backup supera il limite massimo consentito di 256 KB."
            }
            val utf8Bytes = backupJson.toByteArray(Charsets.UTF_8).size
            require(utf8Bytes <= MAX_BACKUP_UTF8_BYTES) {
                "Il backup supera il limite massimo consentito di 256 KB ($utf8Bytes byte UTF-8)."
            }
            return utf8Bytes
        }

        /**
         * Costruisce la mappa esatta a 5 chiavi richiesta da `firebase/firestore.rules`
         * per ogni scrittura `.set(...)` su `users/{uid}`.
         */
        fun buildBackupDocumentMap(
            backupJson: String,
            appVersionCode: Int,
            nowMs: Long,
            serverTimestampValue: Any,
        ): Map<String, Any> {
            validateBackupUtf8Size(backupJson)
            require(nowMs in 1L..MAX_UPDATED_AT_MS) {
                "Timestamp backup fuori intervallo valido ($nowMs)."
            }
            require(appVersionCode in MIN_APP_VERSION_CODE..MAX_APP_VERSION_CODE) {
                "appVersionCode fuori intervallo valido ($appVersionCode)."
            }
            return linkedMapOf(
                FIELD_SCHEMA_VERSION to SCHEMA_VERSION,
                FIELD_BACKUP_JSON to backupJson,
                FIELD_UPDATED_AT_MS to nowMs,
                FIELD_UPDATED_AT to serverTimestampValue,
                FIELD_APP_VERSION_CODE to appVersionCode,
            )
        }
    }
}
