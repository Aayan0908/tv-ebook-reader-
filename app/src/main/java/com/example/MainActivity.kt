package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.configureAppCheck
import com.example.data.model.AppThemeModeOption
import com.example.data.model.BookFormat
import com.example.data.model.ComicReadingDirection
import com.example.ui.components.AppWindowSize
import com.example.ui.components.rememberWindowSize
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.kodi.KodiScreen
import com.example.ui.screens.library.LibraryScreen
import com.example.ui.screens.notes.NotesDashboardScreen
import com.example.ui.screens.opds.OpdsScreen
import com.example.ui.screens.reader.ReaderScreen
import com.example.ui.screens.security.SecurityLockScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.smb.SmbScreen
import com.example.ui.screens.sources.SourcesScreen
import com.example.ui.screens.stats.ReadingStatsScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBackground
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.Screen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  private var activeViewModel: AppViewModel? = null
  private var pendingImportUri by mutableStateOf<Uri?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()

    captureIncomingIntent(intent)

    setContent {
      val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

      var showAuthScreen by remember { mutableStateOf(false) }
      val uid = currentUser?.uid.orEmpty()

      if (showAuthScreen && currentUser == null) {
        activeViewModel = null
        MyApplicationTheme(
          themeMode = AppThemeMode.DARK,
          dynamicColor = false
        ) {
          AuthScreen(
            onContinueWithoutSignIn = { showAuthScreen = false }
          )
        }
      } else {
        key(uid) {
          val viewModel: AppViewModel = viewModel(
            key = uid.ifBlank { "guest_local" },
            factory = AppViewModel.provideFactory(application, uid)
          )
          val generalSettings by viewModel.generalSettings.collectAsState()

          DisposableEffect(viewModel) {
            activeViewModel = viewModel
            onDispose {
              if (activeViewModel === viewModel) {
                activeViewModel = null
              }
            }
          }

          LaunchedEffect(uid) {
            if (uid.isNotBlank()) {
              viewModel.cloudSyncManager.startRealtimeListeners(uid)
              if (!viewModel.generalSettings.value.isOfflineMode) {
                viewModel.cloudSyncManager.performCloudSync()
              }
            } else {
              viewModel.cloudSyncManager.detachListeners()
            }
          }

          LaunchedEffect(uid, pendingImportUri) {
            pendingImportUri?.let { uri ->
              viewModel.importFromContentUri(uri)
              pendingImportUri = null
            }
          }

          LaunchedEffect(generalSettings.batterySaverMode) {
            val params = window.attributes
            if (generalSettings.batterySaverMode) {
              params.preferredRefreshRate = 60f
            } else {
              params.preferredRefreshRate = 0f
            }
            window.attributes = params
          }

          val themeMode = when (generalSettings.themeMode) {
            AppThemeModeOption.SYSTEM -> AppThemeMode.SYSTEM
            AppThemeModeOption.LIGHT -> AppThemeMode.LIGHT
            AppThemeModeOption.DARK -> AppThemeMode.DARK
          }

          MyApplicationTheme(
            themeMode = themeMode,
            dynamicColor = generalSettings.useDynamicColor
          ) {
            MainAppContent(
              viewModel = viewModel,
              onRequestSignIn = { showAuthScreen = true }
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    configureAppCheck(this, intent)
    captureIncomingIntent(intent)
  }

  private fun captureIncomingIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_VIEW) {
      val uri = intent.data
      if (uri != null) {
        pendingImportUri = uri
      }
    }
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    val vm = activeViewModel ?: return super.onKeyDown(keyCode, event)
    val current = vm.currentScreen.value
    if (current is Screen.Reader) {
      val isComicRtl = (current.book.format == BookFormat.CBZ ||
        current.book.format == BookFormat.CBR ||
        current.book.format == BookFormat.WEBP) &&
        vm.readerSettings.value.comicDirection == ComicReadingDirection.RTL
      when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> {
          if (isComicRtl) vm.nextPage() else vm.prevPage()
          return true
        }
        KeyEvent.KEYCODE_DPAD_RIGHT -> {
          if (isComicRtl) vm.prevPage() else vm.nextPage()
          return true
        }
        KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
          vm.toggleReaderToolbar()
          return true
        }
        KeyEvent.KEYCODE_SEARCH, KeyEvent.KEYCODE_SLASH -> {
          vm.toggleCommandMenu()
          return true
        }
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> {
          vm.ttsManager.playPause()
          return true
        }
        KeyEvent.KEYCODE_MEDIA_PLAY -> {
          vm.ttsManager.play()
          return true
        }
        KeyEvent.KEYCODE_MEDIA_PAUSE -> {
          vm.ttsManager.pause()
          return true
        }
        KeyEvent.KEYCODE_MEDIA_NEXT -> {
          vm.ttsManager.nextSentence()
          return true
        }
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
          vm.ttsManager.previousSentence()
          return true
        }
        KeyEvent.KEYCODE_VOLUME_UP -> {
          if (vm.readerSettings.value.volumeKeyFlipping) {
            vm.prevPage()
            return true
          }
        }
        KeyEvent.KEYCODE_VOLUME_DOWN -> {
          if (vm.readerSettings.value.volumeKeyFlipping) {
            vm.nextPage()
            return true
          }
        }
      }
    }
    return super.onKeyDown(keyCode, event)
  }
}

