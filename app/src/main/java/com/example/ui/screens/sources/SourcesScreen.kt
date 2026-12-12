package com.example.ui.screens.sources

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookFormat
import com.example.data.model.StorageVolumeInfo
import com.example.data.model.WebsiteSourceConfig
import com.example.data.model.WebArticleContent
import com.example.data.model.WebScrapedEbook
import com.example.data.repository.GutenbergBook
import com.example.data.storage.StorageManager
import com.example.ui.components.AppWindowSize
import com.example.ui.components.LocalFileExplorer
import com.example.ui.components.TvButton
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
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel
import java.io.File

@Composable
fun SourcesScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  BackHandler { viewModel.navigateBack() }

  var selectedTab by remember { mutableIntStateOf(0) }
  val tabs = listOf("Websites & Feeds", "USB & Storage", "File Explorer", "Project Gutenberg", "Download from URL")

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("sources_screen")
  ) {
    val windowSize = rememberWindowSize()
    val isCompact = windowSize == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp
    val useScrollableTabs = maxWidth < 760.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = if (isCompact) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = { viewModel.navigateBack() },
          modifier = Modifier.testTag("sources_back_button")
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TvTextPrimary)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Sources & Downloads",
            color = TvTextPrimary,
            fontSize = if (isCompact) 18.sp else 20.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Websites, USB, local files, Gutenberg & URLs",
            color = TvTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Tabs (Scrollable on phones & medium screens so labels never wrap or clip)
      if (useScrollableTabs) {
        ScrollableTabRow(
          selectedTabIndex = selectedTab,
          containerColor = TvSurface,
          contentColor = TvAmberGlow,
          edgePadding = hPad,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = TvAmberGlow
            )
          }
        ) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              text = {
                Text(
                  text = title,
                  color = if (selectedTab == index) TvAmberGlow else TvTextSecondary,
                  fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                  fontSize = 13.sp,
                  maxLines = 1
                )
              }
            )
          }
        }
      } else {
        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = TvSurface,
          contentColor = TvAmberGlow,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
              color = TvAmberGlow
            )
          }
        ) {
          tabs.forEachIndexed { index, title ->
            Tab(
              selected = selectedTab == index,
              onClick = { selectedTab = index },
              text = {
                Text(
                  text = title,
                  color = if (selectedTab == index) TvAmberGlow else TvTextSecondary,
                  fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                  fontSize = 13.sp,
                  maxLines = 1
                )
              }
            )
          }
        }
      }

      when (selectedTab) {
        0 -> WebsiteSourcesTab(viewModel = viewModel, isCompact = isCompact)
        1 -> UsbAndStorageTab(viewModel = viewModel, isCompact = isCompact)
        2 -> LocalFileExplorer(viewModel = viewModel)
        3 -> GutenbergTab(viewModel = viewModel, isCompact = isCompact)
        4 -> UrlDownloadTab(viewModel = viewModel, isCompact = isCompact)
      }
    }
  }
}

