# Quality work: `td.effect`

**Shipped 2026-11-29** (tag `quality-done`). What each package did and left is in [`PROGRESS.md`](../../../quality/PROGRESS.md).

For one agent. Read [`README.md`](../../../quality/README.md) §6 (the contract) first; it applies to every phase here.

**Found while working (contract step 7):** phase 1 step 2 could not be done as written: Checkstyle's limit of five
methods on an interface rules out fifteen default methods on `EffectDynamics`. Instead it is split into two sealed
families, `EffectDynamics.Shares` and `EffectDynamics.OneClock`, each of at most five methods: the identities are
defaults on the family that has them, and every partial transition is a switch that names its throwing variants.

**Scope:** `td.effect`: 32 files, 3,100 lines, 116 tests in 1,600 lines.
**Starts:** at once. [`enemy.md`](../../../quality/enemy.md) waits for this document.
**Read first:** `td/effect/CLAUDE.md`, `td/stat/CLAUDE.md`, ADRs 0008 and 0015, `DESIGN.md` §6 ("Choosing how to
dispatch") and §10 (chains that trigger themselves).
**Harness:** every phase. `ActiveEffects.tick` runs for every enemy on every tick; `StatSheet` is
allocation-free on purpose (`DESIGN.md` §13), so no phase may add an allocation to a tick.
**Layer:** `td.effect` may import `td.damage`, `td.stat`, `td.term` and `td.util`, nothing else of `td`
(`checkstyle-imports.xml`). It stays that way.

## What is wrong

### `Effect` decides 29 times what its dynamics already know

`Effect` is a record holding an `EffectKind` and a sealed `EffectDynamics` (twelve variants: `Flag`, `Encasing`,
`Stacks`, `StackShares`, `Slow`, `FuelPool`, `HealOverTime`, `ShieldPool`, `Distance`, `Dose`, `GrowingSlow`, and
their shares). 672 lines, 89 methods, and 29 of them are a `switch (this.dynamics)` that names one to three
variants and ends in `default`:

```java
return switch (this.dynamics) {
    case EffectDynamics.FuelPool pool -> pool.fuel();
    default -> List.of();
};
```

`DESIGN.md` §6 has two rows for this. "Behaviour the variant owns and only it needs: a method on the variant."
"A switch that cannot be exhaustive ... means the type is too wide." With the `default`, a thirteenth variant
compiles everywhere and is silently "nothing" in all 29 places; the reason to seal the type is lost.
`ActiveEffects` has three more. Both files are in `checkstyle-debts.xml`.

### `ActiveEffects` is the stacking rules and the store

723 lines, 52 methods. 26 checks of the form `existing == null` after `this.active.get(kind)` on an `EnumMap`:
absence handled by hand in every rule (`existing == null ? incoming : existing.joinedBy(incoming)`), where the
join of "nothing" with an effect is the identity of an algebra the package already preaches (ADR 0008).

### Kinds nothing applies (decision D2: delete them)

`TODO.md`, "Brittle, Mark, Charge and Unravel are dead content". At this review: `Effect.brittle` and
`Effect.marked` have no caller outside `DevEffects`; `Effect.charged` is reached only through
`ProcPayload.Charge`, which no node carries; `UNRAVELED` is alive (the Aerie's Rime, the Beacon's Prism), so the
entry is half stale.

### Smaller

- `SourceShare` has six methods (debts file): a self-typed interface for the three share records. Check
  whether the six are one job (a share that merges, ages and is attributed) or two.
- Two `isPresent`/`get` pairs in `ActiveEffects`; one null check in `EffectTransitions`.
- Three boolean parameters (`EffectDynamics.Stacks.held`, `FreezeMeter`, `IceKind`): facts, or modes? A mode
  becomes two methods (`DESIGN.md` §3).

## Target shape

- `EffectDynamics` answers for itself. Each of the 29 questions is a method on the sealed interface with the
  "nothing" answer as its default body, overridden by the variants that have one; or, where every variant must
  decide, an abstract method the compiler makes each one answer. `Effect` forwards or disappears from the call.
- `ActiveEffects` reads as rules: each stacking rule is a function of the effect that is there, if any, and the
  one coming in.
- Adding a variant is a compile error exactly where a decision is needed, and nowhere a silent no-op.

## Phases

### Phase 1. Dynamics answer for themselves

1. List the 29 switches with the variants each names. Group them: questions with one natural "nothing" answer
   (`fuel()` is empty, `grownSlow()` is 0), questions where the fallback reads the effect's own fields
   (`remainingTicks`), and transitions that throw for a wrong family (`wrongFamily`).
2. First group, and only where the fallback is the identity of the value's algebra (ADR 0008): the fuel of
   dynamics that hold none is the empty list, as `Damage.none()` is no damage. A default method on
   `EffectDynamics` returns that identity and the variant overrides it; the switch in `Effect` becomes
   `this.dynamics.fuel()`. A new variant inheriting an identity has not skipped a decision.
   **Test each case before putting it here:** if a new variant would probably need its own answer, the
   fallback is a decision, not an identity, and a default method would hide it exactly as the `default` arm
   does. Then it belongs to step 3 or 4.
3. Second group: the fallback reads the effect's own fields, so the variants do decide. The method is
   abstract on `EffectDynamics`, takes what it needs as an argument (`remainingTicks(int own)`), and every
   variant answers, the plain ones in one line. Twelve one-liners that the compiler demands of a thirteenth
   variant are the point of sealing the type.
4. Third group: these are the real partial functions. The family is a narrower sealed type
   (`EffectDynamics.Pool` for the three that hold shares) and the method lives there, so the wrong family cannot
   be passed and nothing throws; or, where a family type does not fit, the switch lists every variant with the
   throwing ones named.
5. One commit per group. `ActiveEffectsTest` and `EffectTest` are the proof; no expected value changes.
6. Delete the `sealedSwitchDefault` line for `Effect.java`. If `Effect` is now mostly forwarding, apply the
   one-sentence test to it: its job is "one timed effect of a kind, from a source"; factories and transitions
   stay, questions about dynamics go to the caller's `effect.dynamics()` where that reads no worse.

### Phase 2. Absence in `ActiveEffects`

1. One private accessor that answers `Optional<Effect>` (or a `joined(kind, incoming, rule)` helper that folds
   the absent case in), then each rule written once without `== null`. The `EnumMap` stays: it is the fast,
   ordered store.
2. Check the allocation: `Optional` in the tick path is an object per call. If the harness shows it in frame or
   tick allocation, use the helper form, which allocates nothing, and say so in a comment (the non-obvious
   why).
3. The three remaining sealed defaults; delete the file's debts line.
4. Apply the one-sentence test to `ActiveEffects`. If the stacking rules (how an incoming effect joins) and the
   store (tick, expire, query) are two sentences, the rules become a package-private class tested on values:
   an existing effect or none, an incoming one, the kind's `EffectRule` in; the effect to hold out.

### Phase 3. `SourceShare` and the small ones

Narrow or keep `SourceShare` (say which, and why, in the commit); the two `isPresent` pairs; the null check;
the boolean modes.

### Phase 4. Delete the kinds nothing applies (decision D2)

For each of `BRITTLE`, `MARKED`, `CHARGED`: confirm no built-in node, proc or enemy ability applies it (search
for the factory and the payload, not the constant). Then delete the kind's row, its `Effect` factory, its rule,
sentence, pictogram (`EffectPictograms`), look (`TermLooks`), the `DevEffects` entry, `ProcPayload.Charge` and
`AbstractTower.charge` with their `ProcActions` method, and the tests that exist only for it. `effect/CLAUDE.md`
"Adding a kind" is the checklist read backwards. Delete the `TODO.md` entry.

This touches `td.tower.proc`, `td.tower` and `td.ui` by deletion only; if `tower.md` or `ui.md` is in flight,
hand it off instead.

### Phase 5. Rule file

Triage `td/effect/CLAUDE.md` (contract step 5). "Adding a kind" stays, shorter by each step phase 1 made
unnecessary (a kind with existing dynamics should need a row and nothing else).

## Hand-offs

- `enemy.md` phase 2 (effect admission) starts when phases 1 and 2 here are committed.
- `tower.md` phase 1.2: one constant for how long a bleed lasts, beside `Effect.bleeding`. If asked, add it.
- `ui.md`: `EnemyFrameBuilder` and `Java2DFrameRenderer` reference kinds by constant; phase 4 deletes cases there.
- Phase 5: one retime on `Effect` that scales a pool's fuel and any other kind's time, so `td.enemy.EffectAdmission.retimed` makes one call instead of picking `withFuelScaledBy` or `withDurationScaledBy` (`reportsRetiming` keeps its pool test). Not done: `Effect.java` sits at its length limit, and today `withDurationScaledBy` returns a lasting pool as it is, so the pool case must come before that early return.

## Done

`Effect.java` and `ActiveEffects.java` gone from `checkstyle-debts.xml` (the sealed defaults and the length);
adding a throwaway thirteenth variant to `EffectDynamics` in a scratch edit fails to compile at every question
of steps 3 and 4, and inherits only identities (try it, then revert);
harness tick and allocation numbers no worse, stated in the last commit.
