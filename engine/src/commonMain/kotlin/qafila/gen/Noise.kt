package qafila.gen

import qafila.core.Rng
import kotlin.math.floor

/** Seeded 2D value noise with smooth interpolation, summed over octaves. Output roughly in [0,1]. */
class ValueNoise(rng: Rng, private val cell: Double, private val octaves: Int = 3) {
    private val size = 64
    private val table = DoubleArray(size * size) { rng.nextDouble() }

    private fun lattice(ix: Int, iy: Int): Double {
        val x = ((ix % size) + size) % size
        val y = ((iy % size) + size) % size
        return table[y * size + x]
    }

    private fun smooth(t: Double) = t * t * (3 - 2 * t)

    private fun single(x: Double, y: Double): Double {
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val fx = smooth(x - x0)
        val fy = smooth(y - y0)
        val a = lattice(x0, y0)
        val b = lattice(x0 + 1, y0)
        val c = lattice(x0, y0 + 1)
        val d = lattice(x0 + 1, y0 + 1)
        val top = a + (b - a) * fx
        val bottom = c + (d - c) * fx
        return top + (bottom - top) * fy
    }

    fun at(x: Double, y: Double): Double {
        var amp = 1.0
        var freq = 1.0 / cell
        var sum = 0.0
        var norm = 0.0
        for (o in 0 until octaves) {
            sum += single(x * freq + o * 17.3, y * freq + o * 9.1) * amp
            norm += amp
            amp *= 0.5
            freq *= 2.0
        }
        return sum / norm
    }
}
