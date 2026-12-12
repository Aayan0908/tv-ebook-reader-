package com.example.ui.screens.stats

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppWindowSize
import com.example.ui.components.TvFocusableCard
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
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary
import com.example.viewmodel.AppViewModel

@Composable
fun ReadingStatsScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier
) {
  BackHandler {
    viewModel.navigateBack()
  }

  val stats by viewModel.readingStats.collectAsState()
  var selectedDay by remember { mutableStateOf<Pair<String, Int>?>(null) }

  val barAnim = remember { Animatable(0f) }
  LaunchedEffect(Unit) {
    barAnim.animateTo(1f, animationSpec = tween(durationMillis = 600))
  }

  @OptIn(ExperimentalLayoutApi::class)
  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(TvBackground)
      .testTag("reading_stats_screen")
  ) {
    val isCompact = rememberWindowSize() == AppWindowSize.COMPACT
    val hPad = if (isCompact) 16.dp else 24.dp

    Column(modifier = Modifier.fillMaxSize()) {
      // Top Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = hPad, vertical = if (isCompact) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = { viewModel.navigateBack() },
          modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("stats_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = TvTextPrimary
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Reading Stats & Activity",
            color = TvTextPrimary,
            fontSize = if (isCompact) 19.sp else 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "Track reading velocity, books completed, and session analytics",
            color = TvTextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = hPad, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
      ) {
        // 4 Main Metric KPI Cards
        item {
          val totalHours = stats.totalReadingTimeMinutes / 60
          val remainingMinutes = stats.totalReadingTimeMinutes % 60
          val timeDisplay = if (totalHours > 0) "${totalHours}h ${remainingMinutes}m" else "${remainingMinutes}m"

          if (isCompact) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                StatKpiCard(
                  title = "Reading Time",
                  value = timeDisplay,
                  subtitle = "+45m this week",
                  icon = Icons.Default.Schedule,
                  accentColor = TvAmberGlow,
                  modifier = Modifier.weight(1f),
                  testTag = "kpi_reading_time"
                )
                StatKpiCard(
                  title = "Books Completed",
                  value = "${stats.booksCompletedCount}",
                  subtitle = "Goal: 10 books",
                  icon = Icons.Default.CheckCircle,
                  accentColor = TvEmeraldAccent,
                  modifier = Modifier.weight(1f),
                  testTag = "kpi_books_completed"
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                StatKpiCard(
                  title = "Avg Pages / Session",
                  value = "${stats.averagePagesPerSession.toInt()} pgs",
                  subtitle = "${stats.totalPagesRead} total pages",
                  icon = Icons.Default.Speed,
                  accentColor = TvCyanSecondary,
                  modifier = Modifier.weight(1f),
                  testTag = "kpi_avg_pages"
                )
                StatKpiCard(
                  title = "Reading Streak",
                  value = "${stats.currentStreakDays} Days",
                  subtitle = "Active streak",
                  icon = Icons.Default.LocalFireDepartment,
                  accentColor = TvRoseAccent,
                  modifier = Modifier.weight(1f),
                  testTag = "kpi_reading_streak"
                )
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              StatKpiCard(
                title = "Reading Time",
                value = timeDisplay,
                subtitle = "+45m this week",
                icon = Icons.Default.Schedule,
                accentColor = TvAmberGlow,
                modifier = Modifier.weight(1f),
                testTag = "kpi_reading_time"
              )
              StatKpiCard(
                title = "Books Completed",
                value = "${stats.booksCompletedCount}",
                subtitle = "Goal: 10 books",
                icon = Icons.Default.CheckCircle,
                accentColor = TvEmeraldAccent,
                modifier = Modifier.weight(1f),
                testTag = "kpi_books_completed"
              )
              StatKpiCard(
                title = "Avg Pages / Session",
                value = "${stats.averagePagesPerSession.toInt()} pgs",
                subtitle = "${stats.totalPagesRead} total pages",
                icon = Icons.Default.Speed,
                accentColor = TvCyanSecondary,
                modifier = Modifier.weight(1f),
                testTag = "kpi_avg_pages"
              )
              StatKpiCard(
                title = "Reading Streak",
                value = "${stats.currentStreakDays} Days",
                subtitle = "Active streak",
                icon = Icons.Default.LocalFireDepartment,
                accentColor = TvRoseAccent,
                modifier = Modifier.weight(1f),
                testTag = "kpi_reading_streak"
              )
            }
          }
        }

        // Daily Reading Activity Interactive Bar Chart
        item {
          Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = TvSurface),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(TvBorderSubtle, TvAmberGlow.copy(alpha = 0.4f)))),
            modifier = Modifier.fillMaxWidth().testTag("stats_activity_chart_card")
          ) {
            Column(modifier = Modifier.padding(if (isCompact) 14.dp else 18.dp)) {
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Column {
                  Text(
                    text = "Weekly Reading Velocity (Minutes)",
                    color = TvTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                  )
                  Text(
                    text = selectedDay?.let { "${it.first}: ${it.second} minutes read" } ?: "Tap or hover bars to inspect daily minutes",
                    color = if (selectedDay != null) TvAmberGlow else TvTextMuted,
                    fontSize = 12.sp
                  )
                }

                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(TvAmberGlow.copy(alpha = 0.15f))
                    .border(1.dp, TvAmberGlow.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Text("Daily Goal: 45m", color = TvAmberGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              // Canvas Bar Chart
              val dailyEntries = stats.dailyMinutes.entries.toList()
              val maxMinutes = (dailyEntries.maxOfOrNull { it.value } ?: 60).coerceAtLeast(60).toFloat()

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(180.dp)
              ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                  val chartHeight = size.height - 30.dp.toPx()
                  val totalBars = dailyEntries.size.coerceAtLeast(1)
                  val preferredWidth = if (isCompact) 22.dp.toPx() else 32.dp.toPx()
                  val barWidth = preferredWidth.coerceAtMost(size.width / (totalBars * 1.6f))
                  val spacing = (size.width - (barWidth * totalBars)) / (totalBars + 1)

                // Draw 45m Goal dashed baseline
                val goalY = chartHeight - (chartHeight * (45f / maxMinutes))
                drawLine(
                  color = Color(0x55F59E0B),
                  start = Offset(0f, goalY),
                  end = Offset(size.width, goalY),
                  strokeWidth = 1.5.dp.toPx()
                )

                dailyEntries.forEachIndexed { index, entry ->
                  val x = spacing + index * (barWidth + spacing)
                  val barHeightRatio = (entry.value / maxMinutes) * barAnim.value
                  val barHeight = chartHeight * barHeightRatio
                  val y = chartHeight - barHeight

                  val isSelected = selectedDay?.first == entry.key
                  val brush = Brush.verticalGradient(
                    listOf(
                      if (isSelected) Color(0xFFFDE68A) else TvAmberGlow,
                      if (isSelected) TvAmberGlow else TvAmberPrimary
                    )
                  )

                  drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                  )
                }
              }

              // Clickable overlay buttons for days
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceAround
              ) {
                dailyEntries.forEach { entry ->
                  val isSelected = selectedDay?.first == entry.key
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(4.dp))
                      .clickable {
                        selectedDay = if (selectedDay?.first == entry.key) null else (entry.key to entry.value)
                      }
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    Text(
                      text = entry.key,
                      color = if (isSelected) TvAmberGlow else TvTextSecondary,
                      fontSize = 11.sp,
                      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Format Distribution and Milestones
      item {
        val formatCard: @Composable (Modifier) -> Unit = { cardMod ->
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = TvSurface),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(TvBorderSubtle, TvCyanSecondary.copy(alpha = 0.3f)))),
            modifier = cardMod
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text("Document Format Distribution", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Spacer(modifier = Modifier.height(12.dp))

              stats.formatBreakdown.forEach { (format, pct) ->
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(format, color = TvTextSecondary, fontSize = 12.sp)
                    Text("$pct%", color = TvAmberGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (format == "EPUB") TvAmberGlow else if (format == "PDF") TvRoseAccent else TvCyanSecondary,
                    trackColor = TvSurfaceVariant
                  )
                }
              }
            }
          }
        }

        val badgesCard: @Composable (Modifier) -> Unit = { cardMod ->
          Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = TvSurface),
            border = CardDefaults.outlinedCardBorder().copy(brush = Brush.horizontalGradient(listOf(TvBorderSubtle, TvEmeraldAccent.copy(alpha = 0.3f)))),
            modifier = cardMod
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Text("Reading Badges & Milestones", color = TvTextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
              Spacer(modifier = Modifier.height(10.dp))

              listOf(
                Triple("7-Day Reading Streak", "Read every day this past week", Icons.Default.LocalFireDepartment),
                Triple("Library Pioneer", "Indexed local storage and SMB network books", Icons.Default.MenuBook),
                Triple("Night Owl Reader", "Completed 3 late evening reading sessions", Icons.Default.AutoAwesome)
              ).forEach { (badge, desc, icon) ->
                Row(
                  modifier = Modifier.padding(vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(TvEmeraldAccent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                  ) {
                    Icon(icon, contentDescription = null, tint = TvEmeraldAccent, modifier = Modifier.size(18.dp))
                  }
                  Spacer(modifier = Modifier.width(10.dp))
                  Column {
                    Text(badge, color = TvTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(desc, color = TvTextMuted, fontSize = 10.sp)
                  }
                }
              }
            }
          }
        }

        if (isCompact) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            formatCard(Modifier.fillMaxWidth())
            badgesCard(Modifier.fillMaxWidth())
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            formatCard(Modifier.weight(1f))
            badgesCard(Modifier.weight(1f))
          }
        }
      }
      }
    }
  }
}

@Composable
private fun StatKpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  testTag: String = "stat_kpi_card"
) {
  TvFocusableCard(
    onClick = {},
    modifier = modifier.testTag(testTag),
    shape = RoundedCornerShape(12.dp)
  ) { isFocused ->
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = value,
        color = TvTextPrimary,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold
      )

      Text(
        text = title,
        color = TvTextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium
      )

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = subtitle,
        color = accentColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}
