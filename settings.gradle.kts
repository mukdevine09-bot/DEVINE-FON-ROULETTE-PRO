pluginManagement {
    repositories {
        google()
        mavenCentral()
        // Maven Central mirror fallback for transient repository resolution failures.
        maven { url = uri("https://repo1.maven.org/maven2") }
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Maven Central mirror fallback for transient repository resolution failures.
        maven { url = uri("https://repo1.maven.org/maven2") }
    }
}

rootProject.name = "DevineFonRoulettePro"
include(":app")