@Composable
private fun WebsiteSourcesTab(viewModel: AppViewModel, isCompact: Boolean) {
  val websiteSources by viewModel.websiteSources.collectAsState()
  val activeWebsiteContent by viewModel.activeWebsiteContent.collectAsState()
  val isLoadingWebsite by viewModel.isLoadingWebsite.collectAsState()
  val websiteErrorMessage by viewModel.websiteErrorMessage.collectAsState()

  var urlInput by remember { mutableStateOf("") }
  var showAddDialog by remember { mutableStateOf(false) }
  var selectedCategoryFilter by remember { mutableStateOf("All") }

  val categories = listOf("All", "E-Books", "Web Serials", "Public Domain", "Articles & Essays")

  val filteredSources = remember(websiteSources, selectedCategoryFilter) {
    if (selectedCategoryFilter == "All") {
      websiteSources
    } else {
      websiteSources.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
    }
  }

  if (showAddDialog) {
    AddWebsiteSourceDialog(
      onDismiss = { showAddDialog = false },
      onSave = { name, url, category, desc ->
        viewModel.saveWebsiteSource(
          WebsiteSourceConfig(
            name = name,
            url = url,
            category = category,
            description = desc,
            isBuiltIn = false
          )
        )
        showAddDialog = false
      }
    )
  }

  val hPad = if (isCompact) 16.dp else 24.dp

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .testTag("website_sources_tab"),
    contentPadding = PaddingValues(hPad),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Quick URL Bar & Add Source action
    item {
      TvSectionHeader(
        title = "Browse or Extract Any Website",
        subtitle = "Enter any article, web serial, or book catalog URL to read or extract e-books"
      )

      Spacer(modifier = Modifier.height(8.dp))

      if (isCompact) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            placeholder = { Text("https://royalroad.com/... or https://standardebooks.org", color = TvTextMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TvSurfaceHighlight,
              unfocusedContainerColor = TvSurface,
              focusedBorderColor = TvFocusRing,
              unfocusedBorderColor = TvBorderSubtle,
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_website_url")
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            TvButton(
              text = "Inspect & Read",
              icon = Icons.Default.Public,
              onClick = {
                if (urlInput.isNotBlank()) {
                  viewModel.fetchWebUrl(urlInput.trim())
                }
              },
              modifier = Modifier.weight(1f),
              testTag = "btn_inspect_website"
            )

            TvSecondaryButton(
              text = "Add Source",
              icon = Icons.Default.Add,
              onClick = { showAddDialog = true },
              modifier = Modifier.weight(1f),
              testTag = "btn_open_add_website"
            )
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          OutlinedTextField(
            value = urlInput,
            onValueChange = { urlInput = it },
            placeholder = { Text("https://royalroad.com/... or https://standardebooks.org", color = TvTextMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = TvSurfaceHighlight,
              unfocusedContainerColor = TvSurface,
              focusedBorderColor = TvFocusRing,
              unfocusedBorderColor = TvBorderSubtle,
              focusedTextColor = TvTextPrimary,
              unfocusedTextColor = TvTextPrimary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("input_website_url")
          )

          TvButton(
            text = "Inspect & Read",
            icon = Icons.Default.Public,
            onClick = {
              if (urlInput.isNotBlank()) {
                viewModel.fetchWebUrl(urlInput.trim())
              }
            },
            testTag = "btn_inspect_website"
          )

          TvSecondaryButton(
            text = "Add Source",
            icon = Icons.Default.Add,
            onClick = { showAddDialog = true },
            testTag = "btn_open_add_website"
          )
        }
      }
    }

    // Loading State
    if (isLoadingWebsite) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(12.dp))
            .padding(24.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(28.dp),
              color = TvAmberGlow,
              strokeWidth = 3.dp
            )
            Column {
              Text(
                text = "Connecting to website...",
                color = TvTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
              )
              Text(
                text = "Extracting article content and discovering downloadable e-books",
                color = TvTextSecondary,
                fontSize = 13.sp
              )
            }
          }
        }
      }
    }

    // Error State
    if (websiteErrorMessage != null) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF451A1A))
            .border(1.dp, Color(0xFFDC2626), RoundedCornerShape(12.dp))
            .padding(16.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Failed to load website",
                color = Color(0xFFFCA5A5),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              )
              Text(
                text = websiteErrorMessage ?: "",
                color = Color(0xFFFEE2E2),
                fontSize = 12.sp
              )
            }
            TvSecondaryButton(
              text = "Dismiss",
              onClick = { viewModel.clearActiveWebsiteContent() },
              testTag = "btn_dismiss_website_error"
            )
          }
        }
      }
    }

    // Active Website Inspection Card
    activeWebsiteContent?.let { content ->
      item {
        ActiveWebsitePreviewCard(
          content = content,
          onReadInReader = { viewModel.saveWebArticleAsBook(content, openAfterSave = true) },
          onDownloadEbook = { ebook -> viewModel.downloadScrapedEbook(ebook, content.siteName, openAfterDownload = true) },
          onNavigateLink = { linkUrl -> viewModel.fetchWebUrl(linkUrl) },
          onClose = { viewModel.clearActiveWebsiteContent() }
        )
      }
    }

    // Category Filter Chips (horizontally scrollable for phones)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        categories.forEach { cat ->
          val isSelected = selectedCategoryFilter == cat
          FilterChip(
            selected = isSelected,
            onClick = { selectedCategoryFilter = cat },
            label = {
              Text(
                text = cat,
                color = if (isSelected) TvAmberGlow else TvTextSecondary,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = TvSurfaceHighlight,
              containerColor = TvSurface
            ),
            border = FilterChipDefaults.filterChipBorder(
              borderColor = if (isSelected) TvAmberGlow else TvBorderSubtle,
              selectedBorderColor = TvAmberGlow,
              enabled = true,
              selected = isSelected
            ),
            modifier = Modifier.testTag("filter_chip_$cat")
          )
        }
      }
    }

    // Section Header for Configured Sources
    item {
      TvSectionHeader(
        title = "Configured Website Sources (${filteredSources.size})",
        subtitle = "Select a source to browse chapters, articles, or download e-books"
      )
    }

    // Website Sources Cards
    items(filteredSources, key = { it.id }) { source ->
      WebsiteSourceItemCard(
        source = source,
        isCompact = isCompact,
        onBrowse = { viewModel.browseWebsiteSource(source) },
        onDelete = if (!source.isBuiltIn) { { viewModel.deleteWebsiteSource(source.id) } } else null
      )
    }
  }
}

