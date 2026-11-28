package com.example.core.security

import java.io.File

object PathSafetyValidator {

  fun sanitizeFileName(rawName: String, fallback: String = "file"): String {
    val base = rawName.substringAfterLast('/').substringAfterLast('\\')
    val cleaned = base
      .replace(Regex("[^a-zA-Z0-9._\\-\\u0600-\\u06FF ]"), "_")
      .trim()
      .trimStart('.')
    return if (cleaned.isBlank()) fallback else cleaned.take(100)
  }

  fun resolveSafeChild(rootDir: File, relativePath: String): File {
    require(relativePath.isNotBlank()) { "Relative path must not be blank" }
    require(!relativePath.startsWith("/") && !relativePath.startsWith("\\")) {
      "Absolute paths are prohibited"
    }
    require(!relativePath.contains("..")) {
      "Path traversal segments are prohibited"
    }
    val rootCanonical = rootDir.canonicalFile
    val candidate = File(rootCanonical, relativePath).canonicalFile
    val rootPrefix = rootCanonical.path.let {
      if (it.endsWith(File.separator)) it else it + File.separator
    }
    require(candidate.path.startsWith(rootPrefix)) {
      "Resolved path escapes company storage root"
    }
    return candidate
  }
}
