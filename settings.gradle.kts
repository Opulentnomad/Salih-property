rootProject.name = "Qafila"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        // mirrors of Maven Central: a flaky 404 on one host falls through to the next
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        maven("https://repo1.maven.org/maven2/")
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        maven("https://repo1.maven.org/maven2/")
    }
}

include(":engine")
include(":composeApp")
