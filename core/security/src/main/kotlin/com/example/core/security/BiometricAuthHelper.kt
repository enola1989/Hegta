package com.example.core.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

class BiometricAuthHelper {

  fun isBiometricAvailable(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  fun authenticate(
    activity: FragmentActivity,
    title: String = "تأیید هویت بیومتریک",
    subtitle: String = "برای ورود به سامانه از اثر انگشت یا چهره استفاده کنید",
    negativeButtonText: String = "استفاده از رمز عبور",
    onSuccess: () -> Unit,
    onFailure: (String) -> Unit,
  ) {
    val executor = ContextCompat.getMainExecutor(activity)
    val callback = object : BiometricPrompt.AuthenticationCallback() {
      override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
        super.onAuthenticationSucceeded(result)
        onSuccess()
      }

      override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
        super.onAuthenticationError(errorCode, errString)
        if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
          errorCode != BiometricPrompt.ERROR_USER_CANCELED
        ) {
          onFailure(errString.toString())
        }
      }

      override fun onAuthenticationFailed() {
        super.onAuthenticationFailed()
        onFailure("احراز هویت بیومتریک تطبیق داده نشد")
      }
    }

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setNegativeButtonText(negativeButtonText)
      .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
      .build()

    BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
  }
}
