package qafila.app

import androidx.compose.ui.input.key.Key
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Structure

/** Remappable desktop key bindings. Stored in settings as action name → key code. */
class KeyBinds(private val map: Map<Pad, List<Key>>) {
    fun lookup(k: Key, typing: Boolean): Pad? {
        if (typing && k != Key.Escape && k != Key.Enter && k != Key.DirectionUp && k != Key.DirectionDown) return null
        for ((pad, keys) in map) if (k in keys) return pad
        return null
    }

    companion object {
        val defaults: Map<Pad, List<Key>> = mapOf(
            Pad.UP to listOf(Key.DirectionUp, Key.W),
            Pad.DOWN to listOf(Key.DirectionDown, Key.S),
            Pad.LEFT to listOf(Key.DirectionLeft, Key.A),
            Pad.RIGHT to listOf(Key.DirectionRight, Key.D),
            Pad.A to listOf(Key.Enter, Key.Spacebar, Key.NumPadEnter),
            Pad.B to listOf(Key.Escape, Key.Backspace),
            Pad.LB to listOf(Key.Q, Key.PageUp),
            Pad.RB to listOf(Key.E, Key.PageDown),
            Pad.START to listOf(Key.M, Key.F10),
        )

        fun from(custom: Map<String, Long>): KeyBinds {
            if (custom.isEmpty()) return KeyBinds(defaults)
            val m = defaults.toMutableMap()
            for ((name, code) in custom) {
                val pad = runCatching { Pad.valueOf(name) }.getOrNull() ?: continue
                m[pad] = listOf(Key(code)) + (defaults[pad]?.filter { it == Key.DirectionUp || it == Key.DirectionDown || it == Key.DirectionLeft || it == Key.DirectionRight || it == Key.Escape } ?: emptyList())
            }
            return KeyBinds(m)
        }
    }
}

/**
 * XInput gamepad poller for Windows handhelds (ROG Ally X presents its controls as XInput).
 * Polls at 60 Hz only while the window is focused, 4 Hz otherwise; no-op on other OSes.
 */
class XInputGamepad(private val emit: (Pad) -> Unit) {
    @Volatile var focused = true
    @Volatile private var running = false
    private var thread: Thread? = null

    @Suppress("unused")
    @Structure.FieldOrder("dwPacketNumber", "wButtons", "bLeftTrigger", "bRightTrigger", "sThumbLX", "sThumbLY", "sThumbRX", "sThumbRY")
    class State : Structure() {
        @JvmField var dwPacketNumber: Int = 0
        @JvmField var wButtons: Short = 0
        @JvmField var bLeftTrigger: Byte = 0
        @JvmField var bRightTrigger: Byte = 0
        @JvmField var sThumbLX: Short = 0
        @JvmField var sThumbLY: Short = 0
        @JvmField var sThumbRX: Short = 0
        @JvmField var sThumbRY: Short = 0
    }

    interface XInput : Library { fun XInputGetState(index: Int, state: State): Int }

    fun start() {
        if (!System.getProperty("os.name").lowercase().contains("win")) return
        val lib = listOf("xinput1_4", "xinput1_3", "xinput9_1_0").firstNotNullOfOrNull { runCatching { Native.load(it, XInput::class.java) }.getOrNull() } ?: return
        running = true
        thread = Thread({ loop(lib) }, "qafila-xinput").apply { isDaemon = true; start() }
    }

    fun stop() { running = false }

    private fun loop(lib: XInput) {
        val st = State()
        var prev = 0
        var stickDir: Pad? = null
        var repeatAt = 0L
        while (running) {
            if (!focused) { Thread.sleep(250); continue }
            val ok = runCatching { lib.XInputGetState(0, st) == 0 }.getOrDefault(false)
            if (!ok) { Thread.sleep(500); continue }
            val b = st.wButtons.toInt() and 0xFFFF
            val pressed = b and prev.inv()
            prev = b
            val map = listOf(0x0001 to Pad.UP, 0x0002 to Pad.DOWN, 0x0004 to Pad.LEFT, 0x0008 to Pad.RIGHT, 0x0010 to Pad.START,
                0x0020 to Pad.SELECT, 0x0100 to Pad.LB, 0x0200 to Pad.RB, 0x1000 to Pad.A, 0x2000 to Pad.B, 0x4000 to Pad.X, 0x8000 to Pad.Y)
            for ((mask, pad) in map) if (pressed and mask != 0) post(pad)
            // left stick as d-pad with auto-repeat
            val x = st.sThumbLX.toInt(); val y = st.sThumbLY.toInt()
            val dz = 16000
            val dir = when { y > dz -> Pad.UP; y < -dz -> Pad.DOWN; x < -dz -> Pad.LEFT; x > dz -> Pad.RIGHT; else -> null }
            val now = System.currentTimeMillis()
            if (dir != stickDir) { stickDir = dir; if (dir != null) { post(dir); repeatAt = now + 380 } }
            else if (dir != null && now >= repeatAt) { post(dir); repeatAt = now + 140 }
            Thread.sleep(16)
        }
    }

    private fun post(p: Pad) = java.awt.EventQueue.invokeLater { emit(p) }
}
