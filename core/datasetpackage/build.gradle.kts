// Pure Kotlin module: the signed dataset package format (docs/DATASET_PACKAGE.md).
// Shared by the app (to verify) and tools/dataset-builder (to create and sign).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    api(project(":domain"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bouncycastle.prov)
    testImplementation(libs.junit)
}
