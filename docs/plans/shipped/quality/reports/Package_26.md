## Work package 26: report

The package is finished. It is 19 commits on branch `worktree-agent-a0db9b9f888a92ce4` (worktree ``), on top of base c8b6ad82. Nothing was pushed or rebased, the main checkout was not touched, no agents were spawned and the balance pipeline was not run. The last verify was a plain `mvn verify` (exit 0). Every commit had a plain verify; the timeout switch was never needed.

### 1. `git log --oneline c8b6ad82..HEAD`
```
9967a288 Delete the package 26 handover
f33d662d Pass a beam of the stone thrower its two ends as points
ce78aa26 Pass a tower's posture to the painter as one value
7f2de827 Paint a tower's idle lights in a class of their own
34c7167b Draw a nuke going off in a class of its own
bd0cdd7b Draw a shell's tail in a class of its own
04ed030f Draw the pieces blasts, grounds and spells share in a class of their own
9c1ba6f6 Build the Burst's effects in builders of their own
eb07d916 Build the Mortar's effects in a builder of its own
961d7eb3 Build the Sniper's effects in a builder of its own
637b19d2 Build the Scorcher's effects in a builder of its own
b0699143 Build the Beacon's effects in a builder of its own
1d0005ba Build the Aerie's effects in a builder of its own
acc1cfd8 Build the Obelisk's effects in a builder of its own
72d41ab9 Build the Mortar's foundation in a class of its own
3804c225 Build the Obelisk's foundation in a class of its own
5beb3c7d Build the Scorcher's and the Aerie's foundations in classes of their own
eda0b9ad Build the Burst's three foundations in a class of their own
f2b42e7f Build the Sniper's and the Beacon's foundations in classes of their own
```

### 2. Steps
- **Step 1 (`TowerFoundations`): done.**
  - Each look's builder is in its tower's class.
  - The table, `Kind`, `Life`, `Part`, `Light`, `Foundation`, `Build` and the shared strokes stayed. `Build`'s `top`, `nest`, `bodyRadius`, `footprint` and the strokes are now package-private.
  - `checkedComplete` still runs at class load.
  - The Obelisk's two `default` arms were replaced by `PulseFoundation.Rune {PULSE, BURDEN, GRAVITY, UMBRA}`.
- **Step 2 (`TowerEffectFrameBuilder`): done.** One tower per commit, smallest first.
  - `SharedEffectFrameBuilder` holds the draws, the visited tower's foot, the scale and the clocks.
  - The visitor builds each tower's builder once per `TowerEffectFrameBuilder` (once per frame) and delegates to it.
  - The Burst needed two builders: one builder knew 31 types.
- **Step 3 (`BlastArt`): the one-sentence test failed, so I split it.** Its own javadoc said "blasts, their tails in flight and a nuke's flash", and it also held the puffs, flames, shards and gobs that `GroundArt` and `SpellArt` draw with.
  - The split is `ParticleArt`, `ShellTrailArt` and `NukeBlastArt`.
  - `ramp`, `ring`, `SCORCH` and `SHOCK` went to `ParticleArt`, so `NukeBlastArt` never calls back into `BlastArt`.
- **Step 4 (long signatures): partly done.** Two values, one per commit, with no new allocation per paint call. Before them, one commit moved `TowerLightArt` out of `TowerSprites` to pay its debts.
  - I stopped there because the rest either need a new object per paint call, are the constructors of records, or have one caller that only derives its arguments (details under 4).

### 3. Debts and sizes
**Deleted from `checkstyle-debts.xml` (7 lines):**
- `TowerFoundations`: `fileLength`, `enumSwitchDefault`
- `TowerEffectFrameBuilder`: `fileLength`, `fanOut`
- `BlastArt`: `fileLength`
- `TowerSprites`: `fileLength`, `fanOut`

No debt in scope is left.

