package com.example.core.model

enum class CompanyStorageFolder(val folderName: String) {
  FILES("Files"),
  DOCUMENTS("Documents"),
  NOTES("Notes"),
  SIGNATURES("Signatures"),
  BACKUPS("Backups"),
}

enum class EntityOwnerType {
  COMPANY_LOGO,
  COMPANY_BADGE,
  DOCUMENT,
  TASK,
  MEETING,
  PERSON,
  ASSET,
  NOTE,
}

data class StoredFileMetadata(
  val id: String,
  val ownerEntityType: EntityOwnerType,
  val ownerEntityId: String,
  val originalName: String,
  val storedName: String,
  val relativePath: String,
  val mimeType: String,
  val sizeBytes: Long,
  val sha256Hash: String,
  val versionNumber: Int = 1,
  val category: String = "عمومی",
  val createdAtMs: Long,
  val updatedAtMs: Long,
)
