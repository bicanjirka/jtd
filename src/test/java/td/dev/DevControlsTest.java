package td.dev;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import td.GameEngine;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyMob;
import td.enemy.EnemyObservation;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.CapturedLog;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.FakeTower;
import td.fixtures.LevelFixtures;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.term.Term;
import td.tower.Tower;
import td.tower.TowerBuffState;
import td.tower.TowerFactory;
import td.tower.TowerModifiers;
import td.tower.TowerTerm;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTier;
import td.tower.upgrade.UpgradeTree;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DevControlsTest {

    private final GameEngine engine = FakeGameHost.newBoundEngine();
    private final GameWorld world = this.engine.getGameWorld();
    private final DevControls dev = new DevControls(this.world, this.engine::cellHighlight, this.engine::roundsBefore);

    DevControlsTest() {
        this.world.playtestHooks().add(this.dev::doTick);
    }

    @Test
    void creditsAndLivesAreSetToExactlyWhatWasTyped() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        this.dev.setCredits(4321);
        this.dev.setLives(42);

        assertThat(this.world.economy().getCredits()).isEqualTo(4321);
        assertThat(this.world.economy().getLives()).isEqualTo(42);
    }

    @Test
    void withInfiniteLivesALeakOnTheLastLifeComesBackAndTheLevelGoesOn() {
        this.engine.loadLevel(LevelFixtures.biggerLevelWith(
                List.of(RoundDefinition.of("walker"), RoundDefinition.of("walker")), 100)
                .withStartingLives(1));
        this.dev.setInfiniteLives(true);
        this.engine.nextWave();

        tickUntilClear();

        assertThat(this.engine.outcome()).isEqualTo(LevelOutcome.PLAYING);
        assertThat(this.world.economy().getLives()).isEqualTo(1);
    }

    @Test
    void aLeakUnderInfiniteLivesStillCostsItsScore() {
        this.engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("walker")), 100));
        this.dev.setInfiniteLives(true);
        this.engine.nextWave();

        tickUntilClear();

        assertThat(this.world.economy().getScore()).isNegative();
    }

    @Test
    void infiniteLivesCarriesNoCountIntoTheNextLevel() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setLives(20);
        this.dev.setInfiniteLives(true);

        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100).withStartingLives(3));

        assertThat(this.world.economy().getLives()).isEqualTo(3);
    }

    @Test
    void freeBuildBuildsWithNoCashAndWhatTheGamePaysMeanwhileIsStillThereOnceItIsOff() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setCredits(0);
        this.dev.setFreeBuild(true);

        Tower tower = this.placeSniper(1, 1);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        int bounty = this.world.enemies().getEnemies()[0].getBounty();
        this.dev.killAll();
        this.dev.runPending();
        this.dev.setFreeBuild(false);

        assertThat(tower).isNotNull();
        assertThat(this.world.economy().getCredits()).isEqualTo(bounty);
    }

    @Test
    void creditsTypedDuringFreeBuildStayAsTyped() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setFreeBuild(true);

        this.dev.setCredits(4321);

        assertThat(this.world.economy().getCredits()).isEqualTo(4321);
    }

    @Test
    void duringFreeBuildSellingATowerPaysNothing() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        int credits = this.world.economy().getCredits();
        this.dev.setFreeBuild(true);

        int shown = tower.getSellPrice();
        this.world.towers().sell(tower);

        assertThat(shown).isZero();
        assertThat(this.world.economy().getCredits()).isEqualTo(credits);
    }

    @Test
    void duringFreeBuildADowngradePaysNothing() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 1000));
        UpgradeNode node = UpgradeNode.of("plain", "Plain", 40);
        Tower tower = FakeTower.offering(this.world, 1, 1, UpgradeTree.of(node));
        tower.buyUpgrade(node);
        int credits = this.world.economy().getCredits();
        this.dev.setFreeBuild(true);

        boolean downgraded = tower.downgrade(node);

        assertThat(downgraded).isTrue();
        assertThat(this.world.economy().getCredits()).isEqualTo(credits);
    }

    @Test
    void aTowerBuiltDuringFreeBuildSellsAtItsPriceOnceItIsOff() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setFreeBuild(true);
        Tower tower = this.placeSniper(1, 1);

        this.dev.setFreeBuild(false);

        assertThat(tower.getSellPrice()).isPositive();
    }

    @Test
    void aSpawnedScriptJoinsTheBoardOnlyWhenTheGameLoopRunsIt() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        String message = this.dev.spawnWave("3 walker", Rank.GRUNT, 0);
        int beforeRun = this.world.enemies().getEnemies().length;
        this.dev.runPending();

        assertThat(message).isEqualTo("Spawning 3 on path 1");
        assertThat(beforeRun).isZero();
        assertThat(this.world.enemies().aliveCount()).isEqualTo(3);
    }

    @Test
    void aScriptThatDoesNotParseSpawnsNothingAndSaysWhy() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        String message = this.dev.spawnWave("3 nosuchenemy", Rank.GRUNT, 0);
        this.dev.runPending();

        assertThat(message).contains("nosuchenemy");
        assertThat(this.world.enemies().getEnemies()).isEmpty();
    }

    @Test
    void checkingAScriptPreviewsItsWaveOnTheChosenPathAndSpawnsNothing() {
        this.engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of()));

        DevControls.WaveScriptCheck check = this.dev.checkWaveScript("2 elite walker", Rank.GRUNT, 1);
        this.dev.runPending();

        assertThat(check.wave()).get().satisfies(wave -> {
            assertThat(wave.enemyCount()).isEqualTo(2);
            assertThat(wave.getPathIndex()).isEqualTo(1);
            assertThat(wave.enemySet()).allSatisfy(enemy -> assertThat(wave.rankFor(enemy)).isEqualTo(Rank.ELITE));
        });
        assertThat(this.world.enemies().getEnemies()).isEmpty();
    }

    @Test
    void aSpawnedScriptWalksItsLaneAtTheLanesPace() {
        this.engine.loadLevel(LevelDefinition.of("Slow lane", 5, 5,
                        List.of(PathDefinition.of(LevelFixtures.STRAIGHT_PATH).withSpeed(0.5f)), List.of())
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("strider").withBaseSpeed(1f))));

        this.dev.spawnWave("strider", Rank.GRUNT, 0);
        this.dev.runPending();

        assertThat(this.world.enemies().getEnemies()[0].<Float>accept(DefinedEnemyMob::getSpeed)).isEqualTo(0.5f);
    }

    @Test
    void checkingAScriptThatDoesNotParseGivesTheProblemAndNoWave() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        DevControls.WaveScriptCheck check = this.dev.checkWaveScript("3 nosuchenemy", Rank.GRUNT, 0);

        assertThat(check.wave()).isEmpty();
        assertThat(check.problem()).contains("nosuchenemy");
    }

    @Test
    void killAllPaysEachEnemysBountyAndXpLikeARealKill() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        int bounty = this.world.enemies().getEnemies()[0].getBounty();
        int creditsBefore = this.world.economy().getCredits();

        this.dev.killAll();
        this.dev.runPending();

        assertThat(this.world.enemies().aliveCount()).isZero();
        assertThat(this.world.economy().getCredits()).isEqualTo(creditsBefore + bounty);
        assertThat(tower.experience().xp()).isEqualTo(bounty);
    }

    @Test
    void clearAllRemovesEveryEnemyAndPaysNothing() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("4 walker", Rank.GRUNT, 0);
        this.dev.runPending();
        int creditsBefore = this.world.economy().getCredits();

        this.dev.clearAll();
        this.dev.runPending();

        assertThat(this.world.enemies().getEnemies()).isEmpty();
        assertThat(this.world.economy().getCredits()).isEqualTo(creditsBefore);
    }

    @Test
    void xpGoesToTheSelectedTowerAndNeedsOne() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        String withoutSelection = this.dev.grantXpToSelected(100);
        this.select(tower);
        this.dev.runPending();

        String withSelection = this.dev.grantXpToSelected(100);
        this.dev.runPending();

        assertThat(withoutSelection).isEqualTo("Select a tower first");
        assertThat(withSelection).isEqualTo("+100 XP to " + tower.displayName());
        assertThat(tower.experience().xp()).isEqualTo(100);
    }

    @Test
    void ignoringGatesLetsATowerBuyANodeBeforeItHasTheXp() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 1000));
        UpgradeNode needsXp = UpgradeNode.of("gated", "Gated", 10).inTier(1);
        Tower tower = FakeTower.offering(this.world, 1, 1, UpgradeTree.of(needsXp)
                .withTiers(List.of(UpgradeTier.open(), UpgradeTier.gated(50))));
        boolean gated = tower.buyUpgrade(needsXp);

        this.dev.setUpgradeGatesIgnored(true);
        boolean ignored = tower.buyUpgrade(needsXp);

        assertThat(gated).isFalse();
        assertThat(ignored).isTrue();
    }

    @Test
    void ignoringGatesGrantsWhatTheTiersGiveAndTurnedOffLeavesOnlyWhatTheXpOpensAndWhatWasBought() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 1000));
        UpgradeNode paid = UpgradeNode.of("gated", "Gated", 10).inTier(2);
        UpgradeTree tree = UpgradeTree.of(paid).withTiers(List.of(UpgradeTier.open(),
                UpgradeTier.gated(50).withBonus(TowerModifiers.range(1f)),
                UpgradeTier.gated(100).withBonus(TowerModifiers.range(2f))));
        Tower tower = FakeTower.offering(this.world, 1, 1, tree);
        this.world.towers().add(tower);
        float bare = tower.getRangeReal();

        this.dev.setUpgradeGatesIgnored(true);
        this.dev.runPending();
        float granted = tower.getRangeReal();
        tower.buyUpgrade(paid);
        tower.earnXp(60);
        this.dev.setUpgradeGatesIgnored(false);
        this.dev.runPending();

        int cell = this.world.getBoard().scale();
        assertThat(granted).isEqualTo(bare + 3 * cell);
        assertThat(tower.getRangeReal()).isEqualTo(bare + cell);
        assertThat(tower.experience().xp()).isEqualTo(60);
        assertThat(tower.upgrades().owned()).containsExactly(paid);
    }

    @Test
    void everyCheatIsNamedWhileItIsOnAndEndingThemPutsEveryRuleBack() {
        List<String> atStart = this.dev.cheatsOn();
        this.dev.setFreeBuild(true);
        this.dev.setInfiniteLives(true);
        this.dev.setUpgradeGatesIgnored(true);
        this.dev.setSpellsCastThemselves(true);
        this.dev.setSpellsWithoutCooldown(true);
        this.dev.setEnemyHealthPercent(50);
        this.dev.earlierRoundsXp().setOn(true);
        this.dev.setRefundsInFull(true);
        this.dev.runPending();
        List<String> all = this.dev.cheatsOn();

        this.dev.endCheats();
        this.dev.runPending();

        assertThat(atStart).isEmpty();
        assertThat(all).hasSize(7);
        assertThat(this.dev.cheatsOn()).isEmpty();
        assertThat(this.world.playtestRules().tiersGranted()).isFalse();
        assertThat(this.world.economy().refundsInFull()).isFalse();
    }

    @Test
    void enemyHealthPercentScalesOnlyTheEnemiesSpawnedAfterItAndRefusesZero() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        int authored = this.world.enemies().getEnemies()[0].getHealth();

        String refused = this.dev.setEnemyHealthPercent(0);
        String set = this.dev.setEnemyHealthPercent(250);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();

        assertThat(refused).isEqualTo("Enemy health must be above 0%");
        assertThat(set).isEqualTo("New enemies get 250% health");
        assertThat(this.world.enemies().getEnemies()).extracting(EnemyMob::getHealth)
                .containsExactly(authored, DamageUnits.ofPoints(Math.round(EnemyCatalog.builtIn().get("walker").baseHealth() * 2.5f)));
    }

    @Test
    void anEffectGoesOnTheSelectedEnemyOnlyAndNeedsOne() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("2 walker", Rank.GRUNT, 0);
        this.dev.runPending();
        String withoutSelection = this.dev.applyEffectToEnemy(EffectKind.FREEZE, List.of(5f));
        this.selectFirstEnemy();

        String withSelection = this.dev.applyEffectToEnemy(EffectKind.FREEZE, List.of(5f));
        this.dev.runPending();

        assertThat(withoutSelection).isEqualTo("Select an enemy first");
        assertThat(withSelection).isEqualTo("Applying " + EffectKind.FREEZE.title());
        assertThat(this.dev.report().text()).isEqualTo("Applied " + EffectKind.FREEZE.title());
        assertThat(this.frozenEnemies()).isEqualTo(1);
    }


    @Test
    void anEffectThatDoesNotTakeHoldIsReportedOnceTheGameLoopRunsIt() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.spawnAndSelectOne();
        this.dev.applyEffectToEnemy(EffectKind.BACKLASH, List.of(5f, 400f));
        this.dev.runPending();
        long before = this.dev.report().serial();

        this.dev.applyEffectToEnemy(EffectKind.SHIELD, List.of(5f, 50f));
        this.dev.runPending();

        assertThat(this.dev.report().serial()).isGreaterThan(before);
        assertThat(this.dev.report().text()).startsWith(EffectKind.SHIELD.title() + " didn't take hold");
    }

    @Test
    void aDamageEffectFromThePanelHurtsTheEnemy() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        EnemyMob mob = this.spawnAndSelectOne();
        int full = mob.getHealth();

        this.dev.applyEffectToEnemy(EffectKind.POISON, List.of(100f));
        this.dev.runPending();
        for (int t = 1; t <= 20; t++) {
            this.engine.doTick(t);
        }

        assertThat(mob.getHealth()).isLessThan(full);
    }

    @Test
    void aDoomFromThePanelPaysAShareOfWhatTheEnemyTookUnderItWhenItEnds() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        EnemyMob doomed = this.spawnAndSelectOne();
        this.dev.applyEffectToEnemy(EffectKind.DOOM, List.of(0.5f));
        this.dev.runPending();
        EnemyMob plain = this.spawnAnotherLive();
        doomed.doDamage(Damage.magic(doomed.getHealth() / 4));
        plain.doDamage(Damage.magic(plain.getHealth() / 4));

        for (int t = 1; t <= 20; t++) {
            this.engine.doTick(t);
        }

        assertThat(doomed.hasEffect(EffectKind.DOOM)).isFalse();
        assertThat(doomed.getHealth()).isLessThan(plain.getHealth());
    }

    @Test
    void aValueOutsideItsFieldsRangeIsRefusedByNameAndAppliesNothing() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        EnemyMob mob = this.spawnAndSelectOne();
        DevField stacks = DevEffects.enemyFields(EffectKind.VULNERABLE).get(1);

        String message = this.dev.applyEffectToEnemy(EffectKind.VULNERABLE, List.of(5f, stacks.max() + 1));
        this.dev.runPending();

        assertThat(message).isEqualTo(stacks.problemWith(stacks.max() + 1).orElseThrow());
        assertThat(message).startsWith(stacks.label());
        assertThat(mob.hasEffect(EffectKind.VULNERABLE)).isFalse();
    }

    @Test
    void clearingTheSelectedEnemysEffectsEndsThemAll() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();
        this.dev.applyEffectToEnemy(EffectKind.FREEZE, List.of(5f));
        this.dev.runPending();

        this.dev.clearEnemyEffects();
        this.dev.runPending();

        assertThat(this.frozenEnemies()).isZero();
    }

    @Test
    void killingTheSelectedEnemyPaysItsBounty() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();
        int creditsBefore = this.world.economy().getCredits();

        this.dev.killSelectedEnemy();
        this.dev.runPending();

        assertThat(this.world.enemies().aliveCount()).isZero();
        assertThat(this.world.economy().getCredits()).isGreaterThan(creditsBefore);
    }

    @Test
    void removingTheSelectedEnemyTakesItOffTheBoardAndPaysNothing() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();
        int creditsBefore = this.world.economy().getCredits();

        this.dev.removeSelectedEnemy();
        this.dev.runPending();

        assertThat(this.world.enemies().getEnemies()).isEmpty();
        assertThat(this.world.enemies().aliveCount()).isZero();
        assertThat(this.world.economy().getCredits()).isEqualTo(creditsBefore);
    }

    @Test
    void healingTheSelectedEnemyRestoresItsFullHealth() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        EnemyMob mob = this.world.enemies().getEnemies()[0];
        int full = mob.getHealth();
        mob.doDamage(Damage.physical(full / 2));
        this.selectFirstEnemy();

        this.dev.healSelectedEnemy();
        this.dev.runPending();

        assertThat(mob.getHealth()).isEqualTo(full);
    }

    @Test
    void theSelectionNamesTheTowerBeforeTheEnemyAndNothingWhenNoneIsPicked() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        DevSelection nothing = this.dev.selection();
        this.selectFirstEnemy();
        DevSelection enemy = this.dev.selection();
        this.select(tower);
        this.dev.runPending();

        assertThat(nothing.kind()).isEqualTo(DevSelection.Kind.NONE);
        assertThat(enemy.kind()).isEqualTo(DevSelection.Kind.ENEMY);
        assertThat(this.dev.selection().kind()).isEqualTo(DevSelection.Kind.TOWER);
    }

    @Test
    void aSelectedTowerIsNamedByItsNameAloneAndASelectedEnemyByItsIdThenItsName() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();
        DefinedEnemyMob mob = this.world.enemies().getEnemies()[0].accept(defined -> defined);
        String enemy = this.dev.selection().description();

        this.select(tower);
        this.dev.runPending();

        assertThat(enemy).isEqualTo("#" + mob.id() + " " + mob.definition().displayName());
        assertThat(this.dev.selection().description()).isEqualTo(tower.displayName());
    }

    @Test
    void aJamFromThePanelHoldsOnlyTheSelectedTowerJammedUntilItRunsOut() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower jammed = this.placeSniper(1, 1);
        Tower neighbour = this.placeSniper(2, 1);
        this.select(jammed);
        this.dev.runPending();
        this.dev.grantToSelectedTower(TowerTerm.JAMMED, List.of(0.5f, 30f, 1f));
        this.dev.runPending();

        this.engine.doTick(1);
        boolean whileHeld = jammed.isDisrupted();
        List<Term> shown = jammed.liveReadout().conditions().stream().map(TowerBuffState::term).toList();
        for (int t = 2; t <= 20; t++) {
            this.engine.doTick(t);
        }

        assertThat(whileHeld).isTrue();
        assertThat(shown).contains(TowerTerm.JAMMED);
        assertThat(neighbour.isDisrupted()).isFalse();
        assertThat(jammed.isDisrupted()).isFalse();
    }

    @Test
    void aTowerTermThePanelCannotGrantIsRefusedWithItsReason() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        this.select(tower);
        this.dev.runPending();

        String message = this.dev.grantToSelectedTower(TowerTerm.NEST, List.of());

        assertThat(message).isEqualTo(TowerTerm.NEST.title() + " " + DevEffects.whyUngrantable(TowerTerm.NEST).orElseThrow());
    }

    @Test
    void aBuffGoesOnTheSelectedTowerAndNeedsOne() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        Tower tower = this.placeSniper(1, 1);
        String withoutSelection = this.dev.grantToSelectedTower(TowerTerm.HASTE, List.of(5f, 50f));
        this.select(tower);
        this.dev.runPending();

        String withSelection = this.dev.grantToSelectedTower(TowerTerm.HASTE, List.of(5f, 50f));
        this.dev.runPending();

        assertThat(withoutSelection).isEqualTo("Select a tower first");
        assertThat(withSelection).startsWith("Granted " + TowerTerm.HASTE.title());
        assertThat(tower.liveReadout().conditions()).extracting(TowerBuffState::term).contains(TowerTerm.HASTE);
    }

    private EnemyMob spawnAndSelectOne() {
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();
        return this.world.enemies().getEnemies()[0];
    }

    /** One more enemy, the first of a wave of its own, so it is live at once and takes hits like the first. */
    private EnemyMob spawnAnotherLive() {
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        EnemyMob[] enemies = this.world.enemies().getEnemies();
        return enemies[enemies.length - 1];
    }

    private void selectFirstEnemy() {
        EnemyMob first = this.world.enemies().getEnemies()[0];
        this.world.enemySelection().requestAt((int) first.getX(), (int) first.getY());
        this.world.enemySelection().applyRequest(this.world.enemies());
        this.dev.runPending();
    }

    private long frozenEnemies() {
        return Arrays.stream(this.world.enemies().getEnemies()).filter(mob -> mob.hasEffect(EffectKind.FREEZE)).count();
    }

    private Tower placeSniper(int cellX, int cellY) {
        this.engine.startPlacing(TowerFactory.Type.SNIPER, 0f);
        this.engine.mouseClicked(BoardFixtures.cellCenter(cellX), BoardFixtures.cellCenter(cellY));
        this.engine.unSelectTower();
        return this.engine.cells().at(cellX, cellY).tower().orElseThrow();
    }

    /** Selects {@code tower} the way a click on it does. */
    private void select(Tower tower) {
        this.engine.mouseClicked(tower.getX(), tower.getY());
    }

    private void tickUntilClear() {
        for (int t = 1; t < 2000 && this.world.enemies().aliveCount() > 0; t++) {
            this.engine.doTick(t);
        }
    }

    @Test
    void observeOnTheSelectedEnemyObservesItAndPressedAgainStops() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();

        this.dev.toggleObserveSelected();
        this.dev.runPending();
        boolean observed = this.dev.selection().observed();
        this.dev.toggleObserveSelected();
        this.dev.runPending();

        assertThat(observed).isTrue();
        assertThat(this.dev.selection().observed()).isFalse();
    }

    @Test
    void theSpawnBoxObservesWhatItSpawnsOnlyWhileItsToggleIsOn() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.setObserveSpawns(true);
        this.dev.spawnWave("2 walker", Rank.GRUNT, 0);

        this.dev.runPending();

        assertThat(Arrays.stream(this.world.enemies().getEnemies()).map(mob -> mob.accept(DefinedEnemyMob::isObserved)))
                .containsExactly(false, true, true);
    }

    @Test
    void clearingEveryEnemyEndsTheTraceOfEachObservedOne() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setObserveSpawns(true);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        DefinedEnemyMob mob = this.world.enemies().getEnemies()[0].accept(defined -> defined);

        this.dev.clearAll();
        this.dev.runPending();

        assertThat(mob.isObserved()).isFalse();
    }

    @Test
    void whatThePanelDoesToAnObservedEnemyIsNamedAsThePanelsInItsTrace() {
        this.engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        this.dev.setObserveSpawns(true);
        this.dev.spawnWave("walker", Rank.GRUNT, 0);
        this.dev.runPending();
        this.selectFirstEnemy();

        List<String> lines;
        try (CapturedLog log = new CapturedLog(EnemyObservation.class)) {
            this.dev.killSelectedEnemy();
            this.dev.runPending();
            lines = log.atLevel(Level.INFO).stream().map(ILoggingEvent::getFormattedMessage).toList();
        }

        assertThat(lines).anyMatch(line -> line.contains(" KILLED by=dev:kill "));
    }
}
