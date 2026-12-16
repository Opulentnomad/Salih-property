package app.thawani

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.drawToBitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class KidsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Before fun setup() { KidFx.anim = false }

    private fun shot(name: String) {
        rule.waitForIdle()
        val bmp = rule.activity.window.decorView.drawToBitmap()
        val dir = File(System.getProperty("shots") ?: "/tmp/kids-shots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("SHOT $name ${bmp.width}x${bmp.height}")
    }

    @Test fun content_is_sound() {
        assertEquals(9, Kids.lessons.size)
        assertEquals(9, Kids.lessons.map { it.id }.toSet().size)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val k = KidState(Prefs(ctx))
        k.setCard("name", "سلمى"); k.setCard("phone", "0555123456"); k.setCard("pass", "نخلة"); k.setCard("addr", "حي الورود")
        for (l in Kids.lessons) for (st in l.steps(k)) when (st) {
            is KStep.Quiz -> { assertTrue("${l.id} ${st.q}", st.ans in st.opts.indices); assertEquals(st.opts.size, st.opts.toSet().size) }
            is KStep.Sort -> { assertTrue(st.items.any { it.right }); assertTrue(st.items.any { !it.right }) }
            else -> {}
        }
        // المشتّتات في سؤال الرقم يجب أن تختلف عن الرقم الصحيح
        for (p in listOf("0555123456", "0500000000", "0512345678")) { val w = phoneWrongs(p); assertEquals(2, w.toSet().size); assertTrue(p !in w) }
        // شهادة
        assertNotNull(makeCertificate("سلمى", "2026/12/16"))
    }

    @Test fun kids_screens_render() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val app = AppState(Prefs(ctx)).apply { applyProfile("adult"); enterKid() }
        val k = app.kid
        k.setCard("name", "سلمى"); k.setCard("phone", "0555123456"); k.setCard("addr", "حي الورود، شارع الملك"); k.setCard("pass", "نخلة")
        rule.setContent { ThawaniApp(app, onExit = {}) }
        shot("k01_home")
        k.start("k1"); shot("k02_lesson_talk")
        app.kid.stepIdx["k1"] = 2; shot("k03_card_talk")
        app.kid.stepIdx["k1"] = 3; shot("k04_quiz")
        k.back(); k.start("k2"); k.stepIdx["k2"] = 1; shot("k05_match")
        k.back(); k.start("k3"); k.stepIdx["k3"] = 1; shot("k06_hazard")
        k.back(); k.start("k4"); k.stepIdx["k4"] = 1; shot("k07_sort")
        k.back(); k.start("k5"); k.stepIdx["k5"] = 1; shot("k08_escape")
        k.back(); k.start("k7"); k.stepIdx["k7"] = 1; shot("k09_callsim")
        k.back(); k.start("k5"); k.stepIdx["k5"] = 99; shot("k10_reward")
        k.back(); Kids.lessons.forEach { k.finish(it.id, 3) }; shot("k11_home_done")
        k.go(KDest.Album); shot("k12_album_cert")
        k.back(); k.go(KDest.Parent); shot("k13_parent")
        k.back(); k.gate = true; shot("k14_gate"); k.gate = false
        k.resetProgress(); k.start("k1"); k.stepIdx["k1"] = 99; shot("k15_reward_after_reset")
    }
}
