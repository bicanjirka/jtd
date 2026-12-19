# Tier IV, Phase 1: shared parts

Read `../tier-four.md` § Rules for every builder first. Line numbers below were read at `59b606a9c`: verify them.
`M` = `src/main/java/td`.

After this phase the game plays as today but for three things: every tower shows a free Tier 0 node, a cluster switch
carries its follow-up, and the Mortar's payloads use their new rules and values.

## T1: tree rules

**Builds**
- **A Tier 0 that gives.** `UpgradeTree`'s constructor refuses a giving Tier 0 (`M/tower/upgrade/UpgradeTree.java`
  53-58), builds tier nodes from tier 1 (64-70) and `earnedTierNodes` loops from 1 (301-308). All three start at 0. A
  tower holds its `tier.0` node from 0 XP, after a restore too (decision R1).
- **A switch carries the follow-up** (R2). In `UpgradeTree.switching` (402-415) an owned node that no longer holds
  after the switch is replaced, at no cost and with no refund, by the member of **its own cluster** that does hold on
  top of what is kept. Owned nodes are replayed in the order bought, so a chain (Tier III follow-up, then its Tier IV
  follow-up) switches along. A node with no such counterpart is sold, as today. `UpgradeSwitch` names the carried
  pairs, so the panel can say what changed.
- The rule that a cluster's members share a tier and a price stays (`clustersByMember`, 512-528): it is what makes
  the carried switch free (R3).

**Owns:** `M/tower/upgrade/` (model classes), their tests. **May not touch:** any `*Upgrades` content, `td.ui`.
**Base:** `main`. **Size:** M.

**Tests (harm)**
- A tower holds its Tier 0 node's mechanics at 0 XP and after `restore` (a loaded tower without its signature).
- A switch replaces the owned follow-up by its counterpart, charges and refunds nothing for it, and keeps the pick's
  price difference at zero (money).
- A chain of two follow-ups switches whole; a follow-up that is not owned brings nothing; a later node with no
  counterpart is sold as today.
- Rewrite the `UpgradeTreeTest` case that expects a giving Tier 0 to be refused.

**Stop and ask** if a switch could leave a tower owning two members of one cluster, or a node whose requirement fails.

## T2: tree look

**Builds**
- **A free node is a rhombus with a glyph of what it gives**, in every tier, Tier 0 too. No numeral inside it
  (`M/ui/upgrade/TreeNodePainter.java` 67, 78-82 draw a numeral today). The glyph is the pictogram of the node's
  mechanic or perk; a tier that gives only stats shows the icon of its stat.
- **The numerals I to IV stand only in the tier row header, all the same size and on one line**
  (`TierBandPainter.java` 29, 75-78 shrink numerals longer than two letters; `UpgradeTreeLayout` `NUMERAL_WIDTH`).
- `UpgradeTreePlans` gets a place for the Tier 0 free node in every tree. A hidden follow-up (shown once its parent
  is owned) has a place of its own in the plan.
- The switch dialog or hover, wherever it lists what a switch sells, also lists what it carries.

**Owns:** `M/ui/upgrade/`, `UpgradeTreePlans`, their tests. **May not touch:** `M/tower/upgrade/`.
**Base:** T1. **Size:** M.

**Tests:** layout and hit-test math on plain values only where it changed (`UpgradeTreeLayoutTest`). Nothing for looks.
**Verify:** one `jtd-run` shot of one tree panel with Tier IV unlocked ("Ignore gates" in the dev panel).

## T3: the seven Tier 0 nodes and the gate

**Builds**
- Each tower's Tier 0 gives its signature (R1):

  | Tower | Tier 0 free node | What moves |
  |---|---|---|
  | Sniper | Steady Aim | the paid node `sniper.steady_aim` goes; its modifiers and hit bonus become the tier's. Deep Breath and Keen Eye lose their `after` link |
  | Beacon | Lantern | the paid node `beacon.lantern` goes; its mechanic is listed under `tier.0`; links to it go |
  | Burst | Splash | a mechanic that names and describes the stone's burst |
  | Mortar | Heavy shells | the same, for the Heavy shell |
  | Scorcher | Oil | the same, for the oil stream and its Burn |
  | Aerie | Freeze | the same, for the missile's freeze |
  | Obelisk | Drag | the same, for the field's slow |

- What each sheet lists in `baseApplies()` (`M/tower/*/…Sheet.java`) comes from the Tier 0 node instead. When all
  seven are empty, remove `baseApplies` from `TowerSheetContent` and `AppliedEffects`.