| File | Lines before → after | Types known (fanOut) |
|---|---|---|
| `TowerFoundations` | 2112 → 523 | under 30 |
| `TowerEffectFrameBuilder` | 1103 → 125 | 88 (doc) → under 30 |
| `BlastArt` | 1017 → 467 | under 30 |
| `TowerSprites` | 588 → 498 | 33 → 30 |

`TowerSprites` was already 588 lines at the base, so its `fileLength` line was stale.

**Burst and Mortar `fanOut` debts: they cannot fall yet.**
- With their lines removed, `MortarTower` knows 43 types and `SplashTower` 37.
- This package never touches `td.tower`, and the UI builders only read the kinds' records, so they gain nothing here.
- Paying them means splitting each tower class along its groups in `td.tower` (for example firing/payload versus spells), which is `tower.md`'s work.

### 4. Classes
All new classes are package-private, in flat `td.ui`, under 600 lines and within the fanOut limit, with no base class and no `default` in a sealed or enum switch.

**Effect builders.** Each matches `.*FrameBuilder`. I checked the AWT-free rule by adding `import java.awt.Color` to `PulseEffectFrameBuilder` and `SharedEffectFrameBuilder`: Checkstyle rejected both ("Disallowed import - java.awt.Color"), and I reverted the import.

| Class | Lines | Job |
|---|---|---|
| `SharedEffectFrameBuilder` | 83 | what every tower's effect builder shares in a frame |
| `PulseEffectFrameBuilder` | 66 | an Obelisk's wards |
| `AuraEffectFrameBuilder` | 135 | a Beacon's lights and marks |
| `CinderEffectFrameBuilder` | 133 | a Scorcher's streams and burning |
| `SeekerEffectFrameBuilder` | 133 | an Aerie's nest and birds |
| `MortarEffectFrameBuilder` | 229 | a Mortar's casings, steam and nuke flashes |
| `SniperEffectFrameBuilder` | 200 | a Sniper's tracers |
| `SplashEffectFrameBuilder` | 217 | a Burst's shots in flight |
| `SplashImpactEffectFrameBuilder` | 165 | what a Burst's shots do where they land |

**Foundations.** Each holds one tower's foundations and heads.

| Class | Lines |
|---|---|
| `SniperFoundation` | 166 |
| `AuraFoundation` | 81 |
| `SplashFoundation` | 358 |
| `CinderFoundation` | 218 |
| `SeekerFoundation` | 282 |
| `PulseFoundation` | 210 |
| `MortarFoundation` | 550 |

**Art.**

| Class | Lines | Job |
|---|---|---|
| `ParticleArt` | 274 | the pieces blasts, grounds and spells are drawn with |
| `ShellTrailArt` | 140 | a shell's tail in flight |
| `NukeBlastArt` | 232 | a nuke's cloud, its ground and its board flash |
| `TowerLightArt` | 116 | a tower's idle lights, painted live |

**Deleted classes:** none.

**Step 4 values:**
- `TowerSprites.Posture(look, tier, pose)`: an existing private key record, now package-private, with `shown(...)` (clamp the tier, snap the pose) and `idle()`.
  - `paintTower` goes from 11 parameters to 9, `sprite` from 7 to 5, and the still `paint` from 8 to 3 (its only caller, `TowerArtGame`, always painted at the origin with a scale of 1).
  - It allocates fewer Postures per painted tower than before, not more.
- `SplashFoundation.MachinePoint(u, v, z)`: `beam` goes from 9 parameters to 5. It runs only at foundation build time, and foundations are kept.
- **Not done:**
  - `BeaconLightArt.warmRim`/`prismRim`/`fringe`: the shared value would be a new object per painted edge.
  - `SeekerFoundation.crystalShard` (11): one caller that only derives its arguments, with no clean value to introduce.
  - Records' own constructors (`Part`, `Light`, `Form`, `Flock`, `Bank`, `Ice`): nothing to shorten there.
  - The `TowerLifeArt`/`SpellArt`/`ParticleArt` painters are hot paint paths, where a value would allocate.

