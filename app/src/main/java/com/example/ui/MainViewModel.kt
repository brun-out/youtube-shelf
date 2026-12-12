package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.data.repository.SaveVideoResult
import com.example.data.repository.ShelfRepository
import com.example.model.LockAuthType
import com.example.model.SecurityConfig
import com.example.model.ThemeMode
import com.example.model.ViewLayoutMode
import com.example.model.WatchedFilter
import com.example.ui.theme.FolderColorPalette
import com.example.util.YouTubeUrlParser
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FolderUiModel(
  val entity: FolderEntity,
  val videoCount: Int,
)

data class VideoCardUiModel(
  val video: VideoEntity,
  val folder: FolderEntity,
)

data class FolderDialogState(
  val editingFolder: FolderEntity?,
  val name: String,
  val colorHex: Long,
  @StringRes val nameErrorRes: Int? = null,
)

data class WatchShelfUiState(
  val folders: List<FolderUiModel> = emptyList(),
  val videos: List<VideoCardUiModel> = emptyList(),
  val totalVideoCount: Int = 0,
  val folderScopedCount: Int = 0,
  val unwatchedCount: Int = 0,
  val watchedCount: Int = 0,
  val selectedFolderId: Long? = null,
  val searchQuery: String = "",
  val watchedFilter: WatchedFilter = WatchedFilter.ALL,
  val themeMode: ThemeMode = ThemeMode.DARK_SHELF,
  val viewLayoutMode: ViewLayoutMode = ViewLayoutMode.GRID,
  val urlInput: String = "",
  @StringRes val urlErrorRes: Int? = null,
  val folderDialog: FolderDialogState? = null,
  val isLoaded: Boolean = false,
)

sealed class ShelfSnackbarEvent {
  data class VideoSaved(val folderName: String, val alreadySaved: Boolean) : ShelfSnackbarEvent()

  data class VideoDeleted(val deletedVideo: VideoEntity) : ShelfSnackbarEvent()

  data object ClipboardEmpty : ShelfSnackbarEvent()

  data object InvalidSharedUrl : ShelfSnackbarEvent()

  data object SecurityUpdated : ShelfSnackbarEvent()

  data object AppLockDisabled : ShelfSnackbarEvent()

  data object WallpaperUpdated : ShelfSnackbarEvent()

  data object WallpaperCleared : ShelfSnackbarEvent()

  data object WallpaperFailed : ShelfSnackbarEvent()

  data object BackupExported : ShelfSnackbarEvent()

  data object BackupFailed : ShelfSnackbarEvent()
}

enum class SecuritySheetMode {
  OVERVIEW,
  SETUP_CREDENTIAL,
  VERIFY_TO_DISABLE,
}

data class SecuritySettingsSheetState(
  val mode: SecuritySheetMode = SecuritySheetMode.OVERVIEW,
  val draftAuthType: LockAuthType = LockAuthType.PIN_4,
  val currentSecret: String = "",
  val newSecret: String = "",
  val confirmSecret: String = "",
  @StringRes val errorRes: Int? = null,
  val errorArg: Int? = null,
)

data class AppSecurityUiState(
  val config: SecurityConfig = SecurityConfig(),
  val isSecurityLoaded: Boolean = false,
  val isLocked: Boolean = false,
  val enteredSecret: String = "",
  val isSecretRevealed: Boolean = false,
  @StringRes val lockErrorRes: Int? = null,
  val shakeTrigger: Int = 0,
  val isVerifying: Boolean = false,
  val isSheetOpen: Boolean = false,
  val sheetState: SecuritySettingsSheetState = SecuritySettingsSheetState(),
  val isExportingBackup: Boolean = false,
)

private data class FilterInputs(
  val selectedFolderId: Long?,
  val searchQuery: String,
  val watchedFilter: WatchedFilter,
  val urlInput: String,
  @StringRes val urlErrorRes: Int?,
  val folderDialog: FolderDialogState?,
)

