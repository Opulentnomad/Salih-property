package qafila.app

import androidx.compose.ui.input.key.*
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

class DesktopAudio : AudioOut {
    override val sampleRate = 22050
    private val format = AudioFormat(sampleRate.toFloat(), 16, 1, true, false)
    @Volatile private var loopPcm: ShortArray? = null
    @Volatile private var loopVol = 0f
    @Volatile private var running = true
    private val oneShots = java.util.concurrent.LinkedBlockingQueue<ByteArray>()

    init {
        // one thread for one-shots, one for the ambient loop; both fail silently without a device
        thread(isDaemon = true, name = "qafila-sfx") {
            val line = runCatching { AudioSystem.getSourceDataLine(format).apply { open(format, 4096); start() } }.getOrNull() ?: return@thread
            while (running) {
                val b = oneShots.take()
                runCatching { line.write(b, 0, b.size) }
            }
        }
        thread(isDaemon = true, name = "qafila-amb") {
            var line: SourceDataLine? = null
            var pos = 0
            val chunk = ByteArray(2048)
            while (running) {
                val pcm = loopPcm
                if (pcm == null || loopVol <= 0.001f) {
                    line?.let { it.drain(); it.stop(); it.close() }; line = null
                    Thread.sleep(250) // idle: no CPU spent on silence
                    continue
                }
                if (line == null) line = runCatching { AudioSystem.getSourceDataLine(format).apply { open(format, 8192); start() } }.getOrNull() ?: run { Thread.sleep(1000); null }
                val l = line ?: continue
                for (i in 0 until chunk.size / 2) {
                    val v = (pcm[pos] * loopVol).toInt().coerceIn(-32768, 32767)
                    chunk[2 * i] = (v and 0xFF).toByte(); chunk[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
                    pos = (pos + 1) % pcm.size
                }
                runCatching { l.write(chunk, 0, chunk.size) }
            }
        }
    }

    override fun play(pcm: ShortArray, volume: Float) { if (oneShots.size < 8) oneShots.offer(pcm.toLeBytes(volume)) }
    override fun loop(pcm: ShortArray?, volume: Float) { loopPcm = pcm; loopVol = volume }
    override fun setLoopVolume(volume: Float) { loopVol = volume }
    override fun release() { running = false }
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
}

fun keyToPad(e: KeyEvent, typing: Boolean, binds: KeyBinds): Pad? {
    if (e.type != KeyEventType.KeyDown) return null
    return binds.lookup(e.key, typing)
}

fun main() = application {
    val platform = remember0 { DesktopPlatform(::exitApplication) }
    val app = remember0 { AppState(platform) }
    val state = rememberWindowState(size = DpSize(1280.dp, 800.dp))
    platform.fullscreenListener = { on -> state.placement = if (on) WindowPlacement.Fullscreen else WindowPlacement.Floating }
    if (app.settings.fullscreen) state.placement = WindowPlacement.Fullscreen
    val gamepad = remember0 { XInputGamepad { p -> app.onPad(p) }.also { it.start() } }
    Window(
        onCloseRequest = { gamepad.stop(); exitApplication() },
        title = "قافلة · Qafila",
        state = state,
        onPreviewKeyEvent = { e ->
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
