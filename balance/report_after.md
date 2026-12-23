## After_tuning_10000_runs

Runs: 10000

| Bot | Difficulty | Runs | Win % | Avg days | Avg net worth | Bankrupt | Thirst | Hunger | Season over | Lost | Beat rival % |
|---|---|---|---|---|---|---|---|---|---|---|---|
| greedy | easy | 667 | 55.2 | 125 | 3454 | 0.0 | 4.3 | 1.5 | 39.0 | 0.0 | 42.6 |
| greedy | normal | 667 | 30.7 | 130 | 2894 | 0.6 | 5.4 | 2.5 | 60.7 | 0.0 | 30.3 |
| greedy | hard | 666 | 7.4 | 130 | 2482 | 0.3 | 5.0 | 1.4 | 86.0 | 0.0 | 20.1 |
| cautious | easy | 667 | 50.8 | 131 | 2980 | 0.1 | 2.4 | 0.7 | 45.9 | 0.0 | 33.7 |
| cautious | normal | 667 | 26.2 | 135 | 2568 | 0.0 | 3.1 | 0.6 | 70.0 | 0.0 | 24.4 |
| cautious | hard | 666 | 4.8 | 131 | 2238 | 0.2 | 2.1 | 1.8 | 91.1 | 0.0 | 19.4 |
| contractor | easy | 667 | 51.6 | 125 | 3795 | 0.4 | 5.2 | 2.1 | 40.6 | 0.0 | 47.1 |
| contractor | normal | 667 | 33.1 | 128 | 3182 | 0.0 | 4.6 | 3.3 | 58.9 | 0.0 | 34.2 |
| contractor | hard | 666 | 13.1 | 126 | 2721 | 0.2 | 5.1 | 3.2 | 78.4 | 0.2 | 27.3 |
| gambler | easy | 667 | 35.4 | 139 | 2726 | 0.1 | 7.0 | 3.0 | 54.4 | 0.0 | 33.9 |
| gambler | normal | 667 | 15.6 | 136 | 2243 | 0.1 | 6.3 | 4.5 | 73.3 | 0.1 | 22.6 |
| gambler | hard | 666 | 5.0 | 129 | 2033 | 0.3 | 5.9 | 3.8 | 85.0 | 0.2 | 14.7 |
| random | easy | 667 | 0.0 | 94 | 532 | 1.9 | 14.4 | 64.6 | 16.6 | 2.4 | 5.8 |
| random | normal | 667 | 0.0 | 79 | 460 | 0.7 | 18.1 | 66.7 | 12.3 | 2.1 | 2.5 |
| random | hard | 666 | 0.0 | 67 | 408 | 1.2 | 15.9 | 73.1 | 8.0 | 1.8 | 1.8 |

| Caravan | Runs | Win % (all bots) | Avg net worth |
|---|---|---|---|
| peddler | 1260 | 18.7 | 2074 |
| incense_runner | 1260 | 27.1 | 2612 |
| pearl_merchant | 1255 | 30.7 | 2711 |
| bookseller | 1245 | 19.3 | 2075 |
| cameleer | 1245 | 20.6 | 2361 |
| heir | 1245 | 20.6 | 2193 |
| warden | 1245 | 14.5 | 2057 |
| nomad | 1245 | 23.9 | 2430 |

Encounters per run: 3.03, victories 0.36, defeats 0.02; events per run 31.4; contracts done 6.76; legs 33.9; actions 197

  easy: 1200 season-over losses, grand goods 27%, net worth 2268 vs cost 2208
  normal: 1754 season-over losses, grand goods 23%, net worth 2112 vs cost 2803
  hard: 2268 season-over losses, grand goods 17%, net worth 2131 vs cost 3998
Season-over losses (5222): avg grand goods delivered 21%, fee paid 0%, avg net worth 2156 vs grand cost 3185

Legs by terrain per trader run: coast 1.2 · gravel 12.8 · harrah 0.9 · mountain 3.7 · sabkha 0.3 · sand 5.6 · steppe 5.9 · wadi 3.4

Money flow per trader run: trade profit 1994; event_gold -47; income_contracts 1306; spend_camels 71; spend_food 364; spend_items 41; spend_wages 268; spend_water 215

Rival: finished the charter in 19.0% of runs; avg rival net worth 4475

Most profitable goods (total trade profit across trader runs): horses 245/run, coffee 194/run, frankincense 190/run, pearls 167/run, dates 130/run, myrrh 102/run, iron_tools 101/run, ghee 91/run

Least profitable goods: salt 2/run, indigo 2/run, cinnamon 2/run, sesame_oil 1/run, barley 1/run, dried_lime 0/run

Most frequent events and how bots chose (choice index: share, failed checks in brackets):

- `lone_traveller` (6167): #0 100%
- `arr_lost_camel_found` (4659): #0 100%
- `arr_sick_child` (4644): #0 11% · #1 11% · #2 78%
- `arr_coffee_welcome` (4590): #0 100%
- `arr_beggar_poet` (4572): #1 100%
- `arr_news_seeker` (4535): #0 100%
- `arr_spoiled_cargo` (4255): #0 88% · #1 12% [56% fail]
- `des_well_feud` (4174): #0 2% [7% fail] · #1 98%
- `des_lost_caravan` (4110): #1 71% [58% fail] · #2 29%
- `arr_ex_crew_greets` (4015): #0 100%

Event choices recorded: 251111 across 185/252 distinct events; skill-check failure share 12.2%

