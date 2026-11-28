pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "Hegta"

include(":app")
include(":core:model")
include(":core:common")
include(":core:calendar")
include(":core:designsystem")
include(":core:security")
include(":core:storage")
include(":core:database")
include(":feature:company")
include(":feature:projects")
include(":feature:people_assets")
include(":feature:docs_meetings")
include(":feature:operations")
