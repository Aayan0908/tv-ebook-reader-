package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvFocusRing
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import java.io.File

private enum class ExplorerFormatFilter(val label: String, val format: BookFormat?) {
  ALL("All Ebooks", null),
  EPUB("EPUB", BookFormat.EPUB),
  PDF("PDF", BookFormat.PDF),
  CBZ("CBZ", BookFormat.CBZ),
  FB2("FB2", BookFormat.FB2),
  TXT("TXT", BookFormat.TXT)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalFileExplorer(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  val storageVolumes by viewModel.storageVolumes.collectAsState()
  val initialRoot = remember(storageVolumes) {
    storageVolumes.firstOrNull()?.path ?: "/storage/emulated/0"
  }

  var currentDirPath by remember(initialRoot) { mutableStateOf(initialRoot) }
  var selectedFilter by remember { mutableStateOf(ExplorerFormatFilter.ALL) }
  var refreshTrigger by remember { mutableStateOf(0) }

  val currentDir = remember(currentDirPath, refreshTrigger) { File(currentDirPath) }
  val entries = remember(currentDirPath, selectedFilter, refreshTrigger) {
    val rawList = if (currentDir.exists() && currentDir.isDirectory && currentDir.canRead()) {
      currentDir.listFiles()?.toList().orEmpty()
    } else {
      emptyList()
    }

    val dirs = rawList
      .filter { it.isDirectory && !it.name.startsWith(".") }
      .sortedBy { it.name.lowercase() }

    val files = rawList
      .filter { file ->
        if (!file.isFile || file.name.startsWith(".")) return@filter false
        val isSupported = BookFormat.isSupported(file.name)
        if (!isSupported) return@filter false
        val targetFmt = selectedFilter.format
        targetFmt == null || BookFormat.fromFileName(file.name) == targetFmt
      }
      .sortedBy { it.name.lowercase() }

    dirs + files
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .testTag("local_file_explorer")
  ) {
    val hPad = if (rememberWindowSize() == AppWindowSize.COMPACT) 16.dp else 24.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = hPad, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
    // Storage Volume Quick-Switch Chips
    if (storageVolumes.isNotEmpty()) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        storageVolumes.forEach { vol ->
          val active = currentDirPath.startsWith(vol.path)
          FilterChip(
            selected = active,
            onClick = { currentDirPath = vol.path },
            label = { Text(vol.name, fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = TvAmberPrimary,
              selectedLabelColor = TvBackground,
              containerColor = TvSurface,
              labelColor = TvTextSecondary
            ),
            modifier = Modifier.testTag("explorer_volume_${vol.id}")
          )
        }
      }
    }

    // Current Path Breadcrumb & Parent Navigation
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(TvSurface)
        .border(1.dp, TvBorderSubtle, RoundedCornerShape(10.dp))
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(
        onClick = {
          val parent = currentDir.parentFile
          if (parent != null && parent.canRead()) {
            currentDirPath = parent.absolutePath
          }
        },
        enabled = currentDir.parentFile?.canRead() == true,
        modifier = Modifier.size(48.dp).testTag("explorer_up_button")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Parent folder",
          tint = if (currentDir.parentFile?.canRead() == true) TvAmberGlow else TvTextMuted
        )
      }

      Spacer(modifier = Modifier.width(6.dp))

      Icon(Icons.Default.FolderOpen, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(8.dp))

      Text(
        text = currentDirPath,
        color = TvTextPrimary,
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f)
      )

      IconButton(
        onClick = { refreshTrigger++ },
        modifier = Modifier.size(48.dp).testTag("explorer_refresh_button")
      ) {
        Icon(Icons.Default.Refresh, contentDescription = "Refresh directory", tint = TvTextSecondary)
      }
    }

    // Ebook Format Filter Row (EPUB, PDF, CBZ, FB2, TXT)
    FlowRow(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
      ExplorerFormatFilter.values().forEach { filter ->
        val isSelected = selectedFilter == filter
        FilterChip(
          selected = isSelected,
          onClick = { selectedFilter = filter },
          label = { Text(filter.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TvAmberPrimary,
            selectedLabelColor = TvBackground,
            containerColor = TvSurface,
            labelColor = TvTextSecondary
          ),
          border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = TvBorderSubtle,
            selectedBorderColor = TvAmberPrimary
          ),
          modifier = Modifier.testTag("explorer_filter_${filter.name.lowercase()}")
        )
      }
    }

    // Focus-Traversable Directory & Ebook List
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(TvSurface)
        .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
        .padding(8.dp)
    ) {
      TvFocusTraversableList(
        items = entries,
        onItemSelected = { file ->
          if (file.isDirectory) {
            currentDirPath = file.absolutePath
          } else {
            viewModel.importBookFile(file)
          }
        },
        emptyContent = {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(Icons.Default.Folder, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(44.dp))
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = if (!currentDir.canRead()) {
                  "Directory requires storage access permission. Use 'Pick Single Book' or SAF in USB & Storage."
                } else {
                  "No matching folders or ${selectedFilter.label} files found here."
                },
                color = TvTextSecondary,
                fontSize = 13.sp
              )
            }
          }
        }
      ) { file, _, isFocused, _ ->
        val isDir = file.isDirectory
        val fmt = if (!isDir) BookFormat.fromFileName(file.name) else null

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) TvSurfaceHighlight else TvSurfaceVariant.copy(alpha = 0.45f))
            .border(
              width = if (isFocused) 1.5.dp else 1.dp,
              color = if (isFocused) TvFocusRing else Color.Transparent,
              shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(
                if (isDir) TvCyanSecondary.copy(alpha = 0.18f) else TvAmberGlow.copy(alpha = 0.18f)
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (isDir) Icons.Default.Folder else Icons.Default.Book,
              contentDescription = if (isDir) "Folder" else "Ebook file",
              tint = if (isDir) TvCyanSecondary else TvAmberGlow,
              modifier = Modifier.size(18.dp)
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = file.name,
              color = TvTextPrimary,
              fontSize = 14.sp,
              fontWeight = if (isDir) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (isDir) "Folder • Press OK / tap to open" else formatFileSize(file.length()),
              color = TvTextMuted,
              fontSize = 11.sp
            )
          }

          if (fmt != null) {
            TvFormatBadge(format = fmt)
          }
        }
      }
    }
  }
  }
}

private fun formatFileSize(bytes: Long): String {
  if (bytes < 1024L) return "$bytes B"
  val kb = bytes / 1024.0
  if (kb < 1024.0) return String.format("%.1f KB", kb)
  val mb = kb / 1024.0
  return String.format("%.2f MB", mb)
}
