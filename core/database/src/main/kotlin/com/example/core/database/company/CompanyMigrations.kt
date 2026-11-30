package com.example.core.database.company

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object CompanyDatabaseMigrations {
  val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `projects` (
          `id` TEXT NOT NULL,
          `code` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `manager_person_id` TEXT,
          `manager_label` TEXT NOT NULL,
          `calendar_id` TEXT,
          `start_date_iso` TEXT NOT NULL,
          `planned_end_date_iso` TEXT NOT NULL,
          `actual_end_date_iso` TEXT,
          `priority` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `progress_percent` REAL NOT NULL,
          `progress_mode` TEXT NOT NULL,
          `is_template` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`calendar_id`) REFERENCES `calendars`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_projects_code` ON `projects` (`code`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_calendar_id` ON `projects` (`calendar_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_status_priority_deleted_at` ON `projects` (`status`, `priority`, `deleted_at`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_projects_is_template_deleted_at` ON `projects` (`is_template`, `deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `project_members` (
          `id` TEXT NOT NULL,
          `project_id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `member_label` TEXT NOT NULL,
          `role_title` TEXT NOT NULL,
          `allocation_percent` INTEGER NOT NULL,
          `joined_date_iso` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_project_members_project_id_person_id` ON `project_members` (`project_id`, `person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_project_members_person_id` ON `project_members` (`person_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `phases` (
          `id` TEXT NOT NULL,
          `project_id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `start_date_iso` TEXT NOT NULL,
          `end_date_iso` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `progress_percent` REAL NOT NULL,
          `weight` REAL NOT NULL,
          `sort_order` INTEGER NOT NULL,
          `predecessor_phase_id` TEXT,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`predecessor_phase_id`) REFERENCES `phases`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_phases_project_id_sort_order` ON `phases` (`project_id`, `sort_order`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_phases_predecessor_phase_id` ON `phases` (`predecessor_phase_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_phases_deleted_at` ON `phases` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `work_packages` (
          `id` TEXT NOT NULL,
          `project_id` TEXT NOT NULL,
          `phase_id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `start_date_iso` TEXT NOT NULL,
          `due_date_iso` TEXT NOT NULL,
          `priority` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `weight` REAL NOT NULL,
          `progress_percent` REAL NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`phase_id`) REFERENCES `phases`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_packages_project_id` ON `work_packages` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_packages_phase_id_status` ON `work_packages` (`phase_id`, `status`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_packages_deleted_at` ON `work_packages` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `tasks` (
          `id` TEXT NOT NULL,
          `task_code` TEXT NOT NULL,
          `project_id` TEXT NOT NULL,
          `phase_id` TEXT,
          `work_package_id` TEXT,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `accountable_person_id` TEXT,
          `accountable_label` TEXT NOT NULL,
          `reviewer_person_id` TEXT,
          `reviewer_label` TEXT NOT NULL,
          `start_date_iso` TEXT NOT NULL,
          `due_date_iso` TEXT NOT NULL,
          `actual_end_date_iso` TEXT,
          `priority` TEXT NOT NULL,
          `status_id` TEXT NOT NULL,
          `progress_percent` REAL NOT NULL,
          `weight` REAL NOT NULL,
          `estimated_minutes` INTEGER NOT NULL,
          `actual_minutes` INTEGER NOT NULL,
          `blockers_text` TEXT NOT NULL,
          `expected_output` TEXT NOT NULL,
          `delivered_output` TEXT NOT NULL,
          `is_approved` INTEGER NOT NULL,
          `approved_at` INTEGER,
          `is_template` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`phase_id`) REFERENCES `phases`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`work_package_id`) REFERENCES `work_packages`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_tasks_task_code` ON `tasks` (`task_code`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_project_id_status_id_due_date_iso` ON `tasks` (`project_id`, `status_id`, `due_date_iso`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_phase_id` ON `tasks` (`phase_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_work_package_id` ON `tasks` (`work_package_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_deleted_at` ON `tasks` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `subtasks` (
          `id` TEXT NOT NULL,
          `task_id` TEXT NOT NULL,
          `parent_subtask_id` TEXT,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `assignee_person_id` TEXT,
          `assignee_label` TEXT NOT NULL,
          `status_code` TEXT NOT NULL,
          `weight` REAL NOT NULL,
          `progress_percent` REAL NOT NULL,
          `due_date_iso` TEXT,
          `depth_level` INTEGER NOT NULL,
          `sort_order` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`parent_subtask_id`) REFERENCES `subtasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_subtasks_task_id_parent_subtask_id` ON `subtasks` (`task_id`, `parent_subtask_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_subtasks_parent_subtask_id` ON `subtasks` (`parent_subtask_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_subtasks_deleted_at` ON `subtasks` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `task_dependencies` (
          `id` TEXT NOT NULL,
          `predecessor_task_id` TEXT NOT NULL,
          `successor_task_id` TEXT NOT NULL,
          `dependency_type` TEXT NOT NULL,
          `lag_days` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`predecessor_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`successor_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_task_dependencies_predecessor_task_id_successor_task_id` ON `task_dependencies` (`predecessor_task_id`, `successor_task_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_dependencies_successor_task_id` ON `task_dependencies` (`successor_task_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `task_assignees` (
          `id` TEXT NOT NULL,
          `task_id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `assignee_label` TEXT NOT NULL,
          `role_type` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_task_assignees_task_id_person_id` ON `task_assignees` (`task_id`, `person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_assignees_person_id` ON `task_assignees` (`person_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `task_checklists` (
          `id` TEXT NOT NULL,
          `task_id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `is_checked` INTEGER NOT NULL,
          `weight` REAL NOT NULL,
          `sort_order` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_checklists_task_id_sort_order` ON `task_checklists` (`task_id`, `sort_order`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `task_time_entries` (
          `id` TEXT NOT NULL,
          `task_id` TEXT NOT NULL,
          `person_id` TEXT,
          `worker_label` TEXT NOT NULL,
          `work_date_iso` TEXT NOT NULL,
          `duration_minutes` INTEGER NOT NULL,
          `note` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_time_entries_task_id_work_date_iso` ON `task_time_entries` (`task_id`, `work_date_iso`)")
    }
  }

  val MIGRATION_2_3: Migration = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `people` (
          `id` TEXT NOT NULL,
          `internal_code` TEXT NOT NULL,
          `full_name` TEXT NOT NULL,
          `job_title` TEXT NOT NULL,
          `department_id` TEXT,
          `department_label` TEXT NOT NULL,
          `phone` TEXT NOT NULL,
          `email` TEXT NOT NULL,
          `address` TEXT NOT NULL,
          `hire_date_iso` TEXT NOT NULL,
          `end_date_iso` TEXT,
          `collaboration_status` TEXT NOT NULL,
          `specialties_text` TEXT NOT NULL,
          `job_description` TEXT NOT NULL,
          `direct_manager_person_id` TEXT,
          `direct_manager_label` TEXT NOT NULL,
          `photo_relative_path` TEXT,
          `notes` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`department_id`) REFERENCES `departments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`direct_manager_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_people_internal_code` ON `people` (`internal_code`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_department_id` ON `people` (`department_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_direct_manager_person_id` ON `people` (`direct_manager_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_collaboration_status_deleted_at` ON `people` (`collaboration_status`, `deleted_at`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_people_full_name` ON `people` (`full_name`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `skills` (
          `id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `category` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`)
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_skills_name` ON `skills` (`name`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `person_skills` (
          `id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `skill_id` TEXT NOT NULL,
          `proficiency_level` INTEGER NOT NULL,
          `years_experience` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`skill_id`) REFERENCES `skills`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_person_skills_person_id_skill_id` ON `person_skills` (`person_id`, `skill_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_person_skills_skill_id` ON `person_skills` (`skill_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `qualifications` (
          `id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `issuer` TEXT NOT NULL,
          `obtained_date_iso` TEXT NOT NULL,
          `expiry_date_iso` TEXT,
          `certificate_code` TEXT NOT NULL,
          `notes` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_qualifications_person_id_obtained_date_iso` ON `qualifications` (`person_id`, `obtained_date_iso`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `work_history` (
          `id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `event_type` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `role_or_department` TEXT NOT NULL,
          `related_project_id` TEXT,
          `related_project_label` TEXT NOT NULL,
          `event_date_iso` TEXT NOT NULL,
          `end_date_iso` TEXT,
          `details` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`related_project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_history_person_id_event_date_iso` ON `work_history` (`person_id`, `event_date_iso`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_history_related_project_id` ON `work_history` (`related_project_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `performance_reviews` (
          `id` TEXT NOT NULL,
          `person_id` TEXT NOT NULL,
          `period_label` TEXT NOT NULL,
          `review_date_iso` TEXT NOT NULL,
          `reviewer_label` TEXT NOT NULL,
          `criteria_scores_json` TEXT NOT NULL,
          `overall_score_percent` REAL NOT NULL,
          `strengths` TEXT NOT NULL,
          `improvements` TEXT NOT NULL,
          `summary_notes` TEXT NOT NULL,
          `task_completed_snapshot` INTEGER NOT NULL,
          `task_ontime_snapshot` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_performance_reviews_person_id_review_date_iso` ON `performance_reviews` (`person_id`, `review_date_iso`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `asset_categories` (
          `id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`)
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_asset_categories_name` ON `asset_categories` (`name`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `assets` (
          `id` TEXT NOT NULL,
          `asset_code` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `serial_number` TEXT NOT NULL,
          `category_id` TEXT,
          `category_label` TEXT NOT NULL,
          `brand` TEXT NOT NULL,
          `model` TEXT NOT NULL,
          `technical_specs` TEXT NOT NULL,
          `purchase_or_delivery_date_iso` TEXT NOT NULL,
          `location` TEXT NOT NULL,
          `custodian_person_id` TEXT,
          `custodian_label` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `assigned_project_id` TEXT,
          `assigned_project_label` TEXT NOT NULL,
          `assigned_task_id` TEXT,
          `assigned_task_label` TEXT NOT NULL,
          `photo_relative_path` TEXT,
          `warranty_info` TEXT NOT NULL,
          `warranty_expiry_iso` TEXT,
          `last_service_date_iso` TEXT,
          `next_service_date_iso` TEXT,
          `service_interval_days` INTEGER,
          `notes` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`category_id`) REFERENCES `asset_categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`custodian_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`assigned_project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`assigned_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_assets_asset_code` ON `assets` (`asset_code`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_category_id` ON `assets` (`category_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_custodian_person_id` ON `assets` (`custodian_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_assigned_project_id` ON `assets` (`assigned_project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_assigned_task_id` ON `assets` (`assigned_task_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_status_deleted_at` ON `assets` (`status`, `deleted_at`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_assets_next_service_date_iso` ON `assets` (`next_service_date_iso`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `asset_assignments` (
          `id` TEXT NOT NULL,
          `asset_id` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `task_id` TEXT,
          `task_label` TEXT NOT NULL,
          `person_id` TEXT,
          `person_label` TEXT NOT NULL,
          `assigned_date_iso` TEXT NOT NULL,
          `returned_date_iso` TEXT,
          `condition_notes` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`asset_id`) REFERENCES `assets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_assignments_asset_id_assigned_date_iso` ON `asset_assignments` (`asset_id`, `assigned_date_iso`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_assignments_project_id` ON `asset_assignments` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_assignments_task_id` ON `asset_assignments` (`task_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_assignments_person_id` ON `asset_assignments` (`person_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `asset_maintenance` (
          `id` TEXT NOT NULL,
          `asset_id` TEXT NOT NULL,
          `record_type` TEXT NOT NULL,
          `maintenance_status` TEXT NOT NULL,
          `issue_description` TEXT NOT NULL,
          `reported_date_iso` TEXT NOT NULL,
          `handler_person_id` TEXT,
          `handler_label` TEXT NOT NULL,
          `actions_taken` TEXT NOT NULL,
          `replaced_parts` TEXT NOT NULL,
          `repair_start_date_iso` TEXT,
          `repair_end_date_iso` TEXT,
          `non_financial_cost_note` TEXT NOT NULL,
          `next_scheduled_service_iso` TEXT,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`asset_id`) REFERENCES `assets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`handler_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_maintenance_asset_id_reported_date_iso` ON `asset_maintenance` (`asset_id`, `reported_date_iso`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_maintenance_handler_person_id` ON `asset_maintenance` (`handler_person_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `asset_history` (
          `id` TEXT NOT NULL,
          `asset_id` TEXT NOT NULL,
          `event_title` TEXT NOT NULL,
          `event_date_iso` TEXT NOT NULL,
          `details` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`asset_id`) REFERENCES `assets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_history_asset_id_created_at` ON `asset_history` (`asset_id`, `created_at`)")
    }
  }

  val MIGRATION_3_4: Migration = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `documents` (
          `id` TEXT NOT NULL,
          `document_number` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `document_type` TEXT NOT NULL,
          `doc_date_iso` TEXT NOT NULL,
          `issuer` TEXT NOT NULL,
          `recipient` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `related_person_id` TEXT,
          `related_person_label` TEXT NOT NULL,
          `category` TEXT NOT NULL,
          `tags_json` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `current_version_number` INTEGER NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`related_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_documents_document_number` ON `documents` (`document_number`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_project_id` ON `documents` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_related_person_id` ON `documents` (`related_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_document_type_deleted_at` ON `documents` (`document_type`, `deleted_at`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_documents_doc_date_iso` ON `documents` (`doc_date_iso`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `document_versions` (
          `id` TEXT NOT NULL,
          `document_id` TEXT NOT NULL,
          `version_number` INTEGER NOT NULL,
          `attachment_id` TEXT,
          `change_note` TEXT NOT NULL,
          `created_by_label` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`document_id`) REFERENCES `documents`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`attachment_id`) REFERENCES `attachments`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_document_versions_document_id_version_number` ON `document_versions` (`document_id`, `version_number`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_document_versions_attachment_id` ON `document_versions` (`attachment_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `meetings` (
          `id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `meeting_date_iso` TEXT NOT NULL,
          `start_time_label` TEXT NOT NULL,
          `end_time_label` TEXT NOT NULL,
          `start_time_ms` INTEGER NOT NULL,
          `end_time_ms` INTEGER NOT NULL,
          `location` TEXT NOT NULL,
          `organizer_person_id` TEXT,
          `organizer_label` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `agenda_text` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`organizer_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meetings_project_id` ON `meetings` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meetings_organizer_person_id` ON `meetings` (`organizer_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meetings_meeting_date_iso_status` ON `meetings` (`meeting_date_iso`, `status`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meetings_deleted_at` ON `meetings` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `meeting_attendees` (
          `id` TEXT NOT NULL,
          `meeting_id` TEXT NOT NULL,
          `person_id` TEXT,
          `attendee_label` TEXT NOT NULL,
          `role_title` TEXT NOT NULL,
          `attendance_status` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`meeting_id`) REFERENCES `meetings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meeting_attendees_meeting_id` ON `meeting_attendees` (`meeting_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meeting_attendees_person_id` ON `meeting_attendees` (`person_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `meeting_minutes` (
          `id` TEXT NOT NULL,
          `meeting_id` TEXT NOT NULL,
          `summary_text` TEXT NOT NULL,
          `is_confirmed` INTEGER NOT NULL,
          `confirmed_by_label` TEXT NOT NULL,
          `confirmed_at_ms` INTEGER,
          `approval_note` TEXT NOT NULL,
          `handwritten_note_id` TEXT,
          `approval_signature_id` TEXT,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`meeting_id`) REFERENCES `meetings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_meeting_minutes_meeting_id` ON `meeting_minutes` (`meeting_id`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `meeting_decisions` (
          `id` TEXT NOT NULL,
          `meeting_id` TEXT NOT NULL,
          `decision_text` TEXT NOT NULL,
          `action_item_title` TEXT NOT NULL,
          `responsible_person_id` TEXT,
          `responsible_label` TEXT NOT NULL,
          `due_date_iso` TEXT,
          `converted_task_id` TEXT,
          `status` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`meeting_id`) REFERENCES `meetings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`responsible_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`converted_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meeting_decisions_meeting_id_created_at` ON `meeting_decisions` (`meeting_id`, `created_at`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meeting_decisions_responsible_person_id` ON `meeting_decisions` (`responsible_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_meeting_decisions_converted_task_id` ON `meeting_decisions` (`converted_task_id`)")
    }
  }

  val MIGRATION_4_5: Migration = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `objectives` (
          `id` TEXT NOT NULL,
          `scope` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `start_date_iso` TEXT NOT NULL,
          `due_date_iso` TEXT NOT NULL,
          `priority` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `progress_percent` REAL NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`owner_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_objectives_project_id` ON `objectives` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_objectives_owner_person_id` ON `objectives` (`owner_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_objectives_scope_status_deleted_at` ON `objectives` (`scope`, `status`, `deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `kpis` (
          `id` TEXT NOT NULL,
          `objective_id` TEXT NOT NULL,
          `name` TEXT NOT NULL,
          `definition` TEXT NOT NULL,
          `unit` TEXT NOT NULL,
          `target_value` REAL NOT NULL,
          `current_value` REAL NOT NULL,
          `attainment_percent` REAL NOT NULL,
          `direction` TEXT NOT NULL,
          `measurement_period` TEXT NOT NULL,
          `calculation_method` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`objective_id`) REFERENCES `objectives`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`owner_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_kpis_objective_id` ON `kpis` (`objective_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_kpis_owner_person_id` ON `kpis` (`owner_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_kpis_deleted_at` ON `kpis` (`deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `kpi_records` (
          `id` TEXT NOT NULL,
          `kpi_id` TEXT NOT NULL,
          `recorded_date_iso` TEXT NOT NULL,
          `period_label` TEXT NOT NULL,
          `actual_value` REAL NOT NULL,
          `note` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`kpi_id`) REFERENCES `kpis`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_kpi_records_kpi_id_recorded_date_iso` ON `kpi_records` (`kpi_id`, `recorded_date_iso`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `risks` (
          `id` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `probability_score` INTEGER NOT NULL,
          `impact_score` INTEGER NOT NULL,
          `risk_level` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `mitigation_plan` TEXT NOT NULL,
          `response_plan` TEXT NOT NULL,
          `status` TEXT NOT NULL,
          `identified_date_iso` TEXT NOT NULL,
          `review_date_iso` TEXT,
          `converted_task_id` TEXT,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`owner_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`converted_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_risks_project_id` ON `risks` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_risks_owner_person_id` ON `risks` (`owner_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_risks_converted_task_id` ON `risks` (`converted_task_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_risks_risk_level_status_deleted_at` ON `risks` (`risk_level`, `status`, `deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `issues` (
          `id` TEXT NOT NULL,
          `project_id` TEXT,
          `project_label` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `reported_date_iso` TEXT NOT NULL,
          `owner_person_id` TEXT,
          `owner_label` TEXT NOT NULL,
          `severity` TEXT NOT NULL,
          `due_date_iso` TEXT,
          `status` TEXT NOT NULL,
          `converted_task_id` TEXT,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          `deleted_at` INTEGER,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`owner_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
          FOREIGN KEY(`converted_task_id`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_issues_project_id` ON `issues` (`project_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_issues_owner_person_id` ON `issues` (`owner_person_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_issues_converted_task_id` ON `issues` (`converted_task_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_issues_severity_status_deleted_at` ON `issues` (`severity`, `status`, `deleted_at`)")

      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `corrective_actions` (
          `id` TEXT NOT NULL,
          `issue_id` TEXT,
          `risk_id` TEXT,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `responsible_person_id` TEXT,
          `responsible_label` TEXT NOT NULL,
          `due_date_iso` TEXT,
          `completed_date_iso` TEXT,
          `status` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          `updated_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`issue_id`) REFERENCES `issues`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`risk_id`) REFERENCES `risks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
          FOREIGN KEY(`responsible_person_id`) REFERENCES `people`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_corrective_actions_issue_id` ON `corrective_actions` (`issue_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_corrective_actions_risk_id` ON `corrective_actions` (`risk_id`)")
      db.execSQL("CREATE INDEX IF NOT EXISTS `index_corrective_actions_responsible_person_id` ON `corrective_actions` (`responsible_person_id`)")
    }
  }

  val MIGRATION_5_6: Migration = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `project_roles` (
          `id` TEXT NOT NULL,
          `project_id` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `created_at` INTEGER NOT NULL,
          PRIMARY KEY(`id`),
          FOREIGN KEY(`project_id`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
        )
        """.trimIndent(),
      )
      db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_project_roles_project_id_title` ON `project_roles` (`project_id`, `title`)")

      db.execSQL(
        """
        INSERT OR IGNORE INTO `project_roles` (`id`, `project_id`, `title`, `created_at`)
        SELECT 'role:' || `project_id` || ':' || TRIM(`role_title`),
               `project_id`,
               TRIM(`role_title`),
               MAX(`created_at`)
        FROM `project_members`
        WHERE TRIM(`role_title`) != ''
        GROUP BY `project_id`, TRIM(`role_title`)
        """.trimIndent(),
      )

      db.execSQL(
        "ALTER TABLE `task_assignees` ADD COLUMN `project_role_title` TEXT NOT NULL DEFAULT ''",
      )
    }
  }

  val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
}
