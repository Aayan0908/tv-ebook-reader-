package com.example.ui.screens.kodi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.KodiServerConfig
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.rememberWindowSize
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvCyanSecondary
import com.example.ui.theme.TvEmeraldAccent
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun KodiScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  val activeServer by viewModel.activeKodiServer.collectAsState()
  val kodiPath by viewModel.kodiDirectoryPath.collectAsState()
  val kViewerChapters by viewModel.kViewerChapters.collectAsState()
  val generalSettings by viewModel.generalSettings.collectAsState()
  val downloadProgress by viewModel.downloadProgress.collectAsState()
  val discoveredHosts by viewModel.discoveredKodiHosts.collectAsState()
  val isDiscovering by viewModel.isDiscoveringKodi.collectAsState()

  var selectedTab by remember { mutableIntStateOf(0) }
  var showServerDialog by remember { mutableStateOf(false) }
  var editingServer by remember { mutableStateOf<KodiServerConfig?>(null) }
  var showImportKViewerDialog by remember { mutableStateOf(false) }

  BackHandler {
    when {
      selectedTab == 2 && kViewerChapters.isNotEmpty() -> viewModel.clearKViewerChapters()
      selectedTab == 0 && activeServer != null && kodiPath.isNotBlank() -> viewModel.browseKodiParentDirectory()
      else -> viewModel.navigateBack()
    }
  }

  LaunchedEffect(Unit) {
    if (!generalSettings.isOfflineMode && discoveredHosts.isEmpty() && !isDiscovering) {
      viewModel.discoverKodiServers()
    }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("kodi_screen")
  ) {
    val windowSize = rememberWindowSize()
    val isCompact = windowSize == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Header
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
              onClick = { viewModel.navigateBack() },
              modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .testTag("kodi_back_button")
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
                text = "Kodi, KodicsMAX & K-Viewer",
                color = TvTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = activeServer?.let {
                  "Connected: ${it.name} (${it.host}:${it.port})"
                } ?: "Kodi RPC, KodicsMAX & K-Viewer",
                color = if (activeServer != null) TvEmeraldAccent else TvTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          TvButton(
            text = "Add Kodi Host",
            icon = Icons.Default.Add,
            onClick = {
              editingServer = null
              showServerDialog = true
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "btn_kodi_add_host"
          )
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.navigateBack() },
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("kodi_back_button")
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
              text = "Kodi, KodicsMAX & K-Viewer",
              color = TvTextPrimary,
              fontSize = 21.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = activeServer?.let {
                "Connected to ${it.name} (${it.host}:${it.port}) • ${it.kodiVersion}"
              } ?: "Kodi JSON-RPC v6, KodicsMAX Comic Engine & K-Viewer Providers",
              color = if (activeServer != null) TvEmeraldAccent else TvTextSecondary,
              fontSize = 12.sp
            )
          }

          TvButton(
            text = "Add Kodi Host",
            icon = Icons.Default.Add,
            onClick = {
              editingServer = null
              showServerDialog = true
            },
            testTag = "btn_kodi_add_host"
          )
        }
      }

      if (generalSettings.isOfflineMode) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TvAmberGlow.copy(alpha = 0.12f))
            .border(1.dp, TvAmberPrimary.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(Icons.Default.WifiOff, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Offline Mode active — Kodi LAN RPC & K-Viewer streaming are paused. Local CBZ/EPUB comics still open natively.",
            color = TvAmberGlow,
            fontSize = 11.sp
          )
        }
      }

      if (downloadProgress != null) {
        LinearProgressIndicator(
          progress = { downloadProgress ?: 0f },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 4.dp)
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp)),
          color = TvCyanSecondary,
          trackColor = TvSurfaceHighlight
        )
      }

      // 3 Mode Tabs
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = hPad, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        val tabs = listOf(
          Triple(0, "Kodi Hosts & VFS", Icons.Default.Tv),
          Triple(1, "KodicsMAX", Icons.Default.CollectionsBookmark),
          Triple(2, "K-Viewer", Icons.Default.Public)
        )
        tabs.forEach { (idx, label, icon) ->
          val selected = selectedTab == idx
          FilterChip(
            selected = selected,
            onClick = { selectedTab = idx },
            leadingIcon = {
              Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
              )
            },
            label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = TvAmberPrimary,
              selectedLabelColor = TvBackground,
              selectedLeadingIconColor = TvBackground,
              containerColor = TvSurface,
              labelColor = TvTextSecondary,
              iconColor = TvCyanSecondary
            ),
            border = FilterChipDefaults.filterChipBorder(
              borderColor = TvBorderSubtle,
              selectedBorderColor = TvAmberPrimary,
              enabled = true,
              selected = selected
            ),
            modifier = Modifier
              .defaultMinSize(minHeight = 48.dp)
              .testTag("kodi_tab_$idx")
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) {
        when (selectedTab) {
          0 -> KodiHostsAndVfsPanel(
            viewModel = viewModel,
            onAddOrEditServer = { server ->
              editingServer = server
              showServerDialog = true
            }
          )
          1 -> KodicsMaxPanel(viewModel = viewModel)
          2 -> KViewerPanel(
            viewModel = viewModel,
            onOpenImportDialog = { showImportKViewerDialog = true }
          )
        }
      }
    }
  }

  if (showServerDialog) {
    KodiServerEditDialog(
      initial = editingServer,
      onDismiss = { showServerDialog = false },
      onSaveAndConnect = { cfg ->
        showServerDialog = false
        viewModel.connectAndInspectKodiServer(cfg)
      },
      onSaveOnly = { cfg ->
        showServerDialog = false
        viewModel.saveKodiServer(cfg)
      }
    )
  }

  if (showImportKViewerDialog) {
    KViewerImportDialog(
      onDismiss = { showImportKViewerDialog = false },
      onImportJson = { rawJson ->
        showImportKViewerDialog = false
        viewModel.importKViewerProvidersFromJson(rawJson)
      },
      onImportUrl = { url ->
        showImportKViewerDialog = false
        viewModel.importKViewerProvidersFromUrl(url)
      }
    )
  }
}

