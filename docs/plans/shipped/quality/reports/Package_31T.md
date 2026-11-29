WORK PACKAGE 31 (tower, Phase 8: rule files): done. All four commits pass `mvn verify`.

## 1. Branch and commits
Branch `worktree-agent-a15b24ae9050cc90c`, based on decf8e08 ("Record package 29 as integrated").
```
e7167138 Triage the tower kinds' rule files into Javadoc and constraints
8043b9f7 Triage the tower rule file into Javadoc, Checkstyle and constraints
12b4ccb8 Check that tower code casts no tower, measures from its site and takes no square root
3208364f Delete the tower hit-listener channel no one listens to
```

## 2. Rule files (lines before → after)
All eight files are LF in git, as they were before.

**`td/tower/CLAUDE.md`: 217 → 90.** The header now lists the kind packages by their shipped names, plus a one-line pointer to the kind files.

- **Towers**
  - Kept, shortened:
    - kind constructor names its parts, and a shared job is a part;
    - name in four places and the `FORMAT` raise, with the fork's `displayName` folded in;
    - hits go through `TowerHits`, never `doDamage`;
    - `TurnClock`, with the `tickOfWave` beat folded in;
    - `Arrivals.takeDue`;
    - renderer records and `Vec2`;
    - `FireClock`, no rounding to a tick;
    - `*Fight`/`endFight` (ADR 0021);
    - `DAMAGE_PER_HIT` in points;
    - ask a tower, never test its type: only `BeaconTower.lights` checks a type, and kinds are found through `beaconOf`/`mortarOf`.
  - Deleted, already Javadoc:
    - what `TowerHits` counts and stamps (TowerHits);
    - nothing lands after `doCleanup`, and unsubscribe there (TowerHits, `TowerLifecycle.doCleanup`);
    - a projectile hook's tick (TurnClock);
    - `FireClock`'s worked example (FireClock, `spend(periods)`);
    - turret rest pose (`TowerSite.restHeading`, `TurretAim`, `TowerTurn.takeRestPose`, `TowerLifecycle.readyForWave`).
  - Became tool checks:
    - "a kind never reads `getBoard().scale()`" is already held by the import map: kind packages may not import `td.world`.
    - "no `Viewpoint` of its own" became the Checkstyle rule `towerViewpoint`.
    - "squared distances, no `Math.sqrt`" became `towerSquareRoot`.
    - "never `instanceof` a tower" was already held by the existing `mainOnly` `//LITERAL_INSTANCEOF` rule; casts became a new `TYPECAST` rule.
  - Became Javadoc:
    - "`coolDownMax = 0`, own cadence row" moved to the `TowerBaseStats` record Javadoc (`@param coolDownMax`).
    - The projectile-speed line moved to `TowerStat.PROJECTILE_SPEED` (pixels only through `TowerSite.pixelsPerTick`); the rest was already code.
