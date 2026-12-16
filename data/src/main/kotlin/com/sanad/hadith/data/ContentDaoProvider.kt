package com.sanad.hadith.data

import com.sanad.hadith.core.database.content.ContentDao

/**
 * Gives access to the content database once it is ready. The first call may install a
 * verified bundled dataset (file copy + SHA-256), so it is suspend and runs off the main thread.
 */
fun interface ContentDaoProvider {
    suspend fun dao(): ContentDao
}
