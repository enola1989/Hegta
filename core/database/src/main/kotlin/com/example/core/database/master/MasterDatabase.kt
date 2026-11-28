package com.example.core.database.master

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    CompanyEntity::class,
    CompanyRegistryEntity::class,
    AppSettingEntity::class,
    SecuritySettingsEntity::class,
    BackupHistoryEntity::class,
    SchemaRegistryEntity::class,
  ],
  version = 1,
  exportSchema = true,
)
abstract class MasterDatabase : RoomDatabase() {
  abstract fun companyDao(): MasterCompanyDao
  abstract fun appSettingsDao(): AppSettingsDao
  abstract fun securitySettingsDao(): SecuritySettingsDao
  abstract fun schemaRegistryDao(): SchemaRegistryDao

  companion object {
    const val CURRENT_VERSION = 1

    val foreignKeyCallback = object : Callback() {
      override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        db.execSQL("PRAGMA foreign_keys = ON;")
      }
    }
  }
}
