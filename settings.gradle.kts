pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
        // why: nobody publishes the engine for Android. engine/README.md says how it was built
        maven(uri("engine")) { content { includeGroup("com.cleanzip.engine") } }
    }
}
rootProject.name = "CleanZip"
include(":app")
