# Plan: Affix families (`docs/features/shipped/FEATURE-affix-families.md`)

**Status:** done 2026-11-29, in phases 1 to 8.

## How to use this plan

Read sections 1 to 4 once, then do the phases of section 5 in order, one commit each. One agent does all of it: no
subagents.

- The feature request holds every product decision: names, numbers, rules. This plan holds how the code takes them.
  Where the two disagree on a name or a number, the feature request wins and this plan is fixed in the same commit.
- One phase is one commit with the subject line it gives, on branch `worktree-affix-families`. `mvn verify` is green
  before every commit. Stage files by name. No push.
- Types, methods and file names in this plan are proposals checked against the code as it stood when the plan was
  written. Keep them unless one collides or reads wrong beside its neighbours; a mechanism that cannot be built as
  written stops and asks, it is not replaced by another.
- Before any structural choice the plan left open, read `docs/DESIGN.md`; before reversing a structure, check
  `docs/adr/`. Each package's `CLAUDE.md` loads when its files are touched; follow its "Adding a ..." lists.
- Rename with the IDE's `rename_refactoring` (`idea` MCP server) when the IDE is open. Script words inside string
  literals are not symbols: they move by hand, level file by level file.
- Every affix number is content and a starting value. No phase tunes one; phase 8 only keeps each built-in round near
  the strength it had.

## 1. What the code looks like today

```mermaid
flowchart LR
    script["wave script word<br/>'armored'"] --> grammar["td.wave.WaveScriptGrammar<br/>Affix.of(word), cap, excludes, problemWith"]
    grammar --> def["EnemyDefinition.withAffixes<br/>List&lt;Affix&gt; affixes, title()"]
    def --> mob["DefinedEnemyMob<br/>traits and abilities identified by the affix"]
    def --> sheet["EnemyInspection.AffixEntry<br/>td.ui.sheet.EnemyStatText"]
    def --> pips["EnemyFrameBuilder.badge<br/>AffixPipsDraw, EnemyMarkPainter"]
    affix["td.enemy.Affix<br/>one enum, 20 rows with bodies"] --> grammar
    affix --> looks["AffixPictograms, TermLooks,<br/>PictogramCatalogueTest, TermWordingTest"]
```

| Fact | Where | Why it matters here |
|---|---|---|
| `Affix.java` is 518 lines; a file may hold 600, a class may know 30 other types | `checkstyle.xml` (`fileLength`, `fanOut`) | 43 rows cannot live in one enum with bodies |
| `checkstyle-debts.xml` only shrinks | root `CLAUDE.md` | no new line for `Affix`, `WaveScriptGrammar` (528 lines) or anything else |
| `EnemyFrameBuilder` owes `fileLength` and `fanOut`; its split is due "with the next change to how an enemy is drawn" | `checkstyle-debts.xml`, `TODO.md` | phase 7 changes how an enemy is drawn |
| A slot's affixes reach `EnemyDefinition.withAffixes` in one call; rows apply in enum order, the title keeps script order | `WaveScriptGrammar.enemySlot`, `EnemyDefinition` | both orders change |
| What an affix adds is a trait or ability identified by the affix (`TraitId.of(affix)`), so the sheet lists it under the affix and Exalted, which reads base stats, never doubles it. Elusive is the exception: it raises the base | `Affix`, `EnemyInspection` | the Stat and Kind rows follow the rule, not the exception |
| A cloak is drawn from the `INVISIBLE` effect's gained and lost moments, not from `isHidden()`; a fully cloaked body is painted with alpha 0 | `EnemyFrameBuilder.cloakProgress`, `EnemySprites.paint` | a permanently invisible enemy carries no effect |
| A hidden enemy's pips are dropped, and its badge, bars and dots fade with the body | `EnemyFrameBuilder.badge`, `liveBody` | the silhouette keeps badge and pips |
| The Nuke's flash and the Scorcher's flame each draw an enemy as an extruded dark body shape | `NukeBlastArt.silhouette`, `FlameArt.silhouette` | the shape the ghost look reuses |
| `ShortenedEffectTrait` is used only by Coldblooded and Steadfast | grep | it goes with them, with its test |
| `LeaveZoneAction.blindingField` lasts until the wave is over; the record already takes a lifetime. `AbilityTerm.BLINDING_BURST`'s sentence says "until the wave is over" | `td.enemy` | Blinding's field is timed |
| Plating, insulation and regeneration are held in hundredths of a point (`DamageUnits.ofPoints`); the damage-taken stats are shares with base 1, changed by a flat amount (Vulnerable adds `0.15f`) | `EnemyStat`, `EffectKind` | every Stat and Kind number |
| A pictogram is required for every affix key; a spec may alias another (`"=trait.regeneration"`) | `AffixPictograms`, `PictogramCatalogueTest` | every phase that adds a row adds its pictogram, or `mvn verify` fails |
| `docs/WAVE-SCRIPTS.md` changes in the commit that changes the grammar | `td/wave/CLAUDE.md` | every phase that changes a word |
| Saves hold no affix | grep of `td.save` | no save format change |
| `.claude/skills/run-jtd` (`PreviewIcons`, `PreviewUpgrades`) calls `Affix.values()` | grep | it compiles apart from `mvn verify`: fix it in phase 1 |

