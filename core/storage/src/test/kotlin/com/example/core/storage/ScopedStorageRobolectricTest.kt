package com.example.core.storage

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppResult
import com.example.core.common.DispatcherProvider
import com.example.core.model.CompanyStorageFolder
import com.example.core.model.EntityOwnerType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScopedStorageRobolectricTest {

  private lateinit var context: Context
  private lateinit var storageManager: ScopedStorageManager
  private lateinit var tempSourceFile: File

  private val testDispatchers = object : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Unconfined
    override val io: CoroutineDispatcher = Dispatchers.Unconfined
    override val default: CoroutineDispatcher = Dispatchers.Unconfined
  }

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    storageManager = ScopedStorageManager(context, testDispatchers)
    storageManager.appPrivateRoot.deleteRecursively()
    tempSourceFile = File(context.cacheDir, "sample_contract.txt").apply {
      writeText("RayaCompany Offline Secure Content")
    }
  }

  @After
  fun tearDown() {
    storageManager.appPrivateRoot.deleteRecursively()
    tempSourceFile.delete()
  }

  @Test
  fun `company directories and SHA-256 SAF import work cleanly`() = runBlocking {
    val dirName = storageManager.companyStorageDirName("uuid-test-123")
    val root = storageManager.ensureCompanyDirectories(dirName)
    CompanyStorageFolder.entries.forEach { folder ->
      assertTrue(File(root, folder.folderName).exists())
    }

    val uri = Uri.fromFile(tempSourceFile)
    val result = storageManager.importFromContentUri(
      storageDirName = dirName,
      folder = CompanyStorageFolder.DOCUMENTS,
      sourceUri = uri,
      ownerEntityType = EntityOwnerType.DOCUMENT,
      ownerEntityId = "doc-1",
    )
    assertTrue(result is AppResult.Success)
    val meta = (result as AppResult.Success).data
    assertEquals(64, meta.sha256Hash.length)
    assertTrue(meta.relativePath.startsWith("Documents/"))
    assertTrue(storageManager.resolveCompanyFile(dirName, meta.relativePath).exists())
  }
}
