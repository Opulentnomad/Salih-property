plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.sanad.hadith.data"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    api(project(":domain"))
    implementation(project(":core:database"))
    implementation(project(":core:arabic"))
    api(project(":core:datasetpackage"))
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // Builds a NEUTRAL fixture database (never shipped) to test queries end-to-end.
    testImplementation(project(":tools:dataset-builder"))
    testImplementation(testFixtures(project(":tools:dataset-builder")))
}