class MainViewModel(
  private val repository: ShelfRepository,
  private val fallbackTitleFormatter: (String, Boolean) -> String,
) : ViewModel() {

  private val selectedFolderId = MutableStateFlow<Long?>(null)
  private val searchQuery = MutableStateFlow("")
  private val watchedFilter = MutableStateFlow(WatchedFilter.ALL)
  private val urlInput = MutableStateFlow("")
  private val urlErrorRes = MutableStateFlow<Int?>(null)
  private val folderDialog = MutableStateFlow<FolderDialogState?>(null)

  private val _snackbarEvents = Channel<ShelfSnackbarEvent>(Channel.BUFFERED)
  val snackbarEvents = _snackbarEvents.receiveAsFlow()

  private val filterInputsFlow =
    combine(
      selectedFolderId,
      searchQuery,
      watchedFilter,
      urlInput,
      urlErrorRes,
    ) { folderId, query, watched, url, urlErr ->
      FilterInputs(
        selectedFolderId = folderId,
        searchQuery = query,
        watchedFilter = watched,
        urlInput = url,
        urlErrorRes = urlErr,
        folderDialog = null,
      )
    }

  private val uiControlsFlow =
    combine(filterInputsFlow, folderDialog) { inputs, dialog ->
      inputs.copy(folderDialog = dialog)
    }

  val uiState: StateFlow<WatchShelfUiState> =
    combine(
        repository.foldersFlow,
        repository.videosFlow,
        repository.themeModeFlow,
        repository.viewLayoutModeFlow,
        uiControlsFlow,
      ) { folders, videos, themeMode, layoutMode, controls ->
        val folderMap = folders.associateBy { it.id }
        val fallbackFolder = folders.firstOrNull { it.isDefault } ?: folders.firstOrNull()

        val activeSelectedFolderId =
          controls.selectedFolderId?.takeIf { folderMap.containsKey(it) }

        val countsByFolder = videos.groupingBy { it.folderId }.eachCount()
        val folderUiModels =
          folders.map { folder ->
            FolderUiModel(entity = folder, videoCount = countsByFolder[folder.id] ?: 0)
          }

        val videosInFolder =
          videos.filter { video ->
            activeSelectedFolderId == null || video.folderId == activeSelectedFolderId
          }

        val query = controls.searchQuery.trim()
        val filtered =
          videosInFolder
            .asSequence()
            .filter { video ->
              when (controls.watchedFilter) {
                WatchedFilter.ALL -> true
                WatchedFilter.UNWATCHED -> !video.isWatched
                WatchedFilter.WATCHED -> video.isWatched
              }
            }
            .filter { video ->
              if (query.isEmpty()) {
                true
              } else {
                video.title.contains(query, ignoreCase = true) ||
                  video.channelName.contains(query, ignoreCase = true)
              }
            }
            .mapNotNull { video ->
              val resolvedFolder = folderMap[video.folderId] ?: fallbackFolder ?: return@mapNotNull null
              VideoCardUiModel(video = video, folder = resolvedFolder)
            }
            .toList()

        val unwatchedCount = videosInFolder.count { !it.isWatched }
        val watchedCount = videosInFolder.size - unwatchedCount

        WatchShelfUiState(
          folders = folderUiModels,
          videos = filtered,
          totalVideoCount = videos.size,
          folderScopedCount = videosInFolder.size,
          unwatchedCount = unwatchedCount,
          watchedCount = watchedCount,
          selectedFolderId = activeSelectedFolderId,
          searchQuery = controls.searchQuery,
          watchedFilter = controls.watchedFilter,
          themeMode = themeMode,
          viewLayoutMode = layoutMode,
          urlInput = controls.urlInput,
          urlErrorRes = controls.urlErrorRes,
          folderDialog = controls.folderDialog,
          isLoaded = true,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = WatchShelfUiState(),
      )

  private val isSecurityLoaded = MutableStateFlow(false)
  private val isLocked = MutableStateFlow(false)
  private val enteredSecret = MutableStateFlow("")
  private val isSecretRevealed = MutableStateFlow(false)
  private val lockErrorRes = MutableStateFlow<Int?>(null)
  private val shakeTrigger = MutableStateFlow(0)
  private val isVerifyingLock = MutableStateFlow(false)
  private val isSecuritySheetOpen = MutableStateFlow(false)
  private val securitySheetState = MutableStateFlow(SecuritySettingsSheetState())
  private val isExportingBackup = MutableStateFlow(false)

  private val lockInputsFlow =
    combine(
      isSecurityLoaded,
      isLocked,
      enteredSecret,
      isSecretRevealed,
      lockErrorRes,
    ) { loaded, locked, secret, revealed, err ->
      Triple(loaded to locked, secret to revealed, err)
    }

  private val lockMetaFlow =
    combine(
      shakeTrigger,
      isVerifyingLock,
      isSecuritySheetOpen,
      securitySheetState,
      isExportingBackup,
    ) { shake, verifying, sheetOpen, sheet, exporting ->
      Triple(shake to verifying, sheetOpen to sheet, exporting)
    }

  val securityUiState: StateFlow<AppSecurityUiState> =
    combine(
        repository.securityConfigFlow,
        lockInputsFlow,
        lockMetaFlow,
      ) { config, lockInputs, lockMeta ->
        val (loaded, locked) = lockInputs.first
        val (secret, revealed) = lockInputs.second
        val err = lockInputs.third
        val (shake, verifying) = lockMeta.first
        val (sheetOpen, sheet) = lockMeta.second
        val exporting = lockMeta.third
        AppSecurityUiState(
          config = config,
          isSecurityLoaded = loaded,
          isLocked = locked && config.isEnabled,
          enteredSecret = secret,
          isSecretRevealed = revealed,
          lockErrorRes = err,
          shakeTrigger = shake,
          isVerifying = verifying,
          isSheetOpen = sheetOpen,
          sheetState = sheet,
          isExportingBackup = exporting,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSecurityUiState(),
      )

  init {
    viewModelScope.launch { repository.ensureSeeded() }
    viewModelScope.launch {
      val initialConfig = repository.securityConfigFlow.first()
      if (initialConfig.isEnabled) {
        isLocked.value = true
      }
      isSecurityLoaded.value = true
    }
  }

  fun onUrlInputChange(newValue: String) {
    urlInput.value = newValue
    if (urlErrorRes.value != null) {
      urlErrorRes.value = null
    }
  }

  fun onClearUrlInput() {
    urlInput.value = ""
    urlErrorRes.value = null
  }

  fun onPasteFromClipboard(clipboardText: String?) {
    val text = clipboardText?.trim().orEmpty()
    if (text.isEmpty() || YouTubeUrlParser.parseInput(text) == null) {
      viewModelScope.launch { _snackbarEvents.send(ShelfSnackbarEvent.ClipboardEmpty) }
      return
    }
    urlInput.value = text
    urlErrorRes.value = null
  }

  fun onSaveUrlClick() {
    val raw = urlInput.value.trim()
    saveLinkInternal(raw = raw, fromShareSheet = false)
  }

  fun handleSharedText(sharedText: String?) {
    val text = sharedText?.trim().orEmpty()
    if (text.isEmpty()) return
    if (YouTubeUrlParser.parseInput(text) == null) {
      viewModelScope.launch { _snackbarEvents.send(ShelfSnackbarEvent.InvalidSharedUrl) }
      return
    }
    saveLinkInternal(raw = text, fromShareSheet = true)
  }

  private fun saveLinkInternal(raw: String, fromShareSheet: Boolean) {
    viewModelScope.launch {
      val result =
        repository.saveVideoFromInput(
          rawInput = raw,
          targetFolderId = selectedFolderId.value,
          fallbackTitleProvider = fallbackTitleFormatter,
        )
      when (result) {
        is SaveVideoResult.InvalidUrl -> {
          if (!fromShareSheet) {
            urlErrorRes.value = R.string.error_invalid_youtube_url
          } else {
            _snackbarEvents.send(ShelfSnackbarEvent.InvalidSharedUrl)
          }
        }
        is SaveVideoResult.Saved -> {
          if (!fromShareSheet) {
            urlInput.value = ""
            urlErrorRes.value = null
          }
          _snackbarEvents.send(
            ShelfSnackbarEvent.VideoSaved(
              folderName = result.folderName,
              alreadySaved = false,
            )
          )
          launch {
            repository.enrichVideoMetadata(
              videoId = result.video.videoId,
              watchUrl = result.video.watchUrl,
            )
          }
        }
        is SaveVideoResult.AlreadySaved -> {
          if (!fromShareSheet) {
            urlInput.value = ""
            urlErrorRes.value = null
          }
          _snackbarEvents.send(
            ShelfSnackbarEvent.VideoSaved(
              folderName = result.folderName,
              alreadySaved = true,
            )
          )
          if (result.video.channelName.isEmpty()) {
            launch {
              repository.enrichVideoMetadata(
                videoId = result.video.videoId,
                watchUrl = result.video.watchUrl,
              )
            }
          }
        }
      }
    }
  }

  fun onSelectFolder(folderId: Long?) {
    selectedFolderId.value = folderId
  }

  fun onSearchQueryChange(query: String) {
    searchQuery.value = query
  }

  fun onWatchedFilterChange(filter: WatchedFilter) {
    watchedFilter.value = filter
  }

  fun onToggleThemeMode() {
    val next =
      when (uiState.value.themeMode) {
        ThemeMode.DARK_SHELF -> ThemeMode.WARM_CREAM
        ThemeMode.WARM_CREAM -> ThemeMode.DARK_SHELF
      }
    viewModelScope.launch { repository.setThemeMode(next) }
  }

  fun onToggleViewLayoutMode() {
    val next =
      when (uiState.value.viewLayoutMode) {
        ViewLayoutMode.GRID -> ViewLayoutMode.COMPACT_LIST
        ViewLayoutMode.COMPACT_LIST -> ViewLayoutMode.GRID
      }
    viewModelScope.launch { repository.setViewLayoutMode(next) }
  }

  fun onMoveVideoToFolder(video: VideoEntity, folderId: Long) {
    if (video.folderId == folderId) return
    viewModelScope.launch { repository.moveVideoToFolder(video.id, folderId) }
  }

  fun onToggleVideoWatched(video: VideoEntity) {
    viewModelScope.launch { repository.setVideoWatched(video.id, !video.isWatched) }
  }

  fun onDeleteVideo(video: VideoEntity) {
    viewModelScope.launch {
      repository.deleteVideo(video.id)
      _snackbarEvents.send(ShelfSnackbarEvent.VideoDeleted(video))
    }
  }

  fun onUndoDeleteVideo(video: VideoEntity) {
    viewModelScope.launch { repository.restoreVideo(video) }
  }

  fun onOpenCreateFolderDialog() {
    val usedCount = uiState.value.folders.size
    val defaultColor = FolderColorPalette[usedCount % FolderColorPalette.size]
    folderDialog.value =
      FolderDialogState(
        editingFolder = null,
        name = "",
        colorHex = defaultColor,
      )
  }

  fun onOpenEditFolderDialog(folder: FolderEntity) {
    folderDialog.value =
      FolderDialogState(
        editingFolder = folder,
        name = folder.name,
        colorHex = folder.colorHex,
      )
  }

  fun onDismissFolderDialog() {
    folderDialog.value = null
  }

  fun onFolderDialogNameChange(newName: String) {
    val current = folderDialog.value ?: return
    folderDialog.value = current.copy(name = newName, nameErrorRes = null)
  }

  fun onFolderDialogColorSelect(colorHex: Long) {
    val current = folderDialog.value ?: return
    folderDialog.value = current.copy(colorHex = colorHex)
  }

  fun onSaveFolderDialog() {
    val current = folderDialog.value ?: return
    val trimmed = current.name.trim()
    if (trimmed.isEmpty()) {
      folderDialog.value = current.copy(nameErrorRes = R.string.error_empty_folder_name)
      return
    }
    viewModelScope.launch {
      val editing = current.editingFolder
      if (editing == null) {
        val createdId = repository.createFolder(name = trimmed, colorHex = current.colorHex)
        selectedFolderId.value = createdId
      } else {
        repository.updateFolder(
          editing.copy(name = trimmed, colorHex = current.colorHex)
        )
      }
      folderDialog.value = null
    }
  }

  fun onDeleteFolderFromDialog() {
    val current = folderDialog.value ?: return
    val editing = current.editingFolder ?: return
    if (editing.isDefault) return
    viewModelScope.launch {
      if (selectedFolderId.value == editing.id) {
        selectedFolderId.value = null
      }
      repository.deleteFolder(editing.id)
      folderDialog.value = null
    }
  }

  fun onAppBackgrounded() {
    val config = securityUiState.value.config
    if (config.isEnabled && config.lockOnResume) {
      engageLock()
    }
  }

  fun onManualLockClick() {
    val config = securityUiState.value.config
    if (!config.isEnabled) return
    isSecuritySheetOpen.value = false
    engageLock()
  }

  private fun engageLock() {
    enteredSecret.value = ""
    lockErrorRes.value = null
    isSecretRevealed.value = false
    isVerifyingLock.value = false
    isSecuritySheetOpen.value = false
    isLocked.value = true
  }

  fun onLockDigitTap(digit: Char) {
    if (isVerifyingLock.value) return
    val config = securityUiState.value.config
    val maxLen = config.authType.pinLength ?: return
    val current = enteredSecret.value
    if (current.length >= maxLen) return
    val updated = current + digit
    enteredSecret.value = updated
    lockErrorRes.value = null
    if (!config.confirmationStep && updated.length == maxLen) {
      verifyAndUnlock(updated)
    }
  }

  fun onLockPasswordInputChange(newValue: String) {
    if (isVerifyingLock.value) return
    enteredSecret.value = newValue
    if (lockErrorRes.value != null) {
      lockErrorRes.value = null
    }
  }

  fun onLockBackspace() {
    if (isVerifyingLock.value) return
    val current = enteredSecret.value
    if (current.isNotEmpty()) {
      enteredSecret.value = current.dropLast(1)
      lockErrorRes.value = null
    }
  }

  fun onToggleLockSecretVisibility() {
    isSecretRevealed.value = !isSecretRevealed.value
  }

  fun onLockCancelClick() {
    if (isVerifyingLock.value) return
    enteredSecret.value = ""
    lockErrorRes.value = null
  }

  fun onLockUnlockClick() {
    if (isVerifyingLock.value) return
    val candidate = enteredSecret.value
    if (candidate.isEmpty()) return
    verifyAndUnlock(candidate)
  }

  private fun verifyAndUnlock(candidate: String) {
    isVerifyingLock.value = true
    val authType = securityUiState.value.config.authType
    viewModelScope.launch {
      val valid = repository.verifySecurityCredential(candidate)
      isVerifyingLock.value = false
      if (valid) {
        isLocked.value = false
        enteredSecret.value = ""
        lockErrorRes.value = null
        isSecretRevealed.value = false
      } else {
        enteredSecret.value = ""
        lockErrorRes.value =
          if (authType == LockAuthType.PASSWORD) {
            R.string.lock_error_incorrect_password
          } else {
            R.string.lock_error_incorrect_pin
          }
        shakeTrigger.value += 1
      }
    }
  }

  fun onOpenSecuritySettings() {
    val config = securityUiState.value.config
    securitySheetState.value =
      SecuritySettingsSheetState(
        mode = SecuritySheetMode.OVERVIEW,
        draftAuthType = config.authType,
      )
    isSecuritySheetOpen.value = true
  }

  fun onDismissSecuritySettings() {
    isSecuritySheetOpen.value = false
    securitySheetState.value = SecuritySettingsSheetState()
  }

  fun onToggleAppLockSwitch(enable: Boolean) {
    val config = securityUiState.value.config
    if (enable) {
      if (config.hasCredential) {
        viewModelScope.launch { repository.setAppLockEnabled(true) }
      } else {
        securitySheetState.value =
          SecuritySettingsSheetState(
            mode = SecuritySheetMode.SETUP_CREDENTIAL,
            draftAuthType = config.authType,
          )
      }
    } else {
      if (config.isEnabled && config.hasCredential) {
        securitySheetState.value =
          SecuritySettingsSheetState(
            mode = SecuritySheetMode.VERIFY_TO_DISABLE,
            draftAuthType = config.authType,
          )
      } else {
        viewModelScope.launch { repository.setAppLockEnabled(false) }
      }
    }
  }

  fun onStartChangeCredential() {
    val config = securityUiState.value.config
    securitySheetState.value =
      SecuritySettingsSheetState(
        mode = SecuritySheetMode.SETUP_CREDENTIAL,
        draftAuthType = config.authType,
      )
  }

  fun onCancelSecuritySubFlow() {
    securitySheetState.value =
      SecuritySettingsSheetState(
        mode = SecuritySheetMode.OVERVIEW,
        draftAuthType = securityUiState.value.config.authType,
      )
  }

  fun onDraftAuthTypeSelected(authType: LockAuthType) {
    val current = securitySheetState.value
    securitySheetState.value =
      current.copy(
        draftAuthType = authType,
        newSecret = "",
        confirmSecret = "",
        errorRes = null,
        errorArg = null,
      )
  }

  fun onSecurityCurrentSecretChange(value: String) {
    securitySheetState.value =
      securitySheetState.value.copy(currentSecret = value, errorRes = null, errorArg = null)
  }

  fun onSecurityNewSecretChange(value: String) {
    val current = securitySheetState.value
    val sanitized =
      if (current.draftAuthType.pinLength != null) {
        value.filter { it.isDigit() }.take(current.draftAuthType.pinLength)
      } else {
        value
      }
    securitySheetState.value =
      current.copy(newSecret = sanitized, errorRes = null, errorArg = null)
  }

  fun onSecurityConfirmSecretChange(value: String) {
    val current = securitySheetState.value
    val sanitized =
      if (current.draftAuthType.pinLength != null) {
        value.filter { it.isDigit() }.take(current.draftAuthType.pinLength)
      } else {
        value
      }
    securitySheetState.value =
      current.copy(confirmSecret = sanitized, errorRes = null, errorArg = null)
  }

  fun onSaveNewCredential() {
    val config = securityUiState.value.config
    val sheet = securitySheetState.value
    val pinLen = sheet.draftAuthType.pinLength
    if (pinLen != null) {
      if (sheet.newSecret.length != pinLen || !sheet.newSecret.all { it.isDigit() }) {
        securitySheetState.value =
          sheet.copy(errorRes = R.string.security_error_pin_length, errorArg = pinLen)
        return
      }
    } else if (sheet.newSecret.length < 4) {
      securitySheetState.value =
        sheet.copy(errorRes = R.string.security_error_password_short, errorArg = null)
      return
    }
    if (sheet.newSecret != sheet.confirmSecret) {
      securitySheetState.value =
        sheet.copy(errorRes = R.string.security_error_mismatch, errorArg = null)
      return
    }

    viewModelScope.launch {
      if (config.hasCredential) {
        val currentOk = repository.verifySecurityCredential(sheet.currentSecret)
        if (!currentOk) {
          securitySheetState.value =
            sheet.copy(errorRes = R.string.security_error_wrong_current, errorArg = null)
          return@launch
        }
      }
      repository.saveSecurityCredential(sheet.draftAuthType, sheet.newSecret)
      securitySheetState.value =
        SecuritySettingsSheetState(
          mode = SecuritySheetMode.OVERVIEW,
          draftAuthType = sheet.draftAuthType,
        )
      _snackbarEvents.send(ShelfSnackbarEvent.SecurityUpdated)
    }
  }

  fun onConfirmDisableAppLock() {
    val sheet = securitySheetState.value
    if (sheet.currentSecret.isEmpty()) {
      securitySheetState.value =
        sheet.copy(errorRes = R.string.security_error_wrong_current, errorArg = null)
      return
    }
    viewModelScope.launch {
      val currentOk = repository.verifySecurityCredential(sheet.currentSecret)
      if (!currentOk) {
        securitySheetState.value =
          sheet.copy(errorRes = R.string.security_error_wrong_current, errorArg = null)
        return@launch
      }
      repository.setAppLockEnabled(false)
      isLocked.value = false
      securitySheetState.value = SecuritySettingsSheetState(mode = SecuritySheetMode.OVERVIEW)
      _snackbarEvents.send(ShelfSnackbarEvent.AppLockDisabled)
    }
  }

  fun onSetLockOnResume(enabled: Boolean) {
    viewModelScope.launch { repository.setLockOnResume(enabled) }
  }

  fun onSetConfirmationStep(enabled: Boolean) {
    viewModelScope.launch { repository.setConfirmationStep(enabled) }
  }

  fun onSetWallpaperBlur(level: Int) {
    viewModelScope.launch { repository.setWallpaperBlur(level) }
  }

  fun onSetHapticFeedbackEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setHapticFeedbackEnabled(enabled) }
  }

  fun onCustomWallpaperSelected(uri: Uri?) {
    if (uri == null) return
    viewModelScope.launch {
      val saved = repository.saveCustomWallpaper(uri)
      _snackbarEvents.send(
        if (saved) ShelfSnackbarEvent.WallpaperUpdated else ShelfSnackbarEvent.WallpaperFailed
      )
    }
  }

  fun onClearCustomWallpaper() {
    viewModelScope.launch {
      repository.clearCustomWallpaper()
      _snackbarEvents.send(ShelfSnackbarEvent.WallpaperCleared)
    }
  }

  fun onExportBackupZip(context: Context, destinationUri: Uri?) {
    if (destinationUri == null || isExportingBackup.value) return
    isExportingBackup.value = true
    val appContext = context.applicationContext
    viewModelScope.launch {
      val exported =
        try {
          repository.exportBackupZip(appContext, destinationUri)
        } finally {
          isExportingBackup.value = false
        }
      _snackbarEvents.send(
        if (exported) ShelfSnackbarEvent.BackupExported else ShelfSnackbarEvent.BackupFailed
      )
    }
  }

  class Factory(
    private val repository: ShelfRepository,
    private val fallbackTitleFormatter: (String, Boolean) -> String,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(repository, fallbackTitleFormatter) as T
    }
  }
}