@Composable
private fun ActiveWebsitePreviewCard(
  content: WebArticleContent,
  onReadInReader: () -> Unit,
  onDownloadEbook: (WebScrapedEbook) -> Unit,
  onNavigateLink: (String) -> Unit,
  onClose: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(TvSurfaceHighlight)
      .border(1.5.dp, TvAmberGlow, RoundedCornerShape(14.dp))
      .padding(20.dp)
      .testTag("active_website_preview_card")
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
      // Header with close button
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0284C7))
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              Text(
                text = content.siteName.uppercase(),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }

            Text(
              text = "Extracted Page",
              color = TvAmberGlow,
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          Text(
            text = content.title,
            color = TvTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )

          Text(
            text = "Author: ${content.author} • ${content.sourceUrl}",
            color = TvTextMuted,
            fontSize = 12.sp,
            maxLines = 1
          )
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("btn_close_active_website")
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Preview", tint = TvTextSecondary)
        }
      }

      // Action row: Read in Reader
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        TvButton(
          text = "Read in TV Reader",
          icon = Icons.Default.MenuBook,
          onClick = onReadInReader,
          modifier = Modifier.weight(1f),
          testTag = "btn_read_website_article"
        )
      }

      // Downloadable E-Books discovered on page
      if (content.discoveredEbooks.isNotEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(TvSurface)
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "Direct Downloadable E-Books (${content.discoveredEbooks.size})",
            color = TvAmberGlow,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
          )

          content.discoveredEbooks.forEachIndexed { idx, ebook ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(TvSurfaceHighlight)
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                TvFormatBadge(format = ebook.format)
                Column {
                  Text(
                    text = ebook.title,
                    color = TvTextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1
                  )
                  if (ebook.fileSizeText.isNotBlank()) {
                    Text(
                      text = ebook.fileSizeText,
                      color = TvTextMuted,
                      fontSize = 11.sp
                    )
                  }
                }
              }

              TvButton(
                text = "Download",
                icon = Icons.Default.Download,
                onClick = { onDownloadEbook(ebook) },
                testTag = "btn_download_ebook_$idx"
              )
            }
          }
        }
      }

      // Discovered chapters / sublinks for web serials
      if (content.discoveredArticleLinks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Chapters & Related Links",
            color = TvTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
          )

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(content.discoveredArticleLinks.size) { idx ->
              val (linkTitle, linkUrl) = content.discoveredArticleLinks[idx]
              TvFocusableCard(
                onClick = { onNavigateLink(linkUrl) },
                shape = RoundedCornerShape(8.dp),
                backgroundColor = TvSurface,
                modifier = Modifier.testTag("link_chip_$idx")
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(Icons.Default.OpenInNew, contentDescription = null, tint = TvCyanSecondary, modifier = Modifier.size(14.dp))
                  Text(
                    text = linkTitle,
                    color = TvTextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1
                  )
                }
              }
            }
          }
        }
      }

      // Excerpt preview text
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(8.dp))
          .background(TvSurface)
          .padding(12.dp)
      ) {
        Text(
          text = "Article Preview",
          color = TvTextSecondary,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = content.textContent.take(500) + if (content.textContent.length > 500) "...\n\n[Open in TV Reader to read the full chapter]" else "",
          color = TvTextPrimary,
          fontSize = 13.sp,
          lineHeight = 18.sp
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebsiteSourceItemCard(
  source: WebsiteSourceConfig,
  isCompact: Boolean,
  onBrowse: () -> Unit,
  onDelete: (() -> Unit)? = null
) {
  TvFocusableCard(
    onClick = onBrowse,
    modifier = Modifier
      .fillMaxWidth()
      .testTag("website_card_${source.id}")
  ) { isFocused ->
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Box(
          modifier = Modifier
            .size(if (isCompact) 42.dp else 48.dp)
            .clip(CircleShape)
            .background(if (isFocused) TvAmberGlow.copy(alpha = 0.2f) else TvSurfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Language,
            contentDescription = null,
            tint = if (isFocused) TvAmberGlow else TvCyanSecondary,
            modifier = Modifier.size(22.dp)
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              text = source.name,
              color = TvTextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp
            )

            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                  when (source.category) {
                    "Web Serials" -> Color(0xFF7C3AED)
                    "Public Domain" -> Color(0xFF059669)
                    "Articles & Essays" -> Color(0xFF0284C7)
                    else -> Color(0xFFD97706)
                  }
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
              Text(
                text = source.category,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
              )
            }

            if (source.isBuiltIn) {
              Text(
                text = "Featured",
                color = TvAmberGlow,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
              )
            }
          }

          Spacer(modifier = Modifier.height(2.dp))

          Text(
            text = source.url,
            color = TvTextMuted,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )

          if (source.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = source.description,
              color = TvTextSecondary,
              fontSize = 12.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        if (!isCompact) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            TvButton(
              text = "Browse & Extract",
              icon = Icons.Default.Public,
              onClick = onBrowse,
              testTag = "btn_browse_site_${source.id}"
            )

            if (onDelete != null) {
              IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("btn_delete_site_${source.id}")
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Source", tint = Color(0xFFEF4444))
              }
            }
          }
        }
      }

      if (isCompact) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          TvButton(
            text = "Browse & Extract",
            icon = Icons.Default.Public,
            onClick = onBrowse,
            modifier = Modifier.weight(1f),
            testTag = "btn_browse_site_${source.id}"
          )

          if (onDelete != null) {
            IconButton(
              onClick = onDelete,
              modifier = Modifier.testTag("btn_delete_site_${source.id}")
            ) {
              Icon(Icons.Default.Delete, contentDescription = "Delete Source", tint = Color(0xFFEF4444))
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWebsiteSourceDialog(
  onDismiss: () -> Unit,
  onSave: (name: String, url: String, category: String, desc: String) -> Unit
) {
  var nameInput by remember { mutableStateOf("") }
  var urlInput by remember { mutableStateOf("") }
  var categoryInput by remember { mutableStateOf("E-Books") }
  var descInput by remember { mutableStateOf("") }

  val categories = listOf("E-Books", "Web Serials", "Public Domain", "Articles & Essays", "News & Docs")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = TvSurface,
    title = {
      Text(
        text = "Add Website Source",
        color = TvTextPrimary,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp
      )
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "Add any website, online library, web serial hub, or blog to browse and read directly in TV Reader.",
          color = TvTextSecondary,
          fontSize = 13.sp
        )

        OutlinedTextField(
          value = nameInput,
          onValueChange = { nameInput = it },
          label = { Text("Source Name") },
          placeholder = { Text("e.g. Royal Road Fiction, My Personal Blog", color = TvTextMuted) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TvSurfaceHighlight,
            unfocusedContainerColor = TvSurface,
            focusedBorderColor = TvFocusRing,
            unfocusedBorderColor = TvBorderSubtle,
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("input_new_site_name")
        )

        OutlinedTextField(
          value = urlInput,
          onValueChange = { urlInput = it },
          label = { Text("Website or Catalog URL") },
          placeholder = { Text("https://example.com/books", color = TvTextMuted) },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TvSurfaceHighlight,
            unfocusedContainerColor = TvSurface,
            focusedBorderColor = TvFocusRing,
            unfocusedBorderColor = TvBorderSubtle,
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("input_new_site_url")
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Category", color = TvTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            categories.forEach { cat ->
              val isSel = categoryInput == cat
              FilterChip(
                selected = isSel,
                onClick = { categoryInput = cat },
                label = { Text(cat, fontSize = 11.sp, color = if (isSel) TvAmberGlow else TvTextSecondary) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = TvSurfaceHighlight,
                  containerColor = TvSurface
                )
              )
            }
          }
        }

        OutlinedTextField(
          value = descInput,
          onValueChange = { descInput = it },
          label = { Text("Description (Optional)") },
          placeholder = { Text("Notes on content, genres, or updates", color = TvTextMuted) },
          singleLine = false,
          maxLines = 2,
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = TvSurfaceHighlight,
            unfocusedContainerColor = TvSurface,
            focusedBorderColor = TvFocusRing,
            unfocusedBorderColor = TvBorderSubtle,
            focusedTextColor = TvTextPrimary,
            unfocusedTextColor = TvTextPrimary
          ),
          shape = RoundedCornerShape(8.dp),
          modifier = Modifier.fillMaxWidth().testTag("input_new_site_desc")
        )
      }
    },
    confirmButton = {
      TvButton(
        text = "Save Source",
        icon = Icons.Default.Add,
        onClick = {
          if (nameInput.isNotBlank() && urlInput.isNotBlank()) {
            onSave(nameInput.trim(), urlInput.trim(), categoryInput, descInput.trim())
          }
        },
        testTag = "btn_confirm_add_website"
      )
    },
    dismissButton = {
      TvSecondaryButton(
        text = "Cancel",
        onClick = onDismiss,
        testTag = "btn_cancel_add_website"
      )
    }
  )
}

