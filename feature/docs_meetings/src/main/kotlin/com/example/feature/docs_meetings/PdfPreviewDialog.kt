package com.example.feature.docs_meetings

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NavigateBefore
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.common.PersianFormatters
import com.example.core.designsystem.LocalNumeralMode
import com.example.core.designsystem.RayaSpacing
import com.example.core.designsystem.formatAppDigits
import com.example.core.model.StoredFileMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun OfflineFilePreviewDialog(
  metadata: StoredFileMetadata,
  resolvedFile: File?,
  onExportRequested: (StoredFileMetadata) -> Unit,
  onDismiss: () -> Unit,
) {
  val numeralMode = LocalNumeralMode.current
  val isPdf = metadata.mimeType.equals("application/pdf", ignoreCase = true) ||
    metadata.originalName.endsWith(".pdf", ignoreCase = true)
  val isImage = metadata.mimeType.startsWith("image/", ignoreCase = true)
  val isText = metadata.mimeType.startsWith("text/", ignoreCase = true) ||
    metadata.originalName.endsWith(".txt", ignoreCase = true) ||
    metadata.originalName.endsWith(".json", ignoreCase = true) ||
    metadata.originalName.endsWith(".csv", ignoreCase = true) ||
    metadata.originalName.endsWith(".md", ignoreCase = true)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = metadata.originalName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${PersianFormatters.formatFileSize(metadata.sizeBytes, numeralMode)} • ${
            PersianFormatters.isolateLtr(metadata.mimeType)
          }",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      if (resolvedFile == null || !resolvedFile.exists()) {
        Text("فایل در مسیر اختصاصی شرکت یافت نشد.")
      } else when {
        isPdf -> OfflinePdfViewerContent(file = resolvedFile)
        isImage -> {
          AsyncImage(
            model = resolvedFile,
            contentDescription = metadata.originalName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 180.dp, max = 380.dp),
          )
        }
        isText -> {
          val previewText = remember(resolvedFile.absolutePath) {
            runCatching {
              resolvedFile.inputStream().use { stream ->
                val buffer = ByteArray(32_768)
                val read = stream.read(buffer)
                if (read <= 0) "فایل متنی خالی است." else String(buffer, 0, read, Charsets.UTF_8)
              }
            }.getOrDefault("خطا در خواندن محتوای فایل متنی.")
          }
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 360.dp)
              .verticalScroll(rememberScrollState()),
          ) {
            Text(
              text = previewText,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(RayaSpacing.sm),
            )
          }
        }
        else -> {
          Column(verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs)) {
            Text(
              text = "پیش‌نمایش مستقیم برای این نوع فایل پشتیبانی نمی‌شود؛ می‌توانید فایل را با نام اصلی از مخزن شرکت ذخیره کنید.",
              style = MaterialTheme.typography.bodySmall,
            )
            Text(
              text = "SHA-256: ${PersianFormatters.isolateLtr(metadata.sha256Hash.take(24))}…",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    },
    confirmButton = {
      OutlinedButton(
        onClick = { onExportRequested(metadata) },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("خروجی فایل (SAF)")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("بستن")
      }
    },
  )
}

@Composable
private fun OfflinePdfViewerContent(file: File) {
  var pageIndex by remember(file.absolutePath) { mutableIntStateOf(0) }
  var pageCount by remember(file.absolutePath) { mutableIntStateOf(0) }
  var zoomFactor by remember(file.absolutePath) { mutableFloatStateOf(1f) }
  var renderedBitmap by remember(file.absolutePath) { mutableStateOf<Bitmap?>(null) }
  var renderError by remember(file.absolutePath) { mutableStateOf<String?>(null) }
  var isLoading by remember(file.absolutePath) { mutableStateOf(true) }

  var pfdHolder by remember(file.absolutePath) { mutableStateOf<ParcelFileDescriptor?>(null) }
  var rendererHolder by remember(file.absolutePath) { mutableStateOf<PdfRenderer?>(null) }

  DisposableEffect(file.absolutePath) {
    val openResult = runCatching {
      val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
      val renderer = PdfRenderer(pfd)
      pfdHolder = pfd
      rendererHolder = renderer
      pageCount = renderer.pageCount
    }
    if (openResult.isFailure) {
      renderError = "فایل PDF معتبر نیست یا امکان باز کردن آن وجود ندارد."
      isLoading = false
    }
    onDispose {
      renderedBitmap?.recycle()
      renderedBitmap = null
      runCatching { rendererHolder?.close() }
      runCatching { pfdHolder?.close() }
      rendererHolder = null
      pfdHolder = null
    }
  }

  LaunchedEffect(rendererHolder, pageIndex, zoomFactor) {
    val renderer = rendererHolder ?: return@LaunchedEffect
    if (renderer.pageCount <= 0) {
      renderError = "فایل PDF بدون صفحه است."
      isLoading = false
      return@LaunchedEffect
    }
    isLoading = true
    renderError = null
    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
    val bmpResult = withContext(Dispatchers.IO) {
      runCatching {
        renderer.openPage(safeIndex).use { page ->
          val targetWidth = (page.width * 1.5f * zoomFactor).toInt().coerceIn(240, 2200)
          val targetHeight = (page.height * 1.5f * zoomFactor).toInt().coerceIn(240, 3000)
          val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
          Canvas(bitmap).drawColor(Color.WHITE)
          page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          bitmap
        }
      }
    }
    if (bmpResult.isSuccess) {
      renderedBitmap?.recycle()
      renderedBitmap = bmpResult.getOrNull()
    } else {
      renderError = "خطا در رندر صفحه PDF."
    }
    isLoading = false
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(RayaSpacing.xs),
  ) {
    if (pageCount > 0) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { if (pageIndex > 0) pageIndex -= 1 },
            enabled = pageIndex > 0,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_prev_page"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.NavigateBefore, contentDescription = "صفحه قبل")
          }
          Text(
            text = formatAppDigits("صفحه ${pageIndex + 1} از $pageCount"),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.testTag("pdf_page_indicator"),
          )
          IconButton(
            onClick = { if (pageIndex < pageCount - 1) pageIndex += 1 },
            enabled = pageIndex < pageCount - 1,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("pdf_next_page"),
          ) {
            Icon(Icons.AutoMirrored.Outlined.NavigateNext, contentDescription = "صفحه بعد")
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { zoomFactor = (zoomFactor - 0.25f).coerceAtLeast(0.75f) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Outlined.ZoomOut, contentDescription = "کوچک‌نمایی")
          }
          IconButton(
            onClick = { zoomFactor = (zoomFactor + 0.25f).coerceAtMost(2.0f) },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Outlined.ZoomIn, contentDescription = "بزرگ‌نمایی")
          }
        }
      }
    }

    when {
      renderError != null -> Text(
        text = renderError!!,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
      )
      isLoading && renderedBitmap == null -> Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      renderedBitmap != null -> {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp, max = 380.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .horizontalScroll(rememberScrollState())
            .verticalScroll(rememberScrollState()),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            bitmap = renderedBitmap!!.asImageBitmap(),
            contentDescription = "صفحه ${pageIndex + 1}",
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(RayaSpacing.xs),
          )
        }
      }
    }
  }
}
