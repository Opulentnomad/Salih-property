package qafila.content.data

import qafila.content.ContractKind.*
import qafila.content.ContractTemplate
import qafila.core.L
import qafila.model.GoodCategory

val CONTRACT_TEMPLATES: List<ContractTemplate> = listOf(
    ContractTemplate("staples_run", DELIVERY, L("مؤونة لأهل {target}", "Provisions for {target}"),
        L("تجار {issuer} يطلبون {qty} من {good} إلى {target} قبل يوم {deadline}.", "The merchants of {issuer} need {qty} {good} delivered to {target} by day {deadline}."),
        categories = listOf(GoodCategory.STAPLE), qtyMin = 20, qtyMax = 50, hopsMin = 1, hopsMax = 3, rewardMul = 1.0, rep = 4),
    ContractTemplate("letter_run", COURIER, L("رسالة مختومة", "A Sealed Letter"),
        L("رسالة مختومة من {issuer} إلى {target}. لا تسأل عن محتواها، وأوصلها قبل يوم {deadline}.", "A sealed letter from {issuer} to {target}. Don't ask what's inside; deliver it by day {deadline}."),
        hopsMin = 2, hopsMax = 5, rewardMul = 1.0, rep = 5),
    ContractTemplate("fetch_luxury", PROCURE, L("طلب نفيس", "A Precious Order"),
        L("وجيه في {issuer} يريد {qty} من {good} يُجلب إليه قبل يوم {deadline}.", "A notable of {issuer} wants {qty} {good} brought to him by day {deadline}."),
        categories = listOf(GoodCategory.LUXURY, GoodCategory.AROMATIC, GoodCategory.SEA), qtyMin = 3, qtyMax = 10, hopsMin = 2, hopsMax = 5, rewardMul = 1.2, rep = 6),
)
