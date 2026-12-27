pluginManagement {
    gradlePluginPortal()
    google()
    mavenCentral()
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PegasusAI"
include(":app")
