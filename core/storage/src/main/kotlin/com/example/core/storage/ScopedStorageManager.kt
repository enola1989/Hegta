package com.example.core.storage

import android.content.Context
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.common.UuidGenerator
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.EntityOwnerType
import com.example.core.model.StoredFileMetadata
import com.example.core.security.PathSafetyValidator
import com.example.core.security.SafeLogger
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest

class ScopedStorageManager(
  private val context: Context,
  private val dispatchers: DispatcherProvider,
) {
  companion object {
    private const val ROOT_FOLDER = "AppPrivateStorage"
    private const val COMPANIES_FOLDER = "Companies"
    private const val MASTER_DB_NAME = "master.db"
    private const val COMPANY_DB_NAME = "company.db"
    private const val MIN_REQUIRED_FREE_BYTES = 10L * 1024L * 1024L // 10 MB safety margin
  }

  val appPrivateRoot: File
    get() = File(context.filesDir, ROOT_FOLDER).apply { if (!exists()) mkdirs() }

  val companiesRoot: File
    get() = File(appPrivateRoot, COMPANIES_FOLDER).apply { if (!exists()) mkdirs() }

  fun getMasterDatabaseFile(): File = File(appPrivateRoot, MASTER_DB_NAME)

  fun companyStorageDirName(companyUuid: String): String {
    val cleanId = PathSafetyValidator.sanitizeFileName(companyUuid, "unknown")
    return "company_$cleanId"
  }

  fun getCompanyRootDir(storageDirName: String): File {
    val dir = PathSafetyValidator.resolveSafeChild(companiesRoot, storageDirName)
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  fun ensureCompanyDirectories(storageDirName: String): File {
    val root = getCompanyRootDir(storageDirName)
    CompanyStorageFolder.entries.forEach { folder ->
      val sub = PathSafetyValidator.resolveSafeChild(root, folder.folderName)
      if (!sub.exists()) sub.mkdirs()
    }
    return root
  }

  fun getCompanyDatabaseFile(storageDirName: String): File {
    val root = ensureCompanyDirectories(storageDirName)
    return PathSafetyValidator.resolveSafeChild(root, COMPANY_DB_NAME)
  }

  fun resolveCompanyFile(storageDirName: String, relativePath: String): File {
    val root = getCompanyRootDir(storageDirName)
    return PathSafetyValidator.resolveSafeChild(root, relativePath)
  }

  suspend fun importFromContentUri(
    storageDirName: String,
    folder: CompanyStorageFolder,
    sourceUri: Uri,
    ownerEntityType: EntityOwnerType,
    ownerEntityId: String,
    category: String = "عمومی",
  ): AppResult<StoredFileMetadata> = withContext(dispatchers.io) {
    var tempFile: File? = null
    try {
      val root = ensureCompanyDirectories(storageDirName)
      val stat = StatFs(root.absolutePath)
      val freeBytes = stat.availableBytes
      if (stat.blockCountLong > 0L && freeBytes < MIN_REQUIRED_FREE_BYTES) {
        return@withContext AppResult.Error("فضای ذخیره‌سازی دستگاه کافی نیست")
      }

      val (originalName, declaredSize) = resolveUriDisplayInfo(sourceUri)
      if (stat.blockCountLong > 0L && declaredSize > 0 && declaredSize > freeBytes - MIN_REQUIRED_FREE_BYTES) {
        return@withContext AppResult.Error("حجم فایل بیش از فضای آزاد دستگاه است")
      }

      val sanitizedOriginal = PathSafetyValidator.sanitizeFileName(originalName, "document")
      val fileId = UuidGenerator.newId()
      val storedName = "${fileId}_$sanitizedOriginal"
      val relativePath = "${folder.folderName}/$storedName"
      val targetFile = PathSafetyValidator.resolveSafeChild(root, relativePath)
      val parentDir = targetFile.parentFile ?: return@withContext AppResult.Error("مسیر ذخیره‌سازی نامعتبر است")
      if (!parentDir.exists()) parentDir.mkdirs()

      tempFile = File(parentDir, ".tmp_$storedName")
      val digest = MessageDigest.getInstance("SHA-256")
      var totalBytes = 0L

      val inputStream = context.contentResolver.openInputStream(sourceUri)
        ?: return@withContext AppResult.Error("امکان خواندن فایل انتخاب‌شده وجود ندارد")

      inputStream.use { input ->
        FileOutputStream(tempFile).use { output ->
          val buffer = ByteArray(8192)
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            digest.update(buffer, 0, read)
            output.write(buffer, 0, read)
            totalBytes += read
          }
          output.fd.sync()
        }
      }

      if (!tempFile.renameTo(targetFile)) {
        tempFile.copyTo(targetFile, overwrite = true)
        tempFile.delete()
      }

      val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
      val mimeType = context.contentResolver.getType(sourceUri) ?: "application/octet-stream"
      val now = System.currentTimeMillis()

      AppResult.Success(
        StoredFileMetadata(
          id = fileId,
          ownerEntityType = ownerEntityType,
          ownerEntityId = ownerEntityId,
          originalName = originalName,
          storedName = storedName,
          relativePath = relativePath,
          mimeType = mimeType,
          sizeBytes = totalBytes,
          sha256Hash = sha256,
          versionNumber = 1,
          category = category,
          createdAtMs = now,
          updatedAtMs = now,
        ),
      )
    } catch (e: Exception) {
      tempFile?.delete()
      SafeLogger.error("Scoped file import failed", e::class.simpleName)
      AppResult.Error("خطا در وارد کردن فایل به فضای امن شرکت")
    }
  }

  suspend fun exportToContentUri(
    storageDirName: String,
    relativePath: String,
    targetUri: Uri,
  ): AppResult<Unit> = withContext(dispatchers.io) {
    try {
      val sourceFile = resolveCompanyFile(storageDirName, relativePath)
      if (!sourceFile.exists()) {
        return@withContext AppResult.Error("فایل در مخزن شرکت یافت نشد")
      }
      val outputStream = context.contentResolver.openOutputStream(targetUri)
        ?: return@withContext AppResult.Error("امکان نوشتن در مسیر مقصد وجود ندارد")

      outputStream.use { output ->
        FileInputStream(sourceFile).use { input ->
          input.copyTo(output, bufferSize = 8192)
        }
        output.flush()
      }
      AppResult.Success(Unit)
    } catch (e: Exception) {
      SafeLogger.error("Scoped file export failed", e::class.simpleName)
      AppResult.Error("خطا در خروجی گرفتن از فایل")
    }
  }

  suspend fun deleteCompanyFile(
    storageDirName: String,
    relativePath: String,
  ): Boolean = withContext(dispatchers.io) {
    try {
      val file = resolveCompanyFile(storageDirName, relativePath)
      !file.exists() || file.delete()
    } catch (e: Exception) {
      SafeLogger.error("Scoped file delete failed", e::class.simpleName)
      false
    }
  }

  suspend fun deleteCompanyDirectory(storageDirName: String): Boolean = withContext(dispatchers.io) {
    try {
      val dir = PathSafetyValidator.resolveSafeChild(companiesRoot, storageDirName)
      if (dir.exists()) dir.deleteRecursively() else true
    } catch (e: Exception) {
      SafeLogger.error("Company directory cleanup failed", e::class.simpleName)
      false
    }
  }

  suspend fun getCompanyStorageUsageBytes(storageDirName: String): Long = withContext(dispatchers.io) {
    try {
      val dir = getCompanyRootDir(storageDirName)
      dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } catch (_: Exception) {
      0L
    }
  }

  private fun resolveUriDisplayInfo(uri: Uri): Pair<String, Long> {
    var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    var size = -1L
    try {
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (nameIdx >= 0) {
            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
          }
          if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
            size = cursor.getLong(sizeIdx)
          }
        }
      }
    } catch (_: Exception) {
      // Fallback to URI segment
    }
    return displayName to size
  }
}
