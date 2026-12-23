package qafila.app

import androidx.compose.runtime.staticCompositionLocalOf

/** Durable key-value text storage (save slots, profile). Writes must be atomic. */
interface Storage {
    fun read(name: String): String?
    fun write(name: String, text: String)
    fun delete(name: String)
    fun exists(name: String): Boolean
    /** File names inside a sub-folder (e.g. "mods"). */
    fun list(folder: String): List<String> = emptyList()
    /** human-readable location, shown in settings */
    val location: String
}

/** Gamepad events normalised to a small vocabulary (desktop XInput / Android key events). */
enum class Pad { UP, DOWN, LEFT, RIGHT, A, B, X, Y, LB, RB, START, SELECT }

interface Platform {
    val storage: Storage
    val isDesktop: Boolean
    val audio: AudioOut
    fun nowMillis(): Long
    /** Ask the user where to save a text file (run export). */
    fun exportText(suggestedName: String, text: String, onDone: (Boolean) -> Unit)
    /** Ask the user for a text file to import. */
    fun importText(onResult: (String?) -> Unit)
    fun quit()
    /** Register a listener for gamepad buttons (desktop XInput). Android delivers pads as key events instead. */
    fun setPadListener(listener: ((Pad) -> Unit)?) {}
    fun setFullscreen(on: Boolean) {}
    /** Human-readable name of a key code (desktop key remapping). */
    fun keyName(code: Long): String = code.toString()
}

/** PCM output sink implemented per platform; the synthesizer lives in common code. */
interface AudioOut {
    val sampleRate: Int
    /** Play a mono 16-bit clip once (fire and forget). */
    fun play(pcm: ShortArray, volume: Float)
    /** Start/replace a looping ambient bed. */
    fun loop(pcm: ShortArray?, volume: Float)
    fun setLoopVolume(volume: Float)
    /** Second looping channel for music. */
    fun music(pcm: ShortArray?, volume: Float) {}
    fun setMusicVolume(volume: Float) {}
    fun release()
}

object SilentAudio : AudioOut {
    override val sampleRate = 22050
    override fun play(pcm: ShortArray, volume: Float) {}
    override fun loop(pcm: ShortArray?, volume: Float) {}
    override fun setLoopVolume(volume: Float) {}
    override fun release() {}
}

val LocalPlatform = staticCompositionLocalOf<Platform> { error("Platform not provided") }
