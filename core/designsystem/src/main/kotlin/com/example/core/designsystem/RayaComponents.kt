package com.example.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.PersianFormatters

@Composable
fun formatAppDigits(text: String): String {
  val mode = LocalNumeralMode.current
  return PersianFormatters.formatDigits(text, mode)
}

@Composable
fun RayaCard(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  accentColor: Color? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val border = if (accentColor != null) {
    BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
  } else {
    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
  }
  val colors = CardDefaults.cardColors(
    containerColor = MaterialTheme.colorScheme.surface,
  )
  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier,
      shape = MaterialTheme.shapes.medium,
      colors = colors,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      content = content,
    )
  } else {
    Card(
      modifier = modifier,
      shape = MaterialTheme.shapes.medium,
      colors = colors,
      border = border,
      elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      content = content,
    )
  }
}

@Composable
fun StatusBadge(
  label: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.extraSmall,
    color = containerColor,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = contentColor,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun MetricTile(
  title: String,
  value: String,
  icon: ImageVector,
  accentColor: Color = MaterialTheme.colorScheme.primary,
  subtitle: String? = null,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  RayaCard(modifier = modifier, onClick = onClick, accentColor = accentColor) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(RayaSpacing.md),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
    ) {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(accentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(22.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formatAppDigits(value),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = formatAppDigits(subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun RayaSearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  testTag: String = "search_field",
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = { Text(placeholder) },
    leadingIcon = {
      Icon(
        imageVector = Icons.Outlined.Search,
        contentDescription = "جست‌وجو",
      )
    },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("${testTag}_clear"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "پاک کردن جست‌وجو",
          )
        }
      }
    },
    shape = MaterialTheme.shapes.medium,
    modifier = modifier
      .fillMaxWidth()
      .testTag(testTag),
  )
}

@Composable
fun RayaLoadingState(
  message: String = "در حال بارگذاری اطلاعات...",
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.md),
      modifier = Modifier.padding(RayaSpacing.lg),
    ) {
      CircularProgressIndicator()
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun RayaEmptyState(
  title: String,
  description: String,
  icon: ImageVector = Icons.Outlined.Inbox,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  actionTestTag: String = "empty_action_button",
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      modifier = Modifier
        .padding(RayaSpacing.xl)
        .fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(36.dp),
        )
      }
      Spacer(modifier = Modifier.height(RayaSpacing.xs))
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(RayaSpacing.xs))
        Button(
          onClick = onAction,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(actionTestTag),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun RayaErrorState(
  message: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(RayaSpacing.sm),
      modifier = Modifier.padding(RayaSpacing.xl),
    ) {
      Icon(
        imageVector = Icons.Outlined.ErrorOutline,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(48.dp),
      )
      Text(
        text = "بروز خطا",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.error,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (onRetry != null) {
        Button(
          onClick = onRetry,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("error_retry_button"),
        ) {
          Text("تلاش مجدد")
        }
      }
    }
  }
}

@Composable
fun AdaptiveTwoPaneLayout(
  modifier: Modifier = Modifier,
  listPane: @Composable () -> Unit,
  detailPane: @Composable () -> Unit,
  showDetailOnCompact: Boolean,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp
    if (isExpanded) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(RayaSpacing.md),
      ) {
        Box(
          modifier = Modifier
            .weight(0.45f)
            .fillMaxHeight(),
        ) {
          listPane()
        }
        Spacer(
          modifier = Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        )
        Box(
          modifier = Modifier
            .weight(0.55f)
            .fillMaxHeight(),
        ) {
          detailPane()
        }
      }
    } else {
      if (showDetailOnCompact) {
        Box(modifier = Modifier.fillMaxSize()) { detailPane() }
      } else {
        Box(modifier = Modifier.fillMaxSize()) { listPane() }
      }
    }
  }
}
