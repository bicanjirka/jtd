## Package 23 report: tower.md phase 6, steps 1 and 2

Five of the seven kinds moved. AuraTower and MortarTower did not: each needs an allow the import map does not give, so I stopped those two as instructed. The last plain `mvn verify` passed, and the skill tools compile.

**1. Branch and log**

Branch `worktree-agent-a7a6d18d0974c7777`, base d1bf389e.
```
06a0a895 Point the tower rule files at the kinds' new homes
b3729767 Let only the factory and the visitor in td.tower import a kind
a9d72686 Move SplashTower into td.tower.splash
887bab21 Move SeekerTower into td.tower.seeker
bab255b4 Move SniperTower into td.tower.sniper
c630b6d9 Move PulseTower into td.tower.pulse
09c8cf11 Move CinderTower into td.tower.cinder
```

**2. Per tower and step**

- **Cinder, Pulse, Sniper, Seeker, Splash:** done, one commit each, moved with `git mv`.
- **Aura: skipped.** It holds two `TowerVisitor`s, `MARK_OF` and `AS_BEACON`, that name every kind. In `td.tower.aura` it would import the other kinds' packages, which its block bans. It also reads `MortarTower.CRACKED_TICKS`, which is package-private.
- **Mortar: skipped.** Its `AS_MORTAR` visitor names every kind. It also takes `GameWorld` and uses `td.world.PathRuntime`, and `td.world` is banned in the kinds' packages.
- **Import map rule:** done, its own commit.
- **Step 2:** done, with one deviation. The sentence could not just be deleted, because two kinds still sit in `td.tower`. The pointer now reads: "`AuraTower` and `MortarTower` still sit here: read theirs before editing them."
- **Step 3 (the rename):** not touched.

**3. Rule files**

- **checkstyle-debts.xml:** three lines re-pointed, none added or deleted:
  - `fanOut` for Seeker, Sniper and Splash.
  - `fileLength` for Splash.
  - The Aura and Mortar lines are unchanged.
- **checkstyle-imports.xml:** one restriction added in the `tower` block. It bans the seven kind classes by name (`<disallow class="td\.tower\.(aura\.Aura|…|splash\.Splash)Tower" regex="true"/>`), with allow file blocks for `TowerFactory` and `TowerVisitor`.
  - It is narrower than tower.md asks for: it bans the kind classes, not the whole packages. `TowerTerm` imports `td.tower.sniper.AimFocus` and `TowerInspection` imports `td.tower.mortar.MagazineView`, so a package ban would fail on them.
  - There is a third, temporary file block for `AuraTower|MortarTower`, with a comment saying it goes when they move.
  - Nothing was widened. I planted a kind import in `TowerTerm` and checked that the rule rejects it.
- **checkstyle.xml:** unchanged. The `testOnly` rule is still true, since a test can only build a tower through `new ComposedTower`, which the rule already names.
- **TODO.md:** no entries deleted.
- **Rule files:**
  - The five moved kinds' `CLAUDE.md` heads lost "(in `td.tower`)".
  - In `td/tower/CLAUDE.md`, the pointer was reworded (step 2), and "Adding a tower" steps 1 and 2 now say: own package, a package-private constructor, a public static `blueprint(...)`, and the factory builds it. That file is 2 lines longer.
- **tower.md:** added "Phase 6 steps 1-2 as carried out" and "Phase 7 as carried out" at the top.

**4. Visibility**

What became public, and why:
- **Each moved kind's `blueprint(...)`:** this is the factory `TowerFactory` calls, so the constructor stays package-private. The signatures are:
  - `CinderTower.blueprint(EnemyRegistry)`
  - `PulseTower.blueprint(EnemyRegistry, WaveAnnouncer)`
  - `SniperTower.blueprint(EnemyRegistry, RandomSource)`
  - `SeekerTower.blueprint(EnemyRegistry, ProjectileRoster)`
  - `SplashTower.blueprint(EnemyRegistry, RandomSource)`
- **Each moved kind's `BASE`:** `TowerStatCatalogueTest` (all kinds), `FireRateTest` and `ComposedTowerTest` read it, and they cannot move. It is an immutable value beside the kinds' already-public `PRICE` and `RANGE`. This is a test-driven exposure; the alternative was test calls to `blueprint(...)` with world collaborators, or an accessor on `ComposedTower`.
- **Three package-private members of `td.tower` the kinds used:**
  - `FireClock`: the class, its constructor and its methods. Every kind holds one.
  - `Arrivals` and `takeDue`.
  - `MomentMemory.forgets`.

