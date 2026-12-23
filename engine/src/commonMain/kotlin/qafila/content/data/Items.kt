package qafila.content.data

import qafila.content.ItemCategory.*
import qafila.content.ItemDef
import qafila.content.Mod
import qafila.core.L
import qafila.model.Stat

val ITEMS: List<ItemDef> = listOf(
    ItemDef("spears", L("رماح الحراسة", "Guard Spears"), L("رماح طويلة تبقي الغزاة على مسافة.", "Long spears that keep raiders at arm's length."), ARMS, 90, 6.0,
        listOf(Mod(Stat.GUARD_DAMAGE, 2.0))),
    ItemDef("hide_waterskins", L("قِرَب جلدية", "Leather Waterskins"), L("قرب إضافية تحمل ماء أكثر لكل راحلة.", "Extra skins carry more water on every camel."), WATER, 60, 4.0,
        listOf(Mod(Stat.WATER_CAPACITY, 20.0))),
    ItemDef("star_chart", L("خريطة النجوم", "Star Chart"), L("مخطوطة تهدي الدليل في الليالي المظلمة.", "A chart that guides your guide on moonless nights."), NAVIGATION, 120, 0.5,
        listOf(Mod(Stat.NAVIGATION, 1.0), Mod(Stat.SPEED_PCT, 3.0))),
    ItemDef("pack_saddles", L("رحال محكمة", "Fitted Pack Saddles"), L("رحال جديدة توزع الحمل فلا تتقرح الظهور.", "New saddles that spread the load and spare the camels' backs."), SADDLE, 140, 0.0,
        listOf(Mod(Stat.CARGO_CAPACITY_PCT, 10.0), Mod(Stat.CAMEL_REGEN, 0.5))),
)
