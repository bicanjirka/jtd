WORK PACKAGE 22 (docs/quality/tower.md phase 7, `UpgradeTree`): finished. All three bullets are done except the hash-map bullet, which needed no change (reason under 2). The last `mvn verify` is green.

**1. Branch and commits**
Branch: `worktree-agent-aa52cc3ebe3f435ee`, base 07de9c98.
`git log --oneline 07de9c98..HEAD`:
```
0c6adb41 Build each tower's upgrade tree in one factory call
d736d5b2 Answer absence in the upgrade tree with Optional instead of null
c824cf2b Delete the paid tier unlock from the upgrade tree
```
I did the third bullet (the paid unlock) first. Converting the null checks before it would have meant rewriting code the deletion removes; I flag the change of order here.

**2. Per bullet**
- **Bullet 1, `Optional` at the boundary (d736d5b2): done.**
  - `UpgradeTree` and `PathPlanner` now hold no `== null` / `!= null` check and no `isPresent()`/`get()` pair.
  - Cluster lookups go through `clusterOf`, behind a new private `isClusterTaken(node, owned)`. It is used by `isOffered`, `holds` and `isLockedOut`.
  - `branchMember` is read through a new private `branchMemberOf`, used by `isHidden` and `branchOf`.
  - `switchFor` is a `clusterOf(...).flatMap(first owned member).map(switching)`, with the loop moved into a new private `switching`.
  - `firstOf` and `levelOf` recurse on `previousInLine`. `previousInLine` is a stream `reduce` with the same fold as the old loop (a tie goes to the later node).
  - In the constructor: `putIfAbsent != null` became `containsKey` + `put`, and the tier check is `node(before).filter(...).ifPresent(throw)`. `clustersByMember` and `rejectCycleFrom` became instance methods reading `this.node`; a missing member throws through a new `memberOf`, with the same message. `mentionedClosures` uses `node(id).ifPresent`.
  - `PathPlanner`: the block is an `Optional` field (`block.or(...)`). `gather` uses `ifPresentOrElse` plus a new private `gatherNeeded`, and the branch walk is a recursive `isOnBranch(member, node)`.
  - Two `byId.get(id) == node` identity checks remain (`offers`, `switchFor`). They are an identity test, not a null check.
- **Bullet 2, hash maps: no change needed.** None of `UpgradeTree`'s five hash collections is iterated, so none has to become a `LinkedHashMap` under root `CLAUDE.md` (it lets a hash collection answer membership).
- **Bullet 3, delete the paid unlock (c824cf2b): done.**
  - The `TODO.md` entry was its specification and is deleted in the same commit.
  - No built-in tree reached the unlock: every content tree used `gated(x, 0)`.
- **Last step, one factory call per tree (0c6adb41): done.**
  - New `UpgradeTree.of(List<UpgradeTier> tiers, List<UpgradeNode> nodes, List<UpgradeCluster> clusters)` and `UpgradeTree.forked(tiers, nodes, UpgradeCluster sides, clusters)`. The appending `with(UpgradeNode...)` is deleted.
  - All seven `*Upgrades` classes are now one call each: `forked` for Splash, `UpgradeTier.standard()` for Pulse.
  - I proved the trees unchanged with a scratch dump (outside the repo) of every tree's node ids, tiers, prices, requirements, effects, clusters, fork, tiers and tier nodes. Before and after are byte-identical.
  - `withCluster`, `withFork` and `withTiers` stay: about 60 test call sites build small trees with them.

**3. Debts**
- `checkstyle-debts.xml`: deleted `<suppress id="fileLength" files="[\\/]td[\\/]tower[\\/]upgrade[\\/]UpgradeTree\.java$"/>` (in d736d5b2). The file was already at 594 lines after c824cf2b; no split was needed.
- `checkstyle-imports.xml`: nothing deleted.
- `TODO.md`:
  - Deleted "A tier's paid unlock is still in the upgrade tree".
  - In "Upgrade-tree node numbers are unbalanced placeholders", "The tiers' XP and unlock price ... are" became "The tiers' XP ... is", because that line had become false.