@Composable
private fun KodiServerEditDialog(
  initial: KodiServerConfig?,
  onDismiss: () -> Unit,
  onSaveAndConnect: (KodiServerConfig) -> Unit,
  onSaveOnly: (KodiServerConfig) -> Unit
) {
  var name by remember { mutableStateOf(initial?.name ?: "Living Room Kodi") }
  var host by remember { mutableStateOf(initial?.host ?: "192.168.0.100") }
  var portText by remember { mutableStateOf((initial?.port ?: 8080).toString()) }
  var username by remember { mutableStateOf(initial?.username ?: "kodi") }
  var password by remember { mutableStateOf(initial?.password ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (initial != null) "Edit Kodi Server" else "Add Kodi JSON-RPC Host",
          color = TvTextPrimary,
          fontWeight = FontWeight.Bold
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Default.Close, contentDescription = "Close dialog", tint = TvTextMuted)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Enable Settings -> Services -> Control -> 'Allow remote control via HTTP' in Kodi.",
          color = TvTextSecondary,
          fontSize = 12.sp
        )
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Display Name") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary,
            focusedBorderColor = TvAmberGlow,
            unfocusedBorderColor = TvBorderSubtle
          ),
          modifier = Modifier.fillMaxWidth().testTag("kodi_input_name")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("IP / Hostname") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary,
              focusedBorderColor = TvAmberGlow,
              unfocusedBorderColor = TvBorderSubtle
            ),
            modifier = Modifier.weight(2f).testTag("kodi_input_host")
          )
          OutlinedTextField(
            value = portText,
            onValueChange = { portText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary,
              focusedBorderColor = TvAmberGlow,
              unfocusedBorderColor = TvBorderSubtle
            ),
            modifier = Modifier.weight(1f).testTag("kodi_input_port")
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text("Username") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary,
              focusedBorderColor = TvAmberGlow,
              unfocusedBorderColor = TvBorderSubtle
            ),
            modifier = Modifier.weight(1f).testTag("kodi_input_username")
          )
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary,
              focusedBorderColor = TvAmberGlow,
              unfocusedBorderColor = TvBorderSubtle
            ),
            modifier = Modifier.weight(1f).testTag("kodi_input_password")
          )
        }
      }
    },
    confirmButton = {
      TvButton(
        text = "Save & Connect",
        onClick = {
          val cfg = (initial ?: KodiServerConfig()).copy(
            name = name.ifBlank { "Kodi Server" },
            host = host.trim(),
            port = portText.toIntOrNull() ?: 8080,
            username = username.trim(),
            password = password
          )
          onSaveAndConnect(cfg)
        },
        testTag = "btn_kodi_save_connect"
      )
    },
    dismissButton = {
      Row {
        TextButton(onClick = {
          val cfg = (initial ?: KodiServerConfig()).copy(
            name = name.ifBlank { "Kodi Server" },
            host = host.trim(),
            port = portText.toIntOrNull() ?: 8080,
            username = username.trim(),
            password = password
          )
          onSaveOnly(cfg)
        }) {
          Text("Save", color = TvCyanSecondary)
        }
        TextButton(onClick = onDismiss) {
          Text("Cancel", color = TvTextSecondary)
        }
      }
    }
  )
}

@Composable
private fun KViewerImportDialog(
  onDismiss: () -> Unit,
  onImportJson: (String) -> Unit,
  onImportUrl: (String) -> Unit
) {
  var jsonUrl by remember { mutableStateOf("") }
  var rawJson by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Text("Import K-Viewer JSON Provider", color = TvTextPrimary, fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Text(
          text = "Paste a K-Viewer provider JSON manifest URL (plugin.image.k-viewer) or raw JSON object/array below:",
          color = TvTextSecondary,
          fontSize = 12.sp
        )
        OutlinedTextField(
          value = jsonUrl,
          onValueChange = { jsonUrl = it },
          label = { Text("Provider JSON URL (Optional)") },
          placeholder = { Text("https://.../providers.json", color = TvTextMuted) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary,
            focusedBorderColor = TvAmberGlow,
            unfocusedBorderColor = TvBorderSubtle
          ),
          modifier = Modifier.fillMaxWidth().testTag("kviewer_import_url_input")
        )
        OutlinedTextField(
          value = rawJson,
          onValueChange = { rawJson = it },
          label = { Text("Or Paste Provider JSON") },
          placeholder = { Text("{\"name\":\"My Source\",\"baseUrl\":\"https://...\",\"itemSelector\":\"a\"}", color = TvTextMuted) },
          minLines = 3,
          maxLines = 6,
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary,
            focusedBorderColor = TvAmberGlow,
            unfocusedBorderColor = TvBorderSubtle
          ),
          modifier = Modifier.fillMaxWidth().testTag("kviewer_import_json_input")
        )
      }
    },
    confirmButton = {
      TvButton(
        text = if (jsonUrl.isNotBlank()) "Import URL" else "Import JSON",
        onClick = {
          if (jsonUrl.isNotBlank()) onImportUrl(jsonUrl)
          else if (rawJson.isNotBlank()) onImportJson(rawJson)
        },
        testTag = "btn_kviewer_confirm_import"
      )
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TvTextSecondary)
      }
    }
  )
}
