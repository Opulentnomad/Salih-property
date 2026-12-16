package com.sanad.hadith.tools.builder

import com.sanad.hadith.core.arabic.ArabicNormalizer
import com.sanad.hadith.core.datasetpackage.Ed25519Keys
import com.sanad.hadith.core.datasetpackage.Hex
import com.sanad.hadith.core.datasetpackage.PackageManifest
import com.sanad.hadith.core.datasetpackage.PackageReader
import com.sanad.hadith.core.datasetpackage.PackageWriter
import com.sanad.hadith.core.datasetpackage.TrustedKey
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.sql.DriverManager
import java.time.Instant

/**
 * Signing keys and signed dataset packages (docs/DATASET_PACKAGE.md).
 *
 * Private key file: one line "sanad-ed25519-private-key/1:<64 hex characters>".
 * Public key file:  one line with 64 hex characters (this value goes into the app).
 * The private key must never be committed, shared, or put inside the app.
 */
object Packaging {
    private const val PRIVATE_PREFIX = "sanad-ed25519-private-key/1:"

    data class KeyFiles(val publicKeyHex: String, val keyId: String)

    fun keygen(privateOut: File, publicOut: File): KeyFiles {
        if (privateOut.exists() || publicOut.exists()) throw BuildFailure("refusing to overwrite an existing key file")
        val sk = Ed25519Keys.newPrivateKey()
        val pk = Ed25519Keys.publicKeyOf(sk)
        privateOut.parentFile?.mkdirs()
        privateOut.writeText(PRIVATE_PREFIX + Hex.encode(sk) + "\n")
        runCatching { Files.setPosixFilePermissions(privateOut.toPath(), PosixFilePermissions.fromString("rw-------")) }
        publicOut.parentFile?.mkdirs()
        publicOut.writeText(Hex.encode(pk) + "\n")
        return KeyFiles(Hex.encode(pk), Ed25519Keys.keyId(pk))
    }

    fun readPrivateKey(f: File): ByteArray {
        val t = f.readText().trim()
        if (!t.startsWith(PRIVATE_PREFIX)) throw BuildFailure("${f.name} is not a SANAD private key file")
        return try { Hex.decode(t.removePrefix(PRIVATE_PREFIX)).also { require(it.size == Ed25519Keys.KEY_SIZE) } } catch (e: IllegalArgumentException) {
            throw BuildFailure("${f.name}: damaged private key")
        }
    }

    fun readPublicKey(f: File): TrustedKey = try { TrustedKey.fromHex(f.readText().trim()) } catch (e: IllegalArgumentException) {
        throw BuildFailure("${f.name}: not a 64-character hex public key")
    }

    /** Signs a content.db written by [DatasetBuilder] into a package. Fixture datasets are refused unless allowed. */
    fun pack(contentDb: File, privateKey: File, output: File, allowFixture: Boolean = false, now: () -> Long = System::currentTimeMillis): PackageManifest {
        if (!contentDb.isFile) throw BuildFailure("${contentDb.path} not found")
        if (output.exists()) throw BuildFailure("refusing to overwrite ${output.path}")
        val sk = readPrivateKey(privateKey)
        val (id, version, source, license, records) = DriverManager.getConnection("jdbc:sqlite:${contentDb.absolutePath}?open_mode=1").use { c ->
            c.createStatement().use { st ->
                val rs = st.executeQuery("SELECT dataset_id, dataset_version, source_name, license, record_count, validation_status FROM dataset_metadata")
                if (!rs.next()) throw BuildFailure("content.db has no dataset_metadata row")
                if (rs.getString(6) != "PASSED") throw BuildFailure("content.db did not pass validation")
                val row = Row5(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5))
                if (rs.next()) throw BuildFailure("content.db has more than one dataset_metadata row")
                row
            }
        }
        if (id.startsWith(DatasetBuilder.FIXTURE_PREFIX) && !allowFixture) throw BuildFailure("'$id' is a test fixture; refusing to package it")
        val template = PackageManifest(
            datasetId = id, datasetVersion = version, sourceName = source, license = license, recordCount = records,
            contentSize = 0, contentSha256 = "", schemaVersion = RoomSchema.version, schemaIdentityHash = RoomSchema.identityHash,
            normalizerVersion = ArabicNormalizer.VERSION, builderVersion = DatasetBuilder.BUILDER_VERSION,
            createdAt = Instant.ofEpochMilli(now()).toString(), keyId = "",
        )
        output.parentFile?.mkdirs()
        val staging = File(output.parentFile ?: File("."), ".${output.name}.incoming")
        try {
            val m = staging.outputStream().use { PackageWriter.write(contentDb, template, sk, it) }
            Files.move(staging.toPath(), output.toPath(), StandardCopyOption.ATOMIC_MOVE)
            return m
        } finally {
            staging.delete()
        }
    }

    /** Checks a package's structure, signature and content checksum (the app also checks the database itself). */
    fun verify(pkg: File, publicKey: File): PackageManifest {
        val out = File.createTempFile("sanad-verify", ".db")
        try {
            return pkg.inputStream().use { PackageReader.read(it, listOf(readPublicKey(publicKey)), out).manifest }
        } finally {
            out.delete()
        }
    }

    private data class Row5(val a: String, val b: String, val c: String, val d: String, val e: Int)
}