- Lines I could not delete: none in scope. `UpgradeCondition`'s `wideInterface` line stays as instructed.
- `UpgradeTree.java`: 648 lines and 60 methods before; 580 lines and 60 methods after (6 deleted, 6 added).

**4. Classes and members**
- Classes created: none. Classes deleted: none.
- Methods deleted:
  - `UpgradeTree`: `unlockOf`, `isPaidOpen`, `isUnlock`, `unlocksHeld`, the private 4-argument `isOpen`, `with(UpgradeNode...)`.
  - `UpgradeTier`: `isPaid`.
  - `UpgradeOffer`'s `tierNeed` lost its `unlocksBelow` parameter.
  - `UpgradeNodeState.tierReached`.
  - `TowerUpgrades.tiersEarnedWith(UpgradeState)` became `tiersEarned()`.
- Fields and components deleted:
  - `UpgradeTier.unlockPrice`: the record is now `(xp, bonus, perks, bringsMechanics)` and `gated(int xp)` takes one argument.
  - `UpgradeOffer.unlock`.
  - `TowerGrowth.published`, together with its constructor parameter.
  - `TierTrees.PAID_TIERS` and `TierTrees.TIER_ONE`.
- Signatures narrowed: `UpgradeTree.tiersEarned(int xp)` and `earnedTierNodes(int xp)` no longer take the owned nodes, which they no longer read.

**5. Tests (ADR 0025)**
- Deleted, because each tested the unlock itself:
  - `ComposedTowerTest.aPaidTiersNodeIsBoughtOnlyAfterItsUnlockAndAPathPaysForBoth`
  - `ComposedTowerTest.aPaidTiersBonusWaitsForItsUnlockAsWellAsItsXp`
  - `UpgradePathTest.aLoneNodeInAPaidTierComesAfterTheTiersUnlock`
  - `UpgradePathTest.aNodeInAFreeTierNeedsOnlyThePaidUnlocksBelowIt`
  - `UpgradeTreeTest.aPaidTierOffersItsUnlockOnceItsXpIsMet…`
  - `UpgradeTreeTest.aTierAboveAClosedTierStaysClosedWhateverTheXp` (only an unpaid unlock could close tier I at full XP)
  - `UpgradeTreeTest.aPathToAHigherTierBuysThePaidUnlocksFirst`
  - `UpgradeTreeStateTest.downgradingATiersUnlockTakesEveryNodeOfThatTierAndAbove`
  - `UpgradeNodeStateTest.aTiersUnlockIsBuyableOnceItsXpIsMet`
  - `UpgradeSheetTextTest.aTierWhoseXpIsMetButUnlockIsNotSaysToUnlockIt`
  - `UpgradeTreeCatalogueTest.everyTowersTiersOpenOnXpAlone` (a tier can no longer be paid)
- Moved to the standard tiers with their assertions kept. The unlock node drops out of their inputs and expected lists:
  - `PathPlannerTest`: five tests. `theFirstStepShortOfXpBlocksThePath` now expects the block at `A2`, the first step short of XP.
  - `UpgradeTreeTest`: `aFreeTierOpensByItself…`. `ignoredGatesWaiveTheXpButNotTheUnlock` became `ignoredGatesWaiveTheXp`, asserting A2 and MID are offered at 0 XP.
  - `UpgradeTreeStateTest`: the switch test.
  - `UpgradeLinesTest`: three tests, one renamed.
  - `UpgradeOwnershipTest`: tree on standard tiers; owned-node expectations without "Tier I".
  - `UpgradeNodeStateTest`: one test renamed, two lose `buyPath(TIER_ONE)`.
  - `UpgradeSheetTextTest`:
    - The path hover now has 2 steps.
    - The free-build test targets A2, so it still says "all 2".
    - The blocked path is named at A2.
