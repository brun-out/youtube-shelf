package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.VideoEntity
import com.example.ui.FolderUiModel
import com.example.ui.VideoCardUiModel
import com.example.util.YouTubeUrlParser

@Composable
fun VideoGridCard(
  item: VideoCardUiModel,
  allFolders: List<FolderUiModel>,
  onPlayClick: (VideoEntity) -> Unit,
  onMoveToFolder: (VideoEntity, Long) -> Unit,
  onToggleWatched: (VideoEntity) -> Unit,
  onDelete: (VideoEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val video = item.video
  val folder = item.folder
  val folderColor = Color(folder.colorHex)
  val isPlaylist = YouTubeUrlParser.isPlaylistStorageId(video.videoId)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("video_card_${video.videoId}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // 16:9 Thumbnail with Play Overlay
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
              role = Role.Button,
              onClickLabel = stringResource(R.string.play_video_desc, video.title),
            ) {
              onPlayClick(video)
            }
            .testTag("video_thumbnail_${video.videoId}"),
      ) {
        if (video.thumbnailUrl.isNotBlank()) {
          AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = stringResource(R.string.play_video_desc, video.title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(if (video.isWatched) 0.72f else 1f),
          )
        } else if (isPlaylist) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
            contentDescription = stringResource(R.string.play_video_desc, video.title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp).size(56.dp),
          )
        }

        // Subtle scrim for play button legibility
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Black.copy(alpha = 0.08f),
                      Color.Black.copy(alpha = 0.34f),
                    )
                )
              )
        )

        // Centered Play (▶) Circle
        Surface(
          modifier = Modifier.align(Alignment.Center).size(50.dp),
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.72f),
          border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(28.dp),
            )
          }
        }

        if (isPlaylist) {
          Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.75f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.playlist_badge),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
        }

        if (video.isWatched) {
          Surface(
            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.75f),
          ) {
            Text(
              text = stringResource(R.string.watched_badge),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
          }
        }
      }

      // Title + Channel
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      ) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.titleMedium,
          color =
            if (video.isWatched) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (video.channelName.isNotBlank()) {
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = video.channelName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Footer: Folder Pill Badge + Folder Switcher Dropdown + Watched + Delete
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FolderQuickSwitcher(
            currentFolder = folder,
            folderColor = folderColor,
            allFolders = allFolders,
            onSelectFolder = { targetId -> onMoveToFolder(video, targetId) },
            testTag = "folder_switcher_${video.videoId}",
            modifier = Modifier.weight(1f, fill = false),
          )

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onToggleWatched(video) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("toggle_watched_${video.videoId}"),
            ) {
              Icon(
                imageVector =
                  if (video.isWatched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription =
                  stringResource(
                    if (video.isWatched) R.string.mark_unwatched_desc else R.string.mark_watched_desc
                  ),
                tint =
                  if (video.isWatched) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
              )
            }

            IconButton(
              onClick = { onDelete(video) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("delete_video_${video.videoId}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.delete_video_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun VideoCompactListItem(
  item: VideoCardUiModel,
  allFolders: List<FolderUiModel>,
  onPlayClick: (VideoEntity) -> Unit,
  onMoveToFolder: (VideoEntity, Long) -> Unit,
  onToggleWatched: (VideoEntity) -> Unit,
  onDelete: (VideoEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val video = item.video
  val folder = item.folder
  val folderColor = Color(folder.colorHex)
  val isPlaylist = YouTubeUrlParser.isPlaylistStorageId(video.videoId)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("video_list_item_${video.videoId}"),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Mini 16:9 Thumbnail
      Box(
        modifier =
          Modifier.width(124.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(
              role = Role.Button,
              onClickLabel = stringResource(R.string.play_video_desc, video.title),
            ) {
              onPlayClick(video)
            }
            .testTag("video_thumbnail_${video.videoId}"),
      ) {
        if (video.thumbnailUrl.isNotBlank()) {
          AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = stringResource(R.string.play_video_desc, video.title),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(if (video.isWatched) 0.7f else 1f),
          )
        } else if (isPlaylist) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
            contentDescription = stringResource(R.string.play_video_desc, video.title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp).size(30.dp),
          )
        }
        Box(
          modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)),
        )
        Surface(
          modifier = Modifier.align(Alignment.Center).size(34.dp),
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.PlayArrow,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        if (isPlaylist) {
          Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.75f),
          ) {
            Text(
              text = stringResource(R.string.playlist_badge),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = video.title,
          style = MaterialTheme.typography.titleSmall,
          color =
            if (video.isWatched) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (video.channelName.isNotBlank()) {
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = video.channelName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FolderQuickSwitcher(
            currentFolder = folder,
            folderColor = folderColor,
            allFolders = allFolders,
            onSelectFolder = { targetId -> onMoveToFolder(video, targetId) },
            testTag = "folder_switcher_${video.videoId}",
            modifier = Modifier.weight(1f, fill = false),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onToggleWatched(video) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("toggle_watched_${video.videoId}"),
            ) {
              Icon(
                imageVector =
                  if (video.isWatched) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                contentDescription =
                  stringResource(
                    if (video.isWatched) R.string.mark_unwatched_desc else R.string.mark_watched_desc
                  ),
                tint =
                  if (video.isWatched) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
              )
            }
            IconButton(
              onClick = { onDelete(video) },
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("delete_video_${video.videoId}"),
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(R.string.delete_video_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FolderQuickSwitcher(
  currentFolder: FolderEntity,
  folderColor: Color,
  allFolders: List<FolderUiModel>,
  onSelectFolder: (Long) -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }

  Box(modifier = modifier) {
    Surface(
      modifier =
        Modifier.minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(999.dp))
          .clickable(
            role = Role.DropdownList,
            onClickLabel = stringResource(R.string.move_folder_desc),
          ) {
            expanded = true
          }
          .testTag(testTag),
      shape = RoundedCornerShape(999.dp),
      color = folderColor.copy(alpha = 0.14f),
      border = BorderStroke(1.dp, folderColor.copy(alpha = 0.42f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(folderColor))
        Text(
          text = currentFolder.name,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false),
        )
        Icon(
          imageVector = Icons.Filled.KeyboardArrowDown,
          contentDescription = stringResource(R.string.move_folder_desc),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    DropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
      modifier = Modifier.background(MaterialTheme.colorScheme.surface),
    ) {
      allFolders.forEach { folderUi ->
        val itemFolder = folderUi.entity
        val isCurrent = itemFolder.id == currentFolder.id
        DropdownMenuItem(
          text = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(10.dp).clip(CircleShape).background(Color(itemFolder.colorHex))
              )
              Text(
                text = itemFolder.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          },
          onClick = {
            expanded = false
            onSelectFolder(itemFolder.id)
          },
        )
      }
    }
  }
}