@Composable
private fun UsbAndStorageTab(viewModel: AppViewModel, isCompact: Boolean) {
  val volumes by viewModel.storageVolumes.collectAsState()
  val scannedBooks by viewModel.scannedLocalBooks.collectAsState()
  val isScanning by viewModel.isScanningStorage.collectAsState()
  val hPad = if (isCompact) 16.dp else 24.dp

  // SAF Document Picker (Single File)
  val filePickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      viewModel.importFromContentUri(uri)
    }
  }

  // SAF Directory / USB Tree Picker
  val folderPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocumentTree()
  ) { uri ->
    if (uri != null) {
      viewModel.showFeedback("Folder selected: indexing files...")
      viewModel.importFromContentUri(uri)
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(hPad),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Action Buttons
    item {
      if (isCompact) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          TvButton(
            text = "Pick Single Book",
            icon = Icons.Default.FolderOpen,
            onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "btn_pick_single_book"
          )

          TvSecondaryButton(
            text = "Select USB / Folder (SAF)",
            icon = Icons.Default.Usb,
            onClick = { folderPickerLauncher.launch(null) },
            modifier = Modifier.fillMaxWidth(),
            testTag = "btn_select_usb_tree"
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          TvButton(
            text = "Pick Single Book",
            icon = Icons.Default.FolderOpen,
            onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.weight(1f),
            testTag = "btn_pick_single_book"
          )

          TvSecondaryButton(
            text = "Select USB / Folder (SAF)",
            icon = Icons.Default.Usb,
            onClick = { folderPickerLauncher.launch(null) },
            modifier = Modifier.weight(1f),
            testTag = "btn_select_usb_tree"
          )
        }
      }
    }

    // Storage Volumes List
    item {
      TvSectionHeader(
        title = "Mounted Storage Volumes",
        subtitle = "Internal storage and attached external USB flash drives",
        actionText = "Refresh",
        onActionClick = { viewModel.refreshStorageVolumes() }
      )
    }

    items(volumes, key = { it.id }) { vol ->
      StorageVolumeCard(
        volume = vol,
        isCompact = isCompact,
        onScan = { viewModel.scanVolume(vol) }
      )
    }

    // Auto-Discovery Card
    item {
      TvFocusableCard(
        onClick = { viewModel.autoDiscoverLocalBooks() },
        modifier = Modifier.fillMaxWidth().testTag("btn_auto_discover"),
        shape = RoundedCornerShape(12.dp),
        backgroundColor = TvSurfaceHighlight
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(TvEmeraldAccent.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, tint = TvEmeraldAccent, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Auto-Discovery Scanner", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
              Text("Automatically scans all storage volumes & downloads to index compatible books", color = TvTextSecondary, fontSize = 12.sp)
            }
            if (!isCompact) {
              Spacer(modifier = Modifier.width(12.dp))
              TvButton(
                text = "Run Scan",
                onClick = { viewModel.autoDiscoverLocalBooks() }
              )
            }
          }
          if (isCompact) {
            TvButton(
              text = "Run Auto-Discovery Scan",
              onClick = { viewModel.autoDiscoverLocalBooks() },
              modifier = Modifier.fillMaxWidth()
            )
          }
        }
      }
    }

    // Scanned Files
    if (isScanning) {
      item {
        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = TvAmberGlow)
        }
      }
    } else if (scannedBooks.isNotEmpty()) {
      item {
        TvSectionHeader(
          title = "Scanned E-Books (${scannedBooks.size})",
          subtitle = "Select a file to import and start reading immediately"
        )
      }

      items(scannedBooks) { file ->
        ScannedFileRow(
          file = file,
          onClick = { viewModel.importBookFile(file) }
        )
      }
    }

    // Troubleshooting Guide
    item {
      Spacer(modifier = Modifier.height(8.dp))
      TvSectionHeader(
        title = "USB Drive Troubleshooting Guide",
        subtitle = "Tips for Chromecast with Google TV & Android TV boxes"
      )

      StorageManager.getUsbTroubleshootingAdvice().forEach { (title, advice) ->
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(TvSurface)
            .border(1.dp, TvBorderSubtle, RoundedCornerShape(8.dp))
            .padding(12.dp)
        ) {
          Column {
            Text(title, color = TvAmberGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(advice, color = TvTextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
          }
        }
      }
    }
  }
}

