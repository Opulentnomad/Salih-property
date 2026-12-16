package com.sanad.hadith.core.datasetpackage

import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetCheckStep.CHECKSUM
import com.sanad.hadith.domain.dataset.DatasetCheckStep.FILE
import com.sanad.hadith.domain.dataset.DatasetCheckStep.MANIFEST
import com.sanad.hadith.domain.dataset.DatasetCheckStep.SIGNATURE
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.domain.integrity.ChecksumResult
import com.sanad.hadith.domain.integrity.DatasetChecksumVerifier
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * A dataset package is a ZIP file with exactly three entries, in this order:
 *  1. package.json — the description ([PackageManifest]),
 *  2. package.sig  — Base64 Ed25519 signature of the exact bytes of package.json,
 *  3. content.db   — the SQLite database written by tools/dataset-builder.
 */
object PackageFormat {
    const val MANIFEST_ENTRY = "package.json"
    const val SIGNATURE_ENTRY = "package.sig"
    const val CONTENT_ENTRY = "content.db"
    const val FILE_EXTENSION = "sanad"
    const val MAX_MANIFEST_BYTES = 64 * 1024
    const val MAX_SIGNATURE_BYTES = 1024
    const val MAX_CONTENT_BYTES = 1024L * 1024 * 1024
}

/** Result of [PackageReader.read]: the signature and the content checksum have been verified. */
class VerifiedPackage(val manifest: PackageManifest, val manifestBytes: ByteArray, val signature: ByteArray, val key: TrustedKey)

object PackageReader {
    private fun fail(step: DatasetCheckStep, why: String): Nothing = throw DatasetRejected(step, why)

    /**
     * Reads a package and writes its content.db to [contentOut], checking, in order:
     * the file structure, the signature (against [trustedKeys] only), the signed description,
     * then the exact size and SHA-256 of content.db. Throws [DatasetRejected] at the first failure.
     * [contentOut] may be partly written when this throws: the caller deletes it.
     */
    fun read(input: InputStream, trustedKeys: List<TrustedKey>, contentOut: File): VerifiedPackage = try {
        val tail = TailKeepingInputStream(input)
        ZipInputStream(BufferedInputStream(tail)).use { zip ->
            expectEntry(zip, PackageFormat.MANIFEST_ENTRY)
            val manifestBytes = readSmall(zip, PackageFormat.MAX_MANIFEST_BYTES) ?: fail(FILE, "package.json is too large")
            expectEntry(zip, PackageFormat.SIGNATURE_ENTRY)
            val sigText = readSmall(zip, PackageFormat.MAX_SIGNATURE_BYTES) ?: fail(SIGNATURE, "package.sig is too large")

            // 1. Signature, before anything in the description is believed.
            val signature = try {
                Base64.getDecoder().decode(sigText.toString(Charsets.US_ASCII).trim())
            } catch (e: IllegalArgumentException) {
                fail(SIGNATURE, "package.sig is not Base64")
            }
            if (signature.isEmpty()) fail(SIGNATURE, "the package is not signed")
            if (trustedKeys.isEmpty()) fail(SIGNATURE, "no trusted signing key is configured in this app")
            val key = trustedKeys.firstOrNull { Ed25519Keys.verify(it.publicKey, manifestBytes, signature) }
                ?: fail(SIGNATURE, "the signature does not match any trusted key")

            // 2. The signed description.
            val manifest = PackageManifest.parse(manifestBytes)
            if (manifest.keyId != key.id) fail(MANIFEST, "key_id does not name the key that signed the package")

            // 3. content.db: exact size and SHA-256 from the signed description.
            expectEntry(zip, PackageFormat.CONTENT_ENTRY)
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            contentOut.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > manifest.contentSize) fail(CHECKSUM, "content.db is larger than declared")
                    digest.update(buf, 0, n)
                    out.write(buf, 0, n)
                }
                out.fd.sync()
            }
            if (total != manifest.contentSize) fail(CHECKSUM, "content.db has $total bytes, ${manifest.contentSize} declared")
            val actual = Hex.encode(digest.digest())
            // The expected value comes from the SIGNED description, never from the database file itself.
            val verdict = DatasetChecksumVerifier { _, _ -> manifest.contentSha256 }.verifyHash(manifest.datasetId, manifest.datasetVersion, actual)
            if (verdict != ChecksumResult.Verified) fail(CHECKSUM, "SHA-256 of content.db differs from the signed value")
            if (zip.nextEntry != null) fail(FILE, "the package contains extra files")
            // The file must end with a complete ZIP directory for exactly three entries (no cut-off file).
            tail.drain()
            if (!tail.endsWithDirectoryOf(3)) fail(FILE, "the package file is incomplete")
            VerifiedPackage(manifest, manifestBytes, signature, key)
        }
    } catch (e: DatasetRejected) {
        throw e
    } catch (e: IOException) {
        fail(FILE, "the file is damaged or incomplete (${e.javaClass.simpleName})")
    } catch (e: IllegalArgumentException) {
        fail(FILE, "the file is not a valid package")
    }

    /** Checks a description and its signature again (used before rolling back to a kept dataset). */
    fun verifySignedManifest(manifestBytes: ByteArray, signature: ByteArray, trustedKeys: List<TrustedKey>): Pair<PackageManifest, TrustedKey> {
        val key = trustedKeys.firstOrNull { Ed25519Keys.verify(it.publicKey, manifestBytes, signature) }
            ?: fail(SIGNATURE, "the stored description is no longer signed by a trusted key")
        val m = PackageManifest.parse(manifestBytes)
        if (m.keyId != key.id) fail(MANIFEST, "key_id does not name the key that signed the package")
        return m to key
    }

    private fun expectEntry(zip: ZipInputStream, name: String) {
        val e = zip.nextEntry ?: fail(FILE, "$name is missing")
        if (e.name != name || e.isDirectory) fail(FILE, "expected $name, found '${e.name.take(80)}'")
    }

    private fun readSmall(input: InputStream, limit: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        while (true) {
            val n = input.read(buf)
            if (n < 0) return out.toByteArray()
            if (out.size() + n > limit) return null
            out.write(buf, 0, n)
        }
    }
}

