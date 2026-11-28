package com.example.feature.company

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.common.AppResult
import com.example.core.database.MasterRepository
import com.example.core.model.LockSettingsSummary
import com.example.core.model.PinVerificationResult
import com.example.core.model.SecurityLockState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppLockViewModel(
  private val masterRepository: MasterRepository,
) : ViewModel() {

  private val _lockState = MutableStateFlow<SecurityLockState>(SecurityLockState.Loading)
  val lockState: StateFlow<SecurityLockState> = _lockState.asStateFlow()

  private val _errorMessage = MutableStateFlow<String?>(null)
  val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

  private val _generatedRecoveryCode = MutableStateFlow<String?>(null)
  val generatedRecoveryCode: StateFlow<String?> = _generatedRecoveryCode.asStateFlow()

  val lockSummary: StateFlow<LockSettingsSummary> = masterRepository.observeSecuritySummary()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LockSettingsSummary())

  private var lastBackgroundRealtimeMs: Long = 0L

  init {
    refreshLockState()
  }

  fun refreshLockState() {
    viewModelScope.launch {
      val settings = masterRepository.getSecuritySettings()
      if (!settings.isLockEnabled || settings.pinHash == null) {
        _lockState.value = SecurityLockState.Unlocked
      } else {
        val now = SystemClock.elapsedRealtime()
        val remaining = if (settings.lockedUntilElapsedMs > now) {
          ((settings.lockedUntilElapsedMs - now) / 1000L) + 1L
        } else 0L
        _lockState.value = SecurityLockState.Locked(
          biometricEnabled = settings.biometricEnabled,
          failedAttempts = settings.failedAttempts,
          maxAttempts = settings.maxAttempts,
          remainingLockSeconds = remaining,
        )
        if (remaining > 0L) startLockoutTicker()
      }
    }
  }

  fun onAppBackgrounded() {
    lastBackgroundRealtimeMs = SystemClock.elapsedRealtime()
  }

  fun onAppForegrounded() {
    viewModelScope.launch {
      val settings = masterRepository.getSecuritySettings()
      if (!settings.isLockEnabled) return@launch
      if (lastBackgroundRealtimeMs == 0L) return@launch
      val elapsedSec = (SystemClock.elapsedRealtime() - lastBackgroundRealtimeMs) / 1000L
      if (elapsedSec >= settings.autoLockSeconds) {
        lockNow()
      }
    }
  }

  fun lockNow() {
    viewModelScope.launch {
      val settings = masterRepository.getSecuritySettings()
      if (settings.isLockEnabled) {
        val now = SystemClock.elapsedRealtime()
        val remaining = if (settings.lockedUntilElapsedMs > now) {
          ((settings.lockedUntilElapsedMs - now) / 1000L) + 1L
        } else 0L
        _errorMessage.value = null
        _lockState.value = SecurityLockState.Locked(
          biometricEnabled = settings.biometricEnabled,
          failedAttempts = settings.failedAttempts,
          maxAttempts = settings.maxAttempts,
          remainingLockSeconds = remaining,
        )
      }
    }
  }

  fun verifyPin(pinInput: String) {
    if (pinInput.length < 4) {
      _errorMessage.value = "رمز ورود حداقل ۴ رقم است"
      return
    }
    viewModelScope.launch {
      _errorMessage.value = null
      when (val result = masterRepository.verifyPin(pinInput.toCharArray())) {
        PinVerificationResult.Success -> {
          _lockState.value = SecurityLockState.Unlocked
        }
        is PinVerificationResult.Invalid -> {
          _errorMessage.value = if (result.lockoutSeconds > 0L) {
            "تعداد تلاش‌های ناموفق بیش از حد مجاز بود. قفل موقت به مدت ${result.lockoutSeconds} ثانیه."
          } else {
            "رمز عبور نادرست است. تلاش‌های باقی‌مانده: ${result.remainingAttempts}"
          }
          refreshLockState()
        }
        is PinVerificationResult.LockedOut -> {
          _errorMessage.value = "دسترسی موقتاً مسدود است (${result.remainingSeconds} ثانیه باقی‌مانده)"
          refreshLockState()
        }
      }
    }
  }

  fun onBiometricSucceeded() {
    _errorMessage.value = null
    _lockState.value = SecurityLockState.Unlocked
  }

  fun onBiometricError(message: String) {
    _errorMessage.value = message
  }

  fun setupPin(pin: String, enableBiometric: Boolean, autoLockSeconds: Int) {
    viewModelScope.launch {
      _errorMessage.value = null
      when (val result = masterRepository.configurePin(pin.toCharArray(), enableBiometric, autoLockSeconds)) {
        is AppResult.Success -> {
          _generatedRecoveryCode.value = result.data
        }
        is AppResult.Error -> {
          _errorMessage.value = result.message
        }
      }
    }
  }

  fun dismissRecoveryCode() {
    _generatedRecoveryCode.value = null
  }

  fun disablePinLock() {
    viewModelScope.launch {
      masterRepository.disableLock()
      _lockState.value = SecurityLockState.Unlocked
    }
  }

  fun updateSecurityPrefs(biometricEnabled: Boolean, autoLockSeconds: Int) {
    viewModelScope.launch {
      masterRepository.updateSecurityPreferences(biometricEnabled, autoLockSeconds)
    }
  }

  fun resetPinWithRecoveryCode(recoveryCode: String, newPin: String) {
    if (newPin.length < 4) {
      _errorMessage.value = "رمز جدید باید حداقل ۴ رقم باشد"
      return
    }
    viewModelScope.launch {
      when (val res = masterRepository.resetPinWithRecoveryCode(recoveryCode, newPin.toCharArray())) {
        is AppResult.Success -> {
          _generatedRecoveryCode.value = res.data
          _errorMessage.value = null
          _lockState.value = SecurityLockState.Unlocked
        }
        is AppResult.Error -> {
          _errorMessage.value = res.message
        }
      }
    }
  }

  private fun startLockoutTicker() {
    viewModelScope.launch {
      while (true) {
        val current = _lockState.value
        if (current !is SecurityLockState.Locked || current.remainingLockSeconds <= 0L) break
        delay(1000L)
        val settings = masterRepository.getSecuritySettings()
        val now = SystemClock.elapsedRealtime()
        val remaining = if (settings.lockedUntilElapsedMs > now) {
          ((settings.lockedUntilElapsedMs - now) / 1000L) + 1L
        } else 0L
        _lockState.value = current.copy(remainingLockSeconds = remaining)
        if (remaining <= 0L) {
          _errorMessage.value = null
          break
        }
      }
    }
  }

  class Factory(private val masterRepository: MasterRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return AppLockViewModel(masterRepository) as T
    }
  }
}
