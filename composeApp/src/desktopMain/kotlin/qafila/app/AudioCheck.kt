package qafila.app

import java.io.File

/** Generates every procedural sound, reports timing/levels, and writes WAVs for auditioning. */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "build/audio").apply { mkdirs() }
    val sr = 22050
    fun wav(name: String, pcm: ShortArray) {
        val data = pcm.toLeBytes(1f)
        val f = File(out, "$name.wav")
        f.outputStream().use { o ->
            fun i32(v: Int) = byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte(), ((v shr 16) and 0xff).toByte(), ((v shr 24) and 0xff).toByte())
            fun i16(v: Int) = byteArrayOf((v and 0xff).toByte(), ((v shr 8) and 0xff).toByte())
            o.write("RIFF".toByteArray()); o.write(i32(36 + data.size)); o.write("WAVEfmt ".toByteArray())
            o.write(i32(16)); o.write(i16(1)); o.write(i16(1)); o.write(i32(sr)); o.write(i32(sr * 2)); o.write(i16(2)); o.write(i16(16))
            o.write("data".toByteArray()); o.write(i32(data.size)); o.write(data)
        }
    }
    var totalMs = 0L
    fun check(name: String, make: () -> ShortArray) {
        val t0 = System.nanoTime()
        val pcm = make()
        val ms = (System.nanoTime() - t0) / 1_000_000
        totalMs += ms
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        val rms = kotlin.math.sqrt(pcm.sumOf { it.toDouble() * it } / pcm.size)
        println("AUDIO %-10s %6.2fs peak=%5d rms=%6.0f gen=%dms".format(name, pcm.size / sr.toDouble(), peak, rms, ms))
        require(peak in 1000..32767) { "$name has bad level" }
        wav(name, pcm)
    }
    for (n in listOf("click", "coin", "depart", "arrive", "event", "danger", "strike", "victory", "defeat", "page", "buy", "coins", "water", "camel", "deal", "rest", "nope", "hit")) check(n) { SynthBank.make(n, sr) }
    for (n in listOf("wind", "storm", "night", "town", "sea")) check("amb_$n") { SynthBank.ambient(n, sr) }
    for (m in SynthBank.MOODS) check("m_$m") { SynthBank.music(m, sr) }
    println("AUDIO total generation ${totalMs}ms")
}
