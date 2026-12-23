package qafila.sim

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import qafila.core.L

enum class CombatMove(val label: L, val cooldown: Int) {
    STRIKE(L("ضربة", "Strike"), 0),
    VOLLEY(L("رشق السهام", "Volley"), 2),
    SHIELD(L("ترس الحماية", "Shield Wall"), 2),
    INTIMIDATE(L("إرهاب", "Intimidate"), 3),
    RALLY(L("حماسة", "Rally"), 3),
    FEINT(L("مخادعة", "Feint"), 4),
    NEGOTIATE(L("تفاوض", "Negotiate"), 0),
    BRIBE(L("رشوة", "Bribe"), 0),
    FLEE(L("فرار", "Flee"), 0),
    SURRENDER(L("التنازل عن حمولة", "Surrender Cargo"), 0),
}

@Serializable
sealed class Action {
    @Serializable @SerialName("travel") data class Travel(val route: Int) : Action()
    @Serializable @SerialName("continue") data object Continue : Action()
    @Serializable @SerialName("buy") data class Buy(val good: String, val qty: Int) : Action()
    @Serializable @SerialName("sell") data class Sell(val good: String, val qty: Int) : Action()
    @Serializable @SerialName("water") data class BuyWater(val qty: Int) : Action()
    @Serializable @SerialName("food") data class BuyFood(val qty: Int) : Action()
    @Serializable @SerialName("rest") data class Rest(val days: Int) : Action()
    @Serializable @SerialName("buyCamel") data class BuyCamel(val breed: String) : Action()
    @Serializable @SerialName("sellCamel") data class SellCamel(val camel: Int) : Action()
    @Serializable @SerialName("hire") data class Hire(val crew: String) : Action()
    @Serializable @SerialName("dismiss") data class Dismiss(val crew: String) : Action()
    @Serializable @SerialName("buyItem") data class BuyItem(val item: String) : Action()
    @Serializable @SerialName("sellItem") data class SellItem(val item: String) : Action()
    @Serializable @SerialName("accept") data class AcceptContract(val id: Int) : Action()
    @Serializable @SerialName("abandonContract") data class AbandonContract(val id: Int) : Action()
    @Serializable @SerialName("deliver") data class DeliverContract(val id: Int) : Action()
    @Serializable @SerialName("grand") data object DeliverGrand : Action()
    @Serializable @SerialName("choose") data class Choose(val index: Int) : Action()
    @Serializable @SerialName("combat") data class Combat(val move: CombatMove, val crew: String? = null) : Action()
    @Serializable @SerialName("borrow") data class Borrow(val amount: Int) : Action()
    @Serializable @SerialName("repay") data class Repay(val amount: Int) : Action()
    @Serializable @SerialName("rumors") data object HearRumors : Action()
    @Serializable @SerialName("heal") data object Heal : Action()
    @Serializable @SerialName("explore") data object Explore : Action()
    @Serializable @SerialName("dive") data class Dive(val days: Int) : Action()
    @Serializable @SerialName("drop") data class Drop(val good: String, val qty: Int) : Action()
    @Serializable @SerialName("abandonRun") data object AbandonRun : Action()
}

class ActionResult(val ok: Boolean, val message: L? = null) {
    companion object {
        val OK = ActionResult(true)
        fun fail(ar: String, en: String) = ActionResult(false, L(ar, en))
    }
}