### 5. Tests
No test was added or deleted, and no expected value changed. `TowerFoundationsTest` had only call expressions changed (`SniperFoundation.FOCUS_STACKS`, `MortarFoundation.STRIDE_COCKED`).

### 6. Hand-offs and files outside `td.ui`
**Hand-offs to package 25 (`Java2DFrameRenderer`):**
- It calls `BlastArt.trail` and `BlastArt.whiteOut`, which now only hand on to `ShellTrailArt.trail` and `NukeBlastArt.whiteOut`. Calling those directly would let the two hand-ons go.
- `TowerSprites.paint(g2, TowerSpriteDraw, scale, light)`, `paintShadow` and `paintShell`, `BlastArt.paint`/`ground` and `BeaconLightArt.edge` were left unchanged.

**Files outside `td.ui` that I changed:**
- `TODO.md` (class names)
- `checkstyle-debts.xml` (lines deleted only)
- `docs/ARCHITECTURE.md` (the builder table)
- `docs/art/README.md`
- `src/main/java/td/tower/CLAUDE.md` ("Adding a tower", steps 3 and 4)
- `src/main/java/td/ui/CLAUDE.md` (lines that named moved code)
- `.claude/skills/run-jtd/td/ui/TowerArtGame.java` (call sites)
- `src/test/java/td/ui/TowerFoundationsTest.java` (call expressions only)

No `td.tower` source was edited.

### 7. Surprises
- **Scratch dumps.** The first draw dump was not deterministic: `TowerPose` cues are a Set whose order changes between JVM runs, so the dump sorts them, and frame cells are unordered. The scratch dumps compare only the scene, zones and board flash.
- **What the art sheets miss.** They do not show blasts, tails or the nuke flash. For step 3 onward I added a scratch pixel dump: every third frame of the seeded games, plus every blast look at 24 progresses, every tail look and 11 flash strengths, painted alone. It was compared against the base painters, which I compiled from git into a classpath overlay.
- **Line length.** There is no line-length rule, so naming the class on moved calls pushed some statements past 120 columns in 04ed030f. Commits bd0cdd7b and 34c7167b rewrapped them.
- **One extra edit to pay a debt.** `TowerSprites` still knew 31 types after the lights moved out. Drawing the shadow through a method instead of a `Consumer` held in a variable brought it to 30.
- **Unused constant.** `NUKE_SURGE` was already unused in `BlastArt`; I moved it as it was, since this package is refactor only.

### 8. Checks
- **Pictures:** after every commit, all 8 art sheets and `scene.png` were byte-identical to `<baseline>` (bad=0 every time). The baseline folder was never written to.
- **Draw commands, per tower:** for each step-2 commit (Obelisk, Aerie, Beacon, Scorcher, Sniper, Mortar, Burst) and every later commit, a SHA-256 of each tick's scene, zones and board flash matched the base dump.
  - The base dump has 22,555 lines: 3 built-in levels × 3 seeded placements of every tower type, gates off, nodes bought along varied paths, up to 2,500 ticks each.
  - It never produced a bare Burst `SplashDraw` or a nuke `BoardFlashDraw`. The flash's paint is still covered by the synthetic part of the pixel dump.
- **Pixels (step 3 on):** 7,760 lines, identical for 04ed030f, bd0cdd7b, 34c7167b, 7f2de827, ce78aa26 and f33d662d.
- **Frame allocation, p99:**

  | Loadout | Base | Final |
  |---|---|---|
  | default | 486 KB | 486 KB |
  | beacons | 429 KB | 429 KB |
  | zones | 349 KB | 350–351 KB |

  Zones came out 351 on one run and 350 on two repeat runs. That is within noise, but up to 2 KB higher: one small builder object per tower kind per frame is the likely cost. Harness times were ignored, as asked.
- **Tools compile:** the run-jtd skill's Java files (`*.java`, `td/ui/*.java`) compile with javac against the final classes (exit 0). `art.sh` compiled them on every commit.
- **Last verify:** plain `mvn verify`, exit 0, at 9967a288.
- **Working tree:** clean.
