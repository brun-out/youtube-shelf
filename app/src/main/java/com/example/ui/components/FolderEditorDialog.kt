package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.FolderDialogState
import com.example.ui.theme.FolderColorPalette

@Composable
fun FolderEditorDialog(
  state: FolderDialogState,
  onNameChange: (String) -> Unit,
  onColorSelect: (Long) -> Unit,
  onDismiss: () -> Unit,
  onDelete: () -> Unit,
  onSave: () -> Unit,
) {
  val isEditing = state.editingFolder != null
  val canDelete = state.editingFolder != null && !state.editingFolder.isDefault

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier.fillMaxWidth().testTag("folder_editor_dialog"),
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              stringResource(
                if (isEditing) R.string.folder_edit_title else R.string.folder_create_title
              ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("folder_dialog_close"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.close_dialog_desc),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
          value = state.name,
          onValueChange = onNameChange,
          modifier = Modifier.fillMaxWidth().testTag("folder_name_input"),
          singleLine = true,
          placeholder = {
            Text(
              text = stringResource(R.string.folder_name_placeholder),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          },
          isError = state.nameErrorRes != null,
          supportingText =
            state.nameErrorRes?.let { errRes ->
              {
                Text(
                  text = stringResource(errRes),
                  color = MaterialTheme.colorScheme.error,
                )
              }
            },
          shape = RoundedCornerShape(12.dp),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = MaterialTheme.colorScheme.outline,
              cursorColor = MaterialTheme.colorScheme.primary,
              focusedTextColor = MaterialTheme.colorScheme.onSurface,
              unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { onSave() }),
        )

        Spacer(modifier = Modifier.height(18.dp))

        // 2 rows of 7 color swatches matching the Folder Color Picker reference
        val rows = FolderColorPalette.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          rows.forEachIndexed { rowIndex, rowColors ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              rowColors.forEachIndexed { colIndex, colorHex ->
                val isSelected = state.colorHex == colorHex
                val swatchColor = Color(colorHex)
                Box(
                  modifier =
                    Modifier.size(40.dp)
                      .clip(CircleShape)
                      .clickable(role = Role.RadioButton) { onColorSelect(colorHex) }
                      .testTag("color_swatch_${rowIndex * 7 + colIndex}"),
                  contentAlignment = Alignment.Center,
                ) {
                  Box(
                    modifier =
                      Modifier.size(34.dp)
                        .then(
                          if (isSelected) {
                            Modifier.border(
                              width = 2.5.dp,
                              color = MaterialTheme.colorScheme.onSurface,
                              shape = CircleShape,
                            )
                              .padding(3.5.dp)
                          } else {
                            Modifier
                          }
                        )
                        .clip(CircleShape)
                        .background(swatchColor)
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (canDelete) {
            TextButton(
              onClick = onDelete,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("folder_delete_button"),
              colors =
                ButtonDefaults.textButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
              Text(
                text = stringResource(R.string.folder_delete_button),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          } else {
            Spacer(modifier = Modifier.size(1.dp))
          }

          Button(
            onClick = onSave,
            modifier =
              Modifier.minimumInteractiveComponentSize().testTag("folder_save_button"),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Text(
              text = stringResource(R.string.folder_save_button),
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              modifier = Modifier.padding(horizontal = 8.dp),
            )
          }
        }
      }
    }
  }
}
