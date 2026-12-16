// Offline dataset builder (desktop/CI tool — never shipped inside the app).
// Turns a licensed, documented source package into a validated content.db
// whose schema is exactly the one exported by Room in core/database/schemas.
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    application
    `java-test-fixtures`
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

application {
    mainClass.set("com.sanad.hadith.tools.builder.MainKt")
}

// The Room schema export is the single source of truth for the table layout.
sourceSets["main"].resources.srcDir(rootProject.file("core/database/schemas"))

tasks.named<JavaExec>("run") {
    // Relative --input/--output paths are resolved from the repository root.
    workingDir = rootDir
}

dependencies {
    implementation(project(":core:arabic"))
    api(project(":core:datasetpackage"))
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.sqlite.jdbc)
    testFixturesImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
