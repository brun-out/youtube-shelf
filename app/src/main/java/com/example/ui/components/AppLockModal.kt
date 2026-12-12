package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LockAuthType
import com.example.ui.AppSecurityUiState

@Composable
fun AppLockModal(
  state: AppSecurityUiState,
  onDigitTap: (Char) -> Unit,
  onPasswordChange: (String) -> Unit,
  onBackspace: () -> Unit,
  onToggleReveal: () -> Unit,
  onCancel: () -> Unit,
  onUnlock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hapticFeedback = LocalHapticFeedback.current
  val shakeOffset = remember { Animatable(0f) }

  LaunchedEffect(state.shakeTrigger) {
    if (state.shakeTrigger > 0) {
      if (state.config.hapticFeedbackEnabled) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
      }
      shakeOffset.snapTo(0f)
      shakeOffset.animateTo(
        targetValue = 0f,
        animationSpec =
          keyframes {
            durationMillis = 360
            -26f at 50
            26f at 110
            -18f at 170
            18f at 230
            -10f at 290
            0f at 360
          },
      )
    }
  }

  val scrimAlpha = (0.38f + (state.config.wallpaperBlur / 10f) * 0.28f).coerceIn(0.38f, 0.66f)
  val backdropInteraction = remember { MutableInteractionSource() }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = scrimAlpha))
        .clickable(
          interactionSource = backdropInteraction,
          indication = null,
          onClick = {},
        )
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp, vertical = 16.dp)
        .testTag("app_lock_backdrop"),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 400.dp)
          .fillMaxWidth()
          .graphicsLayer { translationX = shakeOffset.value }
          .testTag("app_lock_modal_card"),
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      tonalElevation = 8.dp,
      shadowElevation = 18.dp,
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        // Lock Emblem
        Surface(
          modifier = Modifier.size(48.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
          text = stringResource(R.string.lock_modal_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        val guidanceText =
          if (state.lockErrorRes != null) {
            stringResource(state.lockErrorRes)
          } else {
            val base =
              when (state.config.authType) {
                LockAuthType.PIN_4 -> stringResource(R.string.lock_subtitle_pin4)
                LockAuthType.PIN_6 -> stringResource(R.string.lock_subtitle_pin6)
                LockAuthType.PASSWORD -> stringResource(R.string.lock_subtitle_password)
              }
            if (state.config.confirmationStep && state.config.authType != LockAuthType.PASSWORD) {
              "$base • ${stringResource(R.string.lock_subtitle_confirm_hint)}"
            } else {
              base
            }
          }

        Text(
          text = guidanceText,
          style = MaterialTheme.typography.bodyMedium,
          color =
            if (state.lockErrorRes != null) {
              MaterialTheme.colorScheme.error
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          textAlign = TextAlign.Center,
          modifier = Modifier.testTag("app_lock_subtitle"),
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (state.config.authType == LockAuthType.PASSWORD) {
          AlphanumericSecretField(
            value = state.enteredSecret,
            isRevealed = state.isSecretRevealed,
            isError = state.lockErrorRes != null,
            onValueChange = onPasswordChange,
            onToggleReveal = onToggleReveal,
            onDone = onUnlock,
          )
        } else {
          val pinLength = state.config.authType.pinLength ?: 4
          PinSecretDisplayField(
            enteredSecret = state.enteredSecret,
            targetLength = pinLength,
            isRevealed = state.isSecretRevealed,
            isError = state.lockErrorRes != null,
            onToggleReveal = onToggleReveal,
          )

          Spacer(modifier = Modifier.height(18.dp))

          NumericKeypadGrid(
            onDigitTap = onDigitTap,
            onBackspace = onBackspace,
            enabled = !state.isVerifying,
          )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Action Footer: Cancel + Unlock
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onCancel,
            enabled = !state.isVerifying,
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .testTag("lock_cancel_button"),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Text(
              text = stringResource(R.string.lock_cancel_button),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Button(
            onClick = onUnlock,
            enabled = state.enteredSecret.isNotEmpty() && !state.isVerifying,
            modifier =
              Modifier.weight(1f)
                .height(48.dp)
                .testTag("lock_unlock_button"),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Text(
              text = stringResource(R.string.lock_unlock_button),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinSecretDisplayField(
  enteredSecret: String,
  targetLength: Int,
  isRevealed: Boolean,
  isError: Boolean,
  onToggleReveal: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("lock_secret_display"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Spacer(modifier = Modifier.size(40.dp))

      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        for (index in 0 until targetLength) {
          val char = enteredSecret.getOrNull(index)
          if (char != null) {
            if (isRevealed) {
              Text(
                text = char.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
              )
            } else {
              Box(
                modifier =
                  Modifier.size(13.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
              )
            }
          } else {
            Box(
              modifier =
                Modifier.size(13.dp)
                  .clip(CircleShape)
                  .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    shape = CircleShape,
                  ),
            )
          }
        }
      }

      IconButton(
        onClick = onToggleReveal,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("lock_visibility_toggle"),
      ) {
        Icon(
          imageVector =
            if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
          contentDescription =
            stringResource(
              if (isRevealed) R.string.lock_hide_secret_desc else R.string.lock_show_secret_desc
            ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun AlphanumericSecretField(
  value: String,
  isRevealed: Boolean,
  isError: Boolean,
  onValueChange: (String) -> Unit,
  onToggleReveal: () -> Unit,
  onDone: () -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  LaunchedEffect(Unit) { focusRequester.requestFocus() }

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier =
      Modifier.fillMaxWidth()
        .focusRequester(focusRequester)
        .testTag("lock_password_input"),
    singleLine = true,
    isError = isError,
    placeholder = {
      Text(
        text = stringResource(R.string.lock_password_placeholder),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    },
    visualTransformation =
      if (isRevealed) VisualTransformation.None else PasswordVisualTransformation(mask = '•'),
    trailingIcon = {
      IconButton(
        onClick = onToggleReveal,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("lock_visibility_toggle"),
      ) {
        Icon(
          imageVector =
            if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
          contentDescription =
            stringResource(
              if (isRevealed) R.string.lock_hide_secret_desc else R.string.lock_show_secret_desc
            ),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    shape = RoundedCornerShape(14.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        cursorColor = MaterialTheme.colorScheme.primary,
      ),
    keyboardOptions =
      KeyboardOptions(
        keyboardType = KeyboardType.Password,
        imeAction = ImeAction.Done,
      ),
    keyboardActions = KeyboardActions(onDone = { onDone() }),
  )
}

@Composable
private fun NumericKeypadGrid(
  onDigitTap: (Char) -> Unit,
  onBackspace: () -> Unit,
  enabled: Boolean,
) {
  val rows =
    listOf(
      listOf('1', '2', '3'),
      listOf('4', '5', '6'),
      listOf('7', '8', '9'),
    )

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    rows.forEach { rowDigits ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        rowDigits.forEach { digit ->
          KeypadDigitButton(
            digit = digit,
            enabled = enabled,
            onClick = { onDigitTap(digit) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Fourth row: Spacer | 0 | Backspace
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Spacer(modifier = Modifier.weight(1f))
      KeypadDigitButton(
        digit = '0',
        enabled = enabled,
        onClick = { onDigitTap('0') },
        modifier = Modifier.weight(1f),
      )
      Surface(
        modifier =
          Modifier.weight(1f)
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button) { onBackspace() }
            .testTag("keypad_backspace"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = stringResource(R.string.lock_backspace_desc),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun KeypadDigitButton(
  digit: Char,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier =
      modifier
        .height(54.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = enabled, role = Role.Button) { onClick() }
        .testTag("keypad_digit_$digit"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = digit.toString(),
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = 21.sp,
          fontWeight = FontWeight.SemiBold,
        ),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