- **Targeting**
  - Kept: compose query and selector, no scan of `getEnemies`; invisibility only through `visible`/`everyone`/`around`, chosen per action, with `Vec2` and no `(int)`; `PreferringSelector.priority`.
  - Deleted:
    - "takes an `EnemyRegistry`" (import map);
    - `NearestSelector`/`RandomSelector` and the preference order (`PreferringSelector.priority` Javadoc);
    - standing hit bonus and the range rule (`HitBonus.standing` Javadoc plus the `HitBonus` constructor's rejection).
  - Became Javadoc: the `InWedgeTargetQuery` line moved to its class Javadoc (the angle the head is drawn at, never a swept arc).
- **Stats and buffs**
  - Kept: `beginShot` stats; `emitsBuffs`, derived never stored; `TowerModifiers` and `BUFF_DURATION` through `hits.apply`; `TowerStatus`/`primedShot`/`TowerTerm`.
  - Deleted:
    - stat layers and publishing (TowerStatPublisher);
    - attack speed and its `[-0.75, 9]` bounds (`TowerStat.ATTACK_SPEED`);
    - disruption sampling (`ComposedTower.beginTick`, `TowerHits.land`, import map);
    - `deal`/`dealPeriodic` (TowerHits);
    - "an aura never receives an emission": not true as a general rule, and the Beacon's own case is held by `BeaconTower.lights`.
- **Abilities**
  - Kept as one line: bars fill only through `earn` and spend only through `castReady`; a cast never replaces the normal attack.
  - Deleted, held by the Javadoc of `Ability`, `AbilityCharge` (`AbilityBar.atWaveStart`), `AbilityBars` and `AbilityUnits`.
- **Experience**
  - Kept as one line: XP only from `ExperienceAwarder` or the Beacon's nodes, never per hit, kill or tick; reach is decided at walk end.
  - Deleted, held by `XpEarner.reached`, `BuffEmitter.xpBonusFor`, `XpEarner.earnXp(bounty, bonus)` and TowerExperience.
  - Became Javadoc: the "one or two passes" line moved to the `ExperienceAwarder` class Javadoc.
- **Upgrade tree**
  - Kept:
    - `xpMet`/`isOpen` are the only tier check;
    - one-of choices are a cluster, a fork is `forked`, range nodes use `RangeNodes`;
    - a node is data, not a mutated field;
    - a `*Mechanic` per node, pure;
    - no hand-written bonus, no note, quoted numbers live in the mechanic;
    - `arming.adjustment`/`report`/`asAimed`;
    - dead zone on `Reach`;
    - `buyUpgrade`/`buyPath`/`downgrade` are the only ways, check-and-act, UI included (the UI bullet was merged in);
    - save ids and `FORMAT` (ADR 0023).
  - Deleted:
    - tier mechanics (`UpgradeTree`/`UpgradeTier`/`OwnedMechanics.grant`/`tiersEarned`/`heldNodes` Javadoc);
    - node builder and orphan definition (code);
    - cluster tier, price and switch (`UpgradeTree` constructor validation, `switchFor` Javadoc);
    - `singlesIn`/`buyEach` (UpgradeBuyer Javadoc);
    - `wordsOf` hover (code);
    - `owns(...)` (existing `nodeOwnership` Checkstyle rule);
    - mechanic order (OwnedMechanics Javadoc);
    - `TowerStatCatalogueTest` (it is a test);
    - "or it belongs to the Attune mechanic": false, no Attune mechanic is left in code.
- **Adding a tower**: rewritten from 8 steps to 5, each checked against the places that name Scorcher:
  1. The package: final `TowerKind` with `BASE`, package-private constructor and public static `blueprint`; `*Upgrades` with `UpgradeTree.of`/`forked` and the `MechanicCatalogue`; `*Sheet`; "beyond the basic attack is a tier 0 node".
  2. `TowerFactory.Type`, typed factory and `createTower` case; `TowerFixtures`; the tower lists in `checkstyle.xml` and `checkstyle-imports.xml`. That last one is new and true: `testOnly` and the import-map regexes name every kind.
  3. `TowerVisitor`; the compiler leads to every visitor (`KindOf`, `TowerSpriteFrameBuilder`, `TowerEffectFrameBuilder`, `ZoneFrameBuilder`, `TowerStatCatalogueTest`).
  4. The UI:
     - in `td.ui.tower`: a `*Foundation` with its `TowerFoundations` row, a `*EffectFrameBuilder`, and the `TowerIcons` row;
     - `td.ui.render.TowerLook` with its `td.ui.paint.TowerLooks` row;
     - a `Palette` tone read by `RoleColors.colorFor`;
     - a `TowerTermPictograms` row for each new `TowerTerm`;
     - the `UpgradeTreePlans` row;
     - the switches with no `default` (`lookFor`, `bodyPaletteFor`, `AsciiBoardRenderer.towerChar`, `TowerPriceWriter`) name the rest.
  5. `docs/CONTENT.md` and a package `CLAUDE.md`.

**`aerie/CLAUDE.md`: 33 → 7.**
- Kept:
  - a missile's kind comes from the `BroodSpec` order, never the shared random;
  - a due release fires on the next tick, never inside the hit;
  - `IceRider` acts only on this tower's `FrozenLedger` freezes;
  - ice strength lives on `IceKind`/`Effect.isKeptOffBy`.
- Became Javadoc:
  - the missile order moved to the `BroodSpec` class Javadoc;
  - the Volley's distribution to `Release.VOLLEY`;
  - "no new freeze" to `FrozenLedger.retake`;
  - "Shatter is flat, the missile's damage never reaches it" to `AerieIce.shatter`.
- Deleted, already Javadoc:
  - nest loading and full at wave start (AerieTower);
  - Hatching (AerieNest);
  - guide behaviour (`AerieTower.Guide`);
  - Rime's Unravel (`AerieUpgrades` comment);
  - freeze unless a Shield takes the whole hit (AerieTower);
  - stronger ice (`IceKind.strongerOf`);
  - `unlistedRows` (AerieSheet).
- Deleted as cosmetic: launch gap, tangent and ring.
- Fixed a false fact on the way: it said "`FrozenLedger` (in `AerieIce`)", but `FrozenLedger` is its own file.

**`beacon/CLAUDE.md`: 27 → 6.**
- Kept: Lit receives only a share of the jam and blinding, and a Beacon never lights a Beacon; the picture comes from published state (`stirredAt`, `enemiesInLight`, `prismArcs`).
- Became Javadoc: Head Start "every tick, so one built or lit later is lifted too" moved to `BeaconTower.liftToFloor`; "each tier opens once, so the chain ends" to `teachBreakthroughs`.
- Deleted:
  - light and Lantern (BeaconTower class Javadoc);
  - "numbers live in the mechanic" (root rule);
  - Spotlight hold (`hold` Javadoc);
  - Prism landing (`BeaconPrism` method Javadoc);
  - edge and crowded-frame drawing (UI, decides nothing; the `stirredAt` Javadoc holds the trigger);
  - daylight (`DaylightField` class Javadoc);
  - free tier nodes (already in `docs/CONTENT.md`);
  - the jam product (`LightSpec.withJamTaken` Javadoc).

**`burst/CLAUDE.md`: 31 → 11.**
- Kept:
  - a cast or an Arc jump tags nothing;
  - currency only through `earn`, and casts through `CastActions`;
  - a spell is decided by its currency (`ArcSpec.isSpell`), never a list of names, and a stone is never one;
  - spell damage is flat points;
  - the hex effect is the only timer, settled by `HexKeeper` at the start of the caster's tick, one target pass per cast.
- Became Javadoc: the towerless caster paying out by the same rules moved to the `HexCaster` class Javadoc.
- Deleted, already Javadoc:
  - the stone and its blast (BurstTower, Stone, BurstBlasts);
  - lands on arrival (root `Arrivals` rule);
  - the passive's tagging and settling (BurstPassive, TagLedger, PassivePayout);
  - the Arc (BurstLightning);
  - jumping hexes (HexJump);
  - the Doom merge (`HexKeeper` method Javadoc);
  - the Doom shadow hit (DoomHex, `HexCaster.dealShadowHit`).

**`mortar/CLAUDE.md`: 53 → 14.**
- Kept:
  - the magazine is build state (ADR 0024) and changes only on the game loop through `keptTo`, never at purchase;
  - kind differences live on `ShellKind`, with the three exceptions, and `HeavyRider` is a value;
  - the pane reads `ShellProfile`/`MagazineSpec.chances()`, never constants or weights;
  - a ground pulse is flat, a payload's blast is magic;
  - coated shells go through `ZoneEffects.touch`, never their own zone or a second hit;
  - the reload art reads the reload under way.
- Deleted, already Javadoc or code:
  - shell flight and Predictive Fire (MortarTower, MortarAim);
  - draw and magazine (Magazine, MortarMagazine, MagazineSpec);
  - load time and chain (`ShellKind.loadStat`, `MortarMagazine` load-time Javadoc, `MagazineSpec.chainedShare`);
  - `unlistedRows` (MortarSheet);
  - damage and widening (`ShellKind` damage and widening Javadoc);
  - Crack (already in `docs/CONTENT.md`);
  - flares (MortarImpact);
  - Carpet Bombing (MortarAim, PathLine, VolleySpec, LinedUpShell);
  - `HeldShell`;
  - `ShellProfile.Ground`;
  - Nuke radiation (`ShellKind.irradiatesTheBoard`);
  - BlastMark.

**`obelisk/CLAUDE.md`: 14 → 9.**
- Kept, shortened: all three bullets.
- Fixed `HitReceiver.holdStacks` to `EffectTaker.holdStacks`.
- The half-open sweep is in the `SonarSweep` Javadoc and was deleted here.

**`scorcher/CLAUDE.md`: 12 → 7.**
- Kept: `pour` is the only place that decides; the stream is no hit; the tower keeps no memory of whom a stream touched; stats are taken once.
- Deleted: no crit and no direct damage (ScorcherTower Javadoc); stream length and reload (mechanism); Soulfire and Heatstroke (their mechanics' Javadoc).

**`sniper/CLAUDE.md`: 21 → 9.**
- Kept: `AimFocus`/`AimLock`, with cap and gain as stats; counted shot as a proc, plus `SniperRifle.ROUNDS`; `ShotActions` only; a lost bullet is never re-aimed; a hop never flies back.
- Deleted, already Javadoc:
  - Steady Aim stacks (SniperTower, SteadyAim);
  - shape, settle and react order (SniperRifle, SniperShot);
  - an execution is no hit (`ShotActions.execute`);
  - the hop shape (ShotChain);
  - first node that sets an aim decides (`UpgradeState.targeting`).

The kind files lost their two-line "Constraints for X ... shared rules are in td/tower/CLAUDE.md" preamble.

## 3. Checkstyle and TODO.md
`checkstyle.xml` gains three rules. All pass on the code as it is: no debts line was added, no limit was raised, and the import map is untouched.
- **`towerViewpoint`**: a `RegexpSinglelineJava` on `new\s+([\w.]+\.)?Viewpoint\s*\(`. A `SuppressionSingleFilter` exempts `src/test` and `td/tower/TowerSite.java`, which is the one owner.
- **`towerSquareRoot`**: a `RegexpSinglelineJava` on `Math\.sqrt\s*\(`. A `SuppressionSingleFilter` with the negative lookahead `^(?!.*[\\/]src[\\/]main[\\/]java[\\/]td[\\/]tower[\\/])` scopes it to `src/main` `td.tower`.
- **Tower cast (no id)**: a `MatchXpath` on `//TYPECAST/TYPE[./IDENT[matches(@text, 'Tower$')] or ./DOT/IDENT[matches(@text, 'Tower$')]]`, which catches plain and qualified casts.

I ran each rule against a scratch violation file and deleted it afterwards. My first instanceof rule duplicated the existing `mainOnly` `//LITERAL_INSTANCEOF`, so I dropped it.

`TODO.md` is unchanged.

Javadoc added (no other code changes):
- `ExperienceAwarder`, `TowerBaseStats`, `TowerStat.PROJECTILE_SPEED`, `InWedgeTargetQuery`
- `aerie/BroodSpec`, `aerie/Release.VOLLEY`, `aerie/FrozenLedger.retake`, `aerie/AerieIce.shatter`
- `beacon/BeaconTower.liftToFloor` and `teachBreakthroughs`, `burst/HexCaster`

No file is near 600 lines: `TowerStat` is 292, `BeaconTower` 376. `UpgradeTree` (580) was not touched.

## 4. Deleted
- **Class:** `td.tower.TowerHitListener`, plus `TowerRoster.addHitListener`, `TowerRoster.reportHit`, the `hitListeners` field and its imports. With them went the only feed: `TowerHits.land`'s `reportHit` call, `TowerHits`' `towers` and `owner` fields, and the `TowerRoster` constructor parameter of `TowerHits` (one call site in `TowerAssembly`). Nothing in `src/main` or `.claude/skills/**/*.java` listened.
- **Test:** `ComposedTowerTest.theRosterHearsWhatALethalHitTookAndWhatWentPastTheHealthLeft`. It only tested the channel. Its `credited` assertion is also proved by `dealDamageCountsAKillWhenTheHitIsLethal`. Overkill only feeds Observe traces, which decide nothing (ADR 0025).

## 5. Hand-offs
- `MortarImpact` (line ~113) scans `this.enemies.getEnemies()` for the Nuke's board-wide flash. The kept rule says "don't hand-roll a scan"; `AllTargetQuery` exists for exactly this. It is a small refactor in `td.tower.mortar`, left alone here because this package changes no code.
- `TowerStats` class Javadoc says its stats are "recomputed on the EDT", but they are also republished on the game loop (`beginTick` jam, `earnXp`, statuses). It is not a rule file, so I left it.
- `PreferringSelector.priority` Javadoc says "the player's priority beats a leak", while the kept rule says the preference "is enemy state, never a player choice". Someone should pick one wording.
- `docs/adr/0031-actors-are-composed.md:22` says the contract "is written in `td/tower/CLAUDE.md`". It is history in an ADR, so I left it.
- I did not mark Phase 8 done in `docs/quality/tower.md` or `PROGRESS.md`; that is yours.

## 6. Surprises
- A false line: "or it belongs to the Attune mechanic". No Attune mechanic exists any more; only a pictogram entry `base.attune` and a `Palette` comment remain.
- The aerie file named `FrozenLedger` as inside `AerieIce`; it is a file of its own.
- "An aura never receives an emission" is not a general rule in `TowerStatPublisher`; only `BeaconTower.lights` holds it for the Beacon.
- "Never `instanceof` a tower" was already enforced by a wider existing rule.
- Nearly every "how it works" line was already Javadoc on its type, so most of the triage was deletion rather than moving text.
- Another session wrote `jd.py` into the same scratchpad folder. I switched to `tower31_kinds.py` and did not run theirs.

## 7. Last `mvn verify`
Plain run, no timeout override, after `rm -rf target/test-classes`: BUILD SUCCESS, 2055 tests, 0 failures, 0 errors.