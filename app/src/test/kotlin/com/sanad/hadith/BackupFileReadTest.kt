package com.sanad.hadith

import com.sanad.hadith.feature.settings.SettingsViewModel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream

/** The backup file reader stops at the size limit on every Android version (no API 33 calls). */
class BackupFileReadTest {
    private fun read(size: Int, limit: Int) = SettingsViewModel.readAtMost(ByteArrayInputStream(ByteArray(size) { (it % 251).toByte() }), limit)

    @Test fun readsAFileUpToTheLimitExactly() {
        assertArrayEquals(ByteArray(200_000) { (it % 251).toByte() }, read(200_000, 200_000))
        assertArrayEquals(ByteArray(0), read(0, 10))
    }

    @Test fun refusesAFileOneByteOverTheLimit() {
        assertNull(read(200_001, 200_000))
        assertNull(read(11, 10))
    }
}
