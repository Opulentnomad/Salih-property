# Balance by simulation — «قافلة: دروب الجزيرة»

Command: `./gradlew :engine:runSim --args="runs=10000 out=balance/report_after.md"` (≈3.5 min on 4 cores).
Each run plays a full season headlessly with one of five bots on a different seed, cycling difficulties and
the 8 starting caravans. Full reports: [`report_before.md`](report_before.md), [`report_after.md`](report_after.md).

## Bots
| Bot | Plays like |
|---|---|
| greedy | margin-chaser: best estimated profit per day over every known market within 5 hops |
| cautious | same planner, larger reserves, avoids danger ≥7, max 3 hops, no ruins |
| contractor | planner that takes up to 4 contracts |
| gambler | smuggles contraband, fights instead of paying, takes risky event options |
| random | legal but aimless — the floor |

Trading bots only use what the UI shows: price snapshots of markets they have visited or heard about, route
days/terrain/danger, and their own stats. Market depth is estimated from the displayed price.

## Before → after (10,000 runs each)
| Bot / difficulty | Win % before | Win % after | Avg net worth before → after |
|---|---|---|---|
| greedy easy | 1.8 | **55.2** | 802 → 3,454 |
| greedy normal | 0.1 | **30.7** | 700 → 2,894 |
| greedy hard | 0.0 | **7.4** | 611 → 2,482 |
| cautious easy / normal / hard | 0.9 / 0.1 / 0.0 | 50.8 / 26.2 / 4.8 | |
| contractor easy / normal / hard | 0.7 / 0.0 / 0.0 | 51.6 / 33.1 / 13.1 | |
| gambler easy / normal / hard | 0.9 / 0.0 / 0.0 | 35.4 / 15.6 / 5.0 | |
| random (all) | 0.0 | 0.0 | ~450 → ~470 |

Targets: a competent player wins easy about half the time (a first-timer learns within a few seasons), normal
about one season in three-to-four with the outcome decided near the end (average winning day 125–130 of 150),
hard rarely; aimless play never wins. ✔

### Loss causes after tuning (trading bots)
Season ended before the contract: 39–91% of losses depending on difficulty (the intended tension); thirst 2–7%;
hunger 1–5%; bankruptcy < 0.6%. Random bot: hunger ~67%, thirst ~16%.
Season-over losers delivered on average 17–27% of the grand goods; on easy they ended with net worth ≈ cost
(execution, not money, was the gap — the contract panel now lists the cheapest known source for each good).

### Other measurements (after)
- 34 legs and 31.5 events per season; 185 of 252 events seen by bots across 10,000 runs; skill-check failure 12%.
- Encounters 3.0 per season: 0.36 won, 0.02 lost; the rest negotiated, bribed, fled or surrendered.
- Rival caravan finished the charter first in 19% of runs (halving the player's reward); average rival worth 4,475.
- Money flow per trading run: trade profit +1,954, contracts +1,309, events −48; food −367, wages −269, water −216.
- Most profitable goods: horses, coffee, frankincense, pearls, dates, myrrh, iron tools, ghee.
  Least: salt, indigo, barley, cinnamon, sesame oil, dried lime (cheap, shallow-margin staples — intended as
  filler cargo and contract goods).
- Legs by terrain per run: gravel 12.8, steppe 5.9, sand 5.6, mountain 3.7, wadi 3.4, coast 1.2, harrah 0.9,
  sabkha 0.3.
- Starting caravans (all bots, all difficulties): pearl merchant 30.7%, incense runner ~27%, nomad ~24%,
  cameleer/heir ~21%, bookseller 19.3%, peddler 18.7%, warden 14.5%.

## What changed, and the evidence that drove it
1. **Bots rewritten as route planners** (the first baseline bots made 2 purchases a season and wandered; a
   balance measured with them was meaningless).
2. **Water/food planning for dry stops** (traces showed deaths after chaining ruins → pass → well).
3. **Grand contract right-sized**: easy 1,300 goods + 900 fee (was 1,500 + 1,200); normal 1,600 + 1,200 (was
   2,200 + 2,000); hard 2,200 + 1,800 (was 2,900 + 2,800). Losers' net worth sat ~40% below the old cost.
4. **Market depth ×1.8** (`Markets.DEPTH`): equilibrium prices unchanged, slippage roughly halved, so bigger
   caravans actually earn more. Net worth after day 60 had plateaued at ~2,000 because a consumer town absorbed
   only ~80 dates before the price halved. Win rates jumped (greedy normal 12% → 30%).
5. **Rival upkeep (7/day) and capacity 360 → 300**: with deeper markets and no costs the rival finished first in
   26% of runs with 6,000 worth; now 19% and 4,475.
6. **Encounter defeat rule**: a guard-less caravan was declared defeated after round 3 even while negotiating;
   now defeat only when the caravan master is beaten down (defeats 0.34 → 0.02 per season).
7. **Partial grand deliveries surfaced in UI** and bots deliver goods as soon as a full set is held (a trace
   showed a bot holding every grand good on day 77, losing one to raiders while it waited to afford the fee).
8. **Weakest starting caravans boosted** (peddler 420 → 480 gold; bookseller +1 camel, 360 → 460; warden
   340 → 430). Bookseller 13% → 19%.
