package com.example.core.model

data class LockSettingsSummary(
  val isLockEnabled: Boolean = false,
  val isBiometricEnabled: Boolean = false,
  val autoLockSeconds: Int = 300,
  val maxFailedAttempts: Int = 5,
  val failedAttemptsCount: Int = 0,
  val lockedUntilElapsedMs: Long = 0L,
  val hasRecoveryCode: Boolean = false,
)

sealed interface SecurityLockState {
  data object Loading : SecurityLockState
  data object Unlocked : SecurityLockState
  data object SetupRequired : SecurityLockState
  data class Locked(
    val biometricEnabled: Boolean,
    val failedAttempts: Int,
    val maxAttempts: Int,
    val remainingLockSeconds: Long,
  ) : SecurityLockState
}

sealed interface PinVerificationResult {
  data object Success : PinVerificationResult
  data class Invalid(
    val remainingAttempts: Int,
    val lockoutSeconds: Long,
  ) : PinVerificationResult
  data class LockedOut(val remainingSeconds: Long) : PinVerificationResult
}
