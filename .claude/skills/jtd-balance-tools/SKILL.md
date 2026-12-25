---
name: jtd-balance-tools
description: Run jTD's measured balance pipeline - EnemyPowerReport (every enemy and rank against the Walker), TowerBench (every build of every tower), BuildBench (builds you name, alone and in a team), RoundBench (builds and the player's spells on real rounds), TowerReport (prices and verdicts), TowerPriceWriter (writes the prices into the towers), WavePowerReport (every round of every level), PlayCheck (a level played by players), BossCheck (the power a placed boss can take), BossBench (every type boss levelled on one benchmark) and BossMechanicWeigher (what each part of a boss's fight is worth) - and read what each stores in target/balance/. Use when judging or tuning numbers of towers, enemies, levels, waves or upgrade nodes.
---

`docs/BALANCE.md` is the manual: the pipeline's order, what each stage stores and reads, the probe rig, the scales and
the targets a verdict checks. Read it before judging a number. For a per-tower retune, the `jtd-tower-retune` skill leads.

```bash
mvn -q compile exec:java -Dexec.mainClass=td.balance.EnemyPowerReport   # --kinds golem,yeti --ranks grunt,elite --fit golem=1.7
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerBench -Dexec.args="--towers sniper"   # --nodes sniper.x,sniper.y --teams --scenarios stream,group; or --full
mvn -q compile exec:java -Dexec.mainClass=td.balance.BuildBench -Dexec.args="--builds sniper=strategy:crit --each-node"   # named builds, alone and in a team, with a real boss; --team burst=full:4,... --scenarios hidden,mending --bosses knight,ghost; --spells casts the player's spells
mvn -q compile exec:java -Dexec.mainClass=td.balance.RoundBench -Dexec.args="--builds aerie=full:4 --spells"   # named builds in a team on late rounds of real levels; --everyone casts every spell; --rounds hive/14 --seeds 12 --first-seed 13
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerReport        # --tower sniper prints one tower's rows
mvn -q compile exec:java -Dexec.mainClass=td.balance.TowerPriceWriter   # writes the report's prices into the towers' sources
mvn -q compile exec:java -Dexec.mainClass=td.balance.WavePowerReport -Dexec.args="--levels rift"   # or --full
mvn -q compile exec:java -Dexec.mainClass=td.balance.PlayCheck -Dexec.args="--level rift --replay"   # or --players best, or --full; --seed 7 --ahead 1 --verbose
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossCheck -Dexec.args="--boss yeti --level rift"   # --round 8 --lane 2; one placement's power limit, from the level's stored play-script-<level>.tsv
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossBench -Dexec.args="--boss yeti"   # or --full; --credits 1000 --ceiling --trials 800 --boundary --judged-from 201; a guess of a type boss's health at 100 against a general panel, and with --boundary the least purse that beats it
mvn -q compile exec:java -Dexec.mainClass=td.balance.BossMechanicWeigher -Dexec.args="--boss knight"   # a boss's limit whole and without each part, against a general panel and the defence a BossBench --ceiling run stored for it (- without one)
```

- Run only what `docs/BALANCE.md` "Which run a change needs" names for the change: the table says which run, how long it
  takes, and which ones wait until the owner asks. The same section says how far a figure may be off.
- In a whole rebalance the stages run in order: each reads what the one before stored in `target/balance/`.
- A run narrowed by `--kinds`, `--levels`, `--scenarios` or `--players` stores nothing for the next stage; one by
  `--towers` or `--nodes` replaces the rows it measured. A level's script is stored whenever the best player plays (`--players best`), which is all `BossCheck` needs.
- Each stage writes a tab-separated sheet for the next and an HTML page for a person (`target/balance/*.html`).

## The balance book

`target/balance/book.html` is one page of the stages' stored sheets and the content as defined: scaling curves, towers with
tiers, nodes and prices, teams and team strategies, enemies with their pictures, affixes, levels and the last play.
It measures nothing; rerun it after any stage and open the file.

```bash
mvn -q compile dependency:build-classpath -Dmdep.outputFile=target/runtime-classpath.txt
javac -cp "target/classes;$(cat target/runtime-classpath.txt)" -d target/balance-book .claude/skills/jtd-balance-tools/td/ui/tower/BalanceBook.java
java -cp "target/classes;target/balance-book;$(cat target/runtime-classpath.txt)" td.ui.tower.BalanceBook
```