@Composable
private fun StorageVolumeCard(
  volume: StorageVolumeInfo,
  isCompact: Boolean,
  onScan: () -> Unit
) {
  TvFocusableCard(
    onClick = onScan,
    modifier = Modifier.fillMaxWidth().testTag("vol_card_${volume.id}"),
    shape = RoundedCornerShape(10.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (volume.isRemovable) TvEmeraldAccent.copy(alpha = 0.2f) else TvCyanSecondary.copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = if (volume.isRemovable) Icons.Default.Usb else Icons.Default.Folder,
            contentDescription = null,
            tint = if (volume.isRemovable) TvEmeraldAccent else TvCyanSecondary,
            modifier = Modifier.size(22.dp)
          )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(volume.name, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (volume.isRemovable) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(4.dp))
                  .background(TvEmeraldAccent.copy(alpha = 0.2f))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text("USB", color = TvEmeraldAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
              }
            }
          }
          Text(volume.path, color = TvTextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (!isCompact) {
          TvSecondaryButton(
            text = "Scan Drive",
            onClick = onScan
          )
        }
      }
      if (isCompact) {
        TvSecondaryButton(
          text = "Scan Drive",
          onClick = onScan,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
private fun ScannedFileRow(
  file: File,
  onClick: () -> Unit
) {
  val fmt = BookFormat.fromFileName(file.name)
  TvFocusableCard(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(Icons.Default.Download, contentDescription = null, tint = TvAmberGlow, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(file.nameWithoutExtension, color = TvTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(String.format("%.2f MB", file.length() / (1024.0 * 1024.0)), color = TvTextMuted, fontSize = 11.sp)
      }
      TvFormatBadge(format = fmt)
    }
  }
}

@Composable
private fun GutenbergTab(viewModel: AppViewModel, isCompact: Boolean) {
  val curated = remember { viewModel.getCuratedGutenbergBooks() }
  val hPad = if (isCompact) 16.dp else 24.dp

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(hPad),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      TvSectionHeader(
        title = "Project Gutenberg Classics",
        subtitle = "Over 70,000 public domain e-books freely downloadable in-app"
      )
    }

    items(curated, key = { it.id }) { book ->
      GutenbergBookRow(
        book = book,
        isCompact = isCompact,
        onDownload = { viewModel.downloadGutenbergBook(book) }
      )
    }
  }
}

