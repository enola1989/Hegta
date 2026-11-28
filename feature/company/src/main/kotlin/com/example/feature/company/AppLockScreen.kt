package com.example.feature.company

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.LocalAppStrings
import com.example.core.designsystem.RayaCard
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.SecurityLockState

@Composable
fun AppLockScreen(
  lockState: SecurityLockState.Locked,
  errorMessage: String?,
  canUseBiometric: Boolean,
  onVerifyPin: (String) -> Unit,
  onTriggerBiometric: () -> Unit,
  onResetWithRecovery: (recoveryCode: String, newPin: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  var pin by rememberSaveable { mutableStateOf("") }
  var showRecoveryDialog by rememberSaveable { mutableStateOf(false) }

  Surface(
    modifier = modifier
      .fillMaxSize()
      .safeDrawingPadding(),
    color = MaterialTheme.colorScheme.background,
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(RayaSpacing.lg),
      contentAlignment = Alignment.Center,
    ) {
      RayaCard(
        modifier = Modifier.widthIn(max = 440.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(RayaSpacing.lg),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
        ) {
          Box(
            modifier = Modifier
              .size(64.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = strings.lockAppAction,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(32.dp),
            )
          }

          Text(
            text = strings.lockScreenTitle,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = strings.lockScreenSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          // PIN dots indicator
          Row(
            horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
            modifier = Modifier.padding(vertical = RayaSpacing.xs),
          ) {
            repeat(6) { idx ->
              val filled = idx < pin.length
              Box(
                modifier = Modifier
                  .size(16.dp)
                  .clip(CircleShape)
                  .background(
                    if (filled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                  ),
              )
            }
          }

          if (lockState.remainingLockSeconds > 0) {
            Text(
              text = formatAppDigits("قفل موقت فعال است: ${lockState.remainingLockSeconds} ثانیه"),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
          } else if (!errorMessage.isNullOrBlank()) {
            Text(
              text = formatAppDigits(errorMessage),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
            )
          }

          val isBlocked = lockState.remainingLockSeconds > 0
          // Numeric keypad (3x4)
          val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
          )
          Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            rows.forEach { row ->
              Row(
                horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
                modifier = Modifier.fillMaxWidth(),
              ) {
                row.forEach { digit ->
                  FilledTonalButton(
                    onClick = {
                      if (!isBlocked && pin.length < 8) pin += digit
                    },
                    enabled = !isBlocked,
                    modifier = Modifier
                      .weight(1f)
                      .height(54.dp)
                      .testTag("pin_key_$digit"),
                  ) {
                    Text(
                      text = formatAppDigits(digit),
                      style = MaterialTheme.typography.titleLarge,
                    )
                  }
                }
              }
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
              modifier = Modifier.fillMaxWidth(),
            ) {
              OutlinedButton(
                onClick = { if (pin.isNotEmpty()) pin = pin.dropLast(1) },
                enabled = !isBlocked && pin.isNotEmpty(),
                modifier = Modifier
                  .weight(1f)
                  .height(54.dp)
                  .testTag("pin_backspace_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Outlined.Backspace,
                  contentDescription = "حذف رقم",
                )
              }
              FilledTonalButton(
                onClick = { if (!isBlocked && pin.length < 8) pin += "0" },
                enabled = !isBlocked,
                modifier = Modifier
                  .weight(1f)
                  .height(54.dp)
                  .testTag("pin_key_0"),
              ) {
                Text(
                  text = formatAppDigits("0"),
                  style = MaterialTheme.typography.titleLarge,
                )
              }
              Button(
                onClick = {
                  val attempt = pin
                  pin = ""
                  onVerifyPin(attempt)
                },
                enabled = !isBlocked && pin.length >= 4,
                modifier = Modifier
                  .weight(1f)
                  .height(54.dp)
                  .testTag("pin_submit_button"),
              ) {
                Text(strings.unlockAction)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (lockState.biometricEnabled && canUseBiometric) {
              TextButton(
                onClick = onTriggerBiometric,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("biometric_unlock_button"),
              ) {
                Icon(Icons.Outlined.Fingerprint, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text(strings.biometricLogin)
              }
            } else {
              Spacer(Modifier.size(1.dp))
            }

            TextButton(
              onClick = { showRecoveryDialog = true },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("forgot_pin_button"),
            ) {
              Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(4.dp))
              Text(strings.recoveryCodeAction)
            }
          }
        }
      }
    }
  }

  if (showRecoveryDialog) {
    var recoveryInput by rememberSaveable { mutableStateOf("") }
    var newPinInput by rememberSaveable { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showRecoveryDialog = false },
      title = { Text("بازیابی رمز عبور برنامه") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm)) {
          Text(
            "کد بازیابی ۱۶ کاراکتری و رمز جدید (حداقل ۴ رقم) را وارد کنید.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = recoveryInput,
            onValueChange = { recoveryInput = it },
            label = { Text("کد بازیابی (مثال: ABCD-1234-...)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_code_input"),
          )
          OutlinedTextField(
            value = newPinInput,
            onValueChange = { if (it.all(Char::isDigit) && it.length <= 8) newPinInput = it },
            label = { Text("رمز جدید") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recovery_new_pin_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onResetWithRecovery(recoveryInput, newPinInput)
            showRecoveryDialog = false
          },
          enabled = recoveryInput.isNotBlank() && newPinInput.length >= 4,
          modifier = Modifier.testTag("confirm_recovery_button"),
        ) {
          Text("بازنشانی رمز")
        }
      },
      dismissButton = {
        TextButton(onClick = { showRecoveryDialog = false }) {
          Text("انصراف")
        }
      },
    )
  }
}
