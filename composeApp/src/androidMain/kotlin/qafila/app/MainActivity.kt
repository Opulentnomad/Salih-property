package qafila.app

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.concurrent.Executors
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

class AndroidAudio : AudioOut {
    override val sampleRate = 22050
    /** One-shot sounds overlap, up to four at once; further ones are dropped rather than queued up late. */
    private val voices = ThreadPoolExecutor(0, 4, 10, TimeUnit.SECONDS, SynchronousQueue(), ThreadPoolExecutor.DiscardPolicy())
    /** Loops start and stop on their own thread, so they never wait for a sound to finish. */
    private val loops = Executors.newSingleThreadExecutor()
    @Volatile private var paused = false

    private fun attrs() = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private fun fmt() = AudioFormat.Builder().setSampleRate(sampleRate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
    private fun track(pcm: ShortArray) = AudioTrack.Builder().setAudioAttributes(attrs()).setAudioFormat(fmt())
        .setBufferSizeInBytes(pcm.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build().also { it.write(pcm, 0, pcm.size) }

    /** A looping clip whose track exists only while it is audible. Touched only from [loops]. */
    private inner class Loop {
        private var pcm: ShortArray? = null
        private var track: AudioTrack? = null
        fun set(p: ShortArray?, volume: Float) { stop(); pcm = p; volume(volume) }
        fun volume(v: Float) {
            val p = pcm ?: return
            if (p.isEmpty()) return
            if (track == null && v > 0f) track = runCatching { track(p).apply { setLoopPoints(0, p.size, -1) } }.getOrNull()?.also { if (!paused) runCatching { it.play() } }
            runCatching { track?.setVolume(v) }
        }
        fun stop() { track?.let { runCatching { it.stop() }; runCatching { it.release() } }; track = null }
        fun pause() { runCatching { track?.pause() } }
        fun resume() { runCatching { track?.play() } }
    }
    private val ambientLoop = Loop()
    private val musicLoop = Loop()
    private fun onLoops(f: () -> Unit) { runCatching { loops.execute(f) } }

    override fun play(pcm: ShortArray, volume: Float) {
        if (paused) return
        voices.execute {
            runCatching {
                val t = track(pcm)
                try { t.setVolume(volume); t.play(); Thread.sleep((pcm.size * 1000L / sampleRate) + 50) } finally { t.release() }
            }
        }
    }

    override fun loop(pcm: ShortArray?, volume: Float) = onLoops { ambientLoop.set(pcm, volume) }
    override fun setLoopVolume(volume: Float) = onLoops { ambientLoop.volume(volume) }
    override fun music(pcm: ShortArray?, volume: Float) = onLoops { musicLoop.set(pcm, volume) }
    override fun setMusicVolume(volume: Float) = onLoops { musicLoop.volume(volume) }
    override fun release() { onLoops { ambientLoop.stop(); musicLoop.stop() }; loops.shutdown(); voices.shutdown() }
    fun pause() { paused = true; onLoops { ambientLoop.pause(); musicLoop.pause() } }
    fun resume() { paused = false; onLoops { ambientLoop.resume(); musicLoop.resume() } }
}

class MainActivity : ComponentActivity() {
    private lateinit var app: AppState
    private var pendingExport: String? = null
    private var exportDone: ((Boolean) -> Unit)? = null
    private var importDone: ((String?) -> Unit)? = null

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val text = pendingExport
        val ok = uri != null && text != null && runCatching { contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }.isSuccess
        exportDone?.invoke(ok)
    }
    private val importLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val text = uri?.let { u -> runCatching { contentResolver.openInputStream(u)?.bufferedReader()?.readText() }.getOrNull() }
        importDone?.invoke(text)
    }

    private val platform = object : Platform {
        override val storage: Storage by lazy { FileStorage(filesDir) }
        override val isDesktop = false
        override val audio: AudioOut = AndroidAudio()
        override fun nowMillis() = System.currentTimeMillis()
        override fun exportText(suggestedName: String, text: String, onDone: (Boolean) -> Unit) {
            pendingExport = text; exportDone = onDone; exportLauncher.launch(suggestedName)
        }
        override fun importText(onResult: (String?) -> Unit) { importDone = onResult; importLauncher.launch(arrayOf("*/*")) }
        override fun quit() { finish() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        app = AppState(platform)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val handled = app.hub?.back() == true
                if (!handled) { if (app.screen == Screen.Title) finish() else if (app.screen != Screen.Game) app.screen = Screen.Title }
            }
        })
        setContent { QafilaApp(app) }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val pad = when (event.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> Pad.UP
                KeyEvent.KEYCODE_DPAD_DOWN -> Pad.DOWN
                KeyEvent.KEYCODE_DPAD_LEFT -> Pad.LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT -> Pad.RIGHT
                KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER -> Pad.A
                KeyEvent.KEYCODE_BUTTON_B -> Pad.B
                KeyEvent.KEYCODE_BUTTON_X -> Pad.X
                KeyEvent.KEYCODE_BUTTON_Y -> Pad.Y
                KeyEvent.KEYCODE_BUTTON_L1 -> Pad.LB
                KeyEvent.KEYCODE_BUTTON_R1 -> Pad.RB
                KeyEvent.KEYCODE_BUTTON_START -> Pad.START
                KeyEvent.KEYCODE_BUTTON_SELECT -> Pad.SELECT
                else -> null
            }
            if (pad != null) { app.onPad(pad); return true }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPause() { (platform.audio as? AndroidAudio)?.pause(); super.onPause() }
    override fun onResume() { super.onResume(); (platform.audio as? AndroidAudio)?.resume() }
    override fun onDestroy() { platform.audio.release(); super.onDestroy() }
}
