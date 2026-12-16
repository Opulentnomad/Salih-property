package com.sanad.hadith

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The first MVP must not request network access (owner decision 11). */
@RunWith(RobolectricTestRunner::class)
class ManifestPermissionTest {
    @Test
    fun appDoesNotRequestInternetOrNetworkPermissions() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requested = info.requestedPermissions?.toList().orEmpty()
        assertFalse("INTERNET must not be requested: $requested", "android.permission.INTERNET" in requested)
        assertFalse("ACCESS_NETWORK_STATE must not be requested: $requested", "android.permission.ACCESS_NETWORK_STATE" in requested)
    }
}
