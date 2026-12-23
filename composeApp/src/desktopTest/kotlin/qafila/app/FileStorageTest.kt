package qafila.app

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FileStorageTest {
    @Test
    fun namesCannotEscapeTheSaveFolder() {
        val root = Files.createTempDirectory("qafila").toFile()
        val dir = File(root, "saves")
        val st = FileStorage(dir)
        st.write("slot1.json", "keep")
        st.write("mods/pack_ok.json", "{}")
        assertEquals("{}", st.read("mods/pack_ok.json"))
        assertEquals(listOf("pack_ok.json"), st.list("mods"))
        for (bad in listOf("mods/../slot1.json", "../outside.json", "/etc/qafila.json", "mods/../../x.json", "a/b/c.json", "..", "mods/.."))
            assertFailsWith<IllegalArgumentException>(bad) { st.write(bad, "evil") }
        assertEquals("keep", st.read("slot1.json"))
        assertEquals(false, File(root, "outside.json").exists())
        root.deleteRecursively()
    }
}
