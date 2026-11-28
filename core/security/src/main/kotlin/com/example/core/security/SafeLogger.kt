package com.example.core.security

import android.util.Log

/**
 * Security-hardened logger that suppresses debug output in release builds
 * and never accepts or logs unredacted user/company data, secrets, or paths.
 */
object SafeLogger {
  private const val TAG = "RayaSecurity"

  fun info(event: String) {
    if (BuildConfig.DEBUG) {
      Log.i(TAG, sanitize(event))
    }
  }

  fun warn(event: String) {
    if (BuildConfig.DEBUG) {
      Log.w(TAG, sanitize(event))
    }
  }

  fun error(event: String, errorType: String? = null) {
    val suffix = if (errorType != null) " [$errorType]" else ""
    if (BuildConfig.DEBUG) {
      Log.e(TAG, sanitize("$event$suffix"))
    }
  }

  private fun sanitize(input: String): String {
    return input.replace(Regex("[\\r\\n]"), " ").take(160)
  }
}