What became package-private: types that nothing outside their package names (each check confirmed by compiling).
- **cinder (9):** BlueFlameMechanic, CinderSheet, CinderSpec, CoreMechanic, DragonsBreathMechanic, MeltdownMechanic, SingeMechanic, SoulfireMechanic, ThermalShockMechanic.
- **pulse (13):** BurdenMechanic, DeepShadowMechanic, DeepTollMechanic, GravityMechanic, GravitySpec, KnellMechanic, PulseSheet, SonarSweep, SundialMechanic, SundialSpec, SwiftShadowMechanic, UmbraMechanic, WardMechanic.
- **sniper (10):** AimLock, ExecutionerMechanic, ExposingMechanic, HeadhunterMechanic, RicochetMechanic, ShotActions, ShotChain, ShotResult, SniperAim, SniperSpec.
- **seeker (9):** BroodSpec, FrozenLedger, IceRider, IceWakeMechanic, RichBroodMechanic, SecondMissileMechanic, SeekerNest, SeekerSpec, ShatterMechanic.
- **splash (29):** ArcMechanic, BacklashHex, BlightCloudMechanic, CastActions, ChainLightningMechanic, ChokingHexesMechanic, ConductorMechanic, ContagionMechanic, DoomHex, FeedbackMechanic, Hex, HexCaster, HexEvent, HexHand, HexJump, HexKeeper, HexLedger, HexMechanic, HighVoltageMechanic, PassivePayout, ReckoningMechanic, ShockwaveMechanic, SoulHarvestMechanic, SpellMarkMechanic, SplashSpec, TagLedger, ThunderstrikeMechanic, TwinHexMechanic, WildArcMechanic.

What stayed public:
- `TowerlessHexCaster` (td.dev uses it), `BlightHex` (DevEffects), and `HexSpec` and `ArcSpec` (a td.tower test reads them).
- `FlameBand` and `SniperShot`: the frame builder calls their methods. I narrowed both, the compile failed, and I restored them.
- Each kind's `*Mechanic` interface, because it is in the kind's public `ownedMechanics()` signature.
- Everything the UI or tests read.

No classes were created.

**5. Tests**

- No test moved. All seven `*TowerTest` classes read `ComposedTower.parts()`, which is package-private, so moving them would need it made public.
- No test changed beyond its import lines. No expected value changed.

**6. Hand-offs and outside files**

Hand-offs:
- **Moving Aura and Mortar** needs a design change first:
  - Take the role checks (`AS_BEACON`, `MARK_OF`, `AS_MORTAR`) out of the kinds: a visitor or role answer held in `td.tower` and handed to the kind, or a `TowerKind` answer such as a Prism mark.
  - Expose `CRACKED_TICKS` beyond `MortarTower`.
  - Hand the Mortar what it uses of the world: `EnemyRegistry`, `RandomSource`, `ProjectileRoster`, the zones, and a paths supplier instead of `GameWorld`.
  - After that: delete the `AuraTower|MortarTower` file block and the step 2 pointer remnant, and re-point their debts lines.
- **Running the timed tests:** `RandomPlayInvariantTest.randomPlayKeepsTheRules[1]` timed out at 5.4–7.5 s even when run alone. It also timed out alone on a scratch worktree of the base d1bf389e, so the cause is machine load, not this change. For the per-commit checks I therefore ran full `mvn verify -Djunit.jupiter.execution.timeout.mode=disabled`: 2061 tests, exit 0. The final plain `mvn verify` passed. I did not run the harness or the balance pipeline.

Outside files whose imports changed:
- `td.ui`: 4 files (TowerEffectFrameBuilder, TowerSpriteFrameBuilder, ZoneFrameBuilder, TermLooks).
- `td.balance`, `td.dev` and the skill tools: none needed a change (`TowerPriceWriter` resolves its paths from class names, so they are still true).
- Tests: `td` 3 (BoardPointerTest, GameEngineTest, TowerPlacementTest), `td.fixtures` 1 (TowerFixtures), `td.tower` 10.
- Inside `td.tower`: AuraTower, MortarTower, TowerFactory and TowerVisitor changed imports.

**7. Surprises**

- tower.md is wrong in two places: the package-wide ban (`TowerTerm` and `TowerInspection` import kind packages), and the assumption that all seven kinds can move.
- Spotless sorts and prunes imports, so moving files is mostly mechanical.
- The new blueprint Javadocs avoid content names.

**8. Final results**

- Plain `mvn verify` on HEAD 06a0a895: exit 0.
- Skill tools: `mvn -q package -DskipTests`, then `javac` of `.claude/skills/run-jtd/*.java`, `run-jtd/td/ui/*.java` and `tower-retune/DpsProbe.java` into a scratch directory: exit 0.
- Removed the scratch base worktree.
- The handover file was deleted in the last commit.
