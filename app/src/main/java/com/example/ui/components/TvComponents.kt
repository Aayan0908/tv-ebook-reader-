package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Book
import com.example.data.model.BookFormat
import com.example.ui.theme.TvAmberGlow
import com.example.ui.theme.TvAmberPrimary
import com.example.ui.theme.TvBorderSubtle
import com.example.ui.theme.TvFocusRing
import com.example.ui.theme.TvSurface
import com.example.ui.theme.TvSurfaceHighlight
import com.example.ui.theme.TvSurfaceVariant
import com.example.ui.theme.TvTextMuted
import com.example.ui.theme.TvTextPrimary
import com.example.ui.theme.TvTextSecondary

@Composable
fun TvFocusableCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: RoundedCornerShape = RoundedCornerShape(12.dp),
  backgroundColor: Color = TvSurface,
  focusedBackgroundColor: Color = TvSurfaceHighlight,
  content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.03f else 1.0f,
    animationSpec = tween(durationMillis = 150),
    label = "card_scale"
  )

  Box(
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .scale(scale)
      .shadow(
        elevation = if (isFocused) 12.dp else 2.dp,
        shape = shape,
        spotColor = if (isFocused) TvAmberGlow else Color.Black
      )
      .clip(shape)
      .background(if (isFocused) focusedBackgroundColor else backgroundColor)
      .border(
        width = if (isFocused) 2.5.dp else 1.dp,
        color = if (isFocused) TvFocusRing else TvBorderSubtle,
        shape = shape
      )
      .focusable(interactionSource = interactionSource, enabled = enabled)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(color = TvAmberGlow),
        enabled = enabled,
        onClick = onClick
      )
  ) {
    content(isFocused)
  }
}

@Composable
fun TvButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  testTag: String = "tv_button"
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1.0f,
    animationSpec = tween(durationMillis = 150),
    label = "btn_scale"
  )

  Button(
    onClick = onClick,
    interactionSource = interactionSource,
    colors = ButtonDefaults.buttonColors(
      containerColor = if (isFocused) TvAmberGlow else TvAmberPrimary,
      contentColor = Color(0xFF0F172A)
    ),
    shape = RoundedCornerShape(8.dp),
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .scale(scale)
      .border(
        width = if (isFocused) 2.dp else 0.dp,
        color = if (isFocused) Color.White else Color.Transparent,
        shape = RoundedCornerShape(8.dp)
      )
      .testTag(testTag)
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = text,
      fontWeight = FontWeight.Bold,
      fontSize = 14.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun TvSecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
  testTag: String = "tv_secondary_button"
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isFocused by interactionSource.collectIsFocusedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isFocused) 1.04f else 1.0f,
    animationSpec = tween(durationMillis = 150),
    label = "sec_btn_scale"
  )

  OutlinedButton(
    onClick = onClick,
    interactionSource = interactionSource,
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = if (isFocused) TvSurfaceHighlight else TvSurfaceVariant,
      contentColor = if (isFocused) TvAmberGlow else TvTextPrimary
    ),
    border = ButtonDefaults.outlinedButtonBorder.copy(
      width = if (isFocused) 2.dp else 1.dp,
      brush = Brush.linearGradient(
        listOf(
          if (isFocused) TvFocusRing else TvBorderSubtle,
          if (isFocused) TvAmberGlow else TvBorderSubtle
        )
      )
    ),
    shape = RoundedCornerShape(8.dp),
    modifier = modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .scale(scale)
      .testTag(testTag)
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
    }
    Text(
      text = text,
      fontWeight = FontWeight.SemiBold,
      fontSize = 13.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun TvFormatBadge(format: BookFormat, modifier: Modifier = Modifier) {
  val color = Color(format.badgeColor)
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(4.dp))
      .background(color.copy(alpha = 0.2f))
      .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
      .padding(horizontal = 6.dp, vertical = 2.dp)
  ) {
    Text(
      text = format.displayName,
      color = color,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold
    )
  }
}

