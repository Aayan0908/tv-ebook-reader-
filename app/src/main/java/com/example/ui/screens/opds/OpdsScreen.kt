package com.example.ui.screens.opds

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OpdsBookEntry
import com.example.data.model.OpdsFeed
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvButton
import com.example.ui.components.TvFocusableCard
import com.example.ui.components.TvFormatBadge
import com.example.ui.components.TvSecondaryButton
import com.example.ui.components.rememberWindowSize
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

@Composable
fun OpdsScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  BackHandler { viewModel.navigateBack() }

  val feeds by viewModel.opdsFeeds.collectAsState()
  val books by viewModel.opdsBooks.collectAsState()
  val isLoading by viewModel.isLoadingOpds.collectAsState()

  var selectedFeed by remember { mutableStateOf<OpdsFeed?>(null) }
  var showAddModal by remember { mutableStateOf(false) }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("opds_screen")
  ) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Header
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
                .testTag("opds_back_button")
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TvTextPrimary)
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Calibre & OPDS Catalogs",
                color = TvTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = "Home Calibre library & public OPDS catalogs",
                color = TvTextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          TvButton(
            text = "Add Server",
            icon = Icons.Default.Add,
            onClick = { showAddModal = true },
            modifier = Modifier.fillMaxWidth(),
            testTag = "btn_add_opds"
          )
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
            modifier = Modifier
              .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("opds_back_button")
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TvTextPrimary)
          }

          Spacer(modifier = Modifier.width(8.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Calibre Server & OPDS Catalogs",
              color = TvTextPrimary,
              fontSize = 20.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Connect to your home Calibre library or public OPDS e-book catalogs",
              color = TvTextSecondary,
              fontSize = 12.sp
            )
          }

          TvButton(
            text = "Add Server",
            icon = Icons.Default.Add,
            onClick = { showAddModal = true },
            testTag = "btn_add_opds"
          )
        }
      }

      // Feeds Strip
      if (isCompact || feeds.size > 3) {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          contentPadding = PaddingValues(horizontal = hPad, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(feeds, key = { it.id }) { f ->
            val isSelected = selectedFeed?.id == f.id
            TvFocusableCard(
              onClick = {
                selectedFeed = f
                viewModel.loadOpdsFeed(f)
              },
              modifier = Modifier.width(210.dp),
              shape = RoundedCornerShape(10.dp),
              backgroundColor = if (isSelected) TvSurfaceHighlight else TvSurface
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Dns, contentDescription = null, tint = if (isSelected) TvAmberGlow else TvCyanSecondary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(f.name, color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(f.url, color = TvTextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace)
              }
            }
          }
        }
      } else {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = hPad, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          feeds.forEach { f ->
            val isSelected = selectedFeed?.id == f.id
            TvFocusableCard(
              onClick = {
                selectedFeed = f
                viewModel.loadOpdsFeed(f)
              },
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(10.dp),
              backgroundColor = if (isSelected) TvSurfaceHighlight else TvSurface
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Dns, contentDescription = null, tint = if (isSelected) TvAmberGlow else TvCyanSecondary, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(f.name, color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(f.url, color = TvTextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = FontFamily.Monospace)
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Books List from Feed
      if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator(color = TvAmberGlow)
        }
      } else if (books.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(if (isCompact) 24.dp else 40.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Dns, contentDescription = null, tint = TvTextMuted, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text("Select an OPDS Server above to browse books", color = TvTextPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Or add your personal Calibre server (default port 8080)", color = TvTextSecondary, fontSize = 12.sp)
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(horizontal = hPad, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          items(books, key = { it.id }) { b ->
            OpdsBookRow(
              entry = b,
              isCompact = isCompact,
              onDownload = {
                if (b.downloadUrl != null) {
                  viewModel.downloadFromUrl(b.downloadUrl)
                } else {
                  viewModel.showFeedback("No direct acquisition link found for this entry.")
                }
              }
            )
          }
        }
      }
    }
  }

  // Add OPDS Server Dialog
  if (showAddModal) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("http://192.168.0.:8080/opds") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { showAddModal = false },
      containerColor = TvSurface,
      title = {
        Text("Add OPDS / Calibre Server", color = TvTextPrimary, fontWeight = FontWeight.Bold)
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Server Name (e.g. My Calibre)") },
            singleLine = true,
            colors = opdsFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("OPDS Feed URL") },
            singleLine = true,
            colors = opdsFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = user,
            onValueChange = { user = it },
            label = { Text("Username (if password protected)") },
            singleLine = true,
            colors = opdsFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("Password") },
            singleLine = true,
            colors = opdsFieldColors(),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        TvButton(
          text = "Save Server",
          onClick = {
            if (name.isNotBlank() && url.isNotBlank()) {
              viewModel.saveOpdsFeed(
                OpdsFeed(name = name.trim(), url = url.trim(), username = user.trim(), password = pass)
              )
              showAddModal = false
            }
          }
        )
      },
      dismissButton = {
        TextButton(onClick = { showAddModal = false }) {
          Text("Cancel", color = TvTextSecondary)
        }
      }
    )
  }
}

@Composable
private fun OpdsBookRow(
  entry: OpdsBookEntry,
  isCompact: Boolean = false,
  onDownload: () -> Unit
) {
  TvFocusableCard(
    onClick = onDownload,
    modifier = Modifier.fillMaxWidth().testTag("opds_entry_${entry.id}"),
    shape = RoundedCornerShape(10.dp)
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
              .size(40.dp)
              .clip(CircleShape)
              .background(Color(0xFF3B82F6).copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
          ) {
            Icon(Icons.Default.Book, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(20.dp))
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = entry.title,
                color = TvTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
              )
              Spacer(modifier = Modifier.width(8.dp))
              TvFormatBadge(format = entry.format)
            }
            Text(
              text = entry.author,
              color = TvTextSecondary,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (entry.summary.isNotBlank()) {
          Text(
            text = entry.summary,
            color = TvTextMuted,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
        TvButton(
          text = "Download",
          icon = Icons.Default.CloudDownload,
          onClick = onDownload,
          modifier = Modifier.fillMaxWidth()
        )
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xFF3B82F6).copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Default.Book, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(22.dp))
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = entry.title,
              color = TvTextPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 15.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            TvFormatBadge(format = entry.format)
          }
          Text(
            text = entry.author,
            color = TvTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (entry.summary.isNotBlank()) {
            Text(
              text = entry.summary,
              color = TvTextMuted,
              fontSize = 11.sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        TvButton(
          text = "Download",
          icon = Icons.Default.CloudDownload,
          onClick = onDownload
        )
      }
    }
  }
}

@Composable
private fun opdsFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = TvSurfaceHighlight,
  unfocusedContainerColor = TvSurfaceVariant,
  focusedBorderColor = TvFocusRing,
  unfocusedBorderColor = TvBorderSubtle,
  focusedTextColor = TvTextPrimary,
  unfocusedTextColor = TvTextPrimary
)
