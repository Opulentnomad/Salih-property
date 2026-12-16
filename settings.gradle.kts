pluginManagement {
    repositories {
        google()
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

rootProject.name = "SANAD"

include(":app")
include(":core:designsystem")
include(":core:database")
include(":core:arabic")
include(":core:datasetpackage")
include(":tools:dataset-builder")
include(":domain")
include(":data")
