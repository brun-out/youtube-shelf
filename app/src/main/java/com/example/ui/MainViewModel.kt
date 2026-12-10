package com.example.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.data.repository.SaveVideoResult
import com.example.data.repository.ShelfRepository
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
}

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
  private val fallbackTitleFormatter: (String) -> String,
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

  init {
    viewModelScope.launch { repository.ensureSeeded() }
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
    if (text.isEmpty() || YouTubeUrlParser.extractVideoId(text) == null) {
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
    if (YouTubeUrlParser.extractVideoId(text) == null) {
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

  class Factory(
    private val repository: ShelfRepository,
    private val fallbackTitleFormatter: (String) -> String,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(repository, fallbackTitleFormatter) as T
    }
  }
}
