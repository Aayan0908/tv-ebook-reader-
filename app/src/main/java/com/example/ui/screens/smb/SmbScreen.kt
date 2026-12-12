package com.example.ui.screens.smb

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.data.model.SmbFileItem
import com.example.data.model.SmbShareConfig
import com.example.data.smb.DiagnosticStatus
import com.example.data.smb.DiscoveredSmbHost
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusTraversableList
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvFormatBadge
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.TvSectionHeader
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvFocusRing
import com.example.ui.theme.TvRoseAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun SmbScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  val activeShare by viewModel.activeBrowsingShare.collectAsState()

  BackHandler {
    if (activeShare != null) {
      if (viewModel.remoteDirectoryPath.value.isNotEmpty()) {
        viewModel.browseSmbParentDirectory()
      } else {
        viewModel.clearSmbDiagnostics()
        viewModel.dismissSmbBrowser()
      }
    } else {
      viewModel.navigateBack()
    }
  }

  if (activeShare != null) {
    SmbDirectoryBrowser(viewModel = viewModel, share = activeShare!!, modifier = modifier)
  } else {
    SmbSharesOverview(viewModel = viewModel, modifier = modifier)
  }
}

@Composable
private fun SmbSharesOverview(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  val shares by viewModel.smbShares.collectAsState()
  val discoveredHosts by viewModel.discoveredSmbHosts.collectAsState()
  val isDiscovering by viewModel.isDiscoveringSmb.collectAsState()
  val generalSettings by viewModel.generalSettings.collectAsState()

  var showAddDialog by remember { mutableStateOf(false) }
  var shareToEdit by remember { mutableStateOf<SmbShareConfig?>(null) }
  var selectedDiscoveredHost by remember { mutableStateOf<DiscoveredSmbHost?>(null) }

  LaunchedEffect(Unit) {
    if (!generalSettings.isOfflineMode && discoveredHosts.isEmpty() && !isDiscovering) {
      viewModel.discoverLanSmbServers()
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .background(TvBackground)
        .testTag("smb_overview_screen"),
      contentPadding = PaddingValues(bottom = 32.dp)
    ) {
      item {
        if (isCompact) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(
                onClick = { viewModel.navigateBack() },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("smb_back_button")
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back",
                  tint = TvTextPrimary
                )
              }
              Spacer(modifier = Modifier.width(4.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "SMB Discovery & Shares",
                  color = TvTextPrimary,
                  fontSize = 19.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "Discover LAN PCs & NAS shares to import ebooks",
                  color = TvTextSecondary,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              TvSecondaryButton(
                text = if (isDiscovering) "Scanning..." else "Scan LAN",
                icon = Icons.Default.Refresh,
                onClick = { viewModel.discoverLanSmbServers() },
                modifier = Modifier.weight(1f),
                testTag = "btn_scan_lan_smb"
              )
              TvButton(
                text = "Manual Setup",
                icon = Icons.Default.Add,
                onClick = {
                  selectedDiscoveredHost = null
                  showAddDialog = true
                },
                modifier = Modifier.weight(1f),
                testTag = "btn_add_smb_share"
              )
            }
          }
        } else {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = hPad, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = { viewModel.navigateBack() },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("smb_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TvTextPrimary
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "SMB Network Discovery & Shares",
                color = TvTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Discover LAN PCs, Samba servers, and NAS shares, then authenticate to browse and import ebooks",
                color = TvTextSecondary,
                fontSize = 12.sp
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              TvSecondaryButton(
                text = if (isDiscovering) "Scanning..." else "Scan LAN",
                icon = Icons.Default.Refresh,
                onClick = { viewModel.discoverLanSmbServers() },
                testTag = "btn_scan_lan_smb"
              )

              TvButton(
                text = "Manual Setup",
                icon = Icons.Default.Add,
                onClick = {
                  selectedDiscoveredHost = null
                  showAddDialog = true
                },
                testTag = "btn_add_smb_share"
              )
            }
          }
        }
      }

    if (generalSettings.isOfflineMode) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TvAmberPrimary.copy(alpha = 0.14f))
            .border(1.dp, TvAmberGlow.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(14.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WifiOff, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Offline Mode Is Active", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Text(
                text = "Network discovery and SMB share connections are paused while Force Offline Mode is enabled in Settings.",
                color = TvTextSecondary,
                fontSize = 12.sp
              )
            }
          }
        }
      }
    }

    // Discovered LAN Devices Section
    item {
      TvSectionHeader(
        title = "Discovered Network Devices",
        subtitle = "Active SMB/CIFS servers found via mDNS (_smb._tcp) and port 445 scan",
        modifier = Modifier.padding(horizontal = hPad, vertical = 8.dp)
      )
    }

    if (isDiscovering) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(18.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
              color = TvCyanSecondary,
              modifier = Modifier.size(22.dp),
              strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text("Scanning local network for SMB servers...", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
              Text("Querying mDNS services and active LAN subnets on port 445", color = TvTextMuted, fontSize = 11.sp)
            }
          }
        }
      }
    } else if (discoveredHosts.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(if (isCompact) 14.dp else 18.dp)
        ) {
          if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "No SMB devices responded on this subnet yet",
                color = TvTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
              )
              Text(
                text = "Ensure SMB file sharing is enabled on your PC/NAS (port 445), then rescan or enter its IP address manually.",
                color = TvTextMuted,
                fontSize = 12.sp
              )
              TvSecondaryButton(
                text = "Rescan LAN",
                icon = Icons.Default.Refresh,
                onClick = { viewModel.discoverLanSmbServers() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "btn_rescan_empty_lan"
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "No SMB devices responded on this subnet yet",
                  color = TvTextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Ensure SMB file sharing is enabled on your PC/NAS (port 445), then rescan or enter its IP address manually.",
                  color = TvTextMuted,
                  fontSize = 12.sp
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              TvSecondaryButton(
                text = "Rescan LAN",
                icon = Icons.Default.Refresh,
                onClick = { viewModel.discoverLanSmbServers() },
                testTag = "btn_rescan_empty_lan"
              )
            }
          }
        }
      }
    } else {
      val chunkColumns = if (isCompact) 1 else 2
      items(discoveredHosts.chunked(chunkColumns)) { rowHosts ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 5.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          rowHosts.forEach { host ->
            DiscoveredHostCard(
              host = host,
              onConnectClick = {
                selectedDiscoveredHost = host
                showAddDialog = true
              },
              modifier = Modifier.weight(1f)
            )
          }
          if (!isCompact && rowHosts.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }

    // Helpful Tip Banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = 10.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(TvCyanSecondary.copy(alpha = 0.08f))
          .border(1.dp, TvCyanSecondary.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
          .padding(14.dp)
      ) {
        Row(verticalAlignment = Alignment.Top) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = TvCyanSecondary,
            modifier = Modifier.size(20.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = "Connecting to Windows, macOS, or Linux Samba",
              color = TvCyanSecondary,
              fontWeight = FontWeight.Bold,
              fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "Click any discovered device above to enter the Share Name (e.g. sambashare or ebooks) and account credentials, then immediately list ebooks ready to import.",
              color = TvTextSecondary,
              fontSize = 11.sp,
              lineHeight = 16.sp
            )
          }
        }
      }
    }

    item {
      TvSectionHeader(
        title = "Saved SMB Shares",
        subtitle = "Reconnect to previously configured shares or update credentials",
        modifier = Modifier.padding(horizontal = hPad, vertical = 10.dp)
      )
    }

    if (shares.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(hPad),
          contentAlignment = Alignment.Center
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No saved SMB shares yet", color = TvTextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            TvButton(
              text = "Configure Manual Share",
              onClick = {
                selectedDiscoveredHost = null
                showAddDialog = true
              },
              testTag = "btn_empty_add_share"
            )
          }
        }
      }
    } else {
      items(shares, key = { it.id }) { share ->
        SmbShareCard(
          share = share,
          isCompact = isCompact,
          hPad = hPad,
          onBrowse = { viewModel.openSmbShareBrowser(share) },
          onEdit = { shareToEdit = share },
          onDelete = { viewModel.deleteSmbShare(share.id) }
        )
      }
    }
  }
  }

  // Credentials & Connect Dialog
  if (showAddDialog || shareToEdit != null) {
    val prefillConfig = shareToEdit ?: SmbShareConfig(
      id = "",
      name = selectedDiscoveredHost?.hostName?.takeIf { it.isNotBlank() && it != selectedDiscoveredHost?.ipAddress }
        ?: selectedDiscoveredHost?.let { "SMB (${it.ipAddress})" }
        ?: "",
      host = selectedDiscoveredHost?.ipAddress.orEmpty(),
      port = selectedDiscoveredHost?.port ?: 445
    )

    SmbShareConfigDialog(
      initialConfig = prefillConfig,
      viewModel = viewModel,
      onDismiss = {
        showAddDialog = false
        shareToEdit = null
        selectedDiscoveredHost = null
        viewModel.clearSmbDiagnostics()
      },
      onSaveOnly = { config ->
        viewModel.saveSmbShare(config)
        showAddDialog = false
        shareToEdit = null
        selectedDiscoveredHost = null
        viewModel.clearSmbDiagnostics()
      },
      onConnectedSuccess = {
        showAddDialog = false
        shareToEdit = null
        selectedDiscoveredHost = null
      }
    )
  }
}

