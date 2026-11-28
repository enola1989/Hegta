package com.example.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityUnitTest {

  @Test
  fun `PinHasher verifies matching secret and rejects wrong secret`() {
    val derived = PinHasher.hashSecret("482910".toCharArray())
    assertTrue(
      PinHasher.verifySecret(
        "482910".toCharArray(),
        derived.hashBase64,
        derived.saltBase64,
        derived.iterations,
      ),
    )
    assertFalse(
      PinHasher.verifySecret(
        "482911".toCharArray(),
        derived.hashBase64,
        derived.saltBase64,
        derived.iterations,
      ),
    )
  }

  @Test
  fun `PathSafetyValidator rejects path traversal and absolute paths`() {
    val root = Files.createTempDirectory("company_root").toFile()
    try {
      val safe = PathSafetyValidator.resolveSafeChild(root, "Files/report.pdf")
      assertTrue(safe.canonicalPath.startsWith(root.canonicalPath))

      var threwTraversal = false
      try {
        PathSafetyValidator.resolveSafeChild(root, "../other_company/company.db")
      } catch (_: IllegalArgumentException) {
        threwTraversal = true
      }
      assertTrue("Expected traversal to throw", threwTraversal)

      var threwAbs = false
      try {
        PathSafetyValidator.resolveSafeChild(root, "/etc/passwd")
      } catch (_: IllegalArgumentException) {
        threwAbs = true
      }
      assertTrue("Expected absolute path to throw", threwAbs)
    } finally {
      root.deleteRecursively()
    }
  }
}
