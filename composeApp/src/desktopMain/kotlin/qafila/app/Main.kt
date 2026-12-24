package qafila.app

import androidx.compose.ui.input.key.*
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import kotlin.concurrent.thread

/** One looping PCM channel on its own line; idles (sleeps, no line open) while silent. */
private class LoopChannel(private val format: AudioFormat, name: String) {
    @Volatile var pcm: ShortArray? = null
    @Volatile var vol = 0f
    @Volatile var running = true

    init {
        thread(isDaemon = true, name = name) {
            var line: SourceDataLine? = null
            var pos = 0
            val chunk = ByteArray(2048)
            while (running) {
                val p = pcm
                if (p == null || p.isEmpty() || vol <= 0.001f) {
                    line?.let { runCatching { it.drain(); it.stop(); it.close() } }; line = null
                    Thread.sleep(250) // idle: no CPU spent on silence
                    continue
                }
                if (line == null) line = runCatching { AudioSystem.getSourceDataLine(format).apply { open(format, 8192); start() } }.getOrNull() ?: run { Thread.sleep(1000); null }
                val l = line ?: continue
                if (pos >= p.size) pos = 0
                val v = vol
                for (i in 0 until chunk.size / 2) {
                    val s = (p[pos] * v).toInt().coerceIn(-32768, 32767)
                    chunk[2 * i] = (s and 0xFF).toByte(); chunk[2 * i + 1] = ((s shr 8) and 0xFF).toByte()
                    pos = (pos + 1) % p.size
                }
                runCatching { l.write(chunk, 0, chunk.size) }
            }
        }
    }
}

class DesktopAudio : AudioOut {
    override val sampleRate = 22050
    private val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
    @Volatile private var running = true
    private class Voice(val pcm: ShortArray, val vol: Float) { var pos = 0 }
    private val oneShots = java.util.concurrent.LinkedBlockingQueue<Voice>()
    private val ambient = LoopChannel(format, "qafila-amb")
    private val musicCh = LoopChannel(format, "qafila-music")

    init {
        thread(isDaemon = true, name = "qafila-sfx") {
            val line = runCatching { AudioSystem.getSourceDataLine(format).apply { open(format, 4096); start() } }.getOrNull() ?: return@thread
            // mixes overlapping sounds; sleeps on the queue while nothing plays
            val voices = ArrayList<Voice>()
            val chunk = ByteArray(1024)
            while (running) {
                if (voices.isEmpty()) voices.add(oneShots.take())
                while (true) { val v = oneShots.poll() ?: break; if (voices.size >= 6) voices.removeAt(0); voices.add(v) }
                for (i in 0 until chunk.size / 2) {
                    var sum = 0f
                    for (v in voices) if (v.pos < v.pcm.size) sum += v.pcm[v.pos++] * v.vol
                    val x = sum.toInt().coerceIn(-32768, 32767)
                    chunk[2 * i] = (x and 0xFF).toByte(); chunk[2 * i + 1] = ((x shr 8) and 0xFF).toByte()
                }
                voices.removeAll { it.pos >= it.pcm.size }
                runCatching { line.write(chunk, 0, chunk.size) }
            }
        }
    }

    override fun play(pcm: ShortArray, volume: Float) { if (oneShots.size < 8) oneShots.offer(Voice(pcm, volume)) }
    override fun loop(pcm: ShortArray?, volume: Float) { ambient.pcm = pcm; ambient.vol = volume }
    override fun setLoopVolume(volume: Float) { ambient.vol = volume }
    override fun music(pcm: ShortArray?, volume: Float) { musicCh.pcm = pcm; musicCh.vol = volume }
    override fun setMusicVolume(volume: Float) { musicCh.vol = volume }
    override fun release() { running = false; ambient.running = false; musicCh.running = false }
}

