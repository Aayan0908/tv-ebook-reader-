package com.example.ui.screens.kodi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.BookFormat
import com.example.data.model.ComicFitMode
import com.example.data.model.ComicReadingDirection
import com.example.data.model.KViewerProviderConfig
import com.example.data.model.KodiServerConfig
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.TvSectionHeader
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.Screen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KodiHostsAndVfsPanel(
  viewModel: AppViewModel,
  onAddOrEditServer: (KodiServerConfig?) -> Unit
) {
  val servers by viewModel.kodiServers.collectAsState()
  val discovered by viewModel.discoveredKodiHosts.collectAsState()
  val isDiscovering by viewModel.isDiscoveringKodi.collectAsState()
  val activeServer by viewModel.activeKodiServer.collectAsState()
  val kodiAddons by viewModel.kodiAddons.collectAsState()
  val kodiFiles by viewModel.kodiFiles.collectAsState()
  val kodiPath by viewModel.kodiDirectoryPath.collectAsState()
  val isLoading by viewModel.isLoadingKodi.collectAsState()
  val kodiError by viewModel.kodiConnectionError.collectAsState()

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = hPad, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // Discovery row
      item {
        if (isCompact) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text("LAN Kodi Discovery & Saved Hosts", color = TvTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Discovers Kodi HTTP JSON-RPC servers on port 8080", color = TvTextSecondary, fontSize = 12.sp)
            TvSecondaryButton(
              text = if (isDiscovering) "Scanning..." else "Scan LAN",
              icon = Icons.Default.Refresh,
              onClick = { viewModel.discoverKodiServers() },
              testTag = "btn_kodi_scan_lan"
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("LAN Kodi Discovery & Saved Hosts", color = TvTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
              Text("Discovers Kodi HTTP JSON-RPC servers on port 8080", color = TvTextSecondary, fontSize = 12.sp)
            }
            TvSecondaryButton(
              text = if (isDiscovering) "Scanning..." else "Scan LAN",
              icon = Icons.Default.Refresh,
              onClick = { viewModel.discoverKodiServers() },
              testTag = "btn_kodi_scan_lan"
            )
          }
        }
      }

      if (discovered.isNotEmpty()) {
        items(discovered, key = { "disc_${it.ipAddress}" }) { host ->
          TvFocusableCard(
            onClick = {
              viewModel.connectAndInspectKodiServer(
                KodiServerConfig(
                  name = host.serverName,
                  host = host.ipAddress,
                  port = host.port,
                  username = "kodi",
                  password = ""
                )
              )
            },
            modifier = Modifier.fillMaxWidth().testTag("kodi_discovered_${host.ipAddress}")
          ) {
            if (isCompact) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Devices, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(24.dp))
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(host.serverName, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${host.ipAddress}:${host.port} • ${host.kodiVersion.ifBlank { "HTTP JSON-RPC" }}", color = TvTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
                TvButton(
                  text = "Connect",
                  onClick = {
                    viewModel.connectAndInspectKodiServer(
                      KodiServerConfig(name = host.serverName, host = host.ipAddress, port = host.port)
                    )
                  },
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "btn_kodi_connect_discovered_${host.ipAddress}"
                )
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(Icons.Default.Devices, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(host.serverName, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  Text("${host.ipAddress}:${host.port} • ${host.kodiVersion.ifBlank { "HTTP JSON-RPC" }}", color = TvTextSecondary, fontSize = 12.sp)
                }
                TvButton(
                  text = "Connect",
                  onClick = {
                    viewModel.connectAndInspectKodiServer(
                      KodiServerConfig(name = host.serverName, host = host.ipAddress, port = host.port)
                    )
                  },
                  testTag = "btn_kodi_connect_discovered_${host.ipAddress}"
                )
              }
            }
          }
        }
      }

      // Saved servers
      items(servers, key = { it.id }) { server ->
        val isActive = activeServer?.id == server.id
        TvFocusableCard(
          onClick = { viewModel.connectAndInspectKodiServer(server) },
          modifier = Modifier.fillMaxWidth().testTag("kodi_server_card_${server.id}")
        ) {
          if (isCompact) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Tv,
                  contentDescription = null,
                  tint = if (isActive) TvEmeraldAccent else TvAmberGlow,
                  modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(server.name, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    if (server.isVerified) {
                      Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = TvEmeraldAccent, modifier = Modifier.size(16.dp))
                    }
                  }
                  Text("${server.host}:${server.port} • ${server.kodiVersion.ifBlank { "Not yet inspected" }}", color = TvTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
              }
              if (server.hasKodicsMax || server.hasKViewer) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  if (server.hasKodicsMax) StatusPill("KodicsMAX Installed", TvAmberGlow)
                  if (server.hasKViewer) StatusPill("K-Viewer Installed", TvCyanSecondary)
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TvSecondaryButton(
                  text = if (isActive) "Refresh" else "Browse VFS",
                  onClick = { viewModel.connectAndInspectKodiServer(server) },
                  modifier = Modifier.weight(1f),
                  testTag = "btn_kodi_connect_${server.id}"
                )
                IconButton(
                  onClick = { onAddOrEditServer(server) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit Kodi host", tint = TvTextSecondary)
                }
                IconButton(
                  onClick = { viewModel.deleteKodiServer(server.id) },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete Kodi host", tint = TvRoseAccent)
                }
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Tv,
                contentDescription = null,
                tint = if (isActive) TvEmeraldAccent else TvAmberGlow,
                modifier = Modifier.size(28.dp)
              )
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(server.name, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                  if (server.isVerified) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = TvEmeraldAccent, modifier = Modifier.size(16.dp))
                  }
                }
                Text("${server.host}:${server.port} • ${server.kodiVersion.ifBlank { "Not yet inspected" }}", color = TvTextSecondary, fontSize = 12.sp)
                if (server.hasKodicsMax || server.hasKViewer) {
                  Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (server.hasKodicsMax) {
                      StatusPill("KodicsMAX Installed", TvAmberGlow)
                    }
                    if (server.hasKViewer) {
                      StatusPill("K-Viewer Installed", TvCyanSecondary)
                    }
                  }
                }
              }
              TvSecondaryButton(
                text = if (isActive) "Refresh" else "Browse VFS",
                onClick = { viewModel.connectAndInspectKodiServer(server) },
                testTag = "btn_kodi_connect_${server.id}"
              )
              IconButton(onClick = { onAddOrEditServer(server) }) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Kodi host", tint = TvTextSecondary)
              }
              IconButton(onClick = { viewModel.deleteKodiServer(server.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Kodi host", tint = TvRoseAccent)
              }
            }
          }
        }
      }

      // Active Kodi Browser
      if (activeServer != null) {
        item {
          Spacer(modifier = Modifier.height(6.dp))
          if (isCompact) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              Column {
                Text("Kodi VFS Browser", color = TvTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                  text = kodiPath.ifBlank { "Sources Root (Files & Pictures)" },
                  color = TvAmberGlow,
                  fontSize = 12.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kodiPath.isNotBlank()) {
                  TvSecondaryButton(
                    text = "Up",
                    icon = Icons.Default.ArrowUpward,
                    onClick = { viewModel.browseKodiParentDirectory() },
                    testTag = "btn_kodi_up"
                  )
                }
                TvSecondaryButton(
                  text = "Sources Root",
                  onClick = { viewModel.browseKodiSources("files") },
                  testTag = "btn_kodi_sources_root"
                )
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Kodi VFS Browser", color = TvTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                  text = kodiPath.ifBlank { "Sources Root (Files & Pictures)" },
                  color = TvAmberGlow,
                  fontSize = 12.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kodiPath.isNotBlank()) {
                  TvSecondaryButton(
                    text = "Up",
                    icon = Icons.Default.ArrowUpward,
                    onClick = { viewModel.browseKodiParentDirectory() },
                    testTag = "btn_kodi_up"
                  )
                }
                TvSecondaryButton(
                  text = "Sources Root",
                  onClick = { viewModel.browseKodiSources("files") },
                  testTag = "btn_kodi_sources_root"
                )
              }
            }
          }
        }

      if (kodiAddons.isNotEmpty()) {
        item {
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            kodiAddons.take(8).forEach { addon ->
              TvSecondaryButton(
                text = "${addon.name} (Browse)",
                icon = Icons.Default.Extension,
                onClick = { viewModel.browseKodiDirectory("plugin://${addon.addonId}/") },
                testTag = "btn_kodi_addon_${addon.addonId}"
              )
            }
          }
        }
      }

      if (kodiError != null) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(TvRoseAccent.copy(alpha = 0.14f))
              .border(1.dp, TvRoseAccent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
              .padding(12.dp)
          ) {
            Text(kodiError ?: "", color = Color(0xFFFCA5A5), fontSize = 12.sp)
          }
        }
      }

      if (isLoading) {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TvAmberGlow)
          }
        }
      } else if (kodiFiles.isEmpty()) {
        item {
          Text("No files or sources returned in this Kodi path.", color = TvTextMuted, fontSize = 13.sp)
        }
      } else {
        items(kodiFiles, key = { it.file }) { item ->
          TvFocusableCard(
            onClick = {
              if (item.isDirectory) viewModel.browseKodiDirectory(item.file)
              else viewModel.importKodiFile(item, openAfterImport = true)
            },
            modifier = Modifier.fillMaxWidth().testTag("kodi_vfs_item_${item.label.hashCode()}")
          ) {
            val detectedFmt = when {
              item.mimeType.contains("pdf", ignoreCase = true) -> BookFormat.PDF
              item.mimeType.contains("epub", ignoreCase = true) -> BookFormat.EPUB
              item.file.substringAfterLast('/').contains('.') -> BookFormat.fromFileName(item.file)
              else -> BookFormat.fromFileName(item.label)
            }
            if (isCompact) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Book,
                    contentDescription = if (item.isDirectory) "Directory" else "File",
                    tint = if (item.isDirectory) TvAmberGlow else TvCyanSecondary,
                    modifier = Modifier.size(24.dp)
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.label, color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      text = if (item.isDirectory) item.file else "${detectedFmt.displayName} • ${formatBytes(item.size)}",
                      color = TvTextMuted,
                      fontSize = 11.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
                if (!item.isDirectory) {
                  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvSecondaryButton(
                      text = "Play on TV",
                      icon = Icons.Default.PlayArrow,
                      onClick = { viewModel.openFileOnKodi(item) },
                      modifier = Modifier.weight(1f)
                    )
                    TvButton(
                      text = "Read",
                      icon = Icons.Default.Download,
                      onClick = { viewModel.importKodiFile(item, openAfterImport = true) },
                      modifier = Modifier.weight(1f)
                    )
                  }
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Book,
                  contentDescription = if (item.isDirectory) "Directory" else "File",
                  tint = if (item.isDirectory) TvAmberGlow else TvCyanSecondary,
                  modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.label, color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(
                    text = if (item.isDirectory) item.file else "${detectedFmt.displayName} • ${formatBytes(item.size)}",
                    color = TvTextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
                if (!item.isDirectory) {
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvSecondaryButton(
                      text = "Play on TV",
                      icon = Icons.Default.PlayArrow,
                      onClick = { viewModel.openFileOnKodi(item) }
                    )
                    TvButton(
                      text = "Read",
                      icon = Icons.Default.Download,
                      onClick = { viewModel.importKodiFile(item, openAfterImport = true) }
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KodicsMaxPanel(viewModel: AppViewModel) {
  val activeServer by viewModel.activeKodiServer.collectAsState()
  val addons by viewModel.kodiAddons.collectAsState()
  val settings by viewModel.readerSettings.collectAsState()
  val books by viewModel.books.collectAsState()

  val kodicsAddon = addons.firstOrNull {
    it.addonId.contains("kodics", ignoreCase = true) || it.name.contains("kodics", ignoreCase = true)
  }
  val comicBooks = books.filter {
    it.format == BookFormat.CBZ || it.format == BookFormat.CBR || it.format == BookFormat.WEBP
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = hPad, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(if (isCompact) 14.dp else 18.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Text("KodicsMAX Kodi & Comic Archive Integration", color = TvTextPrimary, fontSize = if (isCompact) 16.sp else 18.sp, fontWeight = FontWeight.Bold)
          Text(
            text = "Supports ArogueModder/KodicsMAX on Kodi plus native CBZ/CBR/WebP reading with rolling page cache window & progress badges.",
            color = TvTextSecondary,
            fontSize = 13.sp
          )

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            val targetAddonId = kodicsAddon?.addonId ?: "plugin.image.kodicsmax"
            TvButton(
              text = if (activeServer != null) "Launch KodicsMAX on Kodi TV" else "Connect Kodi Host First",
              icon = Icons.Default.Tv,
              onClick = {
                if (activeServer != null) viewModel.launchAddonOnKodi(targetAddonId)
                else viewModel.showFeedback("Connect a Kodi server in the first tab to launch KodicsMAX on TV.")
              },
              testTag = "btn_kodicsmax_launch"
            )
            TvSecondaryButton(
              text = "Browse Comics in Library (${comicBooks.size})",
              icon = Icons.Default.MenuBook,
              onClick = { viewModel.navigateTo(Screen.Library) },
              testTag = "btn_kodicsmax_open_library"
            )
          }
        }
      }

    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text("KodicsMAX Comic & Manga Engine Settings", color = TvTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)

        Text("Reading Direction (D-pad & Tap Navigation)", color = TvTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ComicReadingDirection.values().forEach { dir ->
            val selected = settings.comicDirection == dir
            FilterChip(
              selected = selected,
              onClick = { viewModel.setComicReadingDirection(dir) },
              label = { Text(dir.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TvAmberPrimary,
                selectedLabelColor = TvBackground,
                containerColor = TvSurfaceHighlight,
                labelColor = TvTextPrimary
              ),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chip_comic_dir_${dir.name.lowercase()}")
            )
          }
        }

        Text("Image Scaling & Webtoon Layout", color = TvTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ComicFitMode.values().forEach { mode ->
            val selected = settings.comicFitMode == mode
            FilterChip(
              selected = selected,
              onClick = { viewModel.setComicFitMode(mode) },
              label = { Text(mode.displayName) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TvCyanSecondary,
                selectedLabelColor = TvBackground,
                containerColor = TvSurfaceHighlight,
                labelColor = TvTextPrimary
              ),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chip_comic_fit_${mode.name.lowercase()}")
            )
          }
        }

        Text(
          text = "Rolling Page Cache Window: ±${settings.comicRollingCacheRadius} pages (Evicts older extracted frames to save TV memory)",
          color = TvTextSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          (1..5).forEach { r ->
            val selected = settings.comicRollingCacheRadius == r
            FilterChip(
              selected = selected,
              onClick = { viewModel.setComicRollingCacheRadius(r) },
              label = { Text("±$r Pages") },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TvEmeraldAccent,
                selectedLabelColor = TvBackground,
                containerColor = TvSurfaceHighlight,
                labelColor = TvTextPrimary
              ),
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chip_comic_cache_$r")
            )
          }
        }
      }
    }

    if (comicBooks.isNotEmpty()) {
      item {
        TvSectionHeader(
          title = "Your Comic Archives",
          subtitle = "Open any CBZ/CBR directly in KodicsMAX Reader Mode"
        )
      }
      items(comicBooks, key = { it.id }) { comic ->
        val statusLabel = when {
          comic.progress >= 0.99f -> "COMPLETE"
          comic.currentPage > 1 || comic.progress > 0.01f -> "IN PROGRESS"
          else -> "UNREAD"
        }
        val statusColor = when (statusLabel) {
          "COMPLETE" -> TvEmeraldAccent
          "IN PROGRESS" -> TvAmberGlow
          else -> TvCyanSecondary
        }
        TvFocusableCard(
          onClick = { viewModel.openBook(comic) },
          modifier = Modifier.fillMaxWidth().testTag("kodics_comic_${comic.id}")
        ) {
          Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(comic.title, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                StatusPill(statusLabel, statusColor)
              }
              Text("Page ${comic.currentPage}/${comic.totalPages} • ${comic.source.displayName}", color = TvTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(modifier = Modifier.width(8.dp))
            TvButton(text = "Read", icon = Icons.Default.PlayArrow, onClick = { viewModel.openBook(comic) })
          }
        }
      }
    }
  }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KViewerPanel(
  viewModel: AppViewModel,
  onOpenImportDialog: () -> Unit
) {
  val providers by viewModel.kViewerProviders.collectAsState()
  val seriesList by viewModel.kViewerSeries.collectAsState()
  val chapters by viewModel.kViewerChapters.collectAsState()
  val isLoading by viewModel.isLoadingKViewer.collectAsState()
  val kViewerError by viewModel.kViewerError.collectAsState()
  val activeServer by viewModel.activeKodiServer.collectAsState()

  var selectedProvider by remember(providers) { mutableStateOf(providers.firstOrNull()) }
  var searchQuery by remember { mutableStateOf("") }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = hPad, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      item {
        if (isCompact) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Text("K-Viewer JSON Comic, Manga & Ebook Engine", color = TvTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Browse Archive.org EPUB/PDF ebooks & K-Viewer JSON providers", color = TvTextSecondary, fontSize = 12.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              if (activeServer != null) {
                TvSecondaryButton(
                  text = "Launch on Kodi",
                  icon = Icons.Default.Tv,
                  onClick = { viewModel.launchAddonOnKodi("plugin.image.k-viewer") },
                  testTag = "btn_kviewer_launch_addon"
                )
              }
              TvButton(
                text = "Import JSON / URL",
                icon = Icons.Default.UploadFile,
                onClick = onOpenImportDialog,
                testTag = "btn_kviewer_import_json"
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("K-Viewer JSON Comic, Manga & Ebook Engine", color = TvTextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
              Text("Browse Archive.org EPUB/PDF ebooks & K-Viewer JSON comic/manga providers", color = TvTextSecondary, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (activeServer != null) {
                TvSecondaryButton(
                  text = "Launch on Kodi",
                  icon = Icons.Default.Tv,
                  onClick = { viewModel.launchAddonOnKodi("plugin.image.k-viewer") },
                  testTag = "btn_kviewer_launch_addon"
                )
              }
              TvButton(
                text = "Import JSON / URL",
                icon = Icons.Default.UploadFile,
                onClick = onOpenImportDialog,
                testTag = "btn_kviewer_import_json"
              )
            }
          }
        }
      }

      item {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          providers.forEach { provider ->
            val sel = selectedProvider?.id == provider.id
            Row(verticalAlignment = Alignment.CenterVertically) {
              FilterChip(
                selected = sel,
                onClick = {
                  selectedProvider = provider
                  viewModel.browseKViewerProvider(provider, searchQuery)
                },
                label = { Text("${provider.name} (${provider.language.uppercase()})") },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TvAmberPrimary,
                  selectedLabelColor = TvBackground,
                  containerColor = TvSurface,
                  labelColor = TvTextPrimary
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chip_kviewer_provider_${provider.id}")
              )
              if (!provider.isBuiltIn) {
                IconButton(onClick = { viewModel.deleteKViewerProvider(provider.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Remove provider", tint = TvRoseAccent, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }

      item {
        if (isCompact) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Search comics / manga / ebooks...", color = TvTextMuted) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TvTextSecondary) },
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TvSurfaceHighlight,
                unfocusedContainerColor = TvSurface,
                focusedBorderColor = TvAmberPrimary,
                unfocusedBorderColor = TvBorderSubtle,
                focusedTextColor = TvTextPrimary,
                unfocusedTextColor = TvTextPrimary
              ),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth().testTag("kviewer_search_input")
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              TvButton(
                text = "Search",
                onClick = { selectedProvider?.let { viewModel.browseKViewerProvider(it, searchQuery) } },
                modifier = Modifier.weight(1f),
                testTag = "btn_kviewer_search"
              )
              TvSecondaryButton(
                text = "Popular",
                onClick = {
                  searchQuery = ""
                  selectedProvider?.let { viewModel.browseKViewerProvider(it, "") }
                },
                modifier = Modifier.weight(1f),
                testTag = "btn_kviewer_popular"
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Search comics / manga in selected K-Viewer provider...", color = TvTextMuted) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TvTextSecondary) },
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TvSurfaceHighlight,
                unfocusedContainerColor = TvSurface,
                focusedBorderColor = TvAmberPrimary,
                unfocusedBorderColor = TvBorderSubtle,
                focusedTextColor = TvTextPrimary,
                unfocusedTextColor = TvTextPrimary
              ),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.weight(1f).testTag("kviewer_search_input")
            )
            TvButton(
              text = "Search",
              onClick = { selectedProvider?.let { viewModel.browseKViewerProvider(it, searchQuery) } },
              testTag = "btn_kviewer_search"
            )
            TvSecondaryButton(
              text = "Popular",
              onClick = {
                searchQuery = ""
                selectedProvider?.let { viewModel.browseKViewerProvider(it, "") }
              },
              testTag = "btn_kviewer_popular"
            )
          }
        }
      }

      if (kViewerError != null) {
        item {
          Text(kViewerError ?: "", color = Color(0xFFFCA5A5), fontSize = 12.sp)
        }
      }

      if (isLoading) {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = TvAmberGlow)
          }
        }
      } else if (chapters.isNotEmpty() && selectedProvider != null) {
        val activeProv: KViewerProviderConfig = selectedProvider!!
        item {
          TvSecondaryButton(
            text = "Back to Series List",
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            onClick = { viewModel.clearKViewerChapters() },
            testTag = "btn_kviewer_back_series"
          )
        }
        items(chapters, key = { it.id }) { chapter ->
          TvFocusableCard(
            onClick = { viewModel.openKViewerChapter(activeProv, chapter) },
            modifier = Modifier.fillMaxWidth().testTag("kviewer_chapter_${chapter.id}")
          ) {
            if (isCompact) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(chapter.title, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(chapter.seriesTitle, color = TvTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvButton(
                  text = "Stream / Read",
                  icon = Icons.Default.PlayArrow,
                  onClick = { viewModel.openKViewerChapter(activeProv, chapter) },
                  modifier = Modifier.fillMaxWidth()
                )
              }
            } else {
              Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(chapter.title, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                  Text(chapter.seriesTitle, color = TvTextSecondary, fontSize = 12.sp)
                }
                TvButton(
                  text = "Stream / Read",
                  icon = Icons.Default.PlayArrow,
                  onClick = { viewModel.openKViewerChapter(activeProv, chapter) }
                )
              }
            }
          }
        }
      } else if (seriesList.isNotEmpty() && selectedProvider != null) {
        val activeProv: KViewerProviderConfig = selectedProvider!!
        items(seriesList, key = { it.id }) { series ->
          TvFocusableCard(
            onClick = { viewModel.openKViewerSeries(activeProv, series) },
            modifier = Modifier.fillMaxWidth().testTag("kviewer_series_${series.id}")
          ) {
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
              if (!series.coverUrl.isNullOrBlank()) {
                AsyncImage(
                  model = series.coverUrl,
                  contentDescription = series.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(54.dp, 74.dp).clip(RoundedCornerShape(6.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(series.title, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(series.subtitle, color = TvTextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (isCompact) {
                  Spacer(modifier = Modifier.height(8.dp))
                  TvSecondaryButton(
                    text = "Chapters",
                    onClick = { viewModel.openKViewerSeries(activeProv, series) }
                  )
                }
              }
              if (!isCompact) {
                Spacer(modifier = Modifier.width(8.dp))
                TvSecondaryButton(
                  text = "Chapters",
                  onClick = { viewModel.openKViewerSeries(activeProv, series) }
                )
              }
            }
          }
        }
      } else {
        item {
          Text(
            text = "Select a K-Viewer provider chip above or click Popular / Search to browse comics & manga.",
            color = TvTextMuted,
            fontSize = 13.sp
          )
        }
      }
    }
  }
}

@Composable
private fun StatusPill(label: String, color: Color) {
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(4.dp))
      .background(color.copy(alpha = 0.16f))
      .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
      .padding(horizontal = 6.dp, vertical = 2.dp)
  ) {
    Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
  }
}

private fun formatBytes(bytes: Long): String {
  if (bytes <= 0L) return "Archive"
  val kb = bytes / 1024.0
  val mb = kb / 1024.0
  return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1f MB", mb) else String.format(java.util.Locale.US, "%.0f KB", kb)
}
