import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
}

val appVersion = "0.11.0"

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }
    sourceSets {
        val desktopMain by getting
        val desktopTest by getting { dependencies { implementation(kotlin("test")) } }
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

// The season (GameState) is one object mutated in place. Strong skipping compares such parameters by identity and
// would skip redrawing them after an action (the market kept showing old gold and stock).
composeCompiler {
    featureFlags.add(org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag.StrongSkipping.disabled())
}

android {
    // [OWNER: final package name] — placeholder application id
    namespace = "app.qafila.game"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.qafila.game"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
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
            linux { iconFile.set(project.file("icons/icon.png")) }
            windows {
                iconFile.set(project.file("icons/icon.ico"))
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
    jvmArgs("-Djava.awt.headless=true", "-Xmx1536m")
}

tasks.register<JavaExec>("audioCheck") {
    group = "qafila"
    dependsOn("desktopMainClasses")
    val main = kotlin.jvm("desktop").compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.app.AudioCheckKt")
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("generateIcons") {
    group = "qafila"
    description = "Render the procedural app icon to composeApp/icons"
    dependsOn("desktopMainClasses")
    val main = kotlin.jvm("desktop").compilations.getByName("main")
    classpath = files(main.output.allOutputs, main.runtimeDependencyFiles)
    mainClass.set("qafila.app.IconGenKt")
    workingDir = rootProject.projectDir
    jvmArgs("-Djava.awt.headless=true")
}


/**
 * Portable Windows build assembled on any OS: the desktop app jars with Skia's Windows natives, a Windows
 * Java runtime (Temurin JRE zip, verified by checksum before use) and launchers. Installers (.msi/.exe) still
 * need `./gradlew :composeApp:packageMsi` on Windows.
 *   ./gradlew :composeApp:packageWindowsPortable -Pqafila.winJre=/path/OpenJDK21U-jre_x64_windows_hotspot.zip
 */
tasks.register("packageWindowsPortable") {
    group = "qafila"
    dependsOn("desktopJar")
    doLast {
        val jreZip = (project.findProperty("qafila.winJre") as String?)?.let { file(it) }
            ?: error("pass -Pqafila.winJre=<Temurin 21 Windows x64 JRE zip>")
        val root = layout.buildDirectory.dir("windows/Qafila").get().asFile
        delete(root)
        val app = File(root, "app").apply { mkdirs() }
        val runtimeCp = configurations.getByName("desktopRuntimeClasspath")
        val jars = runtimeCp.files
        val linuxSkiko = jars.first { it.name.startsWith("skiko-awt-runtime-linux") }
        val skikoVersion = linuxSkiko.name.removePrefix("skiko-awt-runtime-linux-x64-").removeSuffix(".jar")
        val win = configurations.detachedConfiguration(dependencies.create("org.jetbrains.skiko:skiko-awt-runtime-windows-x64:$skikoVersion")).apply { isTransitive = false }
        copy { from(jars.filter { !it.name.startsWith("skiko-awt-runtime-linux") }); into(app) }
        copy { from(win.files); into(app) }
        copy { from(tasks.named("desktopJar")); into(app) }
        copy { from(zipTree(jreZip)); into(File(root, "runtime-tmp")) }
        val extracted = File(root, "runtime-tmp").listFiles()!!.single()
        extracted.renameTo(File(root, "runtime"))
        delete(File(root, "runtime-tmp"))
        copy { from(rootProject.file("licenses")); into(File(root, "licenses")) }
        copy { from(project.file("icons/icon.ico")); into(root) }
        File(root, "Qafila.bat").writeText(
            "@echo off\r\n" +
            "rem Launches Qafila with the bundled runtime. Saves go to %APPDATA%\\Qafila\r\n" +
            "start \"\" \"%~dp0runtime\\bin\\javaw.exe\" -Xmx512m -XX:+UseSerialGC -Dsun.java2d.uiScale.enabled=true -cp \"%~dp0app\\*\" qafila.app.MainKt\r\n")
        File(root, "README-Windows.txt").writeText(
            "Qafila - Roads of the Peninsula (portable Windows build)\r\n\r\n" +
            "Run Qafila.bat. No installation and no internet needed. Saves: %APPDATA%\\Qafila\r\n" +
            "Handhelds (ROG Ally X): use the controller in gamepad mode; the game reads XInput directly.\r\n" +
            "Bundled Java runtime: Eclipse Temurin (GPLv2 with Classpath Exception), see runtime\\legal.\r\n")
        val out = rootProject.file("dist").apply { mkdirs() }
        ant.withGroovyBuilder { "zip"("destfile" to File(out, "Qafila-$appVersion-windows-x64-portable.zip"), "basedir" to root.parentFile, "includes" to "Qafila/**") }
        println("Windows portable: " + File(out, "Qafila-$appVersion-windows-x64-portable.zip"))
    }
}
