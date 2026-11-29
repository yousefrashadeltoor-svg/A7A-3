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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Dayflow"

include(
    ":app",
    ":core:domain",
    ":core:data",
    ":core:designsystem",
    ":core:i18n",
    ":core:platform",
    ":feature:today",
    ":feature:calendar",
    ":feature:alarms",
    ":feature:library",
    ":feature:review",
    ":feature:settings",
    ":feature:onboarding",
    ":widgets",
    ":tile",
    ":tools:verify",
    ":benchmark",
    ":assets-seasons",
    ":assets-art",
)