- **The gate:** Tier IV opens at `V-GATE` XP in all seven trees, from one named constant.
- Fix `M/tower/CLAUDE.md` ("a tier 0 node") and add one sentence to ADR 0028: Tier 0 is a tier like the others.
- Prices and stats do not change (R11): the Sniper and the Beacon simply cost 5 and 10 credits less to bring to
  where they are today.

**Owns:** the tiers list and the two removed nodes in each `*Upgrades`, each tower's sheet and catalogue entry for
`tier.0`, pictogram rows for the seven glyphs. **May not touch:** any other node. **Base:** T1. **Size:** M.

**Tests (harm):** none new for content. Tests that named the two removed nodes are rewritten on a fixture or deleted;
check first that what they guarded in passing (aim stacks read by the tower, the Lantern's jam share) has a test of
its own.
**Verify:** `mvn verify`; the buy popup still lists each tower's base effects (one `jtd-run` shot, any tower).

## S1: clean-up

**Builds**
- **The three penetration stats no node uses go:** `ARMOR_PENETRATION`, `MAGIC_PENETRATION_FLAT`, `FLAT_PENETRATION`
  (`M/tower/stat/TowerStat.java` 88-97, `TowerModifiers`, `TowerStats`, `StatLooks`, `AttackProfile.penetrate`). The dev
  panel's use (`DevEffects` 164) moves to a stat that stays or goes. Silver Round and Flint Stones keep theirs.
- **Crack and Singe stack to `V-STACK-CAP`**, as Sunder and Unravel do: one constant for the four rows in `EffectKind`.
- **A dev control that fills the selected tower's ability bars**, and the same as a `PreviewBoard` command. It is a
  request the next tick consumes, like the other dev controls. Phases 3 and 4 need it to see a spell at once.

**Owns:** the files named. **Base:** `main`. **Size:** S. **Tests:** none (a removal the compiler proves; a content
number; a dev tool).

## Z1: enemy tallies and payload rows

**Builds**
- **A tally on the enemy** (R5): a small part of the enemy that counts named things it has taken, read and raised
  through `EnemyMob`. Two tallies: frost pulses and Tolls taken. Game loop only. The fake enemy in `td.fixtures`
  gets it.
- **Tolls taken** rises by every stack of Toll that arrives, also when Toll is full (R8). The `EffectKind` row says
  which tally its stacks count into: no test for one kind.
- **A payload is two rows and nothing else.** `ShellKind`'s six per-kind switches (`loadStat`, `damage`,
  `wideningCells`, `term`, `applies`, `groundText`) become fields of its row wherever the answer is data.
  `ZoneKind.hitsDirectly` (`this == FROST_GROUND` today) becomes a field of the row; so does a mark a ground holds on
  whoever stands on it. The bonus on a frozen enemy is a field of `ZonePulse`, beside its `Freeze`. Remove
  `PayloadSpec.extraCells`: nothing sets it.
- **The freeze count moves from the patch to the enemy** (R15). A pulse that carries a `Freeze` raises the enemy's
  frost tally while the enemy is not frozen; the pulse that completes the count freezes it for that pulse's time.
  Leaving a patch no longer starts the count over, and two patches add up. A share of a pulse carried by a shell
  (Coated Shells) counts nothing, as today.
- **Payload values** `V-MO-NAPALM`, `V-MO-TAR`, `V-MO-CRYO*`; Tar's ground holds Wither on whoever stands on it.
- Update `M/zone/CLAUDE.md` and `M/tower/mortar/CLAUDE.md` where these lines become false.

**Owns:** `M/zone/`, the tally in `M/enemy/`, the tally field in `EffectKind`, in `M/tower/mortar/`: `ShellKind`,
`PayloadSpec`, `MortarShells`, the payload half of `MortarImpact`. **May not touch:** `MortarUpgrades`, `MortarTower`.
**Base:** `main`. **Size:** M.

**Tests (harm)**, on pulses built in the test:
- The pulse that completes the count freezes, whichever patch it comes from and whether or not the enemy left one.
- A frozen enemy's pulses count nothing; a pulse without a `Freeze` counts nothing.
- The frozen bonus applies only while frozen (expected points from the test's own pulse).
- A held mark lasts while the enemy stands on the ground and ends when it steps off.
- Every stack of an effect whose row names a tally raises it, also at the effect's cap.

**Verify:** `mvn verify`; `td.PerformanceHarness` with the `zones` loadout.
**Stop and ask** if a switch in `ShellKind` cannot become a field without a new type.
