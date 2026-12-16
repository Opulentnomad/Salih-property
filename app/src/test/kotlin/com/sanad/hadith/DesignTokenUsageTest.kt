package com.sanad.hadith

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the design system: colour literals may only appear in
 * core/designsystem/.../theme/SanadPalette.kt. Everything else must use tokens.
 */
class DesignTokenUsageTest {
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    @Test
    fun noColourLiteralsOutsideThePalette() {
        val colourLiteral = Regex("""Color\(\s*0x[0-9A-Fa-f]{6,8}|Color\.(Red|Green|Blue|Black|White|Yellow|Cyan|Magenta|Gray)\b""")
        val offenders = root.walkTopDown()
            .onEnter { it.name !in setOf("build", ".gradle", ".git", "test") }
            .filter { it.isFile && it.extension == "kt" && it.name != "SanadPalette.kt" }
            .filter { colourLiteral.containsMatchIn(it.readText()) }
            .map { it.relativeTo(root).path }
            .toList()
        assertTrue("Colour literals outside SanadPalette.kt: $offenders", offenders.isEmpty())
    }

    @Test
    fun xmlBrandColoursMatchThePalette() {
        val xml = File(root, "core/designsystem/src/main/res/values/colors.xml").readText()
        for (hex in listOf("#153D32", "#245747", "#EDE8DA", "#C5A66B", "#252B28")) {
            assertTrue("$hex missing from colors.xml", xml.contains(hex))
        }
    }
}