## 2. Decisions

Design decisions the feature request left to the plan. They are not reopened during implementation.

### D1. `Affix` becomes a sealed interface over one enum per family
- **Decision:** `public sealed interface Affix extends Term permits StatAffix, KindAffix, ProofAffix, AuraAffix,
  TrickAffix`, each a public enum in `td.enemy` holding its family's rows with their numbers, as rows are written
  today. `Affix` keeps what every reader uses (`word()`, `key()`, `family()`, `sizeMultiplier()`,
  `bountyMultiplier()`, `taunts()`, `problemWith`, the swarm fact, `applyTo`) as default methods, plus
  `static Optional<Affix> of(String word)` and `static List<Affix> all()` (families in name order, rows in declaration
  order). `enum AffixFamily { AURA, TRICK, STAT, PROOF, KIND }` is declared in name order and says which families a
  slot takes one of (`KIND`, `AURA`).
- **Why:** a row stays one place (DESIGN §1: the next affix edits one enum, its pictogram and the doc); each file stays
  under the length and fan-out limits; a family is a type the grammar can ask about, not a mode flag.
- **Rejected:** one enum whose rows point at recipes in per-family catalogue classes (two places per affix, and a spec
  type that mirrors the enum); one constant per tier (`ARMORED_1`: three pictograms, three terms with one title).
- **Cost:** every `Affix.HULKING` becomes `TrickAffix.HULKING`, and `Affix.values()` becomes `Affix.all()`. The IDE
  moves them; `EnumSet`/`EnumMap` of `Affix`, if any exists, becomes a per-family one or a `LinkedHashSet`.

### D2. A slot carries `CarriedAffix`, the affix and its tier
- **Decision:** `enum AffixTier { I, II, III }` holds its share (a quarter, a half, all) and its numeral.
  `record CarriedAffix(Affix affix, Optional<AffixTier> tier)` refuses a tier on an untiered affix and a missing one on
  a tiered affix; factories `Affix.plain()` and `StatAffix.at(AffixTier)` keep call sites short.
  `EnemyDefinition.affixes` becomes `List<CarriedAffix>`. `TraitId.of(affix)` stays keyed by the affix: a slot carries
  one at most once.
- **One place turns a tier into numbers:** `AffixContext` gains the share its affix gives (the tier's, or all of it
  for an untiered one), set per carried affix as it is applied. A row never switches on the tier. The rank ladder
  (25, 40, 60, 80, 100%) is one `RankValues<Float>` the climbing rows share.
- **Why:** every tiered number in the feature request is "strong value times the tier's share" (4% a second, +0.6
  speed, +1.0 health, +100 points, +400 at Boss), so one multiplication covers all of them.
- **Rejected:** a tier field on `EnemyDefinition` or on the slot (it belongs to one affix, not to the enemy).

### D3. The tier word belongs to the script
- **Decision:** `td.wave` reads `armored3` into a `CarriedAffix` (a small unit beside the grammar, since
  `WaveScriptGrammar` has no room): the stem through `Affix.of`, then the digit. A tiered stem without a digit, a digit
  on an untiered word and a digit outside 1 to 3 are faults that name the three valid words. `WaveScript.RESERVED_TOKENS`
  holds the stems and the numbered words. `WaveScriptSuggestions` offers the numbered words; it still asks the grammar
  and parses nothing itself (DESIGN §11).
