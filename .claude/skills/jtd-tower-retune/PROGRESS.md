# The final pass: what is done

Tick a step in the commit that ends it. A date and a few words beside a tick are enough; no history.

## Before the first tower
- [x] Baseline measured and copied to `target/balance-baseline` (with spells) and `target/balance-baseline-nospells` (2026-12-23)
- [x] The approach approved by the owner (2026-12-23): `docs/BALANCE.md`, "The final pass". 80 Walkers a tower and 3,000 for the team at Tier IV,
  without player spells; one stop per tower; the Mortar as rehearsal
- [ ] The anchor team settled from two starts. Until then: `obelisk=full:4,sniper=full:4:sniper.ricochet_on_crit,burst=full:burst.hexer:4,scorcher=full:4:scorcher.dragons_breath,aerie=full:4,mortar=full:4`, 2,770 Walkers with the Mortar's Napalm
- [x] Every tower's whole builds listed (2026-12-24), on both seed sets

## Towers
Numbers and prices of all but the Beacon are in the game; their reasons and the refused values are in `docs/TUNING.md`.
Raw results: `target/balance-run/night-2026-12-24/`.

| Tower | listed and taken apart | the owner's answers | tuned and closed |
| --- | --- | --- | --- |
| Mortar (rehearsal) | 2026-12-23 | | |
| Obelisk | 2026-12-24 | | |
| Aerie | 2026-12-24 | | |
| Scorcher | 2026-12-24 | | |
| Burst | 2026-12-24 | | |
| Sniper | 2026-12-24 | | |
| Beacon | 2026-12-24 | | |

## Then, for all towers (order agreed by the owner 2026-12-24)
- [x] 1 Clusters: every pick against its siblings with everything else the same, at the tier it opens and at Tier IV, alone and in the team; the weakest holds 85%
  - [x] first Cryo: every 4th pulse with a freeze of 1 s, read on several wave shapes against today's (2026-12-24)
  - [x] Terror's and Torment's Daze at 0.25 s (2026-12-24)
  - [x] all clusters measured, candidates in `docs/TUNING.md` (2026-12-24)
  - [x] the owner's answer on the clusters no number mends (2026-12-24)
- [x] 2 Every whole build of the changed towers under the final numbers, and Tiers I to III, on both seed sets
- [x] 3 Prices, once: a finished tower about 225 credits (2026-12-24)
- [x] 4 Each node's worth against its price (2026-12-24)
- [x] 5 Numbers and prices into the game, then teams and `WavePowerReport --full` (2026-12-24)
  - [x] `PlayCheck --replay` of all five plays, with the spells and without (2026-12-26, `docs/TUNING.md`)
- [x] The Beacon's Spotlight lowered the team through the Aerie's aim: the player points out its enemy (`docs/TUNING.md`)
- [x] Player spells
  - [x] each weighed in the anchor team: Menhir and Effigy stand out (2026-12-24, `docs/TUNING.md`)
  - [x] cooldowns, prices and the Effigy's share chosen by the owner (2026-12-25)
- [x] The level plays and bosses (2026-12-26, `docs/TUNING.md`)
