package com.sanad.hadith.core.datasetpackage

import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetRejected
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random

/** The signed package format, with neutral bytes standing in for a database file. */
class PackageFormatTest {
    @get:Rule val tmp = TemporaryFolder()

    private val owner = Ed25519Keys.newPrivateKey()
    private val ownerKey = TrustedKey(Ed25519Keys.publicKeyOf(owner))
    private val stranger = Ed25519Keys.newPrivateKey()
    private val content = Random(7).nextBytes(200_000)

    private val template = PackageManifest(
        datasetId = "test-dataset", datasetVersion = "1.0.0", sourceName = "Neutral test source", license = "test only",
        recordCount = 12, contentSize = 0, contentSha256 = "0".repeat(64), schemaVersion = 1, schemaIdentityHash = "abc",
        normalizerVersion = 2, builderVersion = "1.0.0", createdAt = "2026-12-16T00:00:00Z", keyId = "",
    )

    private fun pkg(key: ByteArray = owner, bytes: ByteArray = content): ByteArray {
        val db = tmp.newFile().apply { writeBytes(bytes) }
        return ByteArrayOutputStream().also { PackageWriter.write(db, template, key, it) }.toByteArray()
    }

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArray = ByteArrayOutputStream().also { o ->
        ZipOutputStream(o).use { z -> entries.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b); z.closeEntry() } }
    }.toByteArray()

    private fun signed(manifest: PackageManifest, key: ByteArray = owner): Pair<ByteArray, ByteArray> {
        val m = manifest.copy(keyId = Ed25519Keys.keyId(Ed25519Keys.publicKeyOf(key))).toJsonBytes()
        return m to Base64.getEncoder().encode(Ed25519Keys.sign(key, m))
    }

    private fun read(bytes: ByteArray, keys: List<TrustedKey> = listOf(ownerKey)): Pair<VerifiedPackage, File> {
        val out = tmp.newFile()
        return PackageReader.read(ByteArrayInputStream(bytes), keys, out) to out
    }

    private fun rejectedAt(step: DatasetCheckStep, bytes: ByteArray, keys: List<TrustedKey> = listOf(ownerKey)) {
        try {
            read(bytes, keys); fail("expected rejection at $step")
        } catch (e: DatasetRejected) {
            assertEquals(e.detail, step, e.step)
        }
    }

    @Test fun rfc8032TestVector1() {
        val sk = Hex.decode("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60")
        val pk = Hex.decode("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a")
        val sig = Hex.decode("e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b")
        assertArrayEquals(pk, Ed25519Keys.publicKeyOf(sk))
        assertArrayEquals(sig, Ed25519Keys.sign(sk, ByteArray(0)))
        assertTrue(Ed25519Keys.verify(pk, ByteArray(0), sig))
        assertFalse(Ed25519Keys.verify(pk, byteArrayOf(1), sig))
    }

    @Test fun validPackageIsAcceptedAndContentIsExact() {
        val (v, out) = read(pkg())
        assertArrayEquals(content, out.readBytes())
        assertEquals(content.size.toLong(), v.manifest.contentSize)
        assertEquals(ownerKey.id, v.manifest.keyId)
        assertEquals(ownerKey.id, v.key.id)
    }

    @Test fun tamperedContentIsRejectedAtChecksum() {
        val (m, s) = signed(template.copy(contentSize = content.size.toLong(), contentSha256 = sha(content)))
        val changed = content.copyOf().also { it[1000] = (it[1000] + 1).toByte() }
        rejectedAt(DatasetCheckStep.CHECKSUM, zip("package.json" to m, "package.sig" to s, "content.db" to changed))
    }

    @Test fun tamperedDescriptionIsRejectedAtSignature() {
        val (m, s) = signed(template.copy(contentSize = content.size.toLong(), contentSha256 = sha(content)))
        val edited = m.toString(Charsets.UTF_8).replace("1.0.0", "9.9.9").toByteArray()
        rejectedAt(DatasetCheckStep.SIGNATURE, zip("package.json" to edited, "package.sig" to s, "content.db" to content))
    }

    @Test fun unsignedPackageIsRejected() {
        val m = template.copy(contentSize = content.size.toLong(), contentSha256 = sha(content), keyId = ownerKey.id).toJsonBytes()
        rejectedAt(DatasetCheckStep.SIGNATURE, zip("package.json" to m, "package.sig" to ByteArray(0), "content.db" to content))
        rejectedAt(DatasetCheckStep.FILE, zip("package.json" to m, "content.db" to content))
    }

    @Test fun wrongKeyIsRejected() {
        rejectedAt(DatasetCheckStep.SIGNATURE, pkg(key = stranger))
    }

    @Test fun noTrustedKeyMeansEverythingIsRejected() {
        rejectedAt(DatasetCheckStep.SIGNATURE, pkg(), keys = emptyList())
    }

    @Test fun truncatedPackagesAreRejected() {
        val good = pkg()
        for (cut in listOf(10, good.size / 3, good.size / 2, good.size - 30)) {
            try {
                read(good.copyOf(cut)); fail("cut at $cut accepted")
            } catch (e: DatasetRejected) {
                assertTrue(e.step in setOf(DatasetCheckStep.FILE, DatasetCheckStep.CHECKSUM))
            }
        }
    }

    @Test fun contentLargerThanDeclaredIsRejected() {
        val (m, s) = signed(template.copy(contentSize = 1000, contentSha256 = sha(content.copyOf(1000))))
        rejectedAt(DatasetCheckStep.CHECKSUM, zip("package.json" to m, "package.sig" to s, "content.db" to content))
    }

    @Test fun structureMustBeExact() {
        val (m, s) = signed(template.copy(contentSize = content.size.toLong(), contentSha256 = sha(content)))
        rejectedAt(DatasetCheckStep.FILE, zip("content.db" to content, "package.json" to m, "package.sig" to s))
        rejectedAt(DatasetCheckStep.FILE, zip("package.json" to m, "package.sig" to s, "content.db" to content, "extra.txt" to byteArrayOf(1)))
        rejectedAt(DatasetCheckStep.FILE, zip("../package.json" to m, "package.sig" to s, "content.db" to content))
        rejectedAt(DatasetCheckStep.FILE, "this is not a zip file".toByteArray())
        rejectedAt(DatasetCheckStep.FILE, ByteArray(0))
    }

    @Test fun signedButMalformedDescriptionIsRejectedAtManifest() {
        val bad = """{"format":"sanad-dataset/1","dataset_id":"x"}""".toByteArray()
        val sig = Base64.getEncoder().encode(Ed25519Keys.sign(owner, bad))
        rejectedAt(DatasetCheckStep.MANIFEST, zip("package.json" to bad, "package.sig" to sig, "content.db" to content))
        // key_id naming a different key than the one that signed
        val other = template.copy(contentSize = content.size.toLong(), contentSha256 = sha(content), keyId = "0123456789abcdef").toJsonBytes()
        rejectedAt(DatasetCheckStep.MANIFEST, zip("package.json" to other, "package.sig" to Base64.getEncoder().encode(Ed25519Keys.sign(owner, other)), "content.db" to content))
    }

    @Test fun storedDescriptionCanBeCheckedAgain() {
        val (v, _) = read(pkg())
        val (m, k) = PackageReader.verifySignedManifest(v.manifestBytes, v.signature, listOf(ownerKey))
        assertEquals(v.manifest, m); assertEquals(ownerKey.id, k.id)
        try {
            PackageReader.verifySignedManifest(v.manifestBytes, v.signature, listOf(TrustedKey(Ed25519Keys.publicKeyOf(stranger))))
            fail()
        } catch (e: DatasetRejected) { assertEquals(DatasetCheckStep.SIGNATURE, e.step) }
    }

    private fun sha(b: ByteArray) = Hex.encode(java.security.MessageDigest.getInstance("SHA-256").digest(b))
}
