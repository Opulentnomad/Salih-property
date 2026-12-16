package com.sanad.hadith

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.app.ActivityOptionsCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.sanad.hadith.core.datasetpackage.TrustedKey
import com.sanad.hadith.core.designsystem.theme.SanadTheme
import com.sanad.hadith.navigation.DatasetsRoute
import com.sanad.hadith.navigation.LibraryRoute
import com.sanad.hadith.tools.builder.Packaging
import com.sanad.hadith.tools.builder.fixtures.NeutralFixture
import com.sanad.hadith.ui.SanadApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.function.Supplier

/**
 * Phase 5 on the real screens: choose a package (the system file picker is simulated), see every
 * check, activate it, see the library switch to it, keep the old one, roll back.
 * All data is the NEUTRAL test fixture, signed with a key created for the test.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ar-w393dp-h852dp-xxhdpi")
class DatasetsUiTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val tmp = TemporaryFolder()

    private val app get() = ApplicationProvider.getApplicationContext<SanadApplication>()
    private lateinit var nav: NavHostController
    private val picks = ArrayDeque<Uri>()

    private val registryOwner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                dispatchResult(requestCode, picks.removeFirstOrNull())
            }
        }
    }

    private fun start(keys: List<TrustedKey>) {
        app.container = AppContainer(app, trustedKeys = keys, allowFixtureDatasets = true)
        rule.setContent {
            nav = rememberNavController()
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
                SanadTheme(darkTheme = false) { SanadApp(navController = nav) }
            }
        }
        rule.awaitNode(hasTestTag("nav_home"))
        rule.runOnIdle { nav.navigate(DatasetsRoute) }
        rule.awaitNode(hasTestTag("datasets_choose"))
    }

    private fun choose(file: File) {
        val uri = Uri.parse("content://sanad.test/${file.name}")
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri, Supplier { file.inputStream() })
        picks.addLast(uri)
        rule.onNodeWithTag("datasets_choose").performScrollTo().performClick()
    }

    @After fun tearDown() { FixtureApp.reset() }

    private fun keys(name: String): Pair<File, TrustedKey> {
        val (sk, pk) = NeutralFixture.testKeys(tmp.newFolder(name))
        return sk to Packaging.readPublicKey(pk)
    }

    @Test fun installSwitchesTheLibraryAndRollbackReturns() {
        val (sk, key) = keys("owner")
        val work = tmp.newFolder("work")
        val v1 = NeutralFixture.signedPackage(work, sk, "1.0.0")
        val v2 = NeutralFixture.signedPackage(work, sk, "2.0.0")
        start(listOf(key))
        rule.awaitNode(hasTestTag("datasets_none"))

        choose(v1)
        rule.awaitNode(hasTestTag("datasets_staged"))
        rule.onNodeWithTag("datasets_activate").performScrollTo().performClick()
        rule.awaitNode(hasTestTag("datasets_active_card"))
        rule.awaitNode(hasTestTag("report_card"))
        assertEquals("1.0.0", active())

        // The library now shows the installed collections, without restarting the app.
        rule.runOnIdle { nav.navigate(LibraryRoute) }
        rule.awaitNode(hasTestTag("collection_fx-a"))
        rule.runOnIdle { nav.navigate(DatasetsRoute) }
        rule.awaitNode(hasTestTag("datasets_choose"))

        choose(v2)
        rule.awaitNode(hasTestTag("datasets_staged"))
        rule.onNodeWithTag("datasets_activate").performScrollTo().performClick()
        rule.awaitNode(hasTestTag("datasets_previous_card"))
        assertEquals("2.0.0", active())

        rule.onNodeWithTag("datasets_rollback").performScrollTo().performClick()
        rule.awaitNode(hasTestTag("datasets_rollback_confirm"))
        rule.onNodeWithTag("datasets_rollback_confirm").performClick()
        rule.awaitNode(hasTestTag("datasets_message"))
        assertEquals("1.0.0", active())
    }

    @Test fun rejectedPackagesShowTheFailedCheckAndChangeNothing() {
        val (sk, key) = keys("owner")
        val (strangerSk, _) = keys("stranger")
        val work = tmp.newFolder("work")
        start(listOf(key))

        choose(NeutralFixture.signedPackage(work, strangerSk, "1.0.0"))
        rule.awaitNode(hasTestTag("datasets_rejected_signature"))
        rule.awaitNode(hasTestTag("datasets_none"))

        val good = NeutralFixture.signedPackage(work, sk, "1.0.0")
        val cut = File(work, "cut.sanad").apply { writeBytes(good.readBytes().copyOf(good.length().toInt() / 2)) }
        choose(cut)
        rule.awaitNode(hasTestTag("datasets_rejected_file"))

        choose(NeutralFixture.signedPackage(work, sk, "1.0.1") { it.createStatement().execute("UPDATE hadith SET canonical_text = 'x' WHERE id = 2") })
        rule.awaitNode(hasTestTag("datasets_rejected_integrity"))

        assertEquals(null, active())
    }

    @Test fun shippedAppTrustsNoKeyAndRefusesEveryPackage() {
        val (sk, _) = keys("owner")
        start(emptyList())
        rule.awaitNode(hasTestTag("datasets_no_keys"))
        choose(NeutralFixture.signedPackage(tmp.newFolder("work"), sk, "1.0.0"))
        rule.awaitNode(hasTestTag("datasets_rejected_signature"))
        assertEquals(null, active())
    }

    private fun active(): String? = runBlocking { app.container.datasetManagementRepository.overview.first().active?.pkg?.datasetVersion }
}