@Composable
private fun GutenbergBookRow(
  book: GutenbergBook,
  isCompact: Boolean,
  onDownload: () -> Unit
) {
  TvFocusableCard(
    onClick = onDownload,
    modifier = Modifier.fillMaxWidth().testTag("gutenberg_book_${book.id}"),
    shape = RoundedCornerShape(10.dp)
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xFF8B5CF6).copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Public, contentDescription = null, tint = Color(0xFFA78BFA), modifier = Modifier.size(22.dp))
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(book.title, color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
          Text(book.author, color = TvTextSecondary, fontSize = 12.sp)
          Text(book.description, color = TvTextMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        if (!isCompact) {
          Spacer(modifier = Modifier.width(10.dp))
          TvButton(
            text = "Download",
            icon = Icons.Default.CloudDownload,
            onClick = onDownload
          )
        }
      }

      if (isCompact) {
        TvButton(
          text = "Download Book",
          icon = Icons.Default.CloudDownload,
          onClick = onDownload,
          modifier = Modifier.fillMaxWidth()
        )
      }
    }
  }
}

@Composable
private fun UrlDownloadTab(viewModel: AppViewModel, isCompact: Boolean) {
  var urlInput by remember { mutableStateOf("") }
  val hPad = if (isCompact) 16.dp else 24.dp

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(hPad),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    TvSectionHeader(
      title = "Download from Direct URL",
      subtitle = "Paste direct link to any EPUB, PDF, CBZ, FB2, or TXT document"
    )

    OutlinedTextField(
      value = urlInput,
      onValueChange = { urlInput = it },
      label = { Text("Direct E-Book URL (e.g. https://.../book.epub)") },
      placeholder = { Text("https://example.com/books/sample.epub", color = TvTextMuted) },
      singleLine = true,
      colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = TvSurfaceHighlight,
        unfocusedContainerColor = TvSurface,
        focusedBorderColor = TvFocusRing,
        unfocusedBorderColor = TvBorderSubtle,
        focusedTextColor = TvTextPrimary,
        unfocusedTextColor = TvTextPrimary
      ),
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.fillMaxWidth().testTag("input_direct_url")
    )

    TvButton(
      text = "Download & Add to Library",
      icon = Icons.Default.CloudDownload,
      onClick = {
        if (urlInput.isNotBlank()) {
          viewModel.downloadFromUrl(urlInput.trim())
          urlInput = ""
        }
      },
      modifier = Modifier.fillMaxWidth(),
      testTag = "btn_download_from_url"
    )
  }
}
