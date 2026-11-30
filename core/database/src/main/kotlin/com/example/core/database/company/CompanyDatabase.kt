package com.example.core.database.company

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    CompanyProfileEntity::class,
    DepartmentEntity::class,
    AttachmentEntity::class,
    CalendarEntity::class,
    HolidayEntity::class,
    WorkScheduleEntity::class,
    ActivityLogEntity::class,
    ProjectEntity::class,
    ProjectMemberEntity::class,
    ProjectRoleEntity::class,
    PhaseEntity::class,
    WorkPackageEntity::class,
    TaskEntity::class,
    SubtaskEntity::class,
    TaskDependencyEntity::class,
    TaskAssigneeEntity::class,
    TaskChecklistEntity::class,
    TaskTimeEntryEntity::class,
    PersonEntity::class,
    SkillEntity::class,
    PersonSkillEntity::class,
    QualificationEntity::class,
    WorkHistoryEntity::class,
    PerformanceReviewEntity::class,
    AssetCategoryEntity::class,
    AssetEntity::class,
    AssetAssignmentEntity::class,
    AssetMaintenanceEntity::class,
    AssetHistoryEntity::class,
    DocumentEntity::class,
    DocumentVersionEntity::class,
    MeetingEntity::class,
    MeetingAttendeeEntity::class,
    MeetingMinutesEntity::class,
    MeetingDecisionEntity::class,
    ObjectiveEntity::class,
    KpiEntity::class,
    KpiRecordEntity::class,
    RiskEntity::class,
    IssueEntity::class,
    CorrectiveActionEntity::class,
  ],
  version = 6,
  exportSchema = true,
)
abstract class CompanyDatabase : RoomDatabase() {
  abstract fun companyProfileDao(): CompanyProfileDao
  abstract fun departmentDao(): DepartmentDao
  abstract fun attachmentDao(): AttachmentDao
  abstract fun calendarDao(): CompanyCalendarDao
  abstract fun activityLogDao(): ActivityLogDao

  abstract fun projectDao(): ProjectDao
  abstract fun projectMemberDao(): ProjectMemberDao
  abstract fun projectRoleDao(): ProjectRoleDao
  abstract fun phaseDao(): PhaseDao
  abstract fun workPackageDao(): WorkPackageDao
  abstract fun taskDao(): TaskDao
  abstract fun subtaskDao(): SubtaskDao
  abstract fun taskDependencyDao(): TaskDependencyDao
  abstract fun taskAssigneeDao(): TaskAssigneeDao
  abstract fun taskChecklistDao(): TaskChecklistDao
  abstract fun taskTimeEntryDao(): TaskTimeEntryDao

  abstract fun personDao(): PersonDao
  abstract fun skillDao(): SkillDao
  abstract fun personSkillDao(): PersonSkillDao
  abstract fun qualificationDao(): QualificationDao
  abstract fun workHistoryDao(): WorkHistoryDao
  abstract fun performanceReviewDao(): PerformanceReviewDao
  abstract fun assetCategoryDao(): AssetCategoryDao
  abstract fun assetDao(): AssetDao
  abstract fun assetAssignmentDao(): AssetAssignmentDao
  abstract fun assetMaintenanceDao(): AssetMaintenanceDao
  abstract fun assetHistoryDao(): AssetHistoryDao

  abstract fun documentDao(): DocumentDao
  abstract fun documentVersionDao(): DocumentVersionDao
  abstract fun meetingDao(): MeetingDao
  abstract fun meetingAttendeeDao(): MeetingAttendeeDao
  abstract fun meetingMinutesDao(): MeetingMinutesDao
  abstract fun meetingDecisionDao(): MeetingDecisionDao

  abstract fun objectiveDao(): ObjectiveDao
  abstract fun kpiDao(): KpiDao
  abstract fun kpiRecordDao(): KpiRecordDao
  abstract fun riskDao(): RiskDao
  abstract fun issueDao(): IssueDao
  abstract fun correctiveActionDao(): CorrectiveActionDao

  companion object {
    const val CURRENT_VERSION = 6

    val foreignKeyCallback = object : Callback() {
      override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        db.execSQL("PRAGMA foreign_keys = ON;")
      }
    }
  }
}