@Composable
private fun DiscoveredHostCard(
  host: DiscoveredSmbHost,
  onConnectClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  TvFocusableCard(
    onClick = onConnectClick,
    modifier = modifier
      .defaultMinSize(minHeight = 84.dp)
      .testTag("discovered_host_${host.ipAddress.replace(".", "_")}"),
    shape = RoundedCornerShape(12.dp)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(TvCyanSecondary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Devices,
          contentDescription = null,
          tint = TvCyanSecondary,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = host.displayName.ifBlank { host.ipAddress },
          color = TvTextPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 14.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${host.ipAddress}:${host.port}",
          color = TvAmberGlow,
          fontSize = 12.sp,
          fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(4.dp))
              .background(TvEmeraldAccent.copy(alpha = 0.16f))
              .padding(horizontal = 6.dp, vertical = 2.dp)
          ) {
            Text(
              text = host.discoverySource,
              color = TvEmeraldAccent,
              fontSize = 10.sp,
              fontWeight = FontWeight.SemiBold
            )
          }
          if (host.latencyMs > 0) {
            Text(
              text = "${host.latencyMs} ms",
              color = TvTextMuted,
              fontSize = 10.sp
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(8.dp))

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(TvAmberPrimary.copy(alpha = 0.2f))
          .padding(horizontal = 10.dp, vertical = 6.dp)
      ) {
        Text(
          text = "Connect",
          color = TvAmberGlow,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }
  }
}

