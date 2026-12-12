package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LockAuthType
import com.example.ui.AppSecurityUiState
import com.example.ui.SecuritySheetMode
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsSheet(
  state: AppSecurityUiState,
  onDismiss: () -> Unit,
  onToggleAppLock: (Boolean) -> Unit,
  onStartChangeCredential: () -> Unit,
  onLockNow: () -> Unit,
  onSetLockOnResume: (Boolean) -> Unit,
  onSetConfirmationStep: (Boolean) -> Unit,
  onSetWallpaperBlur: (Int) -> Unit,
  onSetHapticFeedback: (Boolean) -> Unit,
  onChooseWallpaper: () -> Unit,
  onClearWallpaper: () -> Unit,
  onExportBackup: () -> Unit,
  onSelectAuthType: (LockAuthType) -> Unit,
  onCurrentSecretChange: (String) -> Unit,
  onNewSecretChange: (String) -> Unit,
  onConfirmSecretChange: (String) -> Unit,
  onSaveCredential: () -> Unit,
  onConfirmDisableLock: () -> Unit,
  onCancelSubFlow: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp)
          .testTag("security_settings_sheet"),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp),
        )
        Text(
          text = stringResource(R.string.security_sheet_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      when (state.sheetState.mode) {
        SecuritySheetMode.OVERVIEW -> {
          SecurityToggleRow(
            title = stringResource(R.string.security_enable_title),
            subtitle = stringResource(R.string.security_enable_subtitle),
            checked = state.config.isEnabled,
            onCheckedChange = onToggleAppLock,
            testTag = "security_enable_switch",
          )

          if (state.config.isEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedButton(
                onClick = onStartChangeCredential,
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .testTag("security_change_credential_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Text(
                  text = stringResource(R.string.security_change_credential_button),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Button(
                onClick = onLockNow,
                modifier =
                  Modifier.height(48.dp).testTag("security_lock_now_button"),
                shape = RoundedCornerShape(12.dp),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
              ) {
                Icon(
                  imageVector = Icons.Outlined.Lock,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                  text = stringResource(R.string.security_lock_now_button),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(14.dp))

          SecurityToggleRow(
            title = stringResource(R.string.security_lock_on_resume_title),
            subtitle = stringResource(R.string.security_lock_on_resume_subtitle),
            checked = state.config.lockOnResume,
            onCheckedChange = onSetLockOnResume,
            testTag = "security_lock_on_resume_switch",
          )

          Spacer(modifier = Modifier.height(14.dp))

          SecurityToggleRow(
            title = stringResource(R.string.security_confirmation_step_title),
            subtitle = stringResource(R.string.security_confirmation_step_subtitle),
            checked = state.config.confirmationStep,
            onCheckedChange = onSetConfirmationStep,
            testTag = "security_confirmation_step_switch",
          )

          Spacer(modifier = Modifier.height(14.dp))

          SecurityToggleRow(
            title = stringResource(R.string.security_haptic_title),
            subtitle = stringResource(R.string.security_haptic_subtitle),
            checked = state.config.hapticFeedbackEnabled,
            onCheckedChange = onSetHapticFeedback,
            testTag = "security_haptic_switch",
          )

          Spacer(modifier = Modifier.height(16.dp))

          // Wallpaper Blur Slider (0/10 to 10/10)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.security_wallpaper_blur_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                stringResource(
                  R.string.security_wallpaper_blur_value,
                  state.config.wallpaperBlur,
                ),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Slider(
            value = state.config.wallpaperBlur.toFloat(),
            onValueChange = { onSetWallpaperBlur(it.roundToInt()) },
            valueRange = 0f..10f,
            steps = 9,
            modifier = Modifier.fillMaxWidth().testTag("security_wallpaper_blur_slider"),
            colors =
              SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
              ),
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Custom Wallpaper Picker & Clear
          val hasWallpaper = !state.config.customWallpaperPath.isNullOrBlank()
          Text(
            text = stringResource(R.string.security_custom_wallpaper_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text =
              stringResource(
                if (hasWallpaper) {
                  R.string.security_custom_wallpaper_active
                } else {
                  R.string.security_custom_wallpaper_none
                }
              ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onChooseWallpaper,
              modifier =
                Modifier.weight(1f)
                  .height(48.dp)
                  .testTag("security_choose_wallpaper_button"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text(
                text = stringResource(R.string.security_choose_wallpaper_button),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            if (hasWallpaper) {
              OutlinedButton(
                onClick = onClearWallpaper,
                modifier =
                  Modifier.height(48.dp)
                    .testTag("security_clear_wallpaper_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Text(
                  text = stringResource(R.string.security_clear_wallpaper_button),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.error,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(14.dp))

          // Local ZIP Backup
          Text(
            text = stringResource(R.string.security_backup_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.security_backup_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = onExportBackup,
            enabled = !state.isExportingBackup,
            modifier =
              Modifier.fillMaxWidth()
                .height(48.dp)
                .testTag("security_export_backup_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            if (state.isExportingBackup) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
              )
            } else {
              Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
              text = stringResource(R.string.security_export_backup_button),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        SecuritySheetMode.SETUP_CREDENTIAL -> {
          val isUpdating = state.config.hasCredential
          Text(
            text =
              stringResource(
                if (isUpdating) R.string.security_change_title else R.string.security_setup_title
              ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = stringResource(R.string.security_auth_type_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(8.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AuthTypeChip(
              label = stringResource(R.string.security_auth_pin4),
              selected = state.sheetState.draftAuthType == LockAuthType.PIN_4,
              onClick = { onSelectAuthType(LockAuthType.PIN_4) },
              modifier = Modifier.weight(1f),
              testTag = "auth_type_pin4",
            )
            AuthTypeChip(
              label = stringResource(R.string.security_auth_pin6),
              selected = state.sheetState.draftAuthType == LockAuthType.PIN_6,
              onClick = { onSelectAuthType(LockAuthType.PIN_6) },
              modifier = Modifier.weight(1f),
              testTag = "auth_type_pin6",
            )
            AuthTypeChip(
              label = stringResource(R.string.security_auth_password),
              selected = state.sheetState.draftAuthType == LockAuthType.PASSWORD,
              onClick = { onSelectAuthType(LockAuthType.PASSWORD) },
              modifier = Modifier.weight(1f),
              testTag = "auth_type_password",
            )
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (isUpdating) {
            SecuritySecretField(
              value = state.sheetState.currentSecret,
              onValueChange = onCurrentSecretChange,
              label = stringResource(R.string.security_current_secret_label),
              keyboardType =
                if (state.config.authType == LockAuthType.PASSWORD) {
                  KeyboardType.Password
                } else {
                  KeyboardType.NumberPassword
                },
              testTag = "security_current_secret_input",
            )
            Spacer(modifier = Modifier.height(10.dp))
          }

          val newInputKeyboard =
            if (state.sheetState.draftAuthType == LockAuthType.PASSWORD) {
              KeyboardType.Password
            } else {
              KeyboardType.NumberPassword
            }

          SecuritySecretField(
            value = state.sheetState.newSecret,
            onValueChange = onNewSecretChange,
            label = stringResource(R.string.security_new_secret_label),
            keyboardType = newInputKeyboard,
            testTag = "security_new_secret_input",
          )
          Spacer(modifier = Modifier.height(10.dp))
          SecuritySecretField(
            value = state.sheetState.confirmSecret,
            onValueChange = onConfirmSecretChange,
            label = stringResource(R.string.security_confirm_secret_label),
            keyboardType = newInputKeyboard,
            testTag = "security_confirm_secret_input",
          )

          state.sheetState.errorRes?.let { errRes ->
            Spacer(modifier = Modifier.height(8.dp))
            val msg =
              if (state.sheetState.errorArg != null) {
                stringResource(errRes, state.sheetState.errorArg)
              } else {
                stringResource(errRes)
              }
            Text(
              text = msg,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onCancelSubFlow,
              modifier = Modifier.weight(1f).height(48.dp),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text = stringResource(R.string.security_cancel_setup_button),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Button(
              onClick = onSaveCredential,
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("security_save_credential_button"),
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
              Text(
                text = stringResource(R.string.security_save_credential_button),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }

        SecuritySheetMode.VERIFY_TO_DISABLE -> {
          Text(
            text = stringResource(R.string.security_verify_disable_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))
          SecuritySecretField(
            value = state.sheetState.currentSecret,
            onValueChange = onCurrentSecretChange,
            label = stringResource(R.string.security_current_secret_label),
            keyboardType =
              if (state.config.authType == LockAuthType.PASSWORD) {
                KeyboardType.Password
              } else {
                KeyboardType.NumberPassword
              },
            testTag = "security_disable_verify_input",
          )

          state.sheetState.errorRes?.let { errRes ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = stringResource(errRes),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = onCancelSubFlow,
              modifier = Modifier.weight(1f).height(48.dp),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text = stringResource(R.string.security_cancel_setup_button),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Button(
              onClick = onConfirmDisableLock,
              modifier =
                Modifier.weight(1f).height(48.dp).testTag("security_disable_confirm_button"),
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
              Text(
                text = stringResource(R.string.security_disable_confirm_button),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SecurityToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
          checkedTrackColor = MaterialTheme.colorScheme.primary,
        ),
    )
  }
}

@Composable
private fun AuthTypeChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.height(48.dp).testTag(testTag),
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color =
      if (selected) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant
      },
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color =
          if (selected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.outline
          },
      ),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        ),
        color =
          if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
          } else {
            MaterialTheme.colorScheme.onSurface
          },
      )
    }
  }
}

@Composable
private fun SecuritySecretField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  keyboardType: KeyboardType,
  testTag: String,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    singleLine = true,
    label = { Text(text = label) },
    visualTransformation = PasswordVisualTransformation(mask = '•'),
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    shape = RoundedCornerShape(12.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        cursorColor = MaterialTheme.colorScheme.primary,
      ),
  )
}
