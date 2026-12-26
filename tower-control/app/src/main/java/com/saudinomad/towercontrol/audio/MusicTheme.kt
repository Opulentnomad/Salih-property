package com.saudinomad.towercontrol.audio

enum class Lead { OUD, FLUTE, QANUN, LYRE, SYNTH }

/**
 * One original tune: a scale (semitones above [tonic], quarter tones allowed), a tempo, a lead
 * instrument, a bass note per bar and four melodic phrases of four bars each.
 */
class MusicTheme(
    val id: String,
    val tonic: Int,
    val scale: DoubleArray,
    val bpm: Double,
    val lead: Lead,
    /** Beats per bar: 4, or 3 for a swaying 6/8 feel (two eighths per beat). */
    val beatsPerBar: Int,
    /** Scale degree of the bass for each of 8 bars (played twice). */
    val bass: IntArray,
    /** Phrases as "beat:degree" pairs; degree 0 is the tonic, 7 the octave, negatives go below. */
    val phrases: Array<String>,
    /** One bar of percussion in eighth notes: D = deep, T = sharp, . = rest. */
    val rhythm: String,
    val echo: Float = 0.28f,
) {
    companion object {
        private val HIJAZ = doubleArrayOf(0.0, 1.0, 4.0, 5.0, 7.0, 8.0, 10.0)
        private val RAST = doubleArrayOf(0.0, 2.0, 3.5, 5.0, 7.0, 9.0, 10.5)
        private val BAYATI = doubleArrayOf(0.0, 1.5, 3.0, 5.0, 7.0, 8.0, 10.0)
        private val NAHAWAND = doubleArrayOf(0.0, 2.0, 3.0, 5.0, 7.0, 8.0, 10.0)
        private val AJAM = doubleArrayOf(0.0, 2.0, 4.0, 5.0, 7.0, 9.0, 11.0)
        private val KURD = doubleArrayOf(0.0, 1.0, 3.0, 5.0, 7.0, 8.0, 10.0)

        /** Menus: the original calm Hijaz mood. */
        val MENU = MusicTheme(
            "menu", 62, HIJAZ, 80.0, Lead.OUD, 4, intArrayOf(0, 0, 1, 0, 3, 3, 1, 0),
            arrayOf(
                "0:0 1.5:1 2:2 3:3 4:4 6:3 6.5:2 8:1 9.5:2 10:1 12:0",
                "2:3 3:4 4:5 5.5:4 6:3 8:2 9.5:1 12:0",
                "2:4 3:5 4:6 5.5:5 6:4 8:3 10:2 12:4",
                "2:3 3:2 4:3 6:2 7:1 8:2 10:1 12:0",
            ),
            "DT.TD.T.",
        )

        /** Madinah: serene and unhurried, a breathy flute in Rast. */
        val MADINAH = MusicTheme(
            "madinah", 60, RAST, 66.0, Lead.FLUTE, 4, intArrayOf(0, 0, 3, 0, 4, 3, 1, 0),
            arrayOf(
                "0:4 3:3 4:2 6:1 8:2 11:3 12:4",
                "0:5 2:4 4:3 6:2 7:1 8:0 12:0",
                "0:4 2:6 4:7 7:6 8:5 10:4 12:4",
                "0:3 2:4 3:3 4:2 6:1 8:-1 10:1 12:0",
            ),
            "D..T..T.", echo = 0.34f,
        )

        /** Taif: a flowing oud in Bayati, like an evening among the rose farms. */
        val TAIF = MusicTheme(
            "taif", 62, BAYATI, 88.0, Lead.OUD, 4, intArrayOf(0, 0, 3, 3, 6, 3, 1, 0),
            arrayOf(
                "0:0 0.5:1 1:2 2:3 3:2 4:3 5:4 6:3 7:2 8:1 9:2 10:1 10.5:0 12:0 13:-1 14:0",
                "0:3 1:4 2:5 3:4 4:3 5:4 6:3 7:2 8:3 9:2 10:1 12:0",
                "0:4 0.5:5 1:6 2:7 4:6 5:5 6:4 7:3 8:4 9:5 10:4 12:3 14:4",
                "0:3 1:2 2:3 3:4 4:3 5:2 6:1 7:2 8:1 9:0 10:-1 11:1 12:0",
            ),
            "DTTTD.T.",
        )

        /** Abha: bright highland dance in a swaying triple metre, plucked qanun. */
        val ABHA = MusicTheme(
            "abha", 65, AJAM, 104.0, Lead.QANUN, 3, intArrayOf(0, 0, 4, 0, 3, 3, 4, 0),
            arrayOf(
                "0:0 1:2 2:4 3:5 4:4 5:2 6:1 7:2 8:4 9:2",
                "0:4 1:5 2:7 3:5 4:4 5:2 6:4 7:1 8:2 9:0",
                "0:7 1:7 2:5 3:4 4:5 5:7 6:8 7:7 8:5 9:4",
                "0:5 1:4 2:2 3:4 4:2 5:1 6:2 7:1 8:-2 9:0",
            ),
            "D.TT.T", echo = 0.2f,
        )

        /** Jeddah: lively Red Sea lyre in Hijaz with a rolling harbour beat. */
        val JEDDAH = MusicTheme(
            "jeddah", 64, HIJAZ, 112.0, Lead.LYRE, 4, intArrayOf(0, 0, 0, 1, 0, 3, 1, 0),
            arrayOf(
                "0:0 0.5:0 1:2 1.5:1 2:0 3:2 4:3 4.5:4 5:3 5.5:2 6:1 7:2 8:0 8.5:0 9:2 9.5:1 10:0 11:-1 12:0",
                "0:4 0.5:4 1:5 1.5:4 2:3 3:2 4:3 5:4 6:3 6.5:2 7:1 8:2 9:3 10:2 10.5:1 12:0",
                "0:4 1:6 2:7 2.5:6 3:5 4:4 5:5 6:4 6.5:3 7:2 8:4 8.5:5 9:4 10:3 11:2 12:4",
                "0:3 0.5:3 1:2 2:1 3:2 4:3 5:2 6:1 7:0 8:1 9:2 10:1 11:-1 12:0",
            ),
            "D.TTD.TT", echo = 0.18f,
        )

        /** Dammam: warm Gulf night in Nahawand, flute over a leaning, syncopated beat. */
        val DAMMAM = MusicTheme(
            "dammam", 62, NAHAWAND, 92.0, Lead.FLUTE, 4, intArrayOf(0, 5, 3, 4, 0, 5, 6, 0),
            arrayOf(
                "0:4 1.5:3 2:2 3:1 4:0 6:2 8:3 9.5:4 10:3 12:4",
                "0:7 1.5:6 2:5 3:4 4:5 6:3 8:4 9.5:3 10:2 12:1",
                "0:2 1:3 2:4 4:7 6:6 7:5 8:4 10:5 12:4",
                "0:5 1.5:4 2:3 4:2 5:3 6:1 8:2 9.5:1 10:-1 12:0",
            ),
            "D..D..T.",
        )

        /** Riyadh: the busy capital at night, a driving pulse and a synth lead in Kurd. */
        val RIYADH = MusicTheme(
            "riyadh", 62, KURD, 120.0, Lead.SYNTH, 4, intArrayOf(0, 0, 5, 6, 0, 3, 1, 0),
            arrayOf(
                "0:0 1:0 1.5:2 2:3 3:4 4:3 5.5:2 6:1 8:0 9:0 9.5:2 10:4 11:5 12:4",
                "0:7 1.5:6 2:5 3:4 4:5 5.5:4 6:3 8:4 9.5:3 10:2 11:1 12:0",
                "0:4 1:4 1.5:5 2:7 4:8 5.5:7 6:5 8:7 9.5:5 10:4 12:5",
                "0:4 1.5:3 2:2 3:3 4:2 5.5:1 6:2 8:1 9.5:0 10:-1 12:0",
            ),
            "D.TDD.T.", echo = 0.32f,
        )

        val ALL = listOf(MENU, MADINAH, TAIF, ABHA, JEDDAH, DAMMAM, RIYADH)

        /** Theme for an airport id, or the menu theme. */
        fun of(airportId: String?): MusicTheme = ALL.firstOrNull { it.id == airportId } ?: MENU
    }
}
