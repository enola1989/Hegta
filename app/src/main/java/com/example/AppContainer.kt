package com.example

import android.content.Context
import androidx.room.Room
import com.example.core.common.DefaultDispatcherProvider
import com.example.core.common.DispatcherProvider
import com.example.core.database.CompanySessionManager
import com.example.core.database.CompanyWorkspaceRepository
import com.example.core.database.DocsAndMeetingsRepository
import com.example.core.database.MasterRepository
import com.example.core.database.PeopleAndAssetsRepository
import com.example.core.database.ProjectRepository
import com.example.core.database.ReportExportHelper
import com.example.core.database.ReportsRepository
import com.example.core.database.StrategyAndRiskRepository
import com.example.core.database.master.MasterDatabase
import com.example.core.security.BiometricAuthHelper
import com.example.core.storage.ScopedStorageManager

class AppContainer(context: Context) {
  private val appContext = context.applicationContext

  val dispatchers: DispatcherProvider = DefaultDispatcherProvider()

  val storageManager: ScopedStorageManager = ScopedStorageManager(
    context = appContext,
    dispatchers = dispatchers,
  )

  val masterDatabase: MasterDatabase = Room.databaseBuilder(
    appContext,
    MasterDatabase::class.java,
    storageManager.getMasterDatabaseFile().absolutePath,
  )
    .addCallback(MasterDatabase.foreignKeyCallback)
    .build()

  val companySessionManager: CompanySessionManager = CompanySessionManager(
    context = appContext,
    masterDatabase = masterDatabase,
    storageManager = storageManager,
    dispatchers = dispatchers,
  )

  val masterRepository: MasterRepository = MasterRepository(
    masterDb = masterDatabase,
    storageManager = storageManager,
    sessionManager = companySessionManager,
    dispatchers = dispatchers,
  )

  val companyWorkspaceRepository: CompanyWorkspaceRepository = CompanyWorkspaceRepository(
    sessionManager = companySessionManager,
    masterRepository = masterRepository,
    storageManager = storageManager,
    dispatchers = dispatchers,
  )

  val projectRepository: ProjectRepository = ProjectRepository(
    sessionManager = companySessionManager,
    dispatchers = dispatchers,
  )

  val peopleAndAssetsRepository: PeopleAndAssetsRepository = PeopleAndAssetsRepository(
    sessionManager = companySessionManager,
    storageManager = storageManager,
    dispatchers = dispatchers,
  )

  val docsAndMeetingsRepository: DocsAndMeetingsRepository = DocsAndMeetingsRepository(
    sessionManager = companySessionManager,
    storageManager = storageManager,
    dispatchers = dispatchers,
  )

  val strategyAndRiskRepository: StrategyAndRiskRepository = StrategyAndRiskRepository(
    sessionManager = companySessionManager,
    dispatchers = dispatchers,
  )

  val reportsRepository: ReportsRepository = ReportsRepository(
    sessionManager = companySessionManager,
    dispatchers = dispatchers,
  )

  val reportExportHelper: ReportExportHelper = ReportExportHelper(
    context = appContext,
    dispatchers = dispatchers,
  )

  val biometricAuthHelper: BiometricAuthHelper = BiometricAuthHelper()
}
