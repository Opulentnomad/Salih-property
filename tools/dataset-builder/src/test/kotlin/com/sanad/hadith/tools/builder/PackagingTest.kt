package com.sanad.hadith.tools.builder

import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PackagingTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun keygenPackAndVerifyRoundTrip() {
        val (sk, pk) = NeutralFixture.testKeys(tmp.root)
        assertTrue(sk.readText().startsWith("sanad-ed25519-private-key/1:"))
        assertEquals(64, pk.readText().trim().length)
        val pkg = NeutralFixture.signedPackage(tmp.newFolder(), sk)
        val m = Packaging.verify(pkg, pk)
        assertEquals(NeutralFixture.DATASET_ID, m.datasetId)
        assertEquals(6, m.recordCount)
        assertEquals(RoomSchema.identityHash, m.schemaIdentityHash)
    }

    @Test fun verifyWithAnotherKeyFails() {
        val (sk, _) = NeutralFixture.testKeys(tmp.root, "a")
        val (_, otherPk) = NeutralFixture.testKeys(tmp.root, "b")
        val pkg = NeutralFixture.signedPackage(tmp.newFolder(), sk)
        try { Packaging.verify(pkg, otherPk); fail() } catch (e: DatasetRejected) { assertEquals(DatasetCheckStep.SIGNATURE, e.step) }
    }

    @Test fun keygenNeverOverwritesAndFixturesNeedTheFlag() {
        val (sk, pk) = NeutralFixture.testKeys(tmp.root)
        try { Packaging.keygen(sk, File(tmp.root, "new.public-key")); fail() } catch (e: BuildFailure) { }
        val db = File(tmp.root, "c.db")
        DatasetBuilder().build(NeutralFixture.writePackage(tmp.newFolder()), db, allowFixture = true)
        val out = File(tmp.root, "x.sanad")
        try { Packaging.pack(db, sk, out); fail() } catch (e: BuildFailure) { assertTrue(e.message!!.contains("fixture")) }
        assertFalse(out.exists())
        Packaging.pack(db, sk, out, allowFixture = true)
        try { Packaging.pack(db, sk, out, allowFixture = true); fail() } catch (e: BuildFailure) { }
        Packaging.verify(out, pk)
    }
}
