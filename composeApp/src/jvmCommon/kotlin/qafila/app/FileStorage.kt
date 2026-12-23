package qafila.app

import java.io.File
import java.io.FileOutputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Atomic file storage: write to a temp file, fsync, keep the previous version as .bak, then atomically
 * move into place. A crash mid-write can never corrupt the existing file or any other slot.
 */
class FileStorage(private val dir: File) : Storage {
    init { dir.mkdirs() }

    override val location: String get() = dir.absolutePath

    /** Only plain relative names (optionally one sub-folder) inside the save folder; never `..` or absolute paths. */
    private fun f(name: String): File {
        require(SAFE_NAME.matches(name) && name.split('/').none { it == "." || it == ".." }) { "unsafe storage name: $name" }
        val file = File(dir, name)
        require(file.canonicalPath.startsWith(dir.canonicalPath + File.separator)) { "storage name escapes the save folder: $name" }
        return file
    }

    private companion object { val SAFE_NAME = Regex("[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)?") }

    override fun read(name: String): String? {
        val file = f(name)
        return try { if (file.exists()) file.readText(Charsets.UTF_8) else null } catch (e: Exception) { null }
    }

    override fun write(name: String, text: String) {
        val target = f(name)
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".tmp")
        FileOutputStream(tmp).use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
            out.flush()
            out.fd.sync()
        }
        if (target.exists()) {
            try { Files.copy(target.toPath(), File(target.parentFile, target.name + ".bak").toPath(), StandardCopyOption.REPLACE_EXISTING) } catch (_: Exception) {}
        }
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    override fun delete(name: String) {
        f(name).delete(); File(dir, "$name.bak").delete(); File(dir, "$name.tmp").delete()
    }

    override fun exists(name: String): Boolean = f(name).exists()

    override fun list(folder: String): List<String> =
        File(dir, folder).listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") && !it.name.endsWith(".bak") }?.map { it.name }?.sorted() ?: emptyList()
}
