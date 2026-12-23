import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvm {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
            maxHeapSize = "2g"
            testLogging { events("failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL; showStandardStreams = true }
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

tasks.register<JavaExec>("runSim") {
    group = "qafila"
    description = "Headless balance simulation: --args=\"runs=2000 out=balance/report.md\""
    dependsOn("jvmMainClasses")
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.tools.SimKt")
    maxHeapSize = "3g"
    workingDir = rootProject.projectDir
}

tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = "17"
    targetCompatibility = "17"
}

tasks.register<JavaExec>("runTrace") {
    group = "qafila"
    dependsOn("jvmMainClasses")
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.tools.TraceKt")
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("validateMod") {
    group = "qafila"
    description = "Validate JSON content packs: --args=\"pack.json\""
    dependsOn("jvmMainClasses")
    val main = kotlin.jvm().compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.tools.ValidateModKt")
    workingDir = rootProject.projectDir
}
