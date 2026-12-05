package app.mangafold.domain

/** Removes ANSI/VT escape sequences (colours, cursor moves, OSC) and bare carriage returns. */
object AnsiStripper {
    private val CSI = Regex("\u001B\\[[0-?]*[ -/]*[@-~]")
    private val OSC = Regex("\u001B\\][^\u0007\u001B]*(?:\u0007|\u001B\\\\)")
    private val OTHER = Regex("\u001B[@-Z\\\\-_]")

    fun strip(s: String): String =
        OTHER.replace(CSI.replace(OSC.replace(s, ""), ""), "").replace("\r", "")
}