- Call sites only: `TowerAbilitiesTest` and `TowerSheetTextTest` (`UpgradeTree.none().with(x)` became `UpgradeTree.of(x)`). `DevControlsTest`, `ComposedTowerTest`, `UpgradeTreeTest`: `gated(x, 0)` became `gated(x)`.
- Added: none. I did not touch any of package 20's files.

**6. Edits outside `td.tower.upgrade`, and hand-offs**
- `td.tower`:
  - `TowerUpgrades.own` now adds the mechanics of every bought node.
  - `ShotArming` calls `tiersEarned()`.
  - `TowerGrowth` loses `published` and its class comment is reworded. `TowerAssembly`'s constructor call follows.
  - `UpgradeBuyer` Javadoc.
  - `CLAUDE.md`: the "Upgrade tree" lines about the unlock price and the paid tier, and "Adding a tower" step 5 for the new factory.
  - The seven `*Upgrades` content classes.
- `td.balance.BenchBuilds.candidates`: the loop adding tier unlocks is gone. `TowerBench`'s input lost the unlock ids in each candidate build. They were always empty for the built-in trees, so the bench input is unchanged in practice. This is the `balance.md` hand-off ("`TowerBench` loses the paid unlock"): it is carried out here and can be ticked there.
- `td.ui`:
  - `UpgradeOffer` loses `unlock` and the "Tier N · unlock $X" gate text.
  - `UpgradeSheetText` loses the "Opens Tier N: every upgrade in it then costs only credits." sentence.
  - `UpgradeNodeState` is now a plain `isOpen` check.
  - `UpgradeTreeLayout.nodeOf` no longer filters unlocks.
  - Comments in `TowerSpriteFrameBuilder` and `render/TowerSpriteDraw`.
  - None of this was reachable by a player.
- `.claude/skills/tower-retune/DpsProbe.java`: the `unlockOf` line is removed.
- Save: no save line holds an unlock. A save stores owned node ids (`TowerSave.nodes`), and an unlock `tier.N` could only be owned on a paid tier, which no built-in tree had. `GameSaveText.FORMAT` is unchanged.
- Not edited: ADR 0028, which mentions "a paid unlock bought on the EDT", because ADRs are records.
- Possible follow-up for the docs owner: `docs/quality/tower.md` itself is not updated with a "Phase 7 as carried out" note.

**7. Surprises and decisions**
- The five hash collections in `UpgradeTree`: `HashMap` `byMember`, `closures` and `members` (all behind `Map.copyOf`), and `HashSet` `acyclic` and `closure`. All are get, contains or membership only; I left them.
  - `byId` is a `Map.copyOf` of a `LinkedHashMap` and is only read by `get`.
  - The condition sets (`requiredNodes`/`mentionedNodes`, a `HashSet` in `AndCondition`/`OrCondition`) are iterated only sorted (path, planner) or where order changes nothing but an error message.
  - `MechanicCatalogue`'s `HashMap.forEach` only copies into another map.
- With no unlock, `tiersEarned` no longer depends on owned nodes, so I dropped the parameter. `TowerGrowth`'s `published` then had no reader and went too; that is the ripple through `ShotArming`, `TowerUpgrades` and `TowerAssembly`.
- The "Allocation-free: offered()…" comment moved onto the public `isOpen`. `isOffered` now allocates an `Optional` per cluster lookup. `offered` is kept per owned state in `TowerUpgrades`, and I did not run the harness as instructed, so it is worth a look when the orchestrator runs it.
- Running `TowerBench` failed at first because no `enemy-power` sheet was stored. I ran `td.balance.EnemyPowerReport` first, then `TowerBench`. Both completed with exit 0, and `git status` was clean afterwards.

**8. Last `mvn verify`**
After `rm -rf target/test-classes`, `mvn -q verify` is green: Spotless, Checkstyle and all tests, with no timeouts. `mvn -q package -DskipTests` passes, and `javac` of every `.claude/skills/run-jtd` and `tower-retune` source against `target/classes` gives no errors.