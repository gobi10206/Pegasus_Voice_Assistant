package com.pegasus.ai.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.pegasus.ai.data.local.AppDatabase
import com.pegasus.ai.data.local.AuditEntryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Biometric app lock, encrypted API-key storage, audit log, emergency stop. */
class SecurityManager(context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.get(appContext)

    private val masterKey = MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs by lazy {
        EncryptedSharedPreferences.create(
            appContext,
            "pegasus_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    var apiKey: String?
        get() = securePrefs.getString(KEY_API_KEY, null)
        set(value) {
            securePrefs.edit().apply {
                if (value.isNullOrEmpty()) remove(KEY_API_KEY) else putString(KEY_API_KEY, value)
            }.apply()
        }

    fun biometricAvailable(): Boolean =
        BiometricManager.from(appContext).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun promptBiometric(
        activity: FragmentActivity,
        title: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onError(errString.toString())
                }

                override fun onAuthenticationFailed() {
                    onError("Biometric not recognized")
                }
            }).apply {
            authenticate(
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                    .build(),
            )
        }
    }

    suspend fun log(action: String, detail: String) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            db.auditLogDao().insert(AuditEntryEntity(action = action, detail = detail))
        }
    }

    companion object {
        private const val KEY_API_KEY = "backend_api_key"
    }
}