@Composable
fun BookCover(
  book: Book,
  modifier: Modifier = Modifier,
  width: Dp = 100.dp,
  height: Dp = 140.dp
) {
  val baseColor = runCatching {
    Color(android.graphics.Color.parseColor(book.coverColorHex))
  }.getOrDefault(Color(0xFF1E293B))

  Box(
    modifier = modifier
      .size(width, height)
      .shadow(6.dp, RoundedCornerShape(6.dp))
      .clip(RoundedCornerShape(6.dp))
      .background(
        Brush.verticalGradient(
          listOf(
            baseColor,
            baseColor.copy(alpha = 0.7f),
            Color(0xFF0A0F1D)
          )
        )
      )
      .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(6.dp))
      .padding(8.dp)
  ) {
    // Book spine line effect
    Box(
      modifier = Modifier
        .width(3.dp)
        .fillMaxSize()
        .background(Color(0x33000000))
        .align(Alignment.CenterStart)
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(start = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      TvFormatBadge(format = book.format)

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = book.title,
        color = Color.White,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.Serif,
        textAlign = TextAlign.Center,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
      )

      Spacer(modifier = Modifier.weight(1f))

      Text(
        text = book.author,
        color = Color(0xCCFFFFFF),
        fontSize = 10.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvSectionHeader(
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
  actionText: String? = null,
  onActionClick: (() -> Unit)? = null
) {
  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp)
  ) {
    val containerWidth = maxWidth
    val isCompact = containerWidth < 460.dp
    if (isCompact && actionText != null && onActionClick != null) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = title,
          color = TvTextPrimary,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold
        )
        if (subtitle != null) {
          Text(
            text = subtitle,
            color = TvTextSecondary,
            fontSize = 12.sp
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        TvSecondaryButton(
          text = actionText,
          onClick = onActionClick,
          testTag = "section_action_${title.lowercase().replace(" ", "_")}"
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = title,
            color = TvTextPrimary,
            fontSize = if (containerWidth < 600.dp) 18.sp else 20.sp,
            fontWeight = FontWeight.Bold
          )
          if (subtitle != null) {
            Text(
              text = subtitle,
              color = TvTextSecondary,
              fontSize = 13.sp
            )
          }
        }

        if (actionText != null && onActionClick != null) {
          TvSecondaryButton(
            text = actionText,
            onClick = onActionClick,
            testTag = "section_action_${title.lowercase().replace(" ", "_")}"
          )
        }
      }
    }
  }
}

/**
 * Focus-traversable list component for Android TV that supports D-pad up/down/select
 * navigation for file and item selection with smooth auto-scroll.
 */
@Composable
fun <T> TvFocusTraversableList(
  items: List<T>,
  onItemSelected: (T) -> Unit,
  modifier: Modifier = Modifier,
  initialSelectedIndex: Int = 0,
  emptyContent: @Composable () -> Unit = {},
  itemContent: @Composable (item: T, index: Int, isFocused: Boolean, isSelected: Boolean) -> Unit
) {
  if (items.isEmpty()) {
    emptyContent()
    return
  }

  var focusedIndex by remember(items) { mutableIntStateOf(initialSelectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))) }
  val listState = rememberLazyListState()
  val focusRequesters = remember(items.size) { List(items.size) { FocusRequester() } }

  // Ensure selected item stays visible when D-pad moves focus
  LaunchedEffect(focusedIndex) {
    if (focusedIndex in items.indices) {
      listState.animateScrollToItem(focusedIndex)
      runCatching { focusRequesters.getOrNull(focusedIndex)?.requestFocus() }
    }
  }

  LazyColumn(
    state = listState,
    modifier = modifier
      .fillMaxWidth()
      .onKeyEvent { keyEvent ->
        if (keyEvent.type == KeyEventType.KeyDown) {
          when (keyEvent.key) {
            Key.DirectionDown -> {
              if (focusedIndex < items.size - 1) {
                focusedIndex++
                true
              } else false
            }
            Key.DirectionUp -> {
              if (focusedIndex > 0) {
                focusedIndex--
                true
              } else false
            }
            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
              if (focusedIndex in items.indices) {
                onItemSelected(items[focusedIndex])
                true
              } else false
            }
            else -> false
          }
        } else false
      }
      .testTag("tv_focus_traversable_list")
  ) {
    itemsIndexed(items) { index, item ->
      val isItemFocused = index == focusedIndex
      val itemFocusRequester = focusRequesters.getOrNull(index) ?: remember { FocusRequester() }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .focusRequester(itemFocusRequester)
          .onFocusChanged { state ->
            if (state.isFocused) {
              focusedIndex = index
            }
          }
          .focusable()
          .clickable {
            focusedIndex = index
            onItemSelected(item)
          }
          .testTag("tv_traversable_item_$index")
      ) {
        itemContent(item, index, isItemFocused, isItemFocused)
      }
    }
  }
}

