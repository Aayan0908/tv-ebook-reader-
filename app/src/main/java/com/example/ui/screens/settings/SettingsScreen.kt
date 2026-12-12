package com.example.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AppThemeModeOption
import com.example.data.model.ReaderThemeType
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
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
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
  onRequestSignIn: () -> Unit = {}
) {
  BackHandler { viewModel.navigateBack() }

  val context = LocalContext.current
  val activityContext = remember(context) { context.findActivity() ?: context }

  val readerSettings by viewModel.readerSettings.collectAsState()
  val ttsSettings by viewModel.ttsSettings.collectAsState()
  val securitySettings by viewModel.securitySettings.collectAsState()
  val generalSettings by viewModel.generalSettings.collectAsState()
  val availableVoices by viewModel.availableVoices.collectAsState()
  val syncStatus by viewModel.cloudSyncManager.syncStatus.collectAsState()

  var showPinDialog by remember { mutableStateOf(false) }
  var showBackupDialog by remember { mutableStateOf(false) }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("settings_screen")
  ) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(hPad),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      // Top Bar
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          IconButton(
            onClick = { viewModel.navigateBack() },
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("settings_back_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TvTextPrimary)
          }

          Spacer(modifier = Modifier.width(8.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "TV Reader Settings",
              color = TvTextPrimary,
              fontSize = if (isCompact) 19.sp else 22.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Preferences, TV remote & touch controls, TTS & security",
              color = TvTextSecondary,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

    // Reader Accessibility & Gestures
    item {
      TvSectionHeader(
        title = "Reader Accessibility & Gestures",
        subtitle = "Neurodivergent fixation reading, screen wake lock, and touch controls"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bionic Reading Mode", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              }
              Text("Bolds the opening letters of every word to guide visual fixation and boost reading speed", color = TvTextSecondary, fontSize = 11.sp)
            }
            Switch(
              checked = readerSettings.isBionicReadingEnabled,
              onCheckedChange = { viewModel.toggleBionicReading() },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
              modifier = Modifier.testTag("settings_bionic_reading_toggle")
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Keep Screen On While Reading", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              }
              Text("Prevents TV or tablet display sleep timeout during open book sessions", color = TvTextSecondary, fontSize = 11.sp)
            }
            Switch(
              checked = readerSettings.keepScreenOn,
              onCheckedChange = { viewModel.toggleKeepScreenOn() },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
              modifier = Modifier.testTag("settings_keep_screen_on_toggle")
            )
          }

          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.TouchApp, contentDescription = null, tint = TvEmeraldAccent, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Double-Tap Fullscreen & Pinch-to-Zoom", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Text("Double-tap anywhere to hide toolbars or pinch to scale typography on touchscreens", color = TvTextSecondary, fontSize = 11.sp)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              FilterChip(
                selected = readerSettings.gestureDoubleTapFullscreen,
                onClick = { viewModel.toggleDoubleTapFullscreen() },
                label = { Text("Double-Tap", fontSize = 12.sp) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_double_tap_chip")
              )
              FilterChip(
                selected = readerSettings.gesturePinchToZoom,
                onClick = { viewModel.togglePinchToZoom() },
                label = { Text("Pinch Zoom", fontSize = 12.sp) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("settings_pinch_zoom_chip")
              )
            }
          }
        }
      }
    }

    // Global Force Offline Mode Toggle
    item {
      TvSectionHeader(
        title = "Network & Library Mode",
        subtitle = "Control network requests and manage local document libraries offline"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, if (generalSettings.isOfflineMode) TvAmberPrimary else TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = null,
                tint = if (generalSettings.isOfflineMode) TvAmberGlow else TvTextMuted,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Force Offline Mode",
                color = TvTextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (generalSettings.isOfflineMode)
                "Active: All outbound network requests (SMB shares scanning, OPDS server polling, Gutenberg/web downloads) are blocked. Local and USB files work completely offline."
              else
                "Disabled: TV Reader can connect to local SMB NAS shares, Calibre OPDS servers, and download web books.",
              color = if (generalSettings.isOfflineMode) TvAmberGlow else TvTextSecondary,
              fontSize = 12.sp
            )
          }

          Spacer(modifier = Modifier.width(16.dp))

          Switch(
            checked = generalSettings.isOfflineMode,
            onCheckedChange = { viewModel.setOfflineMode(it) },
            colors = SwitchDefaults.colors(
              checkedThumbColor = TvAmberGlow,
              checkedTrackColor = TvAmberPrimary,
              uncheckedThumbColor = TvTextMuted,
              uncheckedTrackColor = TvSurfaceHighlight
            ),
            modifier = Modifier.testTag("settings_offline_mode_toggle")
          )
        }
      }
    }

    // Material 3 & Dynamic Themes
    item {
      TvSectionHeader(
        title = "App Appearance & Material You 3",
        subtitle = "Switch between Light, Dark, or System Auto with Material 3 dynamic theming"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          // Theme Mode Selection
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Theme Palette",
              color = TvTextPrimary,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              AppThemeModeOption.values().forEach { mode ->
                val isSelected = generalSettings.themeMode == mode
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                    .clickable { viewModel.setThemeMode(mode) }
                    .padding(vertical = 10.dp, horizontal = 12.dp)
                    .testTag("theme_mode_${mode.name.lowercase()}"),
                  contentAlignment = Alignment.Center
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSelected) {
                      Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = TvBackground,
                        modifier = Modifier.size(16.dp)
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                      text = mode.displayName,
                      color = if (isSelected) TvBackground else TvTextPrimary,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                      fontSize = 13.sp
                    )
                  }
                }
              }
            }
          }

          // Dynamic Color (Android 12+)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.Palette,
                  contentDescription = null,
                  tint = TvAmberGlow,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Material You Dynamic Theming",
                  color = TvTextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Text(
                text = "Extract dynamic accent colors from your system wallpaper (Android 12+ / Material 3)",
                color = TvTextSecondary,
                fontSize = 11.sp
              )
            }

            Switch(
              checked = generalSettings.useDynamicColor,
              onCheckedChange = { viewModel.setDynamicColor(it) },
              colors = SwitchDefaults.colors(
                checkedThumbColor = TvAmberGlow,
                checkedTrackColor = TvAmberPrimary,
                uncheckedThumbColor = TvTextMuted,
                uncheckedTrackColor = TvSurfaceHighlight
              ),
              modifier = Modifier.testTag("settings_dynamic_color_toggle")
            )
          }
        }
      }
    }

    // High-Contrast Reader Themes (TV & Low-Light Mobile)
    item {
      TvSectionHeader(
        title = "Reading Themes & Low-Light Contrast",
        subtitle = "High-contrast Sepia, OLED True Black, and Solarized themes for TV and night reading"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          val featuredThemes = listOf(
            ReaderThemeType.AMOLED,
            ReaderThemeType.SEPIA,
            ReaderThemeType.SEPIA_DARK,
            ReaderThemeType.SOLARIZED,
            ReaderThemeType.SOLARIZED_LIGHT,
            ReaderThemeType.HIGH_CONTRAST,
            ReaderThemeType.DARK,
            ReaderThemeType.LIGHT
          )

          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            maxItemsInEachRow = if (isCompact) 2 else 4,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            featuredThemes.forEach { theme ->
              val isSelected = readerSettings.theme == theme
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color(theme.backgroundColor))
                  .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) TvAmberGlow else Color(theme.textColor).copy(alpha = 0.24f),
                    shape = RoundedCornerShape(10.dp)
                  )
                  .clickable { viewModel.updateReaderTheme(theme) }
                  .padding(horizontal = 10.dp, vertical = 10.dp)
                  .testTag("settings_reader_theme_${theme.name.lowercase()}")
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = "Aa",
                      color = Color(theme.textColor),
                      fontSize = 16.sp,
                      fontWeight = FontWeight.Bold,
                      fontFamily = FontFamily.Serif
                    )
                    Text(
                      text = theme.wcagGrade,
                      color = Color(theme.accentColor),
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                  Text(
                    text = theme.displayName,
                    color = Color(theme.textColor),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Text(
                    text = "${theme.formattedContrast()} • ${theme.badgeLabel}",
                    color = Color(theme.secondaryTextColor),
                    fontSize = 9.sp,
                    maxLines = 1
                  )
                }
              }
            }
          }

          // Low-light PDF color adaptation toggle
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(TvSurfaceVariant)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Adapt PDF Pages to Active Theme",
                color = TvTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Automatically inverts or tints white PDF pages for OLED True Black, Solarized & Sepia reading",
                color = TvTextSecondary,
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
              checked = readerSettings.visualComfort.invertPdfInLowLight,
              onCheckedChange = { viewModel.toggleInvertPdfInLowLight() },
              colors = SwitchDefaults.colors(
                checkedThumbColor = TvAmberGlow,
                checkedTrackColor = TvAmberPrimary,
                uncheckedThumbColor = TvTextMuted,
                uncheckedTrackColor = TvSurfaceHighlight
              ),
              modifier = Modifier.testTag("settings_pdf_low_light_toggle")
            )
          }
        }
      }
    }

    // Battery-Saver Mode & Reading Progress Tracking
    item {
      TvSectionHeader(
        title = "Display Power & Progress Tracking",
        subtitle = "Conserve battery life on low power and display reading completion percentage"
      )

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Battery Saver Toggle
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, if (generalSettings.batterySaverMode) Color(0xFF10B981) else TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.BatteryAlert,
                  contentDescription = null,
                  tint = if (generalSettings.batterySaverMode) Color(0xFF34D399) else TvTextMuted,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Battery-Saver Mode",
                  color = TvTextPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Text(
                text = "Reduces background refresh frequency and caps screen refresh rate (30-60Hz) to preserve power on low battery",
                color = TvTextSecondary,
                fontSize = 11.sp
              )
            }

            Switch(
              checked = generalSettings.batterySaverMode,
              onCheckedChange = { viewModel.setBatterySaverMode(it) },
              colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF34D399),
                checkedTrackColor = Color(0xFF10B981),
                uncheckedThumbColor = TvTextMuted,
                uncheckedTrackColor = TvSurfaceHighlight
              ),
              modifier = Modifier.testTag("settings_battery_saver_toggle")
            )
          }
        }

        // Reading Progress Percentage Toggle
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Show Reading Progress Percentage",
                color = TvTextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = "Displays exact percentage (e.g. 'Page 14 of 42 (33%)') saved in Room database on library book cards",
                color = TvTextSecondary,
                fontSize = 11.sp
              )
            }

            Switch(
              checked = generalSettings.showProgressPercentage,
              onCheckedChange = { viewModel.setShowProgressPercentage(it) },
              colors = SwitchDefaults.colors(
                checkedThumbColor = TvAmberGlow,
                checkedTrackColor = TvAmberPrimary,
                uncheckedThumbColor = TvTextMuted,
                uncheckedTrackColor = TvSurfaceHighlight
              ),
              modifier = Modifier.testTag("settings_show_progress_toggle")
            )
          }
        }
      }
    }

    // Remote D-Pad Navigation Diagram
    item {
      TvSectionHeader(
        title = "TV Remote Control Mapping",
        subtitle = "Pre-configured for Android TV remotes and game controllers"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(16.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          RemoteKeyRow(key = "D-PAD LEFT / RIGHT", action = "Turn previous / next page (or dual-page jump)", isCompact = isCompact)
          RemoteKeyRow(key = "CENTER / OK BUTTON", action = "Toggle toolbar, adjust font size, and open chapter TOC", isCompact = isCompact)
          RemoteKeyRow(key = "D-PAD UP / DOWN", action = "Scroll smoothly in continuous mode or adjust auto-scroll speed", isCompact = isCompact)
          RemoteKeyRow(key = "BACK BUTTON", action = "Return to previous menu or library without losing reading position", isCompact = isCompact)
          RemoteKeyRow(key = "PLAY / PAUSE BUTTON", action = "Play or pause Text-to-Speech narration aloud", isCompact = isCompact)
        }
      }
    }

    // Text-to-Speech Engine Settings
    item {
      TvSectionHeader(
        title = "Text-to-Speech (TTS) Engine",
        subtitle = "Audio voice synthesis, pitch customization, and background reading aloud"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          // Voice Pitch Customization Slider
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Voice Pitch",
                  color = TvTextPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Synthesizer pitch frequency: Lower for deep bass, higher for light/youthful tone",
                  color = TvTextSecondary,
                  fontSize = 11.sp
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(TvSurfaceHighlight)
                  .padding(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text(
                  text = String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechPitch),
                  color = TvAmberGlow,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
            }

            Slider(
              value = ttsSettings.speechPitch,
              onValueChange = { viewModel.updateTtsPitch(it) },
              valueRange = 0.5f..2.0f,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("tts_pitch_slider"),
              colors = SliderDefaults.colors(
                thumbColor = TvAmberGlow,
                activeTrackColor = TvAmberPrimary,
                inactiveTrackColor = Color(0x33FFFFFF)
              )
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text("0.5x (Deep Bass)", color = TvTextMuted, fontSize = 10.sp)
              Text("1.0x (Natural)", color = TvAmberGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              Text("2.0x (High Treble)", color = TvTextMuted, fontSize = 10.sp)
            }

            // Quick Pitch Presets
            FlowRow(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              maxItemsInEachRow = if (isCompact) 2 else 4,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val pitchPresets = listOf(
                "Deep (0.7x)" to 0.7f,
                "Natural (1.0x)" to 1.0f,
                "Melodic (1.3x)" to 1.3f,
                "Bright (1.6x)" to 1.6f
              )
              pitchPresets.forEach { (label, pitchVal) ->
                val isSelected = kotlin.math.abs(ttsSettings.speechPitch - pitchVal) < 0.06f
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                    .clickable { viewModel.updateTtsPitch(pitchVal) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = label,
                    color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }

          // Speech Rate Slider
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = "Speech Rate",
                  color = TvTextPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "Narration speed multiplier for reading aloud",
                  color = TvTextSecondary,
                  fontSize = 11.sp
                )
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(TvSurfaceHighlight)
                  .padding(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text(
                  text = String.format(java.util.Locale.US, "%.2fx", ttsSettings.speechRate),
                  color = TvAmberGlow,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
            }

            Slider(
              value = ttsSettings.speechRate,
              onValueChange = { viewModel.updateTtsRate(it) },
              valueRange = 0.5f..2.5f,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("tts_rate_slider"),
              colors = SliderDefaults.colors(
                thumbColor = TvAmberGlow,
                activeTrackColor = TvAmberPrimary,
                inactiveTrackColor = Color(0x33FFFFFF)
              )
            )

            // Quick Speed Presets
            FlowRow(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
              maxItemsInEachRow = if (isCompact) 2 else 4,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              val ratePresets = listOf(
                "0.8x Slow" to 0.8f,
                "1.0x Normal" to 1.0f,
                "1.25x Brisk" to 1.25f,
                "1.5x Fast" to 1.5f
              )
              ratePresets.forEach { (label, rateVal) ->
                val isSelected = kotlin.math.abs(ttsSettings.speechRate - rateVal) < 0.06f
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) TvAmberPrimary else TvSurfaceHighlight)
                    .clickable { viewModel.updateTtsRate(rateVal) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = label,
                    color = if (isSelected) Color(0xFF0F172A) else TvTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }

          // Volume Boost Slider
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("TTS Volume Boost", color = TvTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Hardware loudness amplifier for quiet speakers or noisy rooms (1.0x – 3.0x)", color = TvTextSecondary, fontSize = 11.sp)
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(TvSurfaceHighlight)
                  .padding(horizontal = 10.dp, vertical = 4.dp)
              ) {
                Text(
                  text = String.format(java.util.Locale.US, "%.1fx", ttsSettings.volumeBoost),
                  color = TvAmberGlow,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                  fontFamily = FontFamily.Monospace
                )
              }
            }
            Slider(
              value = ttsSettings.volumeBoost,
              onValueChange = { viewModel.updateTtsVolumeBoost(it) },
              valueRange = 1.0f..3.0f,
              modifier = Modifier.fillMaxWidth().testTag("tts_volume_boost_slider"),
              colors = SliderDefaults.colors(
                thumbColor = TvAmberGlow,
                activeTrackColor = TvAmberPrimary,
                inactiveTrackColor = Color(0x33FFFFFF)
              )
            )
          }

          // Voice Engine & Locale Picker
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("System Voice Engine & Locale", color = TvTextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("Choose an installed voice or restrict to offline-ready voices only", color = TvTextSecondary, fontSize = 11.sp)
              }
              IconButton(
                onClick = { viewModel.refreshTtsVoices() },
                modifier = Modifier.size(48.dp).testTag("tts_refresh_voices_button")
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh TTS voices", tint = TvAmberGlow)
              }
            }

            if (availableVoices.isEmpty()) {
              Text(
                text = "Tap Refresh or start narration to list installed voices.",
                color = TvTextMuted,
                fontSize = 11.sp
              )
            } else {
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                val filteredVoices = availableVoices.filter { !ttsSettings.offlineOnly || !it.isNetworkRequired }.take(10)
                filteredVoices.forEach { voice ->
                  val selected = ttsSettings.voiceName == voice.name
                  FilterChip(
                    selected = selected,
                    onClick = { viewModel.updateTtsVoice(voice.name) },
                    label = {
                      Text(
                        text = "${voice.displayName.take(16)} (${voice.quality})",
                        fontSize = 11.sp
                      )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                      selectedContainerColor = TvAmberPrimary,
                      selectedLabelColor = TvBackground,
                      containerColor = TvSurfaceHighlight,
                      labelColor = TvTextPrimary
                    ),
                    modifier = Modifier.testTag("tts_voice_chip_${voice.name}")
                  )
                }
              }
            }
          }

          // Offline-Only TTS & Install Voice Data
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Offline-Only TTS Voices", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Exclude cloud-dependent voices for instant offline narration", color = TvTextMuted, fontSize = 11.sp)
            }
            Switch(
              checked = ttsSettings.offlineOnly,
              onCheckedChange = { viewModel.setTtsOfflineOnly(it) },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary),
              modifier = Modifier.testTag("tts_offline_only_toggle")
            )
          }

          // Test Voice Audio Preview + Install Offline Voices
          if (isCompact) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              TvButton(
                text = "Test Voice Pitch & Rate",
                icon = Icons.Default.VolumeUp,
                onClick = {
                  viewModel.previewTtsVoice(
                    "Testing voice pitch at " + String.format(java.util.Locale.US, "%.1f", ttsSettings.speechPitch) +
                        " and speech rate at " + String.format(java.util.Locale.US, "%.1f", ttsSettings.speechRate) + "x."
                  )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "tts_preview_button"
              )
              TvSecondaryButton(
                text = "Install Offline Voices",
                icon = Icons.Default.Download,
                onClick = { viewModel.installOfflineTtsData() },
                modifier = Modifier.fillMaxWidth(),
                testTag = "tts_install_offline_voices"
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              TvButton(
                text = "Test Voice Pitch & Rate",
                icon = Icons.Default.VolumeUp,
                onClick = {
                  viewModel.previewTtsVoice(
                    "Testing voice pitch at " + String.format(java.util.Locale.US, "%.1f", ttsSettings.speechPitch) +
                        " and speech rate at " + String.format(java.util.Locale.US, "%.1f", ttsSettings.speechRate) + "x."
                  )
                },
                modifier = Modifier.weight(1f),
                testTag = "tts_preview_button"
              )
              TvSecondaryButton(
                text = "Install Offline Voices",
                icon = Icons.Default.Download,
                onClick = { viewModel.installOfflineTtsData() },
                modifier = Modifier.weight(1f),
                testTag = "tts_install_offline_voices"
              )
            }
          }

          // Background Playback Switch
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Background Playback & Lock Screen", color = TvTextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Continue speech playback when screen turns off or when navigating elsewhere", color = TvTextMuted, fontSize = 11.sp)
            }
            Switch(
              checked = ttsSettings.backgroundAudioEnabled,
              onCheckedChange = { viewModel.updateTtsSettings(ttsSettings.copy(backgroundAudioEnabled = it)) },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary)
            )
          }
        }
      }
    }

    // Firebase Account & Cross-Device Cloud Sync
    item {
      TvSectionHeader(
        title = "Firebase Account & Cloud Sync",
        subtitle = "Real-time Firestore sync for bookmarks, last reading positions, and highlights"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvEmeraldAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
          .padding(18.dp)
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              if (syncStatus.accountPhotoUrl.isNotBlank()) {
                AsyncImage(
                  model = syncStatus.accountPhotoUrl,
                  contentDescription = "Account avatar",
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                )
              } else {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(TvEmeraldAccent.copy(alpha = 0.16f))
                    .border(1.dp, TvEmeraldAccent, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = if (syncStatus.isSyncing) Icons.Default.CloudSync else Icons.Default.CloudDone,
                    contentDescription = "Cloud Sync Status",
                    tint = TvEmeraldAccent,
                    modifier = Modifier.size(22.dp)
                  )
                }
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = if (syncStatus.isCloudConnected) {
                    syncStatus.accountDisplayName.ifBlank { "Google Account" }
                  } else {
                    "Guest Mode (No Sign-In Required)"
                  },
                  color = TvTextPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                if (syncStatus.isCloudConnected && syncStatus.accountEmail.isNotBlank()) {
                  Text(
                    text = syncStatus.accountEmail,
                    color = TvAmberGlow,
                    fontSize = 12.sp
                  )
                } else if (!syncStatus.isCloudConnected) {
                  Text(
                    text = "Local Room library, bookmarks & notes active",
                    color = TvAmberGlow,
                    fontSize = 12.sp
                  )
                }
                Text(
                  text = "${syncStatus.lastSyncSummary} • Device: ${android.os.Build.MODEL}",
                  color = if (syncStatus.errorMessage != null) Color(0xFFFCA5A5) else TvTextSecondary,
                  fontSize = 11.sp
                )
              }
            }
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(8.dp))
              .background(TvSurfaceHighlight)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("${syncStatus.syncedBooksCount}", color = TvAmberGlow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Books", color = TvTextMuted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("${syncStatus.syncedBookmarksCount}", color = TvCyanSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Bookmarks", color = TvTextMuted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("${syncStatus.syncedPositionsCount}", color = TvEmeraldAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Positions", color = TvTextMuted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("${syncStatus.syncedHighlightsCount}", color = Color(0xFFF472B6), fontSize = 14.sp, fontWeight = FontWeight.Bold)
              Text("Highlights", color = TvTextMuted, fontSize = 11.sp)
            }
          }

          if (isCompact) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              if (syncStatus.isCloudConnected) {
                TvButton(
                  text = if (syncStatus.isSyncing) "Syncing..." else "Sync with Cloud Firestore",
                  icon = Icons.Default.CloudSync,
                  onClick = { if (!syncStatus.isSyncing) viewModel.triggerCloudSync() },
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "settings_cloud_sync_button"
                )
                TvSecondaryButton(
                  text = "Sign Out",
                  icon = Icons.AutoMirrored.Filled.Logout,
                  onClick = { viewModel.signOut(activityContext) },
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "settings_sign_out_button"
                )
              } else {
                TvButton(
                  text = "Sign in with Google (Optional Sync)",
                  icon = Icons.Default.CloudDone,
                  onClick = onRequestSignIn,
                  modifier = Modifier.fillMaxWidth(),
                  testTag = "settings_sign_in_button"
                )
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              if (syncStatus.isCloudConnected) {
                TvButton(
                  text = if (syncStatus.isSyncing) "Syncing..." else "Sync with Cloud Firestore",
                  icon = Icons.Default.CloudSync,
                  onClick = { if (!syncStatus.isSyncing) viewModel.triggerCloudSync() },
                  modifier = Modifier.weight(1f),
                  testTag = "settings_cloud_sync_button"
                )

                TvSecondaryButton(
                  text = "Sign Out",
                  icon = Icons.AutoMirrored.Filled.Logout,
                  onClick = { viewModel.signOut(activityContext) },
                  modifier = Modifier.weight(0.7f),
                  testTag = "settings_sign_out_button"
                )
              } else {
                TvButton(
                  text = "Sign in with Google (Optional Sync)",
                  icon = Icons.Default.CloudDone,
                  onClick = onRequestSignIn,
                  modifier = Modifier.weight(1f),
                  testTag = "settings_sign_in_button"
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            TvSecondaryButton(
              text = "Export Backup JSON",
              icon = Icons.Default.Backup,
              onClick = { showBackupDialog = true },
              modifier = Modifier.weight(1f),
              testTag = "settings_export_backup_json"
            )
          }
        }
      }
    }

    // Startup Security & Privacy
    item {
      TvSectionHeader(
        title = "Startup Security & Privacy PIN",
        subtitle = "Protect private books and reading records behind a passcode"
      )

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(16.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Require PIN on Startup", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
              text = if (securitySettings.isPinProtected) "Protected with 4-digit PIN" else "Disabled (app opens directly)",
              color = TvTextSecondary,
              fontSize = 12.sp
            )
          }

          TvSecondaryButton(
            text = if (securitySettings.isPinProtected) "Change PIN" else "Set PIN",
            onClick = { showPinDialog = true }
          )
        }
      }
    }

    // About
    item {
      TvSectionHeader(title = "About TV Reader")
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(TvSurface)
          .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
          .padding(16.dp)
      ) {
        Column {
          Text("TV Reader v1.0.2", color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "The premier e-reader designed for the couch, remote control, and big screens.\n" +
                "Features SMB2/SMB3 Samba client, USB flash drive support, Calibre OPDS, multi-format engine, and Text-to-Speech audio narration.",
            color = TvTextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
          )
        }
      }
    }
    }
  }

  // Set PIN Dialog
  if (showPinDialog) {
    var pinInput by remember { mutableStateOf(securitySettings.pinCode) }
    var pinEnabled by remember { mutableStateOf(securitySettings.isPinProtected) }

    AlertDialog(
      onDismissRequest = { showPinDialog = false },
      containerColor = TvSurface,
      title = {
        Text("Configure Security PIN", color = TvTextPrimary, fontWeight = FontWeight.Bold)
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("Enable PIN Lock", color = TvTextPrimary)
            Switch(
              checked = pinEnabled,
              onCheckedChange = { pinEnabled = it },
              colors = SwitchDefaults.colors(checkedThumbColor = TvAmberGlow, checkedTrackColor = TvAmberPrimary)
            )
          }

          if (pinEnabled) {
            OutlinedTextField(
              value = pinInput,
              onValueChange = { if (it.length <= 4) pinInput = it },
              label = { Text("4-Digit PIN Code") },
              singleLine = true,
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = TvSurfaceHighlight,
                unfocusedContainerColor = TvSurfaceVariant,
                focusedBorderColor = TvFocusRing,
                unfocusedBorderColor = TvBorderSubtle,
                focusedTextColor = TvTextPrimary,
                unfocusedTextColor = TvTextPrimary
              ),
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      },
      confirmButton = {
        TvButton(
          text = "Save",
          onClick = {
            viewModel.updateSecurityPin(pinInput, pinEnabled)
            showPinDialog = false
          }
        )
      },
      dismissButton = {
        TextButton(onClick = { showPinDialog = false }) {
          Text("Cancel", color = TvTextSecondary)
        }
      }
    )
  }

  // Backup Export Dialog
  if (showBackupDialog) {
    val backupJson = viewModel.exportBackupJson()
    AlertDialog(
      onDismissRequest = { showBackupDialog = false },
      containerColor = TvSurface,
      title = {
        Text("Library Backup JSON", color = TvTextPrimary, fontWeight = FontWeight.Bold)
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
        ) {
          Text("App metadata, progress, and highlights database:", color = TvTextSecondary, fontSize = 12.sp)
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = backupJson,
            color = TvAmberGlow,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(6.dp))
              .background(TvSurfaceVariant)
              .padding(10.dp)
          )
        }
      },
      confirmButton = {
        TvButton(
          text = "Done",
          onClick = {
            viewModel.showFeedback("Backup exported successfully!")
            showBackupDialog = false
          }
        )
      }
    )
  }
}

@Composable
private fun RemoteKeyRow(key: String, action: String, isCompact: Boolean = false) {
  if (isCompact) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(4.dp))
          .background(TvSurfaceHighlight)
          .padding(horizontal = 8.dp, vertical = 4.dp)
      ) {
        Text(key, color = TvAmberGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
      }
      Text(action, color = TvTextSecondary, fontSize = 12.sp)
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top
    ) {
      Box(
        modifier = Modifier
          .width(180.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(TvSurfaceHighlight)
          .padding(horizontal = 8.dp, vertical = 4.dp)
      ) {
        Text(key, color = TvAmberGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
      }
      Spacer(modifier = Modifier.width(12.dp))
      Text(action, color = TvTextSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
  }
}
