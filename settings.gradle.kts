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
        // why: nobody publishes the engine for Android. engine/build.sh builds it from its source
        maven(uri("engine")) { content { includeGroup("com.cleanzip.engine") } }
    }
}
if (fileTree("engine/com") { include("**/*.aar", "**/*.jar") }.files.size < 2) {
    throw GradleException("7-Zip is not built yet. Run engine/build.sh once.")
}
rootProject.name = "CleanFolder"
include(":app")