- **Rejected:** teaching `Affix.of` the suffix (the enemy package would own a piece of the script format).

### D4. Stat and Kind rows add traits; health and speed change the definition
- **Decision:** a row that changes a sheet stat adds one trait identified by the affix (section 1): a new fixed
  `Trait` in `td.enemy` holding a stat and its `StatModifier`, its `TraitEntry` naming the stat and the amount at this
  tier and rank. The sheet then lists the number under the affix ("Adds"), the stat row's hover names what made it,
  and Exalted needs no ordering. Agile moves from the base to this trait. Health (Tough, Huge, Slippery) and speed
  (Fast, Huge, Rotting, Stone, Wild) stay definition fields, as Hulking does today. Regenerating keeps
  `RegenerationTrait` on a share of the member's health; Enraged is `HurtSpeedTrait`, United `HivemindTrait`.
- **Invisible is the one base stat:** `withBase(EnemyStat.STEALTH, 1f)`. Reveal, Burn and Soulfire set stealth to 0
  through their effects and must win over it; a trait that also "sets" stealth would race them.
- **Application order is stated, not inherited from an enum:** rows that change health first, then the rest in
  `Affix.all()` order, so a share of health (Regenerating, Shielded, Rotting) measures the final health.

### D5. One declared fact drives "no stat twice" and Unbreakable's guard
- **Decision:** every row declares the `EnemyStat`s it changes by a fixed amount (a Kind's weakness included) and
  whether it changes health. Two affixes that share a stat, or both change health, are refused; Unbreakable is refused
  beside any row that declares armor, magic resist, plating or insulation. Exalted and Adapting declare nothing, which
  is exactly why they pass both rules. The hand-written pairs go, except the ones no stat explains: Rich with Poor,
  Unstoppable with Frostproof or Dazeproof. "At most one of a family" comes from `AffixFamily`.
- **Why:** the rule holds for the next affix without anyone listing its partners.
- **Test it as a rule every entry keeps:** over all pairs of `Affix.all()`, a pair loads together unless one of the
  stated rules refuses it, and each refusal names its rule.

### D6. Rich and Poor: uncounted by a fact, first in the name by the same fact
- **Decision:** a row says whether it uses one of a slot's three places; only Rich and Poor don't. The cap counts the
  rest. `EnemyDefinition.title()` orders uncounted rows first, then by `AffixFamily`, then by declaration.
- **Rejected:** a sixth family for loot (the feature request has five, and a family of two exists only for this).

### D7. The silhouette is a kept picture of the body's own shape
- **Decision:** the frame builder derives a cloak from `isHidden()`, so every source of invisibility and every reveal
  reads the same; the ramp keeps using the gained and lost moments where the mob records one and snaps where it does
  not. `EnemySprites` paints the ghost as a second kept picture of the body's extruded shape in one "hidden" tone,
  cross-fading with the body by `cloakProgress`. The tone is a role row chosen from `docs/UI.md`, which gains it.
  The rank badge and the pips keep a faint floor; bars and dots fade out as today.
- **Reuse:** if `NukeBlastArt.silhouette` and `FlameArt.silhouette` build the same extruded shape the ghost needs,
  `EnemySprites` gets the one method that builds it and all three use it; if they differ, leave them.
- **The debt comes due:** phase 7 changes how an enemy is drawn, so it takes the rank badge, the pips and the cloak out
  of `EnemyFrameBuilder` into their own builder, as `TODO.md` asks. If that brings the file under both limits, its two
  lines leave `checkstyle-debts.xml` and the `TODO.md` bullet goes; otherwise the bullet shrinks to what is left.

### D8. Pips carry their notches
- **Decision:** `AffixPipsDraw` takes a list of `record AffixPip(Term affix, int notches)` in `td.ui.render` (which
  keeps not importing `td.enemy`); `EnemyMarkPainter.paintAffixPips` draws one to three notches on the disc, none for
  an untiered affix. The sheet heads a tiered affix's entry with its numeral ("Armored III").

## 3. Rows

Numbers are in the feature request's tables. How each kind of row is made:

| Row | Made of (all identified by the affix) |
|---|---|
| Armored, Resistant, Plated, Insulated | the fixed stat trait; strong value x tier share x rank share |
| Resilient, Agile, Stubborn, Blessed | the fixed stat trait; strong value x tier share |
| Regenerating | `RegenerationTrait` on a share of member health x tier share |
| Fast, Tough | base speed, base health x (1 + bonus x tier share) |
| Kinds | several fixed stat traits (armor-like ones on the rank ladder), a definition change for speed or health; Hardy and Wild add `RegenerationTrait`; Dark adds an ability: `PeriodicTrigger` every 8 s, `InvisibleTemplate` for 2 s on `SelfTarget`, under `AbilityTerm.PHASE` |
| Proofs | one `ImmunityTrait` per effect kind (Unstoppable already does this) |
| Adapting | `AdaptiveResist.againstDominant` and a new per-hit twin for plating or insulation, both on the rank ladder |
| Invisible | stealth base 1 (D4) |
| Enraged | `HurtSpeedTrait` |
| Blinding | `OnDeathTrigger` with a timed blinding field; refused on a swarm |
| United | `HivemindTrait`, per-ally value on the rank ladder |

`AbilityTerm.BLINDING_BURST` says "until the wave is over" for every blinding field; with a timed one its sentence
keeps only what is always true, and `AbilityText` (which already words the field from the action) says how long.

## 4. Tests

Root `CLAUDE.md` "Tests" and ADR 0025 decide. Applied here:

- **Gets a test, on values or fixtures:** the tier and rank arithmetic (on a made-up strong value, never a row's);
  the tier word (read, missing, on an untiered word, out of range); the cap of three with an uncounted affix; the pair
  rule of D5 over every pair; one Kind, one Aura; a swarm refusing Blinding and taking United; an Invisible enemy
  cannot be targeted, can while revealed, and cannot again after; the per-hit adaptive resist; a timed blinding field
  ends. Each proves one behaviour no other test proves.
- **Gets none:** a row's numbers, a Kind's list of stats, a sentence, the name order, the silhouette, the notches, the
  pictograms beyond `PictogramCatalogueTest`. Check looks once with `PreviewEnemy`, `PreviewIcons` and the live pass.
- **Existing tests:** a test whose rule changed is rewritten on the new rule in the phase that changes it (a hidden
  enemy's pips; the cap); a test whose expected value only a rename or a retune would rewrite is deleted, after
  making sure the harm it guarded has a test (the title's order is wording: no replacement).
  `ShortenedEffectTraitTest` goes with its trait. Method names that name a renamed affix are renamed by hand.

## 5. Phases

```mermaid
flowchart LR
    p0[0 rebase, baselines] --> p1[1 families] --> p2[2 tiers, Stat, Adapting]
    p2 --> p3[3 combining rules, name order] --> p4[4 Kinds] --> p5[5 Proofs]
    p5 --> p6[6 Tricks, renames, wording] --> p7[7 silhouette] --> p8[8 docs, waves, live pass]
```

Every phase that adds or renames a row also adds its pictogram, its `docs/WAVE-SCRIPTS.md` row and the level scripts
that use a changed word.

### Phase 0. Rebase and baselines (no commit)
`git rebase main` (the branch is doc-only and behind main). `mvn verify`. Run `TowerBench`, then `WavePowerReport`,
and copy `target/balance/wave-power.tsv` to the scratchpad as the before sheet. Note `td.PerformanceHarness`'s numbers
(plain, `zones`, `beacons`).

### Phase 1. `Split the affixes into families`
D1, with no change in behaviour: the 20 rows move to their family enums under their old names and numbers;
`Affix.all()`, `AffixFamily`; the stated application order of D4; `actsOnAllies` renamed for what it decides (refused
on a swarm). Fix `.claude/skills/run-jtd` to compile. Every existing test passes unchanged but for the moved names.

### Phase 2. `Give stat affixes three tiers`
D2, D3, D8 and the fixed stat trait of D4. The Stat family complete (Armored and Plated fixed, Elusive becomes Agile,
Regenerating tiered, the seven new rows) and Adapting, so the damage-mix behaviour never disappears between commits.
Script words: `armored` to `armored1`, `plated` to `plated1`, `elusive` to `agile1`, `regenerating` to
`regenerating2`; `BenchScenarios` takes `agile1` and `regenerating2`, which give its Veteran Walkers what they have
today, so the bench does not move. `DevHelpText`'s example, the sheet's numeral.

### Phase 3. `Combine affixes by one rule`
D5 and D6: the declared stats, the pair rule and its test, the cap of three, one per family, the fixed name order.
`WaveScript.MAX_AFFIXES`, `allowedAffixes` and the suggestions follow the same rule (one method decides, both ask it).

### Phase 4. `Add the Kind affixes`
Seven rows (section 3). One Kind per slot already holds from phase 3.

### Phase 5. `Make every proof an immunity`
Frostproof and Dazeproof replace Coldblooded and Steadfast (two level scripts); Poisonproof, Bleedproof, Hexproof,
Unbreakable; the two guards. Delete `ShortenedEffectTrait` and its test. Proof pictograms follow the family's
picture: the effect's own glyph struck through, as Fireproof's is.

### Phase 6. `Rename the old tricks and add four`
Huge, Rotting, Healing, Screaming (constants by IDE rename, script words by hand); Invisible, Enraged, Blinding,
United. Every affix sentence (`describe()`) says only what the affix does: the clauses on Fireproof, Unstoppable,
Warding and Taunting go.

### Phase 7. `Draw every invisible enemy as a silhouette`
D7. Render the art sheets again (`docs/art`) and explain each that changed. Run `td.PerformanceHarness` (plain,
`zones`, `beacons`); fix the cost, never the budget. **Checkpoint:** show the user a `PreviewEnemy` render of a
silhouette beside a visible body, on a light and a dark level ground, with a four-pip row on the smallest swarm member
and the notched pips, and wait for approval before committing this phase.

### Phase 8. `Finish the affix families docs and waves`
- Docs: `README.md` (the affix count), `docs/GAMEPLAY.md` (how an invisible enemy looks; the dodge paragraph, which
  wrongly says missiles are never dodged), `docs/CONTENT.md` (the Aerie's "never misses"), `docs/BALANCE.md` (the
  `elusive` scenario's wording), `docs/UI.md`, `docs/WAVE-SCRIPTS.md` (families, tiers, the table with what gets past
  each affix, the combining rules, "No affix changes the bounty").
- `TODO.md`: one line per parked idea under "Feature ideas" (the feature request's "Out of scope" lists them); the
  affix-numbers entry and the Iron Crossing entry use the new names; `Affix` in the `DisruptionAura` site list.
- Waves: run `WavePowerReport` and compare each round's `walkers` with the before sheet. Where a round moved by more
  than a tenth, step a tier on the affix that moved it; change nothing else.
- `td.PerformanceHarness` once more; one live `run-jtd` pass for what no test or render shows: the dev spawn box
  suggesting and refusing tier words, the pane reading "Armored III" with its number, notches on moving pips, a click
  selecting a silhouette, a Beacon revealing an Invisible enemy.
- Mark the feature request implemented and move it and this plan to their `shipped/` folders. Rebase onto main.

## 6. Risks to watch

- **Fan-out in `TrickAffix`:** twelve rows of unlike mechanics. If it trips, move what rows share into a helper the
  enum holds, as `castOnAllies` is today; never raise the limit.
- **Units:** a plating, insulation or regeneration number written in points where the stat holds hundredths is wrong
  by a factor of a hundred and no test of content will say so; check each against a `PreviewEnemy` sheet or an Observe
  trace once.
- **Stealth and reveals:** whether Burn's and Reveal's "set to 0" beat a base of 1 in `StatSheet` is assumed from how
  they beat the `INVISIBLE` effect; the Invisible test of section 4 is what proves it.
- **United on a swarm** counts allies for every member each time its stats resolve: the tick budget on the `zones`
  loadout is the judge.
- **`DefinedEnemyMob`** owes two rules "with the next enemy feature" (`TODO.md`). This plan does not need to touch the
  file; if a phase does, it pays that debt first; if none does, say so in the final report and leave the entry.
