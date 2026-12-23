package qafila.app

/** Converts a mono 16-bit clip to little-endian bytes for JVM audio APIs. */
fun ShortArray.toLeBytes(volume: Float): ByteArray {
    val out = ByteArray(size * 2)
    for (i in indices) {
        val v = (this[i] * volume).toInt().coerceIn(-32768, 32767)
        out[2 * i] = (v and 0xFF).toByte()
        out[2 * i + 1] = ((v shr 8) and 0xFF).toByte()
    }
    return out
}