class DesktopPlatform(private val onQuit: () -> Unit) : Platform {
    private val dir: File = run {
        val appData = System.getenv("APPDATA")
        if (!appData.isNullOrBlank()) File(appData, "Qafila") else File(System.getProperty("user.home"), ".qafila")
    }
    override val storage: Storage = FileStorage(dir)
    override val isDesktop = true
    override val audio: AudioOut = runCatching { DesktopAudio() }.getOrElse { SilentAudio }
    var fullscreenListener: ((Boolean) -> Unit)? = null
    private var padCallback: ((Pad) -> Unit)? = null

    override fun nowMillis() = System.currentTimeMillis()

    override fun exportText(suggestedName: String, text: String, onDone: (Boolean) -> Unit) {
        val fd = FileDialog(null as Frame?, "Export", FileDialog.SAVE).apply { file = suggestedName; isVisible = true }
        val f = fd.file
        if (f == null) { onDone(false); return }
        runCatching { File(fd.directory, f).writeText(text) }.onSuccess { onDone(true) }.onFailure { onDone(false) }
    }

    override fun importText(onResult: (String?) -> Unit) {
        val fd = FileDialog(null as Frame?, "Import", FileDialog.LOAD).apply { isVisible = true }
        val f = fd.file
        onResult(if (f == null) null else runCatching { File(fd.directory, f).readText() }.getOrNull())
    }

    override fun quit() = onQuit()
    override fun setPadListener(listener: ((Pad) -> Unit)?) { padCallback = listener }
    override fun setFullscreen(on: Boolean) { fullscreenListener?.invoke(on) }
    override fun keyName(code: Long): String = java.awt.event.KeyEvent.getKeyText((code and 0xffffffffL).toInt())
}

fun keyToPad(e: KeyEvent, typing: Boolean, binds: KeyBinds): Pad? {
    if (e.type != KeyEventType.KeyDown) return null
    return binds.lookup(e.key, typing)
}

fun main() = application {
    val platform = remember0 { DesktopPlatform(::exitApplication) }
    val app = remember0 {
        AppState(platform).also { a ->
            // developer/measurement hook: -Dqafila.autostart=SEED jumps straight onto the map
            System.getProperty("qafila.autostart")?.let { seed ->
                a.startRun(a.createState(a.newConfig(seed, qafila.model.Difficulty.NORMAL, "peddler", emptyList())), 3)
            }
        }
    }
    val state = rememberWindowState(size = DpSize(1280.dp, 800.dp))
    platform.fullscreenListener = { on -> state.placement = if (on) WindowPlacement.Fullscreen else WindowPlacement.Floating }
    if (app.settings.fullscreen) state.placement = WindowPlacement.Fullscreen
    val gamepad = remember0 { XInputGamepad { p -> app.onPad(p) }.also { it.start() } }
    Window(
        onCloseRequest = { gamepad.stop(); exitApplication() },
        title = "قافلة · Qafila",
        state = state,
        icon = remember0 { runCatching { androidx.compose.ui.graphics.painter.BitmapPainter(Thread.currentThread().contextClassLoader.getResourceAsStream("icon.png")!!.use { org.jetbrains.skia.Image.makeFromEncoded(it.readBytes()).toComposeImageBitmap() }) }.getOrNull() },
        onPreviewKeyEvent = { e ->
            val capture = app.captureKeyFor
            if (capture != null && e.type == KeyEventType.KeyDown) {
                if (e.key != Key.Escape) app.updateSettings { it.copy(keys = it.keys + (capture.name to e.key.keyCode)) }
                app.captureKeyFor = null
                return@Window true
            }
            val binds = KeyBinds.from(app.settings.keys)
            val pad = keyToPad(e, app.hub?.typing == true, binds)
            if (pad != null) { app.onPad(pad); true } else false
        },
    ) {
        gamepad.focused = window.isFocused
        QafilaApp(app)
    }
}

/** remember without a composition context requirement at application scope. */
@androidx.compose.runtime.Composable
fun <T> remember0(f: () -> T): T = androidx.compose.runtime.remember { f() }