object PackageWriter {
    /** Writes a package for [contentDb], filling in its size and SHA-256 and signing with [privateKey]. */
    fun write(contentDb: File, manifest: PackageManifest, privateKey: ByteArray, out: OutputStream): PackageManifest {
        val digest = MessageDigest.getInstance("SHA-256")
        contentDb.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) }
        }
        val publicKey = Ed25519Keys.publicKeyOf(privateKey)
        val final = manifest.copy(contentSize = contentDb.length(), contentSha256 = Hex.encode(digest.digest()), keyId = Ed25519Keys.keyId(publicKey))
        val manifestBytes = final.toJsonBytes()
        val signature = Base64.getEncoder().encodeToString(Ed25519Keys.sign(privateKey, manifestBytes)).toByteArray(Charsets.US_ASCII)
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry(PackageFormat.MANIFEST_ENTRY)); zip.write(manifestBytes); zip.closeEntry()
            zip.putNextEntry(ZipEntry(PackageFormat.SIGNATURE_ENTRY)); zip.write(signature); zip.closeEntry()
            zip.putNextEntry(ZipEntry(PackageFormat.CONTENT_ENTRY)); contentDb.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
        }
        return final
    }
}

/** Passes bytes through and remembers the last ones read, to check how the file ends. */
private class TailKeepingInputStream(private val source: InputStream) : InputStream() {
    private val tail = ByteArray(TAIL)
    private var count = 0L

    private fun keep(b: ByteArray, off: Int, len: Int) {
        for (i in off until off + len) { tail[(count % TAIL).toInt()] = b[i]; count++ }
    }

    override fun read(): Int {
        val v = source.read()
        if (v >= 0) { tail[(count % TAIL).toInt()] = v.toByte(); count++ }
        return v
    }

    override fun read(b: ByteArray, off: Int, len: Int): Int {
        val n = source.read(b, off, len)
        if (n > 0) keep(b, off, n)
        return n
    }

    fun drain() {
        val buf = ByteArray(8192)
        var budget = 1 shl 20
        while (budget > 0) { val n = read(buf, 0, buf.size); if (n < 0) return; budget -= n }
        throw IOException("unexpected data after the package")
    }

    /** True if the last 22 bytes are a ZIP end-of-central-directory record (no comment) for [entries] entries. */
    fun endsWithDirectoryOf(entries: Int): Boolean {
        if (count < EOCD) return false
        val last = ByteArray(EOCD) { tail[((count - EOCD + it) % TAIL).toInt()] }
        fun u16(i: Int) = (last[i].toInt() and 0xff) or ((last[i + 1].toInt() and 0xff) shl 8)
        val signature = u16(0) or (u16(2) shl 16)
        return signature == 0x06054b50 && u16(8) == entries && u16(10) == entries && u16(20) == 0
    }

    private companion object {
        const val TAIL = 64
        const val EOCD = 22
    }
}