@Composable
private fun SmbShareCard(
  share: SmbShareConfig,
  isCompact: Boolean = false,
  hPad: Dp = 24.dp,
  onBrowse: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit
) {
  TvFocusableCard(
    onClick = onBrowse,
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = hPad, vertical = 8.dp)
      .testTag("smb_card_${share.id}"),
    shape = RoundedCornerShape(12.dp)
  ) {
    if (isCompact) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(if (share.isVerified) TvEmeraldAccent.copy(alpha = 0.15f) else TvAmberPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Cloud,
              contentDescription = null,
              tint = if (share.isVerified) TvEmeraldAccent else TvAmberGlow,
              modifier = Modifier.size(22.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = share.name,
                color = TvTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
              )
              if (share.isVerified) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(TvEmeraldAccent.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text("VERIFIED", color = TvEmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
            Text(
              text = "smb://${share.host}:${share.port}/${share.shareName}",
              color = TvTextSecondary,
              fontSize = 12.sp,
              fontFamily = FontFamily.Monospace,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = if (share.username.isNotBlank()) "User: ${share.username}" else "Guest / Anonymous access",
              color = TvTextMuted,
              fontSize = 11.sp
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_delete_smb_${share.id}")
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete share", tint = TvRoseAccent)
          }
          TvSecondaryButton(
            text = "Credentials",
            onClick = onEdit,
            modifier = Modifier.weight(1f),
            testTag = "btn_edit_smb_${share.id}"
          )
          TvButton(
            text = "Connect",
            icon = Icons.Default.Folder,
            onClick = onBrowse,
            modifier = Modifier.weight(1f),
            testTag = "btn_browse_smb_${share.id}"
          )
        }
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (share.isVerified) TvEmeraldAccent.copy(alpha = 0.15f) else TvAmberPrimary.copy(alpha = 0.15f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Cloud,
            contentDescription = null,
            tint = if (share.isVerified) TvEmeraldAccent else TvAmberGlow,
            modifier = Modifier.size(26.dp)
          )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = share.name,
              color = TvTextPrimary,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            if (share.isVerified) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(TvEmeraldAccent.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text("VERIFIED", color = TvEmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = "smb://${share.host}:${share.port}/${share.shareName}",
            color = TvTextSecondary,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace
          )

          Text(
            text = if (share.username.isNotBlank()) "Credentials: ${share.username} • Domain: ${share.domain.ifBlank { "WORKGROUP" }}" else "Guest / Anonymous access",
            color = TvTextMuted,
            fontSize = 11.sp
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_delete_smb_${share.id}")
          ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete share", tint = TvRoseAccent)
          }
          TvSecondaryButton(
            text = "Credentials",
            onClick = onEdit,
            testTag = "btn_edit_smb_${share.id}"
          )
          TvButton(
            text = "Connect",
            icon = Icons.Default.Folder,
            onClick = onBrowse,
            testTag = "btn_browse_smb_${share.id}"
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmbShareConfigDialog(
  initialConfig: SmbShareConfig,
  viewModel: AppViewModel,
  onDismiss: () -> Unit,
  onSaveOnly: (SmbShareConfig) -> Unit,
  onConnectedSuccess: () -> Unit
) {
  var name by remember(initialConfig) { mutableStateOf(initialConfig.name) }
  var host by remember(initialConfig) { mutableStateOf(initialConfig.host) }
  var shareName by remember(initialConfig) { mutableStateOf(initialConfig.shareName) }
  var port by remember(initialConfig) { mutableStateOf(initialConfig.port.toString()) }
  var useGuestAuth by remember(initialConfig) { mutableStateOf(initialConfig.username.isBlank() && initialConfig.password.isBlank()) }
  var username by remember(initialConfig) { mutableStateOf(initialConfig.username) }
  var password by remember(initialConfig) { mutableStateOf(initialConfig.password) }
  var domain by remember(initialConfig) { mutableStateOf(initialConfig.domain) }
  var showPassword by remember { mutableStateOf(false) }

  val isTesting by viewModel.isTestingSmb.collectAsState()
  val diagnosticReport by viewModel.smbDiagnosticReport.collectAsState()

  val hasPathWarning = shareName.contains("/") || shareName.contains("\\")
  val hasPortInHostWarning = host.contains(":")

  fun onFieldEdited() {
    if (diagnosticReport != null) {
      viewModel.clearSmbDiagnostics()
    }
  }

  val builtConfig = SmbShareConfig(
    id = initialConfig.id,
    name = name.ifBlank { if (host.isNotBlank()) "SMB ($host)" else "SMB Share" },
    host = host.trim(),
    shareName = shareName.trim(),
    port = port.toIntOrNull() ?: 445,
    username = if (useGuestAuth) "" else username.trim(),
    password = if (useGuestAuth) "" else password,
    domain = if (useGuestAuth) "" else domain.trim()
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Lock, contentDescription = null, tint = TvAmberGlow)
        Spacer(modifier = Modifier.width(10.dp))
        Column {
          Text(
            text = if (initialConfig.id.isNotBlank()) "SMB Credentials & Share" else "Connect to SMB Server",
            color = TvTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          if (host.isNotBlank()) {
            Text(
              text = "Target host: $host",
              color = TvCyanSecondary,
              fontSize = 12.sp,
              fontFamily = FontFamily.Monospace
            )
          }
        }
      }
    },
    text = {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        item {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it; onFieldEdited() },
            label = { Text("Display Name (e.g. Home NAS)", color = TvTextSecondary) },
            singleLine = true,
            colors = smbFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("smb_field_name")
          )
        }

        item {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = host,
              onValueChange = { host = it; onFieldEdited() },
              label = { Text("Host / IP", color = TvTextSecondary) },
              isError = hasPortInHostWarning,
              singleLine = true,
              colors = smbFieldColors(),
              modifier = Modifier.weight(2f).testTag("smb_field_host")
            )
            OutlinedTextField(
              value = port,
              onValueChange = { port = it; onFieldEdited() },
              label = { Text("Port", color = TvTextSecondary) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = smbFieldColors(),
              modifier = Modifier.weight(1f).testTag("smb_field_port")
            )
          }
          if (hasPortInHostWarning) {
            Text("Put port number in Port field, not Host.", color = TvRoseAccent, fontSize = 11.sp)
          }
        }

        item {
          OutlinedTextField(
            value = shareName,
            onValueChange = { shareName = it; onFieldEdited() },
            label = { Text("Share Name (e.g. ebooks)", color = TvTextSecondary) },
            supportingText = {
              if (hasPathWarning) {
                Text("Enter only the share name from [brackets], not a slash path.", color = TvRoseAccent)
              } else {
                Text("Select a preset or type your shared folder name", color = TvTextMuted)
              }
            },
            isError = hasPathWarning,
            singleLine = true,
            colors = smbFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("smb_field_share")
          )

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            listOf("sambashare", "ebooks", "books", "media", "public", "shared").forEach { preset ->
              FilterChip(
                selected = shareName.equals(preset, ignoreCase = true),
                onClick = { shareName = preset; onFieldEdited() },
                label = { Text(preset, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TvAmberPrimary,
                  selectedLabelColor = TvBackground,
                  containerColor = TvSurfaceHighlight,
                  labelColor = TvTextSecondary
                )
              )
            }
          }
        }

        item {
          Text("Authentication Mode", color = TvTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Spacer(modifier = Modifier.height(4.dp))
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            FilterChip(
              selected = !useGuestAuth,
              onClick = { useGuestAuth = false; onFieldEdited() },
              leadingIcon = {
                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Username & Password", fontSize = 12.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TvCyanSecondary,
                selectedLabelColor = TvBackground,
                containerColor = TvSurfaceHighlight,
                labelColor = TvTextSecondary
              ),
              modifier = Modifier.testTag("smb_auth_mode_credentials")
            )
            FilterChip(
              selected = useGuestAuth,
              onClick = { useGuestAuth = true; onFieldEdited() },
              leadingIcon = {
                Icon(Icons.Default.PersonOutline, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Guest", fontSize = 12.sp) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = TvAmberPrimary,
                selectedLabelColor = TvBackground,
                containerColor = TvSurfaceHighlight,
                labelColor = TvTextSecondary
              ),
              modifier = Modifier.testTag("smb_auth_mode_guest")
            )
          }
        }

        if (!useGuestAuth) {
          item {
            OutlinedTextField(
              value = username,
              onValueChange = { username = it; onFieldEdited() },
              label = { Text("Username", color = TvTextSecondary) },
              singleLine = true,
              colors = smbFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("smb_field_username")
            )
          }

          item {
            OutlinedTextField(
              value = password,
              onValueChange = { password = it; onFieldEdited() },
              label = { Text("Password", color = TvTextSecondary) },
              visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                  Icon(
                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showPassword) "Hide password" else "Show password",
                    tint = TvTextSecondary
                  )
                }
              },
              singleLine = true,
              colors = smbFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("smb_field_password")
            )
          }

          item {
            OutlinedTextField(
              value = domain,
              onValueChange = { domain = it; onFieldEdited() },
              label = { Text("Domain / Workgroup (optional)", color = TvTextSecondary) },
              placeholder = { Text("WORKGROUP", color = TvTextMuted) },
              singleLine = true,
              colors = smbFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("smb_field_domain")
            )
          }
        }

        if (isTesting) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
              contentAlignment = Alignment.Center
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                  color = TvAmberGlow,
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Authenticating SMB credentials & opening share...", color = TvTextSecondary, fontSize = 12.sp)
              }
            }
          }
        } else if (diagnosticReport != null) {
          val report = diagnosticReport!!
          item {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (report.isOverallSuccess) TvEmeraldAccent.copy(alpha = 0.12f) else TvRoseAccent.copy(alpha = 0.12f))
                .border(1.dp, if (report.isOverallSuccess) TvEmeraldAccent else TvRoseAccent, RoundedCornerShape(8.dp))
                .padding(12.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = if (report.isOverallSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                  contentDescription = null,
                  tint = if (report.isOverallSuccess) TvEmeraldAccent else TvRoseAccent,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = report.summaryMessage,
                  color = TvTextPrimary,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
              }

              Spacer(modifier = Modifier.height(8.dp))

              report.steps.forEach { step ->
                Row(
                  modifier = Modifier.padding(vertical = 3.dp),
                  verticalAlignment = Alignment.Top
                ) {
                  val icon = when (step.status) {
                    DiagnosticStatus.SUCCESS -> Icons.Default.CheckCircle
                    DiagnosticStatus.WARNING -> Icons.Default.Warning
                    DiagnosticStatus.FAILED -> Icons.Default.Error
                    DiagnosticStatus.SKIPPED -> Icons.Default.Info
                  }
                  val tint = when (step.status) {
                    DiagnosticStatus.SUCCESS -> TvEmeraldAccent
                    DiagnosticStatus.WARNING -> TvAmberGlow
                    DiagnosticStatus.FAILED -> TvRoseAccent
                    DiagnosticStatus.SKIPPED -> TvTextMuted
                  }
                  Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp).padding(top = 2.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Column {
                    Text(text = step.stepName, color = TvTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                    Text(text = step.summary, color = TvTextSecondary, fontSize = 11.sp)
                    if (step.suggestedAction != null) {
                      Text(text = step.suggestedAction, color = TvAmberGlow, fontSize = 11.sp)
                    }
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        TvButton(
          text = if (isTesting) "Connecting..." else "Connect & List Ebooks",
          icon = Icons.Default.Folder,
          onClick = {
            if (!isTesting) {
              viewModel.connectAndBrowseSmbShare(builtConfig, onConnected = onConnectedSuccess)
            }
          },
          modifier = Modifier.fillMaxWidth(),
          testTag = "btn_connect_list_smb_ebooks"
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          TvSecondaryButton(
            text = "Test",
            onClick = { if (!isTesting) viewModel.testSmbConnection(builtConfig) },
            testTag = "btn_test_smb_connection"
          )
          TvSecondaryButton(
            text = "Save Only",
            onClick = { onSaveOnly(builtConfig) },
            testTag = "btn_save_smb_share"
          )
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
          ) {
            Text("Cancel", color = TvTextSecondary)
          }
        }
      }
    }
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmbDirectoryBrowser(
  viewModel: AppViewModel,
  share: SmbShareConfig,
  modifier: Modifier = Modifier
) {
  val files by viewModel.remoteFiles.collectAsState()
  val isLoading by viewModel.isLoadingRemoteFiles.collectAsState()
  val currentPath by viewModel.remoteDirectoryPath.collectAsState()
  val downloadProgress by viewModel.downloadProgress.collectAsState()
  val connectionError by viewModel.smbConnectionError.collectAsState()
  val libraryBooks by viewModel.books.collectAsState()

  var selectedFormatFilter by remember { mutableStateOf<BookFormat?>(null) }
  var showEditCredentialsDialog by remember { mutableStateOf(false) }

  val filteredFiles = remember(files, selectedFormatFilter) {
    if (selectedFormatFilter == null) {
      files
    } else {
      files.filter { it.isDirectory || it.format == selectedFormatFilter }
    }
  }
  val downloadableCount = remember(filteredFiles) { filteredFiles.count { !it.isDirectory } }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("smb_browser_screen")
  ) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Bar
      if (isCompact) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            IconButton(
              onClick = {
                if (currentPath.isNotEmpty()) {
                  viewModel.browseSmbParentDirectory()
                } else {
                  viewModel.dismissSmbBrowser()
                }
              },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("smb_browser_back_button")
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = TvTextPrimary
              )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = share.name,
                color = TvTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "smb://${share.host}/${share.shareName}${if (currentPath.isNotEmpty()) "/$currentPath" else ""}",
                color = TvTextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (downloadableCount > 0) {
              TvButton(
                text = "Import All ($downloadableCount)",
                icon = Icons.Default.Download,
                onClick = { viewModel.importAllEbooksInCurrentSmbFolder() },
                modifier = Modifier.weight(1f),
                testTag = "btn_import_all_smb_ebooks"
              )
            } else {
              Spacer(modifier = Modifier.weight(1f))
            }
            IconButton(
              onClick = { showEditCredentialsDialog = true },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_edit_smb_credentials")
            ) {
              Icon(Icons.Default.Edit, contentDescription = "Edit credentials", tint = TvAmberGlow)
            }
            IconButton(
              onClick = { viewModel.openSmbShareBrowser(share) },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_refresh_smb_browser")
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TvTextSecondary)
            }
          }
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = {
              if (currentPath.isNotEmpty()) {
                viewModel.browseSmbParentDirectory()
              } else {
                viewModel.dismissSmbBrowser()
              }
            },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("smb_browser_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
              tint = TvTextPrimary
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = share.name,
              color = TvTextPrimary,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "smb://${share.host}/${share.shareName}${if (currentPath.isNotEmpty()) "/$currentPath" else ""}",
              color = TvTextSecondary,
              fontSize = 12.sp,
              fontFamily = FontFamily.Monospace,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (downloadableCount > 0) {
              TvButton(
                text = "Import All ($downloadableCount)",
                icon = Icons.Default.Download,
                onClick = { viewModel.importAllEbooksInCurrentSmbFolder() },
                testTag = "btn_import_all_smb_ebooks"
              )
            }
            IconButton(
              onClick = { showEditCredentialsDialog = true },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_edit_smb_credentials")
            ) {
              Icon(Icons.Default.Edit, contentDescription = "Edit credentials", tint = TvAmberGlow)
            }
            IconButton(
              onClick = { viewModel.openSmbShareBrowser(share) },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("btn_refresh_smb_browser")
            ) {
              Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TvTextSecondary)
            }
          }
        }
      }

      // Format Filters
      FlowRow(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        FilterChip(
          selected = selectedFormatFilter == null,
          onClick = { selectedFormatFilter = null },
          label = { Text("All (${files.count { !it.isDirectory }})", fontSize = 12.sp) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = TvAmberPrimary,
            selectedLabelColor = TvBackground,
            containerColor = TvSurfaceHighlight,
            labelColor = TvTextSecondary
          )
        )
        listOf(BookFormat.EPUB, BookFormat.PDF, BookFormat.CBZ, BookFormat.FB2, BookFormat.TXT).forEach { fmt ->
          FilterChip(
            selected = selectedFormatFilter == fmt,
            onClick = { selectedFormatFilter = if (selectedFormatFilter == fmt) null else fmt },
            label = { Text(fmt.extension.uppercase(), fontSize = 12.sp) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = TvCyanSecondary,
              selectedLabelColor = TvBackground,
              containerColor = TvSurfaceHighlight,
              labelColor = TvTextSecondary
            )
          )
        }
      }

      // Connection / Credential Error Banner
      if (connectionError != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TvRoseAccent.copy(alpha = 0.14f))
            .border(1.dp, TvRoseAccent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(14.dp)
        ) {
          if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Error, contentDescription = null, tint = TvRoseAccent)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text("Unable to access SMB share", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                  Text(connectionError ?: "", color = TvTextSecondary, fontSize = 12.sp)
                }
              }
              TvSecondaryButton(
                text = "Edit Credentials",
                onClick = { showEditCredentialsDialog = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "btn_error_edit_credentials"
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Error, contentDescription = null, tint = TvRoseAccent)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text("Unable to access SMB share", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                  Text(connectionError ?: "", color = TvTextSecondary, fontSize = 12.sp)
                }
              }
              Spacer(modifier = Modifier.width(10.dp))
              TvSecondaryButton(
                text = "Edit Credentials",
                onClick = { showEditCredentialsDialog = true },
                testTag = "btn_error_edit_credentials"
              )
            }
          }
        }
      }

      // Download Progress Indicator
      if (downloadProgress != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurfaceHighlight)
            .padding(12.dp)
        ) {
          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("Importing ebook from SMB share...", color = TvAmberGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
              Text("${(downloadProgress!! * 100).toInt()}%", color = TvAmberGlow, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { downloadProgress!! },
              modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
              color = TvAmberGlow,
              trackColor = TvSurface
            )
          }
        }
      }

      // Up one directory button
      if (currentPath.isNotEmpty()) {
        TvFocusableCard(
          onClick = { viewModel.browseSmbParentDirectory() },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 4.dp),
          shape = RoundedCornerShape(8.dp)
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = TvCyanSecondary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(".. [Parent Directory]", color = TvTextPrimary, fontSize = 14.sp)
          }
        }
      }

      if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = TvAmberGlow)
        }
      } else if (filteredFiles.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Folder, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("No matching ebooks or folders found in this directory", color = TvTextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Supported formats: EPUB, PDF, CBZ, FB2, TXT, MD", color = TvTextMuted, fontSize = 12.sp)
          }
        }
      } else {
        TvFocusTraversableList(
          items = filteredFiles,
          onItemSelected = { item ->
            if (item.isDirectory) {
              viewModel.browseSmbSubdirectory(item.path)
            } else {
              viewModel.importSmbFile(item, openAfterImport = true)
            }
          },
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = hPad, vertical = 8.dp)
        ) { item, _, isFocused, _ ->
          val isInLibrary = !item.isDirectory && isItemInLibrary(item, libraryBooks)
          SmbFileRow(
            item = item,
            isInLibrary = isInLibrary,
            externalFocused = isFocused,
            isCompact = isCompact,
            onPrimaryClick = {
              if (item.isDirectory) {
                viewModel.browseSmbSubdirectory(item.path)
              } else {
                viewModel.importSmbFile(item, openAfterImport = true)
              }
            },
            onImportClick = {
              viewModel.importSmbFile(item, openAfterImport = false)
            }
          )
        }
      }
    }
  }

  if (showEditCredentialsDialog) {
    SmbShareConfigDialog(
      initialConfig = share,
      viewModel = viewModel,
      onDismiss = {
        showEditCredentialsDialog = false
        viewModel.clearSmbDiagnostics()
      },
      onSaveOnly = { updated ->
        viewModel.saveSmbShare(updated)
        showEditCredentialsDialog = false
        viewModel.openSmbShareBrowser(updated)
      },
      onConnectedSuccess = {
        showEditCredentialsDialog = false
      }
    )
  }
}

