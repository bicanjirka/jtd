---
name: jtd-balance-tools
description: Run jTD's measured balance pipeline - EnemyPowerReport (every enemy and rank against the Walker), TowerBench (every build of every tower), TowerReport (prices and verdicts), TowerPriceWriter (writes the prices into the towers), WavePowerReport (every round of every level) and PlayCheck (a level played by players) - and read what each stores in target/balance/. Use when judging or tuning numbers of towers, enemies, levels, waves or upgrade nodes.
---

`docs/BALANCE.md` is the manual: the pipeline's order, what each stage stores and reads, the probe rig, the scales and
the targets a verdict checks. Read it before judging a number. For a per-tower retune, the `tower-retune` skill leads.

```bash
mvn -q compile exec:java -Dexec.mainClass=td.balance.EnemyPowerReport   # --kinds golem,yeti --ranks grunt,elite --fit golem=1.7; seconds
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench         # --towers sniper,burst --scenarios stream,group --quick; a minute
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerReport        # --tower sniper prints one tower's rows; seconds
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerPriceWriter   # writes the report's prices into the towers' sources
mvn -q compile exec:java -Dexec.mainClass=td.balance.WavePowerReport    # --levels rift,hive; two minutes
mvn -q compile exec:java -Dexec.mainClass=td.balance.PlayCheck          # --level rift --seed 7 --players best,mortar --ahead 1 --verbose; twenty minutes
```

- Run the stages in order: each reads what the one before stored in `target/balance/`. A tower change is followed by
  `TowerBench` and `TowerReport`, then `WavePowerReport`; a wave change by `WavePowerReport`, then `PlayCheck`.
- A run narrowed by `--kinds`, `--levels` or `--players` stores nothing for the next stage; a full run does.
- Each stage writes a tab-separated sheet for the next and an HTML page for a person (`target/balance/*.html`).