private data class AdaptiveNavItem(
  val label: String,
  val icon: ImageVector,
  val isSelected: (Screen) -> Boolean,
  val target: Screen,
  val testTag: String
)

@Composable
fun MainAppContent(
  viewModel: AppViewModel,
  onRequestSignIn: () -> Unit = {}
) {
  val currentScreen by viewModel.currentScreen.collectAsState()
  val userMessage by viewModel.userFeedbackMessage.collectAsState()
  val rootFocusRequester = remember { FocusRequester() }

  LaunchedEffect(userMessage) {
    if (userMessage != null) {
      delay(3500)
      viewModel.clearFeedback()
    }
  }

  LaunchedEffect(currentScreen) {
    // Re-anchor root focus context whenever returning to Home on TV
    if (currentScreen is Screen.Home) {
      runCatching { rootFocusRequester.requestFocus() }
    }
  }

  val isImmersiveScreen = currentScreen is Screen.Reader || currentScreen is Screen.SecurityLock

  val compactNavItems = remember {
    listOf(
      AdaptiveNavItem("Home", Icons.Default.Home, { it is Screen.Home }, Screen.Home, "nav_bottom_home"),
      AdaptiveNavItem("Library", Icons.Default.Book, { it is Screen.Library }, Screen.Library, "nav_bottom_library"),
      AdaptiveNavItem(
        "Sources",
        Icons.Default.Usb,
        { it is Screen.Sources || it is Screen.Opds },
        Screen.Sources,
        "nav_bottom_sources"
      ),
      AdaptiveNavItem(
        "Network",
        Icons.Default.Cloud,
        { it is Screen.SmbShares || it is Screen.Kodi },
        Screen.SmbShares,
        "nav_bottom_network"
      ),
      AdaptiveNavItem("Settings", Icons.Default.Settings, { it is Screen.Settings }, Screen.Settings, "nav_bottom_settings")
    )
  }

  val railNavItems = remember {
    listOf(
      AdaptiveNavItem("Home", Icons.Default.Home, { it is Screen.Home }, Screen.Home, "nav_rail_home"),
      AdaptiveNavItem("Library", Icons.Default.Book, { it is Screen.Library }, Screen.Library, "nav_rail_library"),
      AdaptiveNavItem(
        "Sources",
        Icons.Default.Usb,
        { it is Screen.Sources || it is Screen.Opds },
        Screen.Sources,
        "nav_rail_sources"
      ),
      AdaptiveNavItem("SMB", Icons.Default.Cloud, { it is Screen.SmbShares }, Screen.SmbShares, "nav_rail_smb"),
      AdaptiveNavItem("Kodi", Icons.Default.Tv, { it is Screen.Kodi }, Screen.Kodi, "nav_rail_kodi"),
      AdaptiveNavItem("Settings", Icons.Default.Settings, { it is Screen.Settings }, Screen.Settings, "nav_rail_settings")
    )
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .background(TvBackground)
  ) {
    val windowSize = rememberWindowSize()
    val showBottomBar = !isImmersiveScreen && windowSize == AppWindowSize.COMPACT
    val showNavRail = !isImmersiveScreen && windowSize != AppWindowSize.COMPACT

    Scaffold(
      modifier = Modifier
        .fillMaxSize()
        .background(TvBackground)
        .focusRequester(rootFocusRequester)
        .focusable(false)
        .onPreviewKeyEvent { event ->
          if (event.type == KeyEventType.KeyDown) {
            when (event.key) {
              Key.Menu -> {
                if (currentScreen !is Screen.Settings) {
                  viewModel.navigateTo(Screen.Settings)
                  true
                } else false
              }
              Key.Search, Key.Slash -> {
                if (currentScreen is Screen.Reader) {
                  viewModel.toggleCommandMenu()
                  true
                } else if (currentScreen !is Screen.Library) {
                  viewModel.navigateTo(Screen.Library)
                  true
                } else false
              }
              Key.Escape -> {
                if (currentScreen !is Screen.Home && currentScreen !is Screen.SecurityLock) {
                  viewModel.navigateBack()
                  true
                } else false
              }
              else -> false
            }
          } else false
        },
      contentWindowInsets = WindowInsets.safeDrawing,
      containerColor = TvBackground,
      bottomBar = {
        if (showBottomBar) {
          NavigationBar(
            containerColor = TvSurface,
            contentColor = TvTextPrimary,
            windowInsets = NavigationBarDefaults.windowInsets,
            modifier = Modifier.testTag("compact_bottom_nav_bar")
          ) {
            compactNavItems.forEach { item ->
              val selected = item.isSelected(currentScreen)
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.navigateTo(item.target) },
                icon = {
                  Icon(
                    imageVector = item.icon,
                    contentDescription = item.label
                  )
                },
                label = {
                  Text(
                    text = item.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                  )
                },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = TvAmberGlow,
                  selectedTextColor = TvAmberGlow,
                  indicatorColor = TvAmberPrimary.copy(alpha = 0.2f),
                  unselectedIconColor = TvTextMuted,
                  unselectedTextColor = TvTextMuted
                ),
                modifier = Modifier.testTag(item.testTag)
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        if (showNavRail) {
          NavigationRail(
            containerColor = TvSurface,
            contentColor = TvTextPrimary,
            modifier = Modifier
              .fillMaxHeight()
              .testTag("adaptive_nav_rail")
          ) {
            Spacer(modifier = Modifier.weight(0.2f))
            railNavItems.forEach { item ->
              val selected = item.isSelected(currentScreen)
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.navigateTo(item.target) },
                icon = {
                  Icon(
                    imageVector = item.icon,
                    contentDescription = item.label
                  )
                },
                label = {
                  Text(
                    text = item.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                  )
                },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = TvAmberGlow,
                  selectedTextColor = TvAmberGlow,
                  indicatorColor = TvAmberPrimary.copy(alpha = 0.2f),
                  unselectedIconColor = TvTextMuted,
                  unselectedTextColor = TvTextMuted
                ),
                modifier = Modifier.testTag(item.testTag)
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
        ) {
          Crossfade(targetState = currentScreen, label = "screen_navigation") { screen ->
            when (screen) {
              is Screen.SecurityLock -> SecurityLockScreen(viewModel = viewModel)
              is Screen.Home -> HomeScreen(viewModel = viewModel, onRequestSignIn = onRequestSignIn)
              is Screen.Library -> LibraryScreen(viewModel = viewModel)
              is Screen.Reader -> ReaderScreen(viewModel = viewModel, book = screen.book)
              is Screen.SmbShares -> SmbScreen(viewModel = viewModel)
              is Screen.Kodi -> KodiScreen(viewModel = viewModel)
              is Screen.Sources -> SourcesScreen(viewModel = viewModel)
              is Screen.Opds -> OpdsScreen(viewModel = viewModel)
              is Screen.NotesDashboard -> NotesDashboardScreen(viewModel = viewModel)
              is Screen.Stats -> ReadingStatsScreen(viewModel = viewModel)
              is Screen.Settings -> SettingsScreen(viewModel = viewModel, onRequestSignIn = onRequestSignIn)
            }
          }

          // Floating Feedback Banner
          if (userMessage != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.BottomCenter)
            ) {
              Snackbar(
                containerColor = TvSurfaceHighlight,
                contentColor = Color.White,
                shape = RoundedCornerShape(10.dp),
                action = {
                  TextButton(onClick = { viewModel.clearFeedback() }) {
                    Text("Dismiss", color = TvAmberGlow, fontSize = 12.sp)
                  }
                }
              ) {
                Text(userMessage ?: "", fontSize = 13.sp)
              }
            }
          }
        }
      }
    }
  }
}
