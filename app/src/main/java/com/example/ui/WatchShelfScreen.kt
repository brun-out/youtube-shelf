package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.model.WatchedFilter
import com.example.ui.components.AppLockModal
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.SecuritySettingsSheet
import com.example.ui.components.VideoCompactListItem
import com.example.ui.components.VideoGridCard
import com.example.util.YouTubeLauncher
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun WatchShelfScreen(
  uiState: WatchShelfUiState,
  securityState: AppSecurityUiState,
  viewModel: MainViewModel,
) {
  val context = LocalContext.current
  val focusManager = LocalFocusManager.current
  val snackbarHostState = remember { SnackbarHostState() }

  val wallpaperPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      viewModel.onCustomWallpaperSelected(uri)
    }

  val backupDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      viewModel.onExportBackupZip(context, uri)
    }

  LaunchedEffect(viewModel) {
    viewModel.snackbarEvents.collect { event ->
      when (event) {
        is ShelfSnackbarEvent.VideoSaved -> {
          val message =
            if (event.alreadySaved) {
              context.getString(R.string.snackbar_already_saved, event.folderName)
            } else {
              context.getString(R.string.snackbar_video_saved, event.folderName)
            }
          snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
        is ShelfSnackbarEvent.VideoDeleted -> {
          val message =
            context.getString(R.string.snackbar_video_deleted, event.deletedVideo.title)
          val result =
            snackbarHostState.showSnackbar(
              message = message,
              actionLabel = context.getString(R.string.snackbar_undo),
              duration = SnackbarDuration.Long,
            )
          if (result == SnackbarResult.ActionPerformed) {
            viewModel.onUndoDeleteVideo(event.deletedVideo)
          }
        }
        is ShelfSnackbarEvent.ClipboardEmpty -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_clipboard_empty),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.InvalidSharedUrl -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.error_invalid_youtube_url),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.SecurityUpdated -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_security_updated),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.AppLockDisabled -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_app_lock_disabled),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.WallpaperUpdated -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_wallpaper_updated),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.WallpaperCleared -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_wallpaper_cleared),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.WallpaperFailed -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_wallpaper_failed),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.BackupExported -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_backup_exported),
            duration = SnackbarDuration.Short,
          )
        }
        is ShelfSnackbarEvent.BackupFailed -> {
          snackbarHostState.showSnackbar(
            message = context.getString(R.string.snackbar_backup_failed),
            duration = SnackbarDuration.Short,
          )
        }
      }
    }
  }

  val coroutineScope = rememberCoroutineScope()
  val onPlayVideo: (VideoEntity) -> Unit = { video ->
    val launched = YouTubeLauncher.openVideo(context, video.videoId, video.watchUrl)
    if (!launched) {
      coroutineScope.launch {
        snackbarHostState.showSnackbar(
          message = context.getString(R.string.snackbar_open_failed),
          duration = SnackbarDuration.Short,
        )
      }
    }
  }

  if (!securityState.isSecurityLoaded) {
    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    return
  }

  val customWallpaperPath = securityState.config.customWallpaperPath
  val hasCustomWallpaper = !customWallpaperPath.isNullOrBlank()
  val wallpaperBlurRadius =
    if (securityState.config.wallpaperBlur > 0) {
      (securityState.config.wallpaperBlur * 3).dp
    } else {
      0.dp
    }

  val scaffoldBlurRadius =
    if (securityState.isLocked && securityState.config.wallpaperBlur > 0) {
      (securityState.config.wallpaperBlur * 3).dp
    } else {
      0.dp
    }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    if (hasCustomWallpaper) {
      AsyncImage(
        model = File(customWallpaperPath!!),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize()
            .then(
              if (wallpaperBlurRadius > 0.dp) Modifier.blur(wallpaperBlurRadius) else Modifier
            )
            .testTag("custom_wallpaper_backdrop"),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f))
      )
    }

    Scaffold(
      modifier =
        Modifier.fillMaxSize()
          .then(if (scaffoldBlurRadius > 0.dp) Modifier.blur(scaffoldBlurRadius) else Modifier),
      containerColor =
        if (hasCustomWallpaper) Color.Transparent else MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
      BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        val isWideLayout = maxWidth >= 600.dp
        val gridColumns =
          when {
            maxWidth >= 1020.dp -> 3
            maxWidth >= 520.dp -> 2
            else -> 1
          }

        Column(modifier = Modifier.fillMaxSize()) {
          TopShelfHeader(
            themeMode = uiState.themeMode,
            viewLayoutMode = uiState.viewLayoutMode,
            isAppLockEnabled = securityState.config.isEnabled,
            hasCustomWallpaper = hasCustomWallpaper,
            urlInput = uiState.urlInput,
            urlErrorRes = uiState.urlErrorRes,
            onUrlChange = viewModel::onUrlInputChange,
            onClearUrl = viewModel::onClearUrlInput,
            onPasteClick = {
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            viewModel.onPasteFromClipboard(clipText)
          },
          onSaveClick = {
            focusManager.clearFocus()
            viewModel.onSaveUrlClick()
          },
          onToggleLayout = viewModel::onToggleViewLayoutMode,
          onToggleTheme = viewModel::onToggleThemeMode,
          onOpenSecurity = viewModel::onOpenSecuritySettings,
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (isWideLayout) {
          Row(modifier = Modifier.fillMaxSize()) {
            FolderSidebar(
              folders = uiState.folders,
              totalCount = uiState.totalVideoCount,
              selectedFolderId = uiState.selectedFolderId,
              hasCustomWallpaper = hasCustomWallpaper,
              onSelectFolder = viewModel::onSelectFolder,
              onEditFolder = viewModel::onOpenEditFolderDialog,
              onCreateFolder = viewModel::onOpenCreateFolderDialog,
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
              SearchAndFilterStrip(
                searchQuery = uiState.searchQuery,
                watchedFilter = uiState.watchedFilter,
                totalCount = uiState.folderScopedCount,
                unwatchedCount = uiState.unwatchedCount,
                watchedCount = uiState.watchedCount,
                onSearchChange = viewModel::onSearchQueryChange,
                onWatchedFilterChange = viewModel::onWatchedFilterChange,
              )
              ShelfVideoCollection(
                uiState = uiState,
                gridColumns = gridColumns,
                onPlayClick = onPlayVideo,
                onMoveToFolder = viewModel::onMoveVideoToFolder,
                onToggleWatched = viewModel::onToggleVideoWatched,
                onDelete = viewModel::onDeleteVideo,
                modifier = Modifier.weight(1f),
              )
            }
          }
        } else {
          Column(modifier = Modifier.fillMaxSize()) {
            FolderHorizontalStrip(
              folders = uiState.folders,
              totalCount = uiState.totalVideoCount,
              selectedFolderId = uiState.selectedFolderId,
              onSelectFolder = viewModel::onSelectFolder,
              onEditFolder = viewModel::onOpenEditFolderDialog,
              onCreateFolder = viewModel::onOpenCreateFolderDialog,
            )
            SearchAndFilterStrip(
              searchQuery = uiState.searchQuery,
              watchedFilter = uiState.watchedFilter,
              totalCount = uiState.folderScopedCount,
              unwatchedCount = uiState.unwatchedCount,
              watchedCount = uiState.watchedCount,
              onSearchChange = viewModel::onSearchQueryChange,
              onWatchedFilterChange = viewModel::onWatchedFilterChange,
            )
            ShelfVideoCollection(
              uiState = uiState,
              gridColumns = gridColumns,
              onPlayClick = onPlayVideo,
              onMoveToFolder = viewModel::onMoveVideoToFolder,
              onToggleWatched = viewModel::onToggleVideoWatched,
              onDelete = viewModel::onDeleteVideo,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }

  uiState.folderDialog?.let { dialogState ->
    FolderEditorDialog(
      state = dialogState,
      onNameChange = viewModel::onFolderDialogNameChange,
      onColorSelect = viewModel::onFolderDialogColorSelect,
      onDismiss = viewModel::onDismissFolderDialog,
      onDelete = viewModel::onDeleteFolderFromDialog,
      onSave = viewModel::onSaveFolderDialog,
    )
  }

  if (securityState.isSheetOpen && !securityState.isLocked) {
    SecuritySettingsSheet(
      state = securityState,
      onDismiss = viewModel::onDismissSecuritySettings,
      onToggleAppLock = viewModel::onToggleAppLockSwitch,
      onStartChangeCredential = viewModel::onStartChangeCredential,
      onLockNow = viewModel::onManualLockClick,
      onSetLockOnResume = viewModel::onSetLockOnResume,
      onSetConfirmationStep = viewModel::onSetConfirmationStep,
      onSetWallpaperBlur = viewModel::onSetWallpaperBlur,
      onSetHapticFeedback = viewModel::onSetHapticFeedbackEnabled,
      onChooseWallpaper = {
        wallpaperPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      },
      onClearWallpaper = viewModel::onClearCustomWallpaper,
      onExportBackup = {
        val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        backupDocumentLauncher.launch("watchshelf-backup-$timestamp.zip")
      },
      onSelectAuthType = viewModel::onDraftAuthTypeSelected,
      onCurrentSecretChange = viewModel::onSecurityCurrentSecretChange,
      onNewSecretChange = viewModel::onSecurityNewSecretChange,
      onConfirmSecretChange = viewModel::onSecurityConfirmSecretChange,
      onSaveCredential = viewModel::onSaveNewCredential,
      onConfirmDisableLock = viewModel::onConfirmDisableAppLock,
      onCancelSubFlow = viewModel::onCancelSecuritySubFlow,
    )
  }

  AnimatedVisibility(
    visible = securityState.isLocked,
    enter = fadeIn(animationSpec = tween(durationMillis = 180)),
    exit = fadeOut(animationSpec = tween(durationMillis = 180)),
  ) {
    AppLockModal(
      state = securityState,
      onDigitTap = viewModel::onLockDigitTap,
      onPasswordChange = viewModel::onLockPasswordInputChange,
      onBackspace = viewModel::onLockBackspace,
      onToggleReveal = viewModel::onToggleLockSecretVisibility,
      onCancel = viewModel::onLockCancelClick,
      onUnlock = viewModel::onLockUnlockClick,
    )
  }
  }
}

@Composable
private fun TopShelfHeader(
  themeMode: ThemeMode,
  viewLayoutMode: ViewLayoutMode,
  isAppLockEnabled: Boolean,
  hasCustomWallpaper: Boolean,
  urlInput: String,
  urlErrorRes: Int?,
  onUrlChange: (String) -> Unit,
  onClearUrl: () -> Unit,
  onPasteClick: () -> Unit,
  onSaveClick: () -> Unit,
  onToggleLayout: () -> Unit,
  onToggleTheme: () -> Unit,
  onOpenSecurity: () -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          if (hasCustomWallpaper) Color.Transparent else MaterialTheme.colorScheme.background
        )
        .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    // Brand row + Layout, Theme & Security toggles
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.size(34.dp),
          shape = RoundedCornerShape(9.dp),
          color = MaterialTheme.colorScheme.primary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Text(
          text = stringResource(R.string.brand_header),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onOpenSecurity,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("security_settings_button"),
        ) {
          Icon(
            imageVector =
              if (isAppLockEnabled) Icons.Filled.Settings else Icons.Outlined.Settings,
            contentDescription = stringResource(R.string.open_security_settings_desc),
            tint =
              if (isAppLockEnabled) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
          )
        }
        IconButton(
          onClick = onToggleLayout,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_layout_button"),
        ) {
          Icon(
            imageVector =
              if (viewLayoutMode == ViewLayoutMode.GRID) {
                Icons.AutoMirrored.Outlined.FormatListBulleted
              } else {
                Icons.Outlined.GridView
              },
            contentDescription = stringResource(R.string.toggle_layout_desc),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onToggleTheme,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_theme_button"),
        ) {
          Icon(
            imageVector =
              if (themeMode == ThemeMode.DARK_SHELF) {
                Icons.Outlined.LightMode
              } else {
                Icons.Outlined.DarkMode
              },
            contentDescription = stringResource(R.string.toggle_theme_desc),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // URL input + Paste + Save button
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = urlInput,
        onValueChange = onUrlChange,
        modifier = Modifier.weight(1f).testTag("youtube_url_input"),
        singleLine = true,
        isError = urlErrorRes != null,
        placeholder = {
          Text(
            text = stringResource(R.string.paste_link_placeholder),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        trailingIcon = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (urlInput.isNotEmpty()) {
              IconButton(
                onClick = onClearUrl,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_url_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = stringResource(R.string.clear_input_desc),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            IconButton(
              onClick = onPasteClick,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("paste_url_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.ContentPaste,
                contentDescription = stringResource(R.string.paste_clipboard_desc),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        },
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            cursorColor = MaterialTheme.colorScheme.primary,
          ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onSaveClick() }),
      )

      Button(
        onClick = onSaveClick,
        modifier = Modifier.height(54.dp).testTag("save_link_button"),
        shape = RoundedCornerShape(12.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        contentPadding = PaddingValues(horizontal = 18.dp),
      ) {
        Text(
          text = stringResource(R.string.save_button),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
      }
    }

    if (urlErrorRes != null) {
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(urlErrorRes),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

@Composable
private fun FolderHorizontalStrip(
  folders: List<FolderUiModel>,
  totalCount: Int,
  selectedFolderId: Long?,
  onSelectFolder: (Long?) -> Unit,
  onEditFolder: (FolderEntity) -> Unit,
  onCreateFolder: () -> Unit,
) {
  LazyRow(
    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    item(key = "all_tab") {
      FolderChip(
        name = stringResource(R.string.all_videos_tab),
        count = totalCount,
        color = MaterialTheme.colorScheme.primary,
        isSelected = selectedFolderId == null,
        showEditIcon = false,
        onClick = { onSelectFolder(null) },
        onEditClick = {},
        testTag = "folder_chip_all",
      )
    }

    items(items = folders, key = { it.entity.id }) { folderUi ->
      FolderChip(
        name = folderUi.entity.name,
        count = folderUi.videoCount,
        color = Color(folderUi.entity.colorHex),
        isSelected = selectedFolderId == folderUi.entity.id,
        showEditIcon = true,
        onClick = { onSelectFolder(folderUi.entity.id) },
        onEditClick = { onEditFolder(folderUi.entity) },
        testTag = "folder_chip_${folderUi.entity.id}",
      )
    }

    item(key = "new_folder_btn") {
      Surface(
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button) { onCreateFolder() }
            .testTag("new_folder_button"),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = stringResource(R.string.new_folder_button),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }
    }
  }
}

@Composable
private fun FolderChip(
  name: String,
  count: Int,
  color: Color,
  isSelected: Boolean,
  showEditIcon: Boolean,
  onClick: () -> Unit,
  onEditClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(role = Role.Tab) { onClick() }
        .testTag(testTag),
    shape = RoundedCornerShape(10.dp),
    color =
      if (isSelected) {
        MaterialTheme.colorScheme.surfaceVariant
      } else {
        MaterialTheme.colorScheme.surface
      },
    border =
      BorderStroke(
        width = if (isSelected) 1.5.dp else 1.dp,
        color = if (isSelected) color else MaterialTheme.colorScheme.outline,
      ),
  ) {
    Row(
      modifier = Modifier.padding(start = 12.dp, end = if (showEditIcon) 4.dp else 12.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
      Text(
        text = name,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (showEditIcon) {
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.edit_folder_desc, name),
              ) {
                onEditClick()
              }
              .testTag("${testTag}_edit"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = stringResource(R.string.edit_folder_desc, name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FolderSidebar(
  folders: List<FolderUiModel>,
  totalCount: Int,
  selectedFolderId: Long?,
  hasCustomWallpaper: Boolean,
  onSelectFolder: (Long?) -> Unit,
  onEditFolder: (FolderEntity) -> Unit,
  onCreateFolder: () -> Unit,
) {
  LazyColumn(
    modifier =
      Modifier.width(248.dp)
        .fillMaxHeight()
        .background(
          if (hasCustomWallpaper) Color.Transparent else MaterialTheme.colorScheme.background
        )
        .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    item(key = "sidebar_all") {
      SidebarFolderRow(
        name = stringResource(R.string.all_videos_tab),
        count = totalCount,
        color = MaterialTheme.colorScheme.primary,
        isSelected = selectedFolderId == null,
        showEdit = false,
        onClick = { onSelectFolder(null) },
        onEditClick = {},
        testTag = "sidebar_folder_all",
      )
    }

    items(items = folders, key = { it.entity.id }) { folderUi ->
      SidebarFolderRow(
        name = folderUi.entity.name,
        count = folderUi.videoCount,
        color = Color(folderUi.entity.colorHex),
        isSelected = selectedFolderId == folderUi.entity.id,
        showEdit = true,
        onClick = { onSelectFolder(folderUi.entity.id) },
        onEditClick = { onEditFolder(folderUi.entity) },
        testTag = "sidebar_folder_${folderUi.entity.id}",
      )
    }

    item(key = "sidebar_new_folder") {
      Spacer(modifier = Modifier.height(6.dp))
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button) { onCreateFolder() }
            .testTag("new_folder_button"),
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.new_folder_button),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
        }
      }
    }
  }
}

@Composable
private fun SidebarFolderRow(
  name: String,
  count: Int,
  color: Color,
  isSelected: Boolean,
  showEdit: Boolean,
  onClick: () -> Unit,
  onEditClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(role = Role.Tab) { onClick() }
        .testTag(testTag),
    shape = RoundedCornerShape(10.dp),
    color =
      if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
    border =
      if (isSelected) BorderStroke(1.dp, color.copy(alpha = 0.65f)) else null,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
          text = name,
          style = MaterialTheme.typography.bodyMedium.copy(
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
          ),
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (showEdit) {
        IconButton(
          onClick = onEditClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_edit"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Edit,
            contentDescription = stringResource(R.string.edit_folder_desc, name),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun SearchAndFilterStrip(
  searchQuery: String,
  watchedFilter: WatchedFilter,
  totalCount: Int,
  unwatchedCount: Int,
  watchedCount: Int,
  onSearchChange: (String) -> Unit,
  onWatchedFilterChange: (WatchedFilter) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    OutlinedTextField(
      value = searchQuery,
      onValueChange = onSearchChange,
      modifier = Modifier.fillMaxWidth().testTag("search_videos_input"),
      singleLine = true,
      leadingIcon = {
        Icon(
          imageVector = Icons.Outlined.Search,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      trailingIcon = {
        if (searchQuery.isNotEmpty()) {
          IconButton(
            onClick = { onSearchChange("") },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_search_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.clear_search_desc),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      },
      placeholder = {
        Text(
          text = stringResource(R.string.search_videos_placeholder),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      },
      shape = RoundedCornerShape(12.dp),
      colors =
        OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          focusedTextColor = MaterialTheme.colorScheme.onSurface,
          unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
          cursorColor = MaterialTheme.colorScheme.primary,
        ),
    )

    // Watched status filter pills (All / To Watch / Watched)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      WatchedStatusPill(
        label = "${stringResource(R.string.filter_all)} ($totalCount)",
        selected = watchedFilter == WatchedFilter.ALL,
        onClick = { onWatchedFilterChange(WatchedFilter.ALL) },
        testTag = "filter_all",
      )
      WatchedStatusPill(
        label = "${stringResource(R.string.filter_unwatched)} ($unwatchedCount)",
        selected = watchedFilter == WatchedFilter.UNWATCHED,
        onClick = { onWatchedFilterChange(WatchedFilter.UNWATCHED) },
        testTag = "filter_unwatched",
      )
      WatchedStatusPill(
        label = "${stringResource(R.string.filter_watched)} ($watchedCount)",
        selected = watchedFilter == WatchedFilter.WATCHED,
        onClick = { onWatchedFilterChange(WatchedFilter.WATCHED) },
        testTag = "filter_watched",
      )
    }
  }
}

@Composable
private fun WatchedStatusPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier.clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.RadioButton) { onClick() }
        .testTag(testTag),
    shape = RoundedCornerShape(999.dp),
    color =
      if (selected) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surface
      },
    border =
      BorderStroke(
        width = 1.dp,
        color =
          if (selected) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.outline
          },
      ),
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
          MaterialTheme.colorScheme.onSurfaceVariant
        },
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
    )
  }
}

@Composable
private fun ShelfVideoCollection(
  uiState: WatchShelfUiState,
  gridColumns: Int,
  onPlayClick: (VideoEntity) -> Unit,
  onMoveToFolder: (VideoEntity, Long) -> Unit,
  onToggleWatched: (VideoEntity) -> Unit,
  onDelete: (VideoEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (!uiState.isLoaded) {
    Box(modifier = modifier.fillMaxSize())
    return
  }

  if (uiState.videos.isEmpty()) {
    EmptyShelfState(
      hasAnyVideos = uiState.totalVideoCount > 0,
      hasActiveSearchOrFilter =
        uiState.searchQuery.isNotBlank() || uiState.watchedFilter != WatchedFilter.ALL,
      modifier = modifier,
    )
    return
  }

  Crossfade(
    targetState = uiState.viewLayoutMode,
    animationSpec = tween(durationMillis = 220),
    label = "view_layout_crossfade",
    modifier = modifier.fillMaxSize(),
  ) { layoutMode ->
    when (layoutMode) {
      ViewLayoutMode.GRID -> {
        LazyVerticalGrid(
          columns = GridCells.Fixed(gridColumns),
          modifier = Modifier.fillMaxSize().testTag("videos_grid"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          items(items = uiState.videos, key = { it.video.id }) { item ->
            VideoGridCard(
              item = item,
              allFolders = uiState.folders,
              onPlayClick = onPlayClick,
              onMoveToFolder = onMoveToFolder,
              onToggleWatched = onToggleWatched,
              onDelete = onDelete,
            )
          }
        }
      }
      ViewLayoutMode.COMPACT_LIST -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize().testTag("videos_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(items = uiState.videos, key = { it.video.id }) { item ->
            VideoCompactListItem(
              item = item,
              allFolders = uiState.folders,
              onPlayClick = onPlayClick,
              onMoveToFolder = onMoveToFolder,
              onToggleWatched = onToggleWatched,
              onDelete = onDelete,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyShelfState(
  hasAnyVideos: Boolean,
  hasActiveSearchOrFilter: Boolean,
  modifier: Modifier = Modifier,
) {
  val (icon, titleRes, subtitleRes) =
    when {
      !hasAnyVideos ->
        Triple(
          Icons.Outlined.VideoLibrary,
          R.string.empty_library_title,
          R.string.empty_library_subtitle,
        )
      hasActiveSearchOrFilter ->
        Triple(
          Icons.Outlined.Search,
          R.string.empty_search_title,
          R.string.empty_search_subtitle,
        )
      else ->
        Triple(
          Icons.Outlined.BookmarkBorder,
          R.string.empty_folder_title,
          R.string.empty_folder_subtitle,
        )
    }

  Box(
    modifier = modifier.fillMaxSize().padding(32.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Surface(
        modifier = Modifier.size(64.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(subtitleRes),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
