package com.ogos.apprandomizador.core.ui

import android.app.Activity
import android.app.KeyguardManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ogos.apprandomizador.R

@Composable
fun rememberDeviceAuthentication(): (() -> Unit) -> Unit {
    val activity = LocalActivity.current as FragmentActivity
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val request = remember(activity, lifecycle) { AuthenticationRequest() }
    val keyguard = activity.getSystemService(KeyguardManager::class.java)
    val title = activity.getString(R.string.history_auth_title)

    fun unavailable() {
        request.complete(false, lifecycle)
        Toast.makeText(activity, R.string.history_auth_unavailable, Toast.LENGTH_SHORT).show()
    }

    val credential = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        request.complete(it.resultCode == Activity.RESULT_OK, lifecycle)
    }

    @Suppress("DEPRECATION")
    fun launchCredential() {
        val intent = keyguard.createConfirmDeviceCredentialIntent(title, null)
        if (intent == null) unavailable() else credential.launch(intent)
    }

    DisposableEffect(lifecycle, request) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) request.deliverSuccess()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            request.clear()
        }
    }

    return authenticate@{ onSuccess ->
        if (request.action != null || lifecycle.currentState != Lifecycle.State.RESUMED) {
            return@authenticate
        }
        request.action = onSuccess
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK
        }
        if (BiometricManager.from(activity).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            if (keyguard.isDeviceSecure) launchCredential() else unavailable()
            return@authenticate
        }

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    request.complete(true, lifecycle)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (request.action == null) return
                    request.prompt = null
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && keyguard.isDeviceSecure &&
                        errorCode in setOf(
                            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                            BiometricPrompt.ERROR_LOCKOUT,
                            BiometricPrompt.ERROR_LOCKOUT_PERMANENT
                        )
                    ) {
                        launchCredential()
                    } else {
                        request.complete(false, lifecycle)
                    }
                }
            }
        )
        request.prompt = prompt
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(authenticators)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            info.setNegativeButtonText(activity.getString(
                if (keyguard.isDeviceSecure) R.string.history_auth_use_credential else R.string.cancel
            ))
        }
        prompt.authenticate(info.build())
    }
}

private class AuthenticationRequest {
    var action: (() -> Unit)? = null
    var prompt: BiometricPrompt? = null
    private var succeeded = false

    fun complete(success: Boolean, lifecycle: Lifecycle) {
        prompt = null
        if (!success) {
            clear()
            return
        }
        succeeded = true
        if (lifecycle.currentState == Lifecycle.State.RESUMED) deliverSuccess()
    }

    fun deliverSuccess() {
        if (!succeeded) return
        val callback = action
        clear()
        callback?.invoke()
    }

    fun clear() {
        action = null
        succeeded = false
        prompt?.cancelAuthentication()
        prompt = null
    }
}
