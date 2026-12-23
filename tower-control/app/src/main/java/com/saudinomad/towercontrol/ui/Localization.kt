package com.saudinomad.towercontrol.ui

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.LayoutDirection
import com.saudinomad.towercontrol.R
import com.saudinomad.towercontrol.engine.PathReason
import com.saudinomad.towercontrol.engine.Wind
import java.util.Locale
import kotlin.math.roundToInt

/**
 * In-app language switch (Arabic RTL / English) without restarting the activity:
 * provides a localized Context/Configuration and the matching layout direction.
 */
@Composable
fun ProvideLanguage(language: String, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val config = remember(language, baseConfig) {
        val locale = Locale.forLanguageTag(language)
        Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
    }
    val ctx = remember(config, base) { base.createConfigurationContext(config) }
    CompositionLocalProvider(
        LocalContext provides ctx,
        LocalConfiguration provides config,
        LocalResources provides ctx.resources,
        LocalLayoutDirection provides if (language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content,
    )
}

/** Language to use when the player has not chosen one yet. */
fun defaultLanguage(): String = if (Locale.getDefault().language == "ar") "ar" else "en"

/** Numbers always use Latin digits, like callsigns and runway numbers. */
fun num(v: Int): String = v.toString()

/** Keeps Latin callsigns intact inside Arabic sentences (Unicode first-strong isolate). */
fun iso(text: String): String = "\u2068$text\u2069"

fun windText(w: Wind): String =
    String.format(Locale.US, "%03d° %dkt", (w.fromDeg.roundToInt() % 360).let { if (it == 0) 360 else it }, w.knots.roundToInt())

@StringRes
fun airportName(id: String): Int = when (id) {
    "madinah" -> R.string.airport_madinah
    "taif" -> R.string.airport_taif
    "abha" -> R.string.airport_abha
    "jeddah" -> R.string.airport_jeddah
    "dammam" -> R.string.airport_dammam
    else -> R.string.airport_riyadh
}

@StringRes
fun airportFeature(id: String): Int = when (id) {
    "madinah" -> R.string.feature_madinah
    "taif" -> R.string.feature_taif
    "abha" -> R.string.feature_abha
    "jeddah" -> R.string.feature_jeddah
    "dammam" -> R.string.feature_dammam
    else -> R.string.feature_riyadh
}

@StringRes
fun reasonText(r: PathReason): Int = when (r) {
    PathReason.OK, PathReason.VECTOR -> R.string.verdict_vector
    PathReason.WRONG_ANGLE -> R.string.reason_wrong_angle
    PathReason.MARGINAL_ANGLE -> R.string.reason_marginal_angle
    PathReason.JOIN_AT_THRESHOLD -> R.string.reason_join_at_threshold
    PathReason.SHORT_FINAL -> R.string.reason_short_final
    PathReason.RUNWAY_OCCUPIED -> R.string.reason_runway_occupied
    PathReason.RUNWAY_CLOSED -> R.string.reason_runway_closed
    PathReason.SEQUENCE_TIGHT -> R.string.reason_sequence_tight
    PathReason.NEEDS_LONG_RUNWAY -> R.string.reason_needs_long_runway
    PathReason.TAILWIND_HEAVY -> R.string.reason_tailwind_heavy
    PathReason.TAILWIND_LONG_ROLLOUT -> R.string.reason_tailwind_rollout
    PathReason.CROSSWIND -> R.string.reason_crosswind
    PathReason.HELI_NEEDS_PAD -> R.string.reason_heli_needs_pad
    PathReason.PAD_FOR_HELI_ONLY -> R.string.reason_pad_for_heli
    PathReason.PAD_OCCUPIED -> R.string.reason_pad_occupied
    PathReason.NO_FLY_ZONE -> R.string.reason_no_fly
    PathReason.DEPART_ALONG_RUNWAY -> R.string.reason_depart_along_runway
    PathReason.DEPART_TO_EXIT -> R.string.reason_depart_to_exit
    PathReason.DEPART_TRAFFIC_ON_FINAL -> R.string.reason_depart_traffic
}