private fun isItemInLibrary(item: SmbFileItem, libraryBooks: List<Book>): Boolean {
  val candidateTitle = item.name.substringBeforeLast('.').replace('_', ' ').replace('-', ' ')
  return libraryBooks.any { book ->
    book.sourceDetails.contains(item.path) || book.title.equals(candidateTitle, ignoreCase = true)
  }
}

@Composable
private fun SmbFileRow(
  item: SmbFileItem,
  isInLibrary: Boolean,
  externalFocused: Boolean = false,
  isCompact: Boolean = false,
  onPrimaryClick: () -> Unit,
  onImportClick: () -> Unit
) {
  TvFocusableCard(
    onClick = onPrimaryClick,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("smb_file_${item.name}"),
    shape = RoundedCornerShape(8.dp)
  ) { internalFocused ->
    val isFocused = internalFocused || externalFocused
    if (isCompact && !item.isDirectory) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Download,
            contentDescription = null,
            tint = if (isFocused) TvAmberGlow else TvCyanSecondary,
            modifier = Modifier.size(22.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = item.name,
                color = TvTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
              )
              if (isInLibrary) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(TvEmeraldAccent.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                  Text("In Library", color = TvEmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
            val sizeLabel = if (item.size >= 1024L * 1024L) {
              String.format(java.util.Locale.US, "%.2f MB", item.size / (1024.0 * 1024.0))
            } else {
              String.format(java.util.Locale.US, "%.0f KB", (item.size / 1024.0).coerceAtLeast(1.0))
            }
            Text(
              text = "$sizeLabel • Tap to import & read",
              color = TvTextMuted,
              fontSize = 11.sp
            )
          }
          if (item.format != null) {
            Spacer(modifier = Modifier.width(6.dp))
            TvFormatBadge(format = item.format)
          }
        }
        TvSecondaryButton(
          text = if (isInLibrary) "Re-Import to Library" else "Import to Library",
          icon = Icons.Default.Download,
          onClick = onImportClick,
          modifier = Modifier.fillMaxWidth(),
          testTag = "btn_import_smb_${item.name}"
        )
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.Download,
          contentDescription = null,
          tint = if (item.isDirectory) TvAmberGlow else if (isFocused) TvAmberGlow else TvCyanSecondary,
          modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = item.name,
              color = TvTextPrimary,
              fontSize = 14.sp,
              fontWeight = if (item.isDirectory) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            if (isInLibrary) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(TvEmeraldAccent.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text("In Library", color = TvEmeraldAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          if (!item.isDirectory) {
            val sizeLabel = if (item.size >= 1024L * 1024L) {
              String.format(java.util.Locale.US, "%.2f MB", item.size / (1024.0 * 1024.0))
            } else {
              String.format(java.util.Locale.US, "%.0f KB", (item.size / 1024.0).coerceAtLeast(1.0))
            }
            Text(
              text = "$sizeLabel • Click / OK to import & read",
              color = TvTextMuted,
              fontSize = 11.sp
            )
          }
        }

        if (item.format != null) {
          Spacer(modifier = Modifier.width(8.dp))
          TvFormatBadge(format = item.format)
        }

        if (!item.isDirectory) {
          Spacer(modifier = Modifier.width(10.dp))
          TvSecondaryButton(
            text = if (isInLibrary) "Re-Import" else "Import",
            icon = Icons.Default.Download,
            onClick = onImportClick,
            testTag = "btn_import_smb_${item.name}"
          )
        } else {
          Spacer(modifier = Modifier.width(8.dp))
          Text("Folder", color = TvTextMuted, fontSize = 12.sp)
        }
      }
    }
  }
}

@Composable
private fun smbFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = TvSurfaceHighlight,
  unfocusedContainerColor = TvSurfaceVariant,
  focusedBorderColor = TvFocusRing,
  unfocusedBorderColor = TvBorderSubtle,
  focusedTextColor = TvTextPrimary,
  unfocusedTextColor = TvTextPrimary,
  cursorColor = TvAmberGlow
)
