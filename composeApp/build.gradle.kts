import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

val appVersion = "0.9.0"

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    sourceSets {
        val desktopMain by getting
        val jvmCommon by creating { dependsOn(commonMain.get()) }
        androidMain.get().dependsOn(jvmCommon)
        desktopMain.dependsOn(jvmCommon)
        commonMain.dependencies {
            implementation(project(":engine"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
        }
        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.jna)
        }
    }
}

android {
    // [OWNER: final package name] — placeholder application id
    namespace = "app.qafila.game"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.qafila.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = appVersion
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        resources { excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/previous-compilation-data.bin") }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // [OWNER: release signing] — the test build is signed with the local debug key
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

compose.desktop {
    application {
        mainClass = "qafila.app.MainKt"
        jvmArgs += listOf("-Xmx512m", "-XX:+UseSerialGC", "-Dsun.java2d.uiScale.enabled=true")
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = "Qafila"
            packageVersion = appVersion
            description = "Qafila: Roads of the Peninsula"
            vendor = "[OWNER: publisher name]"
            copyright = "© 2026 [OWNER]"
            modules("java.instrument", "jdk.unsupported")
            windows {
                menuGroup = "Qafila"
                dirChooser = true
                shortcut = true
                perUserInstall = true
                upgradeUuid = "5b0f4d0e-7a2c-4d38-9c1e-0a6b2f3e8d41"
            }
        }
        buildTypes.release.proguard { isEnabled.set(false) }
    }
}

compose.resources {
    packageOfResClass = "qafila.app.res"
    generateResClass = always
}

tasks.register<JavaExec>("screenshots") {
    group = "qafila"
    description = "Render real game screens offscreen to PNG"
    dependsOn("desktopMainClasses")
    val main = kotlin.jvm("desktop").compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.app.ShotsKt")
    workingDir = rootProject.projectDir
    jvmArgs("-Djava.awt.headless=true")
}

tasks.register<JavaExec>("audioCheck") {
    group = "qafila"
    dependsOn("desktopMainClasses")
    val main = kotlin.jvm("desktop").compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.app.AudioCheckKt")
    workingDir = rootProject.projectDir
}
