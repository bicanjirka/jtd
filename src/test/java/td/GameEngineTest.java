package td;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.board.BoardGround;
import td.board.BoardMood;
import td.board.GroundMotif;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.cell.CellHighlight;
import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageMix;
import td.damage.DamageUnits;
import td.dev.DevControls;
import td.economy.EconomyDelta;
import td.economy.EconomyLedger;
import td.economy.EconomyState;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.AdaptiveResist;
import td.enemy.BodyArchetype;
import td.enemy.BossScore;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.EnemyObservation;
import td.enemy.FellCalledAction;
import td.enemy.IdentifiedTrait;
import td.enemy.LaneBreaks;
import td.enemy.LeakCost;
import td.enemy.MechanicAction;
import td.enemy.NearestWallBreakRule;
import td.enemy.OnDeathTrigger;
import td.enemy.OnceTrigger;
import td.enemy.PeriodicTrigger;
import td.enemy.Phases;
import td.enemy.Rank;
import td.enemy.RankGrowth;
import td.enemy.RankedEnemy;
import td.enemy.SendInPlaceAction;
import td.enemy.SpawnEnemiesAction;
import td.enemy.StandRule;
import td.fixtures.BoardFixtures;
import td.fixtures.CapturedLog;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeGameHost;
import td.fixtures.FakeSpellCaster;
import td.fixtures.FakeTower;
import td.fixtures.LevelFixtures;
import td.fixtures.MagazineFixtures;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.level.ActDefinition;
import td.level.LaneOpening;
import td.level.LevelDefinition;
import td.level.LevelOutcome;
import td.path.Breach;
import td.path.Lane;
import td.path.Path;
import td.path.PathBuilder;
import td.path.PathCoverage;
import td.path.Point;
import td.path.Vec2;
import td.path.smoothing.CornerSmoothing;
import td.projectile.CannonballProjectile;
import td.result.BestTower;
import td.result.BossRow;
import td.result.LevelResult;
import td.result.TypeTotals;
import td.save.BreachSave;
import td.save.GameSave;
import td.save.GameSaveText;
import td.save.TowerSave;
import td.spell.AimInput;
import td.spell.BreachSpell;
import td.spell.CastRequest;
import td.spell.LevelSpell;
import td.spell.LevelSpellSet;
import td.spell.MoraleSpell;
import td.spell.SpellSource;
import td.stat.DisruptionAura;
import td.stat.TowerFreeze;
import td.stat.TowerFreezes;
import td.tower.Tower;
import td.tower.TowerBuffState;
import td.tower.TowerFactory;
import td.tower.TowerInspection;
import td.tower.TowerModifiers;
import td.tower.TowerStatLine;
import td.tower.TowerStatRow;
import td.tower.TowerStatus;
import td.tower.TowerTally;
import td.tower.TowerTerm;
import td.tower.TowerTotals;
import td.tower.beacon.LanternMechanic;
import td.tower.burst.BurstTower;
import td.tower.mortar.Magazine;
import td.tower.mortar.MortarTower;
import td.tower.mortar.ShellKind;
import td.tower.obelisk.ObeliskTower;
import td.tower.sniper.SniperTower;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.util.GameStartupException;
import td.util.RandomSource;
import td.wave.PathDefinition;
import td.wave.RoundDefinition;
import td.wave.RoundPay;
import td.wave.RoundSummary;
import td.wave.ShortcutDefinition;
import td.wave.SpawnShape;
import td.wave.WaveProgress;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.zone.Zone;
import td.zone.ZoneKind;
import td.zone.ZoneOwner;
import td.zone.ZonePulse;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static td.tower.upgrade.MechanicCatalogue.entry;

class GameEngineTest {

    private static final AttackOrigin PICKED = AttackOrigin.fresh();
    // Weak enough for a guaranteed one-shot kill, independent of built-in content.
    private static final EnemyDefinition WEAKLING = EnemyDefinition.of("weakling", "Weakling", 1, 7, 1.28f,
            BodyArchetype.CIRCLE);

    /** Returns the tick the level ended on, or the budget if it never did. */
    private static int tickUntilOver(GameEngine engine, int budget) {
        int t = 1;
        for (; t < budget && !engine.outcome().isOver(); t++) {
            engine.doTick(t);
        }
        return t;
    }

    private static EnemyMob spawnOnly(GameEngine engine, EnemyDefinition definition) {
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of(definition.id())), 100)
                .withCustomEnemies(List.of(definition)));
        engine.nextWave();
        return engine.getGameWorld().enemies().getEnemies()[0];
    }

    private static int critsIn(EnemyMob enemy, int hits) {
        AttackProfile twentyPercent = AttackProfile.critChance(0.2f);
        int crits = 0;
        for (int i = 0; i < hits; i++) {
            if (enemy.doDamage(Damage.physical(1), twentyPercent).critical()) {
                crits++;
            }
        }
        return crits;
    }

    @Test
    void aCritImmuneEnemyThatLosesResilienceAndAgilityIsCritAtTheChanceTheyLeave() {
        EnemyDefinition immune = EnemyDefinition.of("immune", "Immune", 1_000_000, 1, 0f, BodyArchetype.CIRCLE)
                .withResilience(100f);
        EnemyMob plain = spawnOnly(FakeGameHost.newBoundEngine(RandomSource.seeded(1)), immune);
        EnemyMob exposed = spawnOnly(FakeGameHost.newBoundEngine(RandomSource.seeded(1)),
                immune.withResilience(50f).withAgility(-50f));

        int plainCrits = critsIn(plain, 2000);
        int exposedCrits = critsIn(exposed, 2000);

        assertThat(plainCrits).isZero();
        // 20% over half resilience, grown half again by the agility it lost: 300 of 2000.
        assertThat(exposedCrits).isBetween(220, 380);
    }

    private static int totalBurnDamage(EnemyMob enemy) {
        List<Damage> received = new ArrayList<>();
        enemy.applyEffect(Effect.burn(Damage.magic(100), received::add));
        for (int t = 1; enemy.activeEffectKinds().contains(EffectKind.BURN); t++) {
            enemy.doTick(t);
        }
        return received.stream().mapToInt(Damage::amount).sum();
    }

    @Test
    void aDisruptingEnemyShrinksANearbyTowersRangeOnlyWhileItLives() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition jammer = EnemyDefinition.of("jam", "Jam", 100, 1, 0f, BodyArchetype.SQUARE)
                .withDisruption(new DisruptionAura(31.25f, 0.3f, 0.2f));
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("jam")), 1000)
                .withCustomEnemies(List.of(jammer)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        // without Steady Aim, whose stacks lengthen its range
        Tower tower = TowerFixtures.buffed(engine.getGameWorld().towers().all().getFirst(), engine.getGameWorld(),
                TowerModifiers.aimStacks(-100));
        float fullRange = tower.getRangeReal();
        engine.nextWave();

        engine.doTick(1);
        boolean disruptedWhileAlive = tower.isDisrupted();
        float disruptedRange = tower.getRangeReal();
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(1_000_000));
        engine.doTick(2);

        assertThat(disruptedWhileAlive).isTrue();
        assertThat(disruptedRange).isCloseTo(fullRange * (SniperTower.RANGE - 0.2f) / SniperTower.RANGE, within(0.01f));
        assertThat(tower.isDisrupted()).isFalse();
        assertThat(tower.getRangeReal()).isEqualTo(fullRange);
    }


    /** A still enemy with plenty of agility in an engine whose every roll succeeds, beside a tower of {@code type}. */
    private static GameEngine engineWithANimbleDummyBeside(TowerFactory.Type type) {
        GameEngine engine = FakeGameHost.newBoundEngine(() -> 0.0);
        EnemyDefinition nimble = EnemyDefinition.of("nimble", "Nimble", 1_000_000, 1, 0f, BodyArchetype.CIRCLE)
                .withAgility(50f);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("nimble")), 100_000)
                .withCustomEnemies(List.of(nimble)));
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        engine.startPlacing(type, 0f);
        engine.mouseClicked(BoardFixtures.cellCenter(1), BoardFixtures.cellCenter(1));
        return engine;
    }

    @Test
    void aSniperDealsNothingToAnEnemyThatDodgesEveryShot() {
        GameEngine engine = engineWithANimbleDummyBeside(TowerFactory.Type.SNIPER);
        Tower sniper = towerOfType(engine, TowerFactory.Type.SNIPER);
        engine.nextWave();

        for (int t = 1; t <= 300; t++) {
            engine.doTick(t);
        }

        EnemyMob enemy = engine.getGameWorld().enemies().getEnemies()[0];
        assertThat(sniper.getDamageDealt()).isZero();
        assertThat(enemy.getHealthFraction()).isEqualTo(1f);
    }

    @Test
    void aSingleTargetTowerShootsATauntingEnemyOverThePlainOneItWouldPick() {
        GameEngine engine = FakeGameHost.newBoundEngine(() -> 0.0);
        EnemyDefinition dummy = EnemyDefinition.of("dummy", "Dummy", 1_000_000, 1, 1.28f, BodyArchetype.CIRCLE);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("dummy taunting dummy")), 100_000)
                .withCustomEnemies(List.of(dummy)));
        engine.nextWave();
        int t = 1;
        for (; Arrays.stream(engine.getGameWorld().enemies().getEnemies()).filter(EnemyMob::validTarget).count() < 2; t++) {
            engine.doTick(t);
        }
        engine.startPlacing(TowerFactory.Type.AERIE, 0f);
        engine.mouseClicked(BoardFixtures.cellCenter(1), BoardFixtures.cellCenter(1));

        for (int end = t + 300; t <= end; t++) {
            engine.doTick(t);
        }

        EnemyMob[] enemies = engine.getGameWorld().enemies().getEnemies();
        EnemyMob plain = enemies[0].taunts() ? enemies[1] : enemies[0];
        EnemyMob taunter = enemies[0].taunts() ? enemies[0] : enemies[1];
        assertThat(taunter.getHealthFraction()).isLessThan(1f);
        assertThat(plain.getHealthFraction()).isEqualTo(1f);
    }

    private static Tower towerOfType(GameEngine engine, TowerFactory.Type type) {
        return engine.getGameWorld().towers().all().stream()
                .filter(tower -> tower.getType() == type).findFirst().orElseThrow();
    }

    @Test
    void aDisruptingEnemyLengthensANearbyTowersCooldownOnlyWhileItLives() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition jammer = EnemyDefinition.of("jam", "Jam", 100, 1, 0f, BodyArchetype.SQUARE)
                .withDisruption(new DisruptionAura(31.25f, 0.3f, 0.2f));
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("jam")), 1000)
                .withCustomEnemies(List.of(jammer)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        // without Steady Aim, whose stacks speed each shot beyond the rate
        Tower tower = TowerFixtures.buffed(engine.getGameWorld().towers().all().getFirst(), engine.getGameWorld(),
                TowerModifiers.aimStacks(-100));
        engine.nextWave();

        engine.doTick(1);
        TowerStatLine jammedRate = fireRate(tower);
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(1_000_000));
        engine.doTick(2);

        // An attack-speed penalty subtracts from the rate, so 30% leaves 70% of the shots.
        assertThat(jammedRate.current() / jammedRate.base()).isCloseTo(0.7f, within(0.02f));
        assertThat(fireRate(tower).current()).isEqualTo(fireRate(tower).base());
    }

    @Test
    void aCastAskedForBetweenWavesIsDroppedAndOneAskedForInAWaveLandsOnItsNextTick() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("slow"), RoundDefinition.of("slow")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("slow").withBaseSpeed(0.1f))));
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(false);
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        engine.getGameWorld().towers().add(FakeTower.casting(engine.getGameWorld(), 2, 2, caster));
        CastRequest cast = new CastRequest(new SpellSource.OfTower(TowerFactory.Type.SNIPER), 0,
                new AimInput.AtPoint(new Vec2(BoardFixtures.cellCenter(4), BoardFixtures.cellCenter(4))));
        engine.getGameWorld().spells().publishBar(CellHighlight.none());

        engine.getGameWorld().spells().request(cast);
        engine.doTick(1);
        engine.nextWave();
        engine.doTick(2);
        boolean castBetweenWaves = !caster.casts().isEmpty();
        engine.getGameWorld().spells().request(cast);
        engine.doTick(3);

        assertThat(castBetweenWaves).isFalse();
        assertThat(caster.casts()).hasSize(1);
    }

    @Test
    void aCastAskedForOnceTheLevelIsDecidedIsRefusedThoughAnEnemyStillWalks() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("leaker")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("leaker"))).withStartingLives(1));
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(false);
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0);
        engine.getGameWorld().towers().add(FakeTower.casting(engine.getGameWorld(), 2, 2, caster));
        CastRequest cast = new CastRequest(new SpellSource.OfTower(TowerFactory.Type.SNIPER), 0,
                new AimInput.AtPoint(new Vec2(BoardFixtures.cellCenter(4), BoardFixtures.cellCenter(4))));
        engine.nextWave();
        int decided = tickUntilOver(engine, 2000);
        EnemyFixtures.plainMob(engine.getGameWorld(), 100, 0);
        engine.getGameWorld().spells().publishBar(CellHighlight.none());

        engine.getGameWorld().spells().request(cast);
        engine.doTick(decided + 1);
        engine.getGameWorld().spells().publishBar(CellHighlight.none());

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(caster.casts()).isEmpty();
        assertThat(engine.getGameWorld().spells().bar().slots().getFirst().refusals()).isEqualTo(1);
    }

    @Test
    void theStockOfMoraleIsSavedWithTheRoundAndARestartPutsBackACastSpentInIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("slow"), RoundDefinition.of("slow")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("slow").withBaseSpeed(0.1f)))
                .withSpells(LevelSpellSet.basic(LevelSpell.MORALE)));
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(false);
        engine.nextWave();
        engine.doTick(1);
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(1_000_000));
        engine.doTick(2);
        int afterARound = engine.getGameWorld().spells().stock();
        GameSave beforeSending = engine.save().orElseThrow();
        engine.nextWave();
        engine.doTick(3000);
        EnemyMob walking = engine.getGameWorld().enemies().getEnemies()[0];
        engine.getGameWorld().spells().request(new CastRequest(new SpellSource.OfLevel(LevelSpell.MORALE), 0,
                new AimInput.AtPoint(new Vec2(walking.getX(), walking.getY()))));
        engine.doTick(3001);
        int afterACast = engine.getGameWorld().spells().stock();

        engine.restartWave();

        assertThat(afterARound).isEqualTo(Math.min(MoraleSpell.MOST_STOCK, MoraleSpell.STOCK_AT_START + 1));
        assertThat(beforeSending.spells().stock()).isEqualTo(afterARound);
        assertThat(afterACast).isEqualTo(afterARound - 1);
        assertThat(engine.getGameWorld().spells().stock()).isEqualTo(afterARound);
    }

    @Test
    void aRoundIsNotWonWhileAnEnemyTheBreachTookIsAwayAndARestartGivesItsCastBack() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("slow"), RoundDefinition.of("slow")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("slow").withBaseSpeed(0.1f)))
                .withSpells(LevelSpellSet.none().withAdvanced(LevelSpell.BREACH, 0)));
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(false);
        engine.nextWave();
        engine.doTick(1);
        EnemyMob taken = engine.getGameWorld().enemies().getEnemies()[0];
        CastRequest under = new CastRequest(new SpellSource.OfLevel(LevelSpell.BREACH), 0,
                new AimInput.AtPoint(new Vec2(taken.getX(), taken.getY())));
        engine.getGameWorld().spells().request(under);
        engine.doTick(2);
        boolean away = !taken.validTarget();
        for (int t = 3; t < 3 + BreachSpell.AWAY_TICKS; t++) {
            engine.doTick(t);
        }
        boolean wonWhileAway = engine.isWaveReady();
        taken.doDamage(Damage.physical(1_000_000));
        engine.doTick(3 + BreachSpell.AWAY_TICKS);
        boolean wonOnceDead = engine.isWaveReady();

        engine.restartWave();
        engine.nextWave();
        engine.doTick(1);
        EnemyMob again = engine.getGameWorld().enemies().getEnemies()[0];
        engine.getGameWorld().spells().request(new CastRequest(new SpellSource.OfLevel(LevelSpell.BREACH), 0,
                new AimInput.AtPoint(new Vec2(again.getX(), again.getY()))));
        engine.doTick(2);

        assertThat(away).isTrue();
        assertThat(wonWhileAway).isFalse();
        assertThat(wonOnceDead).isTrue();
        assertThat(again.validTarget()).as("cast again after the restart").isFalse();
    }

    @Test
    void aJammedBeaconStopsLightingATowerItNoLongerReachesInTheSameTick() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition jammer = EnemyDefinition.of("jam", "Jam", 100, 1, 0f, BodyArchetype.SQUARE)
                .withDisruption(new DisruptionAura(31.25f, 0.3f, 1f));
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("jam")), 1000)
                .withCustomEnemies(List.of(jammer)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(7), BoardFixtures.cellCenter(5));
        UpgradeNode lantern = UpgradeNode.of("test.lantern", "Lantern", 1);
        engine.getGameWorld().towers().add(TowerFixtures.beaconOwning(engine.getGameWorld(), 5, 5,
                UpgradeTree.of(lantern), MechanicCatalogue.of(entry(lantern.id(), LanternMechanic::new))));
        Tower sniper = towerOfType(engine, TowerFactory.Type.SNIPER);
        boolean litBefore = sniper.liveReadout().conditions().stream().anyMatch(state -> state.term() == TowerTerm.LIT);
        engine.nextWave();

        engine.doTick(1);

        assertThat(litBefore).isTrue();
        assertThat(sniper.liveReadout().conditions()).extracting(TowerBuffState::term).doesNotContain(TowerTerm.LIT);
    }

    @Test
    void aJammerSlowsAnObelisksHitsByThirtyPercent() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition jammer = EnemyDefinition.of("jam", "Jam", 100, 1, 0f, BodyArchetype.SQUARE)
                .withDisruption(new DisruptionAura(31.25f, 0.3f, 0.6f));
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("jam")), 1000)
                .withCustomEnemies(List.of(jammer)));
        engine.startPlacing(TowerFactory.Type.OBELISK, ObeliskTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(5), BoardFixtures.cellCenter(5));
        Tower obelisk = towerOfType(engine, TowerFactory.Type.OBELISK);
        engine.nextWave();

        engine.doTick(1);

        assertThat(fieldDamage(obelisk).current() / fieldDamage(obelisk).base()).isCloseTo(0.7f, within(1e-5f));
    }

    private static TowerStatLine damage(Tower tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.PHYSICAL_DAMAGE)
                .findFirst().orElseThrow();
    }

    /** A field tower's damage a second, which its attack rate scales. */
    private static TowerStatLine fieldDamage(Tower tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.PHYSICAL_FIELD_DAMAGE
                || line.stat() == TowerStatRow.MAGIC_FIELD_DAMAGE).findFirst().orElseThrow();
    }

    private static TowerStatLine fireRate(Tower tower) {
        return tower.inspect().stats().stream().filter(line -> line.stat() == TowerStatRow.FIRE_RATE).findFirst().orElseThrow();
    }

    private static final EnemyDefinition WALKER_A = EnemyDefinition.of("walkerA", "Walker A", 100, 1, 2f,
            BodyArchetype.CIRCLE);
    private static final EnemyDefinition WALKER_B = EnemyDefinition.of("walkerB", "Walker B", 100, 1, 2f,
            BodyArchetype.CIRCLE);

    /** Walker A leads Walker B by 20 px along the path. */
    private static EnemyMob[] twoWalkers(GameEngine engine) {
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100).withCustomEnemies(List.of(WALKER_A, WALKER_B)));
        GameWorld world = engine.getGameWorld();
        EnemyMob a = world.getEnemyCatalog().spawn("walkerA", world, 0, 100, 1, Rank.GRUNT);
        world.enemies().add(a);
        for (int t = 1; t <= 10; t++) {
            engine.doTick(t);
        }
        EnemyMob b = world.getEnemyCatalog().spawn("walkerB", world, 0, 100, 1, Rank.GRUNT);
        world.enemies().add(b);
        return new EnemyMob[] {a, b};
    }

    private static Optional<EnemyInspection> clickAndInspect(GameEngine engine, double x, double y) {
        engine.requestEnemySelectionAt((int) Math.round(x), (int) Math.round(y));
        engine.applyRequests();
        return engine.inspectSelectedEnemy();
    }

    @Test
    void clickingBetweenTwoEnemiesSelectsTheNearerOne() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);

        Optional<EnemyInspection> picked = clickAndInspect(engine, walkers[1].getX() + 4, walkers[1].getY());

        assertThat(picked).map(EnemyInspection::name).contains("Walker B");
    }

    @Test
    void aClickOutsideTheGenerousRadiusSelectsNothing() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        double reach = Math.max(1.5 * walkers[0].getBodyScale(), 12);

        Optional<EnemyInspection> near = clickAndInspect(engine, walkers[0].getX(), walkers[0].getY() + reach - 1);
        Optional<EnemyInspection> far = clickAndInspect(engine, walkers[0].getX(), walkers[0].getY() + reach + 2);

        assertThat(near).map(EnemyInspection::name).contains("Walker A");
        assertThat(far).isEmpty();
    }

    @Test
    void anInvisibleEnemyCanBePickedAndAnExistingSelectionSurvivesItTurningInvisible() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        walkers[0].applyEffect(Effect.invisible(100, DamageSink.none()));
        Optional<EnemyInspection> hidden = clickAndInspect(engine, walkers[0].getX(), walkers[0].getY());
        clickAndInspect(engine, walkers[1].getX(), walkers[1].getY());

        walkers[1].applyEffect(Effect.invisible(100, DamageSink.none()));

        assertThat(hidden).map(EnemyInspection::name).contains("Walker A");
        assertThat(engine.inspectSelectedEnemy()).map(EnemyInspection::name).contains("Walker B");
    }

    @Test
    void aKilledEnemyKeepsItsLastSnapshotMarkedKilled() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        clickAndInspect(engine, walkers[0].getX(), walkers[0].getY());

        walkers[0].doDamage(Damage.physical(1_000_000));
        for (int t = 11; t <= 200; t++) {
            engine.doTick(t);
        }

        assertThat(engine.inspectSelectedEnemy()).map(EnemyInspection::fate).contains(EnemyInspection.Fate.KILLED);
    }

    @Test
    void aLeakedEnemyKeepsItsLastSnapshotMarkedLeaked() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        clickAndInspect(engine, walkers[0].getX(), walkers[0].getY());

        for (int t = 11; t <= 400 && !walkers[0].isDead(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.inspectSelectedEnemy()).map(EnemyInspection::fate).contains(EnemyInspection.Fate.LEAKED);
    }

    @Test
    void anEnemyReplacedWhileAliveIsDeselected() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        clickAndInspect(engine, walkers[0].getX(), walkers[0].getY());
        GameWorld world = engine.getGameWorld();

        world.enemies().replace(walkers[0], world.getEnemyCatalog().spawn("walkerB", world, 0, 100, 1, Rank.GRUNT));

        assertThat(engine.inspectSelectedEnemy()).isEmpty();
    }

    @Test
    void loadingALevelClearsTheEnemySelection() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob[] walkers = twoWalkers(engine);
        clickAndInspect(engine, walkers[0].getX(), walkers[0].getY());

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.inspectSelectedEnemy()).isEmpty();
    }

    @Test
    void loadingALevelReplacesEveryPartOfTheWorldInOneVisibleStep() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();

        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(), 50));

        LoadedLevel installed = engine.getGameWorld().level();
        assertThat(installed.cells().width()).isEqualTo(20);
        assertThat(installed.board().maxX()).isEqualTo(20 * BoardFixtures.SCALE - 1);
        assertThat(installed.waveCount()).isZero();
        assertThat(installed.laneAt(0).path().points()).isNotEmpty();
        assertThat(engine.getCurrentWaveIndex()).isZero();
    }

    @Test
    void damageThatLandsIsTalliedByType() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        EnemyMob enemy = engine.getGameWorld().enemies().getEnemies()[0];

        Damage landed = enemy.doDamage(Damage.physical(10));

        DamageMix mix = engine.getGameWorld().damageTally().mix();
        assertThat(mix.physical()).isEqualTo(landed.amount()).isPositive();
        assertThat(mix.magic()).isZero();
    }

    @Test
    void anEnemySpawnedAfterMostlyPhysicalDamageAdaptsAgainstPhysicalOnly() {
        EnemyDefinition adapter = EnemyFixtures.simpleDefinition("adapter").withHealthAndPrice(100_000, 1)
                .withIdentifiedTraits(List.of(IdentifiedTrait.anonymous(AdaptiveResist.againstDominant(50f))));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("adapter")), 100)
                .withCustomEnemies(List.of(adapter)));
        engine.nextWave();
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(10));
        GameWorld world = engine.getGameWorld();

        EnemyMob adapted = world.getEnemyCatalog().spawn("adapter", world, 0, 100_000, 1, Rank.GRUNT);

        assertThat(adapted.doDamage(Damage.physical(1000)).amount()).isLessThan(1000);
        assertThat(adapted.doDamage(Damage.magic(1000)).amount()).isEqualTo(1000);
    }

    @Test
    void loadingALevelStartsANewDamageTally() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.magic(10));

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.getGameWorld().damageTally().mix()).isEqualTo(DamageMix.none());
    }

    @Test
    void loadingALevelRegistersItsOwnCustomEnemiesSoItsWavesCanSpawnThem() {
        EnemyDefinition tankySquare = EnemyDefinition.of("tankySquare", "Tanky Square", 100, 5, 1.28f,
                BodyArchetype.SQUARE);
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("tankySquare")), 100)
                .withCustomEnemies(List.of(tankySquare)));

        assertThat(engine.getGameWorld().getEnemyCatalog().ids()).contains("tankySquare");
        assertThat(engine.nextWave()).isTrue();
        assertThat(engine.getGameWorld().enemies().getEnemies()).hasSize(1);
    }

    @Test
    void waveProgressReportsAnIndexAndCountThatBelongToTheSameLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(
                RoundDefinition.of("walker"),
                RoundDefinition.of("knight")), 100));

        engine.nextWave();

        WaveProgress progress = engine.waveProgress();
        assertThat(progress.index()).isEqualTo(1);
        assertThat(progress.count()).isEqualTo(2);
        assertThat(progress.hasNextWave()).isTrue();
        assertThat(progress.current()).isNotEmpty();
        assertThat(progress.next()).isNotEmpty();
    }

    @Test
    void waveProgressNamesEachRoundsHighestRankCountingASlotThatOutranksItsWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(
                RoundDefinition.of("walker e elite walker"),
                RoundDefinition.of("soldier (knight)")), 100));

        WaveProgress progress = engine.waveProgress();

        assertThat(progress.rounds()).extracting(RoundSummary::highestRank).containsExactly(Rank.ELITE, Rank.SOLDIER);
    }

    @Test
    void aRoundSendingAUniqueEnemyIsABossRoundWhateverItsDefaultRank() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("warlord e elite rabble")), 100)
                .withCustomRankedEnemies(List.of(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord"), 10),
                        RankedEnemy.startingAt(EnemyFixtures.simpleDefinition("rabble"),
                                RankGrowth.stepped(200, 300, 400, 500).paying(1, 1, 1, 1)).build())));

        WaveProgress progress = engine.waveProgress();

        assertThat(progress.rounds()).extracting(RoundSummary::highestRank).containsExactly(Rank.BOSS);
    }

    @Test
    void aRoundAnEnemyEscapedIsMarkedLeakedOnceItIsOver() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100));

        engine.nextWave();
        tickUntilWaveCleared(engine);
        engine.doTick(2000);

        assertThat(engine.waveProgress().rounds()).extracting(RoundSummary::leaked).containsExactly(true, false);
    }

    @Test
    void aRoundSetToPayMoreThanItsEnemiesAreWorthPaysTheRestAsCreditsAndScoreOnceClearedWithNoLeakOnAnyPath() {
        GameEngine plain = clearedFirstRound(RoundDefinition.of("weakling", "weakling"));
        GameEngine rewarded = clearedFirstRound(RoundDefinition.of("weakling", "weakling").paying(2 * 7 + 7));

        EconomyLedger paid = rewarded.getGameWorld().economy();
        EconomyLedger unpaid = plain.getGameWorld().economy();

        assertThat(paid.getCredits() - unpaid.getCredits()).isEqualTo(7);
        assertThat(paid.getScore() - unpaid.getScore()).isEqualTo(7);
    }

    @Test
    void aRoundReportsWhatItsEnemiesOnEveryPathPayAndWhatItOffersBeforeItStarts() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(
                List.of(RoundDefinition.of("weakling", "2 weakling").paying(3 * 7 + 7), RoundDefinition.of("e", "e")))
                .withCustomEnemies(List.of(WEAKLING)));

        RoundPay pay = engine.waveProgress().rounds().getFirst().pay();
        engine.nextWave();

        int spawned = Arrays.stream(engine.getGameWorld().enemies().getEnemies()).mapToInt(EnemyMob::getBounty).sum();
        assertThat(pay).isEqualTo(new RoundPay(spawned, 7, 0));
    }

    @Test
    void aRoundReportsTheClearBonusItPaid() {
        GameEngine engine = clearedFirstRound(RoundDefinition.of("weakling", "weakling").paying(2 * 7 + 7));

        assertThat(engine.waveProgress().rounds()).extracting(RoundSummary::bonusPaid).containsExactly(7, 0);
    }

    @Test
    void anEscapeThatCostsNoLifeLeavesTheRoundItsClearBonus() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("weakling").paying(500),
                RoundDefinition.of("weakling")), 100).withCustomEnemies(List.of(WEAKLING.withLeakCost(LeakCost.NOTHING))));

        engine.nextWave();
        tickUntilWaveCleared(engine);

        assertThat(engine.waveProgress().rounds()).extracting(RoundSummary::leaked).containsExactly(false, false);
        assertThat(engine.waveProgress().rounds().getFirst().bonusPaid()).isPositive();
    }

    @Test
    void aRoundAnEnemyEscapedReportsNoClearBonusPaid() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker").paying(500),
                RoundDefinition.of("walker")), 100));

        engine.nextWave();
        tickUntilWaveCleared(engine);

        assertThat(engine.waveProgress().rounds()).extracting(RoundSummary::bonusPaid).containsExactly(0, 0);
    }

    @Test
    void aRoundAnEnemyEscapedPaysNoClearBonus() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker").paying(500),
                RoundDefinition.of("walker")), 100));

        engine.nextWave();
        tickUntilWaveCleared(engine);
        engine.doTick(2000);

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(100);
    }

    @Test
    void aDebugSkippedRoundPaysNoClearBonus() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker").paying(500),
                RoundDefinition.of("walker")), 100));
        engine.nextWave();

        engine.requestSkipWave();
        engine.applyRequests();

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(100);
    }

    /** An engine whose first round of two, on two paths, every enemy killed, has just cleared. */
    private static GameEngine clearedFirstRound(RoundDefinition round) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of(round, RoundDefinition.of("e", "e")))
                .withCustomEnemies(List.of(WEAKLING)));
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        engine.nextWave();
        dev.killAll();
        dev.runPending();
        engine.doTick(1);
        assertThat(engine.getGameWorld().enemies().aliveCount()).as("enemies still walking").isZero();
        return engine;
    }

    @Test
    void loadingALevelForgetsWhichRoundsLeaked() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100);
        engine.loadLevel(level);
        engine.nextWave();
        tickUntilWaveCleared(engine);
        engine.doTick(2000);

        engine.loadLevel(level);

        assertThat(engine.waveProgress().rounds()).extracting(RoundSummary::leaked).containsOnly(false);
    }

    @Test
    void waveProgressOnTheLastWaveOffersNoNextWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));

        engine.nextWave();

        WaveProgress progress = engine.waveProgress();
        assertThat(progress.hasNextWave()).isFalse();
        assertThat(progress.next()).isEmpty();
        assertThat(progress.current()).isNotEmpty();
    }

    @Test
    void waveProgressSurvivesALevelWithFewerWavesThanTheOneBeforeIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(
                RoundDefinition.of("walker"),
                RoundDefinition.of("knight")), 100));
        engine.nextWave();

        engine.getGameWorld().installLevel(engine.getGameWorld().level().withCatalog(
                engine.getGameWorld().getEnemyCatalog()));

        assertThatCode(engine::waveProgress).doesNotThrowAnyException();
    }

    @Test
    void placingATowerOnABuildableCellChargesCreditsAndOccupiesTheCell() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(100 - SniperTower.PRICE);
        assertThat(engine.cells().at(0, 0).hasTower()).isTrue();
        assertThat(engine.isPlacingTower()).isFalse();
    }

    @Test
    void theClickThatBuildsATowerSelectsIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);

        Optional<Tower> selected = engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));

        assertThat(selected).containsSame(engine.cells().at(0, 0).tower().orElseThrow());
        assertThat(engine.cellHighlight()).isEqualTo(CellHighlight.select(0, 0));
    }

    @Test
    void placingATowerWithoutEnoughCreditsKeepsPlacingWithoutBuildingOrCharging() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), SniperTower.PRICE - 1));

        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        Optional<Tower> selected = engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));

        assertThat(selected).isEmpty();
        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(SniperTower.PRICE - 1);
        assertThat(engine.cells().at(0, 0).hasTower()).isFalse();
        assertThat(engine.isPlacingTower()).isTrue();
    }

    @Test
    void theClickAfterTheMissingCashArrivesBuildsTheTowerAndEndsPlacing() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), SniperTower.PRICE - 1));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));
        engine.getGameWorld().economy().apply(EconomyDelta.credits(1));

        Optional<Tower> built = engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));

        assertThat(built).isPresent();
        assertThat(engine.isPlacingTower()).isFalse();
    }


    @Test
    void placingOnAPathCellIsRejectedAndCostsNothing() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(2));

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(100);
        assertThat(engine.cells().at(0, 2).hasTower()).isFalse();
    }

    @Test
    void towerKillsInRangeEnemyCreditsThePlayerAndReArmsTheWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        // A second wave, so clearing the first means "next wave ready", not "won".
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("weakling"),
                        RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(WEAKLING)));

        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        int creditsAfterBuild = engine.getGameWorld().economy().getCredits();
        int scoreBefore = engine.getGameWorld().economy().getScore();

        assertThat(engine.nextWave()).isTrue();
        assertThat(engine.isWaveReady()).isFalse();

        for (int t = 1; t <= 10 && engine.getGameWorld().economy().getScore() == scoreBefore; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getScore()).isEqualTo(scoreBefore + 7);
        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsAfterBuild + 7);
        assertThat(engine.isWaveReady()).isTrue(); // 2nd wave exists -> ready to start it
    }

    @Test
    void aRoundStaysOpenForAnEnemyThatIsAwayWhenAllInItsPlaceAreDead() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob master = spawnOnly(engine, EnemyFixtures.simpleDefinition("master").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new PeriodicTrigger(1), new SendInPlaceAction(
                        new SpawnEnemiesAction("weakling", AbilitySpawnShape.normal(), false), 1f, 0f)))));
        engine.getGameWorld().getEnemyCatalog().register(WEAKLING);
        engine.doTick(1);
        EnemyMob[] withItsStandIn = engine.getGameWorld().enemies().getEnemies();
        withItsStandIn[1].doDamage(Damage.physical(Integer.MAX_VALUE / 2));

        engine.doTick(2);

        assertThat(withItsStandIn).hasSize(2);
        assertThat(master.isDead()).isFalse();
        assertThat(engine.outcome().isOver()).isFalse();
    }

    @Test
    void aSwarmSlotIsNotClearedUntilEveryMemberDies() {
        // A swarm of 3 must cost 3 kills to clear, not 1.
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("swarm 3 weakling"),
                        RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(WEAKLING)));

        engine.startPlacing(TowerFactory.Type.OBELISK, ObeliskTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        int scoreBefore = engine.getGameWorld().economy().getScore();

        assertThat(engine.nextWave()).isTrue();
        assertThat(engine.isWaveReady()).isFalse();

        int t = 0;
        for (; t <= 60 && engine.getGameWorld().economy().getScore() == scoreBefore; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getScore()).isGreaterThan(scoreBefore);
        assertThat(engine.isWaveReady()).isFalse();

        for (; t <= 600 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        int swarmBounty = Arrays.stream(SpawnShape.swarm(3).bountyShares(WEAKLING.price())).sum();
        assertThat(engine.getGameWorld().economy().getScore()).isEqualTo(scoreBefore + swarmBounty);
        assertThat(engine.isWaveReady()).isTrue();
    }

    @Test
    void eachMemberOfALineAtFullHealthPaysAFullBounty() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("line 3 weakling"),
                        RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(WEAKLING)));
        engine.startPlacing(TowerFactory.Type.OBELISK, ObeliskTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        int scoreBefore = engine.getGameWorld().economy().getScore();

        engine.nextWave();
        for (int t = 0; t <= 600 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getScore()).isEqualTo(scoreBefore + 3 * 7);
    }

    @Test
    void theLastRoundPaysNoCreditsForItsKillsOrTheirSpawnsButStillScoresThem() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition mother = EnemyDefinition.of("mother", "Mother", 1, 7, 1.28f, BodyArchetype.CIRCLE)
                .withAbilities(EnemyFixtures.definitionThatSpawns("mother", "child").abilities());
        EnemyDefinition child = EnemyDefinition.of("child", "Child", 1, 5, 1.28f, BodyArchetype.CIRCLE);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("mother")), 100)
                .withCustomEnemies(List.of(mother, child)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        EconomyLedger economy = engine.getGameWorld().economy();
        int creditsBefore = economy.getCredits();
        int scoreBefore = economy.getScore();

        engine.nextWave();
        for (int t = 1; t <= 600 && !engine.outcome().isOver(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
        assertThat(economy.getCredits()).isEqualTo(creditsBefore);
        assertThat(economy.getScore())
                .isEqualTo(scoreBefore + Rank.GRUNT.scoreFor(7) + Rank.GRUNT.scoreFor(5));
    }

    /** Below, at and above what its one scripted enemy is worth. */
    @ParameterizedTest
    @ValueSource(ints = {3, 7, 20})
    void aRoundSetWhatToPayPaysExactlyThatWhateverItsEnemiesBringAndTheyScoreAndTeachByTheirPrices(int pay) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition mother = EnemyDefinition.of("mother", "Mother", 1, 7, 1.28f, BodyArchetype.CIRCLE)
                .withAbilities(EnemyFixtures.definitionThatSpawns("mother", "child").abilities());
        EnemyDefinition child = EnemyDefinition.of("child", "Child", 1, 5, 1.28f, BodyArchetype.CIRCLE);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("mother").paying(pay), RoundDefinition.of("e")), 100)
                .withCustomEnemies(List.of(mother, child)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        EconomyLedger economy = engine.getGameWorld().economy();
        int creditsBefore = economy.getCredits();
        int scoreBefore = economy.getScore();

        engine.nextWave();
        for (int t = 1; t <= 600 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.isWaveReady()).isTrue();
        assertThat(economy.getCredits()).isEqualTo(creditsBefore + pay);
        assertThat(economy.getScore())
                .isEqualTo(scoreBefore + Rank.GRUNT.scoreFor(7) + Rank.GRUNT.scoreFor(5) + Math.max(0, pay - 7));
        assertThat(engine.getTowers().getFirst().experience().xp()).isEqualTo(7 + 5);
    }

    @Test
    void anEnemyThatTurnsIntoAnotherPaysItsShareOfWhatItsRoundIsSetToPayOnceAsThatOneIsKilled() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition grub = EnemyDefinition.of("grub", "Grub", 100_000, 7, 0f, BodyArchetype.CIRCLE)
                .withAbilities(List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(5), new SpawnEnemiesAction("moth", 1, true))));
        EnemyDefinition moth = EnemyDefinition.of("moth", "Moth", 1, 5, 1.28f, BodyArchetype.CIRCLE);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("3 grub").paying(10), RoundDefinition.of("e")), 100)
                .withCustomEnemies(List.of(grub, moth)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        EconomyLedger economy = engine.getGameWorld().economy();
        int creditsBefore = economy.getCredits();

        engine.nextWave();
        for (int t = 1; t <= 2000 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.isWaveReady()).isTrue();
        assertThat(economy.getCredits()).isEqualTo(creditsBefore + 10);
    }

    @Test
    void aBossSlotForALadderEnemyPaysAndScoresAsItsChampion() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        RankedEnemy ladder = RankedEnemy.startingAt(EnemyDefinition.of("ladder", "Ladder", 1, 1, 1.28f,
                BodyArchetype.CIRCLE), RankGrowth.stepped(1, 1, 1, 1).paying(2, 3, 4, 9)).build();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("boss ladder"), RoundDefinition.of("e")), 100)
                .withCustomRankedEnemies(List.of(ladder)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        EconomyLedger economy = engine.getGameWorld().economy();
        int creditsBefore = economy.getCredits();
        int scoreBefore = economy.getScore();

        engine.nextWave();
        for (int t = 1; t <= 600 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().enemies().leaks()).isZero();
        assertThat(economy.getCredits()).isEqualTo(creditsBefore + 9);
        assertThat(economy.getScore()).isEqualTo(scoreBefore + Rank.CHAMPION.scoreFor(9));
    }

    @Test
    void startingARoundSpawnsBothPathsWavesInOneCall() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("walker", "2 walker"))));

        assertThat(engine.nextWave()).isTrue();

        assertThat(engine.getGameWorld().enemies().getEnemies()).hasSize(3);
    }

    @Test
    void aRoundDoesNotClearUntilEveryPathsEnemiesAreGone() {
        // Only path A's enemy is in range; the round must wait for path B's to leak.
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(
                List.of(RoundDefinition.of("walker", "walker"), RoundDefinition.of("walker", "walker"))));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1)); // in range of path A's row (y=2) only
        engine.getGameWorld().playtestRules().setEnemyHealthPercent(50);
        int scoreBefore = engine.getGameWorld().economy().getScore();

        assertThat(engine.nextWave()).isTrue();

        int t = 0;
        for (; t <= 60 && engine.getGameWorld().economy().getScore() == scoreBefore; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getScore()).isGreaterThan(scoreBefore);
        assertThat(engine.isWaveReady()).isFalse();

        for (; t <= 400 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.isWaveReady()).isTrue();
    }

    @Test
    void buildabilityUnionsEveryPathNotJustTheFirst() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of()));

        // Only path B's coverage makes this cell unbuildable.
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        Optional<Tower> selected = engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(5));

        assertThat(selected).isEmpty();
        assertThat(engine.cells().at(2, 5).hasTower()).isFalse();
    }

    @Test
    void aCurvedPathBlocksBuildingOnACellOnlyItsCurveCoversAndLeavesFarCellsBuildable() {
        List<Point> corners = List.of(new Point(0, 1), new Point(6, 1), new Point(6, 7), new Point(12, 7));
        LevelDefinition level = LevelDefinition.of("Curved", 14, 10, List.of(PathDefinition.smoothed(corners,
                CornerSmoothing.quadraticBezier(0.45, 12))), List.of()).withStartingCredits(100_000);
        Point curveOnly = aCellOnlyTheSmoothedCurveCovers(level);
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);

        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        Optional<Tower> onTheCurve = engine.mouseClicked(BoardFixtures.cellCenter(curveOnly.x()),
                BoardFixtures.cellCenter(curveOnly.y()));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(13), BoardFixtures.cellCenter(9));

        assertThat(onTheCurve).isEmpty();
        assertThat(engine.cells().at(curveOnly.x(), curveOnly.y()).hasTower()).isFalse();
        assertThat(engine.cells().at(13, 9).hasTower()).isTrue();
    }

    @Test
    void aWaveThatDoesNotParseNamesItsLevelRoundAndLane() {
        LevelDefinition level = LevelFixtures.twoPathLevelWith(
                List.of(RoundDefinition.of("walker", "walker"), RoundDefinition.of("walker", "nonsense")));
        GameEngine engine = FakeGameHost.newBoundEngine();

        assertThatThrownBy(() -> engine.loadLevel(level)).isInstanceOf(GameStartupException.class)
                .hasMessageStartingWith("Level '" + level.name() + "', round 2, lane 2: ");
    }

    @Test
    void aLevelThatCannotBeLoadedLeavesTheOneInPlayAsItIs() {
        GameEngine engine = engineAfterAWave(7);
        GameSave before = engine.save().orElseThrow();
        LoadedLevel inPlay = engine.getGameWorld().level();
        List<Tower> towers = engine.getTowers();

        assertThatThrownBy(() -> engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("nonsense")), 1)))
                .isInstanceOf(GameStartupException.class);

        assertThat(engine.getGameWorld().level()).isSameAs(inPlay);
        assertThat(engine.getTowers()).isEqualTo(towers);
        assertThat(engine.save()).contains(before);
        assertThat(engine.checkpoint()).isPresent();
        assertThat(engine.nextWave()).isTrue();
    }

    @Test
    void roundsChangedInABreakAreSentFromTheNextWaveOnAndTheGameStandsAsItIs() {
        LevelDefinition level = walledLevelWith(List.of(RoundDefinition.of("weakling"), RoundDefinition.of("weakling"), RoundDefinition.of("e")))
                .withCustomEnemies(List.of(WEAKLING)).withStartingCredits(1_000);
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        placeSniper(engine, 0, 2);
        engine.nextWave();
        engine.doTick(1);
        EnemyMob breaker = engine.getGameWorld().enemies().getEnemies()[0];
        LaneBreaks.open(engine.getGameWorld(), breaker.accept(mob -> mob),
                engine.getGameWorld().level().laneAt(0).shortcuts().getFirst());
        breaker.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(2);
        GameSave before = engine.save().orElseThrow();
        Optional<GameSave> checkpoint = engine.checkpoint();

        Optional<String> problem = engine.changeRounds(level.withRounds(List.of(RoundDefinition.of("e"),
                RoundDefinition.of("3 weakling").paying(50), RoundDefinition.of("weakling"))));
        Optional<GameSave> after = engine.save();
        engine.nextWave();

        assertThat(problem).isEmpty();
        assertThat(after).contains(before);
        assertThat(before.breaches()).hasSize(1);
        assertThat(checkpoint).isPresent();
        assertThat(engine.getGameWorld().enemies().getEnemies()).hasSize(3);
        assertThat(engine.getGameWorld().level().clearBonusAt(1)).isEqualTo(50 - 3 * WEAKLING.price());
    }

    /** An id nobody has, brackets left open, a wave that would never come, and an enemy that stands beside its lane. */
    @ParameterizedTest
    @ValueSource(strings = {"nonsense", "3 (weakling", "w99999999999999999999999999999999999999999 weakling", "boss bystander"})
    void roundsWithAScriptThatCannotBeSentAreRefusedByRoundAndLaneAndChangeNothing(String script) {
        EnemyDefinition bystander = EnemyFixtures.simpleDefinition("bystander")
                .withMechanics(List.of(new StandRule(1, List.of(new Point(2, 2)), 0.5f)))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()));
        LevelDefinition level = LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("weakling", "e"), RoundDefinition.of("weakling", "e")))
                .withCustomEnemies(List.of(WEAKLING)).withCustomRankedEnemies(List.of(RankedEnemy.unique(bystander, 1)));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        LoadedLevel inPlay = engine.getGameWorld().level();
        LevelDefinition written = level.withRounds(List.of(RoundDefinition.of("3 weakling", "e"), RoundDefinition.of("weakling", script)));

        Optional<String> fault = LevelBuilder.faultOf(written, engine.getGameWorld());
        Optional<String> refusal = engine.changeRounds(written);

        assertThat(fault).hasValueSatisfying(problem ->
                assertThat(problem).startsWith("Level '" + level.name() + "', round 2, lane 2: "));
        assertThat(refusal).isEqualTo(fault);
        assertThat(engine.getGameWorld().level()).isSameAs(inPlay);
    }

    @Test
    void roundsThatDoNotFitTheLevelInPlayAreRefusedAndChangeNothing() {
        List<RoundDefinition> rounds = List.of(RoundDefinition.of("weakling"), RoundDefinition.of("weakling"));
        LevelDefinition level = LevelFixtures.levelWith(rounds, 100).withCustomEnemies(List.of(WEAKLING));
        LevelDefinition elsewhere = LevelFixtures.biggerLevelWith(rounds, 100).withCustomEnemies(List.of(WEAKLING));
        LevelDefinition oneMoreLane = LevelDefinition.of(level.name(), 5, 7,
                LevelFixtures.twoPathLevelWith(List.of()).roads(), List.of(RoundDefinition.of("e", "e"), RoundDefinition.of("e", "e")));
        GameEngine engine = FakeGameHost.newBoundEngine();
        Optional<String> beforeAnyLevel = engine.changeRounds(level);
        engine.loadLevel(level);
        LoadedLevel inPlay = engine.getGameWorld().level();

        assertThat(beforeAnyLevel).isPresent();
        assertThat(engine.changeRounds(level.withRounds(rounds.subList(0, 1)))).isPresent();
        assertThat(engine.changeRounds(oneMoreLane)).isPresent();
        assertThat(engine.changeRounds(elsewhere)).isPresent();
        assertThat(engine.getGameWorld().level()).isSameAs(inPlay);
    }

    /** A cell the level's smoothed curve covers and its raw corners do not. */
    private static Point aCellOnlyTheSmoothedCurveCovers(LevelDefinition level) {
        PathDefinition path = level.roads().getFirst();
        List<Vec2> rawPolyline = path.corners().stream()
                .map(cell -> new Vec2(BoardFixtures.cellCenter(cell.x()), BoardFixtures.cellCenter(cell.y())))
                .toList();
        Set<Point> rawCoverage = PathCoverage.unbuildableCells(rawPolyline, BoardFixtures.SCALE, level.width(),
                level.height());
        Path smoothed = PathBuilder.build(path.corners(), path.smoothing(), BoardFixtures.SCALE);
        return PathCoverage.unbuildableCells(smoothed.points(), BoardFixtures.SCALE, level.width(), level.height())
                .stream().filter(cell -> !rawCoverage.contains(cell)).findFirst().orElseThrow();
    }

    @Test
    void aMortarShellTravelsThenSplashesAnInRangeEnemyCreditingThePlayer() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("weakling"),
                        RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(WEAKLING)));

        engine.startPlacing(TowerFactory.Type.MORTAR, MortarTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        int creditsAfterBuild = engine.getGameWorld().economy().getCredits();
        int scoreBefore = engine.getGameWorld().economy().getScore();

        assertThat(engine.nextWave()).isTrue();

        for (int t = 1; t <= 20 && engine.getGameWorld().economy().getScore() == scoreBefore; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getScore()).isEqualTo(scoreBefore + 7);
        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsAfterBuild + 7);
        assertThat(engine.getGameWorld().projectiles().getProjectiles()).isEmpty();
    }

    @Test
    void enemyReachingTheEndOfThePathCostsALife() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        int initialLives = engine.getGameWorld().economy().getLives();

        engine.nextWave();
        for (int t = 1; t <= 200; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().economy().getLives()).isLessThan(initialLives);
    }


    /** What the {@code copies}-th Sniper on the board costs: a quarter more than the one before it. */
    private static int copyPrice(int copies) {
        return Math.round(SniperTower.PRICE * (float) Math.pow(1.25, copies));
    }

    @Test
    void sellingATowerRefundsThreeQuartersOfThePriceItWasBoughtFor() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        placeSniper(engine, 0, 0);
        placeSniper(engine, 1, 0);
        WorldFixtures.passAWave(engine.getGameWorld());
        int creditsAfterBuilds = engine.getGameWorld().economy().getCredits();

        engine.getGameWorld().towers().sell(engine.cells().at(1, 0).tower().orElseThrow());

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsAfterBuilds + Math.round(copyPrice(1) * 0.75f));
    }

    @Test
    void aWavesEndReachesTheWaveClockOnTheTickThatSeesIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        for (EnemyMob enemy : engine.getGameWorld().enemies().getEnemies()) {
            enemy.doDamage(Damage.physical(1_000_000_000));
        }

        int tick = 1;
        engine.doTick(tick);
        while (engine.getGameWorld().waves().clock().out() && tick < 20) {
            engine.doTick(++tick);
        }

        assertThat(engine.getGameWorld().waves().clock().endTick()).isEqualTo(tick);
    }

    @Test
    void sellingTheCheapCopyAndRebuyingItCostsTheRisenPrice() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        placeSniper(engine, 0, 0);
        placeSniper(engine, 1, 0);
        WorldFixtures.passAWave(engine.getGameWorld());
        engine.getGameWorld().towers().sell(engine.cells().at(0, 0).tower().orElseThrow());
        int creditsAfterSale = engine.getGameWorld().economy().getCredits();

        placeSniper(engine, 0, 0);

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsAfterSale - copyPrice(1));
        assertThat(creditsAfterSale).isEqualTo(100 - copyPrice(0) - copyPrice(1) + Math.round(copyPrice(0) * 0.75f));
    }

    @Test
    void aLaterCopysUpgradesCostWhatTheFirstCopysDo() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        placeSniper(engine, 0, 0);
        Tower secondCopy = placeSniper(engine, 1, 0);
        int creditsBeforeUpgrade = engine.getGameWorld().economy().getCredits();
        UpgradeNode second = secondCopy.offeredUpgrades().get(1);

        secondCopy.buyUpgrade(second);

        assertThat(secondCopy.upgrades().owned()).containsExactly(second);
        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsBeforeUpgrade - second.price());
    }

    @Test
    void everyTowerAnEnemyReachedEarnsItsBountyAsXpNotJustTheOneThatKilledIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("walker")), 1000));
        Tower first = placeTower(engine, TowerFactory.Type.SNIPER, 1, 1);
        Tower second = placeTower(engine, TowerFactory.Type.SNIPER, 2, 3);
        engine.nextWave();
        int bounty = engine.getGameWorld().enemies().getEnemies()[0].getBounty();

        tickUntilWaveCleared(engine);

        assertThat(first.getKillCount() + second.getKillCount()).isEqualTo(1);
        assertThat(first.experience().xp()).isEqualTo(bounty);
        assertThat(second.experience().xp()).isEqualTo(bounty);
    }

    @Test
    void aLeakedEnemyPaysTheSameXpAsAKilledOne() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("champion (walker)")), 1000)
                .withStartingLives(50));
        Tower tower = placeTower(engine, TowerFactory.Type.SNIPER, 1, 1);
        engine.nextWave();
        int bounty = engine.getGameWorld().enemies().getEnemies()[0].getBounty();

        tickUntilWaveCleared(engine);

        assertThat(tower.getKillCount()).isZero();
        assertThat(tower.experience().xp()).isEqualTo(bounty);
    }


    @Test
    void anEnemyAlreadyWalkingWhenTheTowerWasBuiltPaysItNoXp() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("champion (walker)")), 1000)
                .withStartingLives(50));
        engine.nextWave();
        engine.doTick(1);
        Tower lateBuild = placeTower(engine, TowerFactory.Type.SNIPER, 1, 1);

        tickUntilWaveCleared(engine);

        assertThat(lateBuild.experience().xp()).isZero();
    }

    @Test
    void aBeaconEarnsAnEnemysXpOnceWhenTheTowersItBuffsEarnIt() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of("walker")), 1000));
        placeTower(engine, TowerFactory.Type.SNIPER, 1, 1);
        placeTower(engine, TowerFactory.Type.SNIPER, 2, 1);
        Tower beacon = placeTower(engine, TowerFactory.Type.BEACON, 1, 0);
        engine.nextWave();
        int bounty = engine.getGameWorld().enemies().getEnemies()[0].getBounty();

        tickUntilWaveCleared(engine);

        assertThat(beacon.experience().xp()).isEqualTo(bounty);
    }

    private static final List<RoundDefinition> CHECKPOINT_WAVES = List.of(RoundDefinition.of("6 walker"),
            RoundDefinition.of("elite (8 knight)"), RoundDefinition.of("walker"));

    /** An engine on its own luck, a few towers of every kind built and a wave played and cleared. */
    private static GameEngine engineAfterAWave(long seed) {
        return engineAfterAWave(seed, LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
    }

    private static GameEngine engineAfterAWave(long seed, LevelDefinition level) {
        GameEngine engine = FakeGameHost.newBoundEngine(RandomSource.seeded(seed));
        engine.loadLevel(level);
        placeTower(engine, TowerFactory.Type.SNIPER, 0, 1);
        placeTower(engine, TowerFactory.Type.BURST, 1, 1);
        placeTower(engine, TowerFactory.Type.MORTAR, 2, 1);
        placeTower(engine, TowerFactory.Type.AERIE, 3, 1);
        placeTower(engine, TowerFactory.Type.OBELISK, 4, 1);
        placeTower(engine, TowerFactory.Type.SCORCHER, 1, 3);
        placeTower(engine, TowerFactory.Type.BEACON, 2, 3);
        engine.nextWave();
        tickUntilWaveCleared(engine);
        return engine;
    }

    /** Sends the next wave on tick {@code from} and plays it out: each tick's board, economy and tallies, as text. */
    private static List<String> playedWave(GameEngine engine, int from) {
        engine.requestNextWave();
        List<String> ticks = new ArrayList<>();
        for (int t = from; t < from + 3000 && (t == from || engine.getGameWorld().enemies().aliveCount() > 0); t++) {
            engine.doTick(t);
            StringBuilder line = new StringBuilder(engine.getGameWorld().economy().state().toString());
            for (Tower tower : engine.getTowers()) {
                line.append(' ').append(tower.getDamageDealt()).append('/').append(tower.experience().xp());
            }
            for (EnemyMob enemy : engine.getGameWorld().enemies().getEnemies()) {
                line.append(String.format(Locale.ROOT, " %.3f,%.3f", enemy.getX(), enemy.getY()));
            }
            ticks.add(line.toString());
        }
        return ticks;
    }

    @Test
    void aCheckpointPlaysItsWaveTickForTickAsThePlayThatWentOnFromIt() {
        GameEngine played = engineAfterAWave(7);
        for (int t = 2000; t < 2037; t++) {
            played.doTick(t);
        }
        placeTower(played, TowerFactory.Type.SNIPER, 0, 3);

        List<String> wentOn = playedWave(played, 3001);
        GameSave sent = played.checkpoint().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine(RandomSource.seeded(99));
        loaded.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(sent)).save().orElseThrow());
        for (int t = 1; t < 14; t++) {
            loaded.doTick(t);
        }
        List<String> replayed = playedWave(loaded, 50);

        assertThat(problem).isEmpty();
        assertThat(wentOn).hasSizeGreaterThan(10);
        assertThat(replayed).containsExactlyElementsOf(wentOn);
    }

    @Test
    void aBreakKeptRightAfterAPurchasePlaysItsWaveTickForTickAsTheGameThatWentOn() {
        GameEngine played = engineAfterAWave(7);
        buyWhatTheMortarIsOffered(played);
        GameEngine left = engineAfterAWave(7);
        buyWhatTheMortarIsOffered(left);
        GameSave stillOwed = left.save().orElseThrow();

        GameSave kept = left.breakSave().orElseThrow();
        left.restore(GameSaveText.read(GameSaveText.write(kept)).save().orElseThrow());
        List<String> wentOn = playedWave(played, 3001);
        List<String> replayed = playedWave(left, 50);

        assertThat(kept).isNotEqualTo(stillOwed);
        assertThat(played.checkpoint()).contains(kept);
        assertThat(wentOn).hasSizeGreaterThan(10);
        assertThat(replayed).containsExactlyElementsOf(wentOn);
    }

    /** Its nodes change what it loads, which its next tick would see to. */
    private static void buyWhatTheMortarIsOffered(GameEngine engine) {
        Tower mortar = engine.getTowers().stream().filter(tower -> MortarTower.magazineOf(tower).isPresent()).findFirst().orElseThrow();
        mortar.earnXp(mortar.upgradeTree().tiers().getLast().xp());
        mortar.upgradeTree().nodes().forEach(mortar::buyUpgrade);
    }

    @Test
    void thereIsNoBreakToKeepWhileARoundIsOutAndAskingLeavesItsClockRunning() {
        GameEngine engine = engineAfterAWave(7);
        engine.nextWave();

        Optional<GameSave> kept = engine.breakSave();

        assertThat(kept).isEmpty();
        assertThat(engine.getGameWorld().waves().betweenWaves()).isFalse();
    }

    @Test
    void restartingAWavePutsBackTheGameAsItWasSentAndReplaysTheSameLuck() {
        GameEngine engine = engineAfterAWave(7, LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000)
                .withStartingLives(1_000));
        GameSave beforeSending = engine.save().orElseThrow();
        List<String> first = playedWave(engine, 3001);
        Tower bought = placeTower(engine, TowerFactory.Type.SNIPER, 0, 3);

        Optional<String> problem = engine.restartWave();
        GameSave restarted = engine.save().orElseThrow();
        List<String> again = playedWave(engine, 9001);

        assertThat(problem).isEmpty();
        assertThat(restarted).isEqualTo(beforeSending);
        assertThat(engine.getTowers()).doesNotContain(bought);
        assertThat(again).containsExactlyElementsOf(first);
        assertThat(engine.checkpoint()).isPresent();
    }

    @Test
    void aRestartedWaveCountsTowersSoldAndBossesMetAsItWasSentAndALoadedLevelCountsNone() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("warlord"), RoundDefinition.of("warlord"),
                        RoundDefinition.of("warlord")), 100_000)
                .withCustomRankedEnemies(List.of(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord"), 10)));
        engine.loadLevel(level);
        Tower first = placeSniper(engine, 1, 1);
        Tower second = placeSniper(engine, 2, 1);
        sellAndKillInTheNextWave(engine, first, 1);
        GameSave beforeSending = engine.save().orElseThrow();
        sellAndKillInTheNextWave(engine, second, 1001);
        GameSave played = engine.save().orElseThrow();

        engine.restartWave();
        GameSave restarted = engine.save().orElseThrow();
        engine.loadLevel(level);
        GameSave loaded = engine.save().orElseThrow();

        assertThat(beforeSending.sold().of(TowerFactory.Type.SNIPER).count()).isEqualTo(1);
        assertThat(beforeSending.bosses()).hasSize(1);
        assertThat(played.sold().of(TowerFactory.Type.SNIPER).count()).isEqualTo(2);
        assertThat(played.bosses()).hasSize(2);
        assertThat(restarted).isEqualTo(beforeSending);
        assertThat(loaded.sold()).isEqualTo(TowerTotals.none());
        assertThat(loaded.bosses()).isEmpty();
    }

    /** Sends the next wave from tick {@code from}, sells {@code tower} once it has dealt damage and kills what is left. */
    private static void sellAndKillInTheNextWave(GameEngine engine, Tower tower, int from) {
        long dealtBefore = tower.getDamageDealt();
        engine.nextWave();
        int tick = from;
        while (tick < from + 500 && tower.getDamageDealt() == dealtBefore) {
            engine.doTick(tick++);
        }
        assertThat(tower.getDamageDealt()).isGreaterThan(dealtBefore);
        engine.getGameWorld().towers().sell(tower);
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(tick);
        assertThat(engine.isWaveReady()).isTrue();
    }

    @Test
    void aTowerIsUsedOnceAWaveRunsWithItAndOneBoughtInTheBreakAfterIsNot() {
        GameEngine engine = engineAfterAWave(7);
        Tower fought = engine.cells().at(0, 1).tower().orElseThrow();

        Tower bought = placeTower(engine, TowerFactory.Type.SNIPER, 0, 3);
        engine.requestNextWave();
        engine.doTick(3001);
        GameSave sent = engine.checkpoint().orElseThrow();

        assertThat(fought.use().anyUnused()).isFalse();
        assertThat(bought.use().anyUnused()).isFalse();
        assertThat(sent.towers().getLast().use().allUnused()).isTrue();
        assertThat(sent.towers().getFirst().use().anyUnused()).isFalse();
    }

    @Test
    void aTowerBoughtWhileAWaveIsOutIsUsedAtOnceEvenWithTheGamePaused() {
        GameEngine engine = engineAfterAWave(7);
        engine.requestNextWave();
        engine.doTick(3001);

        Tower bought = placeTower(engine, TowerFactory.Type.SNIPER, 0, 3);

        assertThat(bought.use().anyUnused()).isFalse();
    }

    /** A lane out along row 0 and back along row 4, with a wall between the two that bars a shortcut down column 2. */
    private static LevelDefinition walledLevelWith(List<RoundDefinition> rounds) {
        return LevelDefinition.of("Walled Level", 5, 5, List.of(PathDefinition.of(List.of(new Point(0, 0), new Point(4, 0),
                        new Point(4, 4), new Point(0, 4)))
                .withShortcuts(List.of(new ShortcutDefinition(new Point(2, 0), new Point(2, 4))))), rounds);
    }

    @Test
    void aFallenWallIsStillDownInALoadedGameAndUpAgainWhereItsWaveIsRestarted() {
        LevelDefinition level = walledLevelWith(List.of(RoundDefinition.of("weakling"), RoundDefinition.of("weakling")))
                .withCustomEnemies(List.of(WEAKLING));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        engine.nextWave();
        engine.doTick(1);
        EnemyMob breaker = engine.getGameWorld().enemies().getEnemies()[0];
        Lane whole = engine.getGameWorld().level().laneAt(0);
        LaneBreaks.open(engine.getGameWorld(), breaker.accept(mob -> mob), whole.shortcuts().getFirst());
        Lane opened = engine.getGameWorld().level().laneAt(0);
        breaker.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(2);
        GameSave save = engine.save().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(level);

        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());
        engine.restartWave();

        assertThat(problem).isEmpty();
        assertThat(loaded.save()).contains(save);
        assertThat(opened.path()).isNotEqualTo(whole.path());
        assertThat(loaded.getGameWorld().level().laneAt(0).path()).isEqualTo(opened.path());
        assertThat(engine.getGameWorld().level().laneAt(0).path()).isEqualTo(whole.path());
    }

    @Test
    void aSaveHoldsNoLaneTurnedOverAndTheWaveSentAfterRunsForwardAsDoesThatWaveRestarted() {
        LevelDefinition level = walledLevelWith(List.of(RoundDefinition.of("weakling"), RoundDefinition.of("weakling")))
                .withCustomEnemies(List.of(WEAKLING));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        Lane forward = engine.getGameWorld().level().laneAt(0);
        engine.nextWave();
        engine.doTick(1);
        engine.getGameWorld().changeEveryLane(Lane::turned);
        engine.getGameWorld().enemies().getEnemies()[0].doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(2);
        Lane leftTurned = engine.getGameWorld().level().laneAt(0);
        GameSave saved = engine.save().orElseThrow();
        engine.getGameWorld().changeEveryLane(Lane::forward);
        GameSave savedForward = engine.save().orElseThrow();
        engine.getGameWorld().changeEveryLane(Lane::turned);

        engine.nextWave();
        engine.doTick(3);
        EnemyMob sent = engine.getGameWorld().enemies().getEnemies()[0];
        engine.getGameWorld().changeEveryLane(Lane::turned);
        engine.restartWave();

        Vec2 entrance = forward.path().points().getFirst();
        Vec2 exit = forward.path().points().getLast();
        assertThat(leftTurned.runsBackwards()).isTrue();
        assertThat(Math.hypot(sent.getX() - entrance.x(), sent.getY() - entrance.y()))
                .isLessThan(Math.hypot(sent.getX() - exit.x(), sent.getY() - exit.y()));
        assertThat(engine.getGameWorld().level().laneAt(0).path()).isEqualTo(forward.path());
        assertThat(saved).isEqualTo(savedForward);
    }

    @Test
    void aSavedBreachInAWallTheLevelHasNotIsNamed() {
        LevelDefinition level = walledLevelWith(List.of(RoundDefinition.of("weakling"))).withCustomEnemies(List.of(WEAKLING));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        GameSave save = engine.save().orElseThrow();

        Optional<String> noWall = engine.restore(save.withBreaches(List.of(new BreachSave(0, new Breach(1, "weakling", new Vec2(0, 0), 0)))));
        Optional<String> noLane = engine.restore(save.withBreaches(List.of(new BreachSave(1, new Breach(0, "weakling", new Vec2(0, 0), 0)))));

        assertThat(noWall).isPresent();
        assertThat(noLane).isPresent();
    }

    @Test
    void noCellAShortcutCrossesIsBuildable() {
        GameEngine engine = FakeGameHost.newBoundEngine();

        engine.loadLevel(walledLevelWith(List.of()));

        assertThat(IntStream.range(0, 5)).noneMatch(y -> engine.cells().at(2, y).buildable());
        assertThat(engine.cells().at(1, 2).buildable()).isTrue();
    }

    /** Which of the level's roads the lanes in play are, by their number among all. */
    private static List<Integer> roadsInPlay(GameEngine engine) {
        LoadedLevel level = engine.getGameWorld().level();
        List<Path> roads = level.roads().stream().map(road -> road.lane().authored()).toList();
        return level.paths().stream().map(lane -> roads.indexOf(lane.lane().authored())).toList();
    }

    /** On a level in two acts whose every open lane sends one enemy that only walks. */
    private static GameEngine engineInTwoActs(int lives) {
        GameEngine engine = FakeGameHost.newBoundEngine(RandomSource.seeded(7));
        engine.loadLevel(LevelFixtures.twoActLevelSending("weakling").withCustomEnemies(List.of(WEAKLING)).withStartingLives(lives));
        return engine;
    }

    @Test
    void theLanesInPlayAreThoseOfTheRoundThatComesAndOfTheRoundThatIsOutUntilTheLevelIsWon() {
        GameEngine engine = engineInTwoActs(1_000);
        List<List<Integer>> waiting = new ArrayList<>();
        List<List<Integer>> out = new ArrayList<>();

        for (int round = 0; round < LevelFixtures.ROADS_OF_ACT_ROUNDS.size(); round++) {
            int sent = 1_000 * round + 1;
            waiting.add(roadsInPlay(engine));
            engine.requestNextWave();
            engine.doTick(sent);
            out.add(roadsInPlay(engine));
            for (int t = sent + 1; t < sent + 900 && engine.getGameWorld().enemies().aliveCount() > 0; t++) {
                engine.doTick(t);
            }
        }

        assertThat(waiting).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS);
        assertThat(out).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS);
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
        assertThat(roadsInPlay(engine)).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.getLast());
    }

    @Test
    void aRoundJumpedToEitherWayOrSkippedToPutsItsLanesInPlay() {
        GameEngine engine = engineInTwoActs(1_000);

        engine.requestJumpToWave(5);
        engine.doTick(1);
        List<Integer> jumpedOn = roadsInPlay(engine);
        engine.requestJumpToWave(2);
        engine.doTick(2);
        List<Integer> jumpedBack = roadsInPlay(engine);
        for (int t = 3; t < 6; t++) {
            engine.requestSkipWave();
            engine.doTick(t);
        }
        List<Integer> skippedOn = roadsInPlay(engine);

        assertThat(jumpedOn).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(4));
        assertThat(jumpedBack).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(1));
        assertThat(engine.waveProgress().index()).isEqualTo(4);
        assertThat(skippedOn).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(3));
    }

    @Test
    void aWaveRestartedAndAGameLoadedStandOnTheLanesOfTheirRoundWhateverWasInPlay() {
        GameEngine engine = engineInTwoActs(1_000);
        engine.requestJumpToWave(3);
        engine.doTick(1);
        playedWave(engine, 2);
        List<Integer> onceTheActWasOver = roadsInPlay(engine);
        GameSave sent = engine.checkpoint().orElseThrow();
        GameEngine loaded = engineInTwoActs(1_000);

        Optional<String> restarted = engine.restartWave();
        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(sent)).save().orElseThrow());

        assertThat(restarted).isEmpty();
        assertThat(problem).isEmpty();
        assertThat(onceTheActWasOver).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(3));
        assertThat(roadsInPlay(engine)).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(2));
        assertThat(roadsInPlay(loaded)).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(2));
    }

    @Test
    void aLevelLostInAnActsLastRoundKeepsThatActsLanes() {
        GameEngine engine = engineInTwoActs(1);
        engine.requestJumpToWave(3);
        engine.doTick(1);

        playedWave(engine, 2);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(roadsInPlay(engine)).isEqualTo(LevelFixtures.ROADS_OF_ACT_ROUNDS.get(2));
    }

    /** Rounds 2 and 5 are the first with a lane that opened, round 3 an act's last and round 4 the next act's first. */
    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5})
    void aWaveReplaysTickForTickFromItsSaveOnEitherSideOfAnOpeningAndOfAnActsBeginning(int round) {
        EnemyDefinition marcher = EnemyDefinition.of("marcher", "Marcher", 400, 7, 1.28f, BodyArchetype.CIRCLE);
        LevelDefinition level = LevelFixtures.twoActLevelSending("4 marcher").withCustomEnemies(List.of(marcher))
                .withStartingCredits(100_000).withStartingLives(1_000);
        GameEngine played = FakeGameHost.newBoundEngine(RandomSource.seeded(7));
        played.loadLevel(level);
        placeTower(played, TowerFactory.Type.SNIPER, 1, 2);
        placeTower(played, TowerFactory.Type.BURST, 3, 2);
        placeTower(played, TowerFactory.Type.MORTAR, 5, 2);
        placeTower(played, TowerFactory.Type.BEACON, 3, 4);
        placeTower(played, TowerFactory.Type.OBELISK, 1, 6);
        placeTower(played, TowerFactory.Type.AERIE, 3, 6);
        placeTower(played, TowerFactory.Type.SCORCHER, 5, 6);
        for (int before = 1; before < round; before++) {
            playedWave(played, 4_000 * before);
        }

        List<String> wentOn = playedWave(played, 4_000 * round);
        GameSave sent = played.checkpoint().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine(RandomSource.seeded(99));
        loaded.loadLevel(level);
        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(sent)).save().orElseThrow());
        List<String> replayed = playedWave(loaded, 50);

        assertThat(problem).isEmpty();
        assertThat(wentOn).hasSizeGreaterThan(10);
        assertThat(replayed).containsExactlyElementsOf(wentOn);
    }

    @Test
    void theCellsOfEveryActsRoadsAndOfALandmarkOnTheBoardAreClosedWhicheverRoundIsPlayed() {
        Landmark onTheBoard = Landmark.at(LandmarkKind.HOUSE, 2, 8).over(2, 1);
        Landmark beyondTheEdge = Landmark.at(LandmarkKind.PEAK, 5, -1);
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoActLevelSending("e")
                .withGround(BoardGround.of(0, GroundMotif.COMB, 0).withLandmarks(List.of(onTheBoard, beyondTheEdge))));
        List<Set<Point>> closed = new ArrayList<>();

        for (int round = 1; round <= LevelFixtures.ROADS_OF_ACT_ROUNDS.size(); round++) {
            engine.requestJumpToWave(round);
            engine.doTick(round);
            closed.add(IntStream.range(0, 7 * 9).mapToObj(cell -> new Point(cell % 7, cell / 7))
                    .filter(cell -> !engine.cells().at(cell.x(), cell.y()).buildable()).collect(Collectors.toSet()));
        }

        Set<Point> roadsAndLandmark = IntStream.range(0, 7 * 9).mapToObj(cell -> new Point(cell % 7, cell / 7))
                .filter(cell -> cell.y() % 2 == 1 || cell.y() == 8 && (cell.x() == 2 || cell.x() == 3)).collect(Collectors.toSet());
        assertThat(closed).containsOnly(roadsAndLandmark);
    }

    @Test
    void aTowerRestsFacingTheSameWayWhicheverRoundItIsBuiltIn() {
        GameEngine first = engineInTwoActs(5);
        GameEngine later = engineInTwoActs(5);
        later.requestJumpToWave(5);
        later.doTick(1);

        double builtFirst = TowerFixtures.sniper(first.getGameWorld(), 3, 8).kind().getTurretAim().currentRadians();
        double builtLater = TowerFixtures.sniper(later.getGameWorld(), 3, 8).kind().getTurretAim().currentRadians();

        assertThat(roadsInPlay(later)).isNotEqualTo(roadsInPlay(first));
        assertThat(builtLater).isEqualTo(builtFirst);
    }

    /** Lanes out along row 0 and back along row 4, the first with a wall that bars a shortcut down column 2: the first act's, then one more that opens, then the next act's. */
    private static LevelDefinition walledLevelInTwoActs() {
        List<Point> outAndBack = List.of(new Point(0, 0), new Point(4, 0), new Point(4, 4), new Point(0, 4));
        PathDefinition walled = PathDefinition.of(outAndBack)
                .withShortcuts(List.of(new ShortcutDefinition(new Point(2, 0), new Point(2, 4))));
        PathDefinition opening = PathDefinition.of(List.of(new Point(0, 6), new Point(4, 6)));
        PathDefinition walledToo = PathDefinition.of(outAndBack)
                .withShortcuts(List.of(new ShortcutDefinition(new Point(2, 0), new Point(2, 4))));
        return LevelDefinition.inActs("Walled Acts", 5, 7, List.of(
                        ActDefinition.of("First", LaneOpening.in(1, walled), LaneOpening.in(2, opening)),
                        ActDefinition.of("Second", LaneOpening.in(3, walledToo))),
                List.of(RoundDefinition.of("weakling"), RoundDefinition.of("weakling", "weakling"), RoundDefinition.of("weakling"),
                        RoundDefinition.of("weakling")))
                .withCustomEnemies(List.of(WEAKLING));
    }

    /** Round {@code round} of {@link #walledLevelInTwoActs} played, the first of its act, with the act's wall brought down in it. */
    private static GameEngine engineWithAWallDownAfterRound(int round) {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(walledLevelInTwoActs());
        engine.requestJumpToWave(round);
        engine.doTick(1);
        engine.nextWave();
        engine.doTick(2);
        EnemyMob breaker = engine.getGameWorld().enemies().getEnemies()[0];
        LaneBreaks.open(engine.getGameWorld(), breaker.accept(mob -> mob), engine.getGameWorld().level().laneAt(0).shortcuts().getFirst());
        breaker.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(3);
        return engine;
    }

    @Test
    void aFallenWallStaysDownWhenALaneOpensInItsActAndNoWallIsDownWhenTheNextActBegins() {
        GameEngine engine = engineWithAWallDownAfterRound(1);
        LoadedLevel withTheLaneOpened = engine.getGameWorld().level();

        playedWave(engine, 100);
        LoadedLevel inTheNextAct = engine.getGameWorld().level();

        assertThat(withTheLaneOpened.pathCount()).isEqualTo(2);
        assertThat(withTheLaneOpened.laneAt(0).breaches()).hasSize(1);
        assertThat(inTheNextAct.pathCount()).isEqualTo(1);
        assertThat(inTheNextAct.laneAt(0).shortcuts()).hasSize(1);
        assertThat(inTheNextAct.laneAt(0).breaches()).isEmpty();
    }

    /** Round 1 is the first act's first, round 3 the second act's. */
    @ParameterizedTest
    @ValueSource(ints = {1, 3})
    void aSavedBreachComesBackOnTheLanesOfTheSavesRoundWhicheverLanesWereInPlay(int round) {
        GameEngine engine = engineWithAWallDownAfterRound(round);
        GameSave save = engine.save().orElseThrow();
        LoadedLevel saved = engine.getGameWorld().level();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(walledLevelInTwoActs());
        loaded.requestJumpToWave(4 - round);
        loaded.doTick(1);

        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());

        assertThat(problem).isEmpty();
        assertThat(save.breaches()).hasSize(1);
        assertThat(loaded.save()).contains(save);
        assertThat(loaded.getGameWorld().level().pathCount()).isEqualTo(saved.pathCount());
        assertThat(loaded.getGameWorld().level().laneAt(0).path()).isEqualTo(saved.laneAt(0).path());
    }

    /** The wall it aimed at as it fell comes down on its next tick, and by then the round it ended is over. */
    @Test
    void anEnemyThatFellAsItsActEndedBringsNoWallDownOnTheNextActsLanes() {
        NearestWallBreakRule breaks = new NearestWallBreakRule();
        EnemyDefinition breaker = EnemyFixtures.simpleDefinition("breaker")
                .withAbilities(List.of(new Ability(AbilityTerm.TOPPLE, new OnDeathTrigger(), new MechanicAction(breaks))))
                .withMechanics(List.of(breaks));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(walledLevelInTwoActs().withCustomEnemies(List.of(WEAKLING, breaker)).withRounds(List.of(
                RoundDefinition.of("weakling"), RoundDefinition.of("breaker", "e"), RoundDefinition.of("weakling"),
                RoundDefinition.of("weakling"))));
        engine.requestJumpToWave(2);
        engine.doTick(1);
        engine.requestNextWave();
        engine.doTick(2);
        engine.doTick(3);
        EnemyMob sent = engine.getGameWorld().enemies().getEnemies()[0];

        sent.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(4);
        boolean overOnItsDeath = engine.isWaveReady();
        engine.doTick(5);
        engine.doTick(6);

        assertThat(sent.validTarget()).isFalse();
        assertThat(overOnItsDeath).isTrue();
        assertThat(engine.getGameWorld().level().pathCount()).isEqualTo(1);
        assertThat(engine.getGameWorld().level().laneAt(0).breaches()).isEmpty();
    }

    @Test
    void enemiesBoundForOneExitAreAsFarAlongAsTheWayTheyHaveLeftAndOneWithAnExitOfItsOwnAsFarAsItWalkedOfItsLane() {
        LevelDefinition level = LevelDefinition.of("Shared Exit", 7, 8, List.of(
                        PathDefinition.of(List.of(new Point(0, 1), new Point(6, 1))),
                        PathDefinition.of(List.of(new Point(6, 4), new Point(6, 1))),
                        PathDefinition.of(List.of(new Point(0, 6), new Point(3, 6)))),
                List.of(RoundDefinition.of("weakling", "weakling", "weakling"))).withCustomEnemies(List.of(WEAKLING));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(level);
        List<Double> lengths = engine.getGameWorld().level().paths().stream()
                .map(lane -> lane.lane().course().orElseThrow().totalLength()).toList();
        engine.nextWave();

        for (int t = 1; t < 40; t++) {
            engine.doTick(t);
        }

        List<DefinedEnemyMob> byLane = Arrays.stream(engine.getGameWorld().enemies().getEnemies())
                .map(enemy -> enemy.accept(EnemyMobVisitor.AS_DEFINED)).sorted(Comparator.comparingInt(DefinedEnemyMob::pathIndex)).toList();
        assertThat(lengths.get(1)).isLessThan(lengths.get(0));
        assertThat(1.0 - byLane.get(0).pathShare()).isCloseTo(byLane.get(0).distanceToExit() / lengths.get(0), within(1e-5));
        assertThat(1.0 - byLane.get(1).pathShare()).isCloseTo(byLane.get(1).distanceToExit() / lengths.get(0), within(1e-5));
        assertThat(1.0 - byLane.get(2).pathShare()).isCloseTo(byLane.get(2).distanceToExit() / lengths.get(2), within(1e-5));
        assertThat(byLane).allMatch(mob -> mob.pathShare() > 0);
    }

    @Test
    void thereIsNoWaveToRestartBeforeTheFirstIsSent() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100));

        assertThat(engine.checkpoint()).isEmpty();
        assertThat(engine.restartWave()).isPresent();
    }

    @Test
    void aSavedGameKeepsWhatEachTowerWasBoughtFor() {
        GameEngine saved = FakeGameHost.newBoundEngine();
        saved.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
        saved.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
        Tower first = placeTower(saved, TowerFactory.Type.OBELISK, 0, 1);
        Tower kept = placeTower(saved, TowerFactory.Type.OBELISK, 1, 1);
        Tower other = placeTower(saved, TowerFactory.Type.OBELISK, 2, 1);
        kept.buyPath(kept.upgradeTree().nodes().getLast());
        saved.getGameWorld().towers().sell(first);
        GameSave save = saved.save().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));

        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());

        assertThat(problem).isEmpty();
        assertThat(loaded.getTowers()).extracting(tower -> tower.record().paid())
                .containsExactly(kept.record().paid(), other.record().paid());
        assertThat(loaded.save()).contains(save);
    }

    @Test
    void aSaveOfATowerPastTheLastGateLoadsWithThatTierOpen() {
        GameEngine saved = FakeGameHost.newBoundEngine();
        saved.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
        Tower grown = placeTower(saved, TowerFactory.Type.SNIPER, 0, 1);
        int last = grown.upgradeTree().tiers().size() - 1;
        grown.earnXp(grown.upgradeTree().tiers().getLast().xp());
        GameSave save = saved.save().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));

        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());

        assertThat(problem).isEmpty();
        Tower back = loaded.getTowers().getFirst();
        assertThat(back.upgradeTree().highestOpenTier(back, loaded.getGameWorld())).isEqualTo(last);
    }

    @Test
    void aSavedGamePutsBackEachMortarsMagazineShellByShell() {
        GameEngine saved = FakeGameHost.newBoundEngine();
        saved.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
        Tower mortar = placeTower(saved, TowerFactory.Type.MORTAR, 2, 1);
        Magazine loadedThen = MagazineFixtures.frontedBy(ShellKind.HEAVY, ShellKind.NORMAL, ShellKind.HEAVY);
        MortarTower.loadMagazine(mortar, loadedThen);
        GameSave save = saved.save().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));

        Optional<String> problem = loaded.restore(GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());

        assertThat(problem).isEmpty();
        assertThat(MortarTower.magazineOf(loaded.getTowers().getFirst())).contains(loadedThen);
    }

    @Test
    void aWaveAskedForWhileOneIsOutIsNotSentOnceThatOneEnds() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000).withStartingLives(1_000));
        engine.requestNextWave();
        engine.doTick(1);

        engine.requestNextWave();
        tickUntilWaveCleared(engine);
        engine.doTick(5000);
        engine.doTick(5001);

        assertThat(engine.isWaveReady()).isTrue();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);
    }

    @Test
    void aWaveSentBetweenTicksInALoadedGameStartsItsClockOnItsFirstTickAsItsRestartDoes() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
        GameSave save = engine.save().orElseThrow();
        engine.doTick(5000);
        engine.restore(save);

        engine.requestSkipWave();
        engine.applyRequests();
        engine.doTick(5001);
        int skippedTo = engine.getGameWorld().waves().tickOfWave(5001);
        engine.restartWave();
        engine.requestNextWave();
        engine.doTick(5002);
        int restarted = engine.getGameWorld().waves().tickOfWave(5002);

        assertThat(List.of(skippedTo, restarted)).containsOnly(0);
    }

    @Test
    void aMortarBoughtForOnTheTickAWaveIsSentHoldsTheSameShellsInTheWaveAndInItsCheckpoint() {
        int nodes = TowerFixtures.mortar(WorldFixtures.newWorld(), 0, 0).upgradeTree().nodes().size();
        for (int i = 0; i < nodes; i++) {
            GameEngine played = FakeGameHost.newBoundEngine(RandomSource.seeded(1));
            played.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
            played.getGameWorld().playtestRules().setUpgradeGatesIgnored(true);
            Tower mortar = placeTower(played, TowerFactory.Type.MORTAR, 2, 1);
            UpgradeNode bought = mortar.upgradeTree().nodes().get(i);
            mortar.buyPath(bought);
            played.nextWave();
            GameEngine loaded = FakeGameHost.newBoundEngine(RandomSource.seeded(2));
            loaded.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100_000));
            loaded.restore(played.checkpoint().orElseThrow());
            loaded.nextWave();

            played.doTick(1);
            loaded.doTick(1);

            assertThat(MortarTower.magazineOf(loaded.getTowers().getFirst())).as(bought.id())
                    .isEqualTo(MortarTower.magazineOf(mortar));
        }
    }

    @Test
    void aStatusATowerHoldsEndsWithTheWaveHoweverLongItHadLeft() {
        GameEngine engine = FakeGameHost.newBoundEngine(() -> 0.99);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        Tower sniper = placeSniper(engine, 0, 0);
        engine.nextWave();
        sniper.receiveStatus(TowerStatus.timed(TowerTerm.HASTE, TowerModifiers.attackSpeed(1f), 1_000_000));
        engine.doTick(1);
        boolean heldInTheWave = sniper.liveReadout().conditions().stream().anyMatch(state -> state.term() == TowerTerm.HASTE);

        tickUntilWaveCleared(engine);

        assertThat(heldInTheWave).isTrue();
        assertThat(sniper.liveReadout().conditions()).noneMatch(state -> state.term() == TowerTerm.HASTE);
    }

    @Test
    void aWaveEndsWithEveryZoneFadingAndStartsOnBareGround() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100));
        engine.nextWave();
        Zone zone = Zone.haste(10, 10, 10f, 1_000_000, ZoneOwner.nobody());
        engine.getGameWorld().zones().add(zone);
        float fullLife = zone.lifeLeft();

        tickUntilWaveCleared(engine);
        engine.doTick(5000);
        float clearing = zone.lifeLeft();
        engine.nextWave();

        assertThat(clearing).isLessThan(fullLife);
        assertThat(engine.getGameWorld().zones().zones()).isEmpty();
    }

    @Test
    void aWaveStartsOutOfTheDaylightOfTheTickBefore() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(CHECKPOINT_WAVES, 100));
        engine.getGameWorld().daylight().add(10, 10, 100);

        engine.nextWave();

        assertThat(engine.getGameWorld().daylight().covers(10, 10)).isFalse();
    }

    @Test
    void aWaveStartsWithEveryTowerThawedHoweverItWasFrozen() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("plain")), 100)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("plain"))));
        TowerFreezes freezes = engine.getGameWorld().towerFreezes();
        freezeEveryWay(freezes);
        List<Boolean> before = frozenEachWay(freezes);

        engine.nextWave();

        assertThat(before).containsExactly(true, true, true);
        assertThat(frozenEachWay(freezes)).containsExactly(false, false, false);
    }

    @Test
    void reloadingALevelThawsTheTowersOfThePreviousLevelHoweverTheyWereFrozen() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        TowerFreezes freezes = engine.getGameWorld().towerFreezes();
        freezeEveryWay(freezes);
        List<Boolean> before = frozenEachWay(freezes);

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(before).containsExactly(true, true, true);
        assertThat(frozenEachWay(freezes)).containsExactly(false, false, false);
    }

    @Test
    void reloadingALevelEndsABossStandstill() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        boolean before = standsStillForABoss(engine);

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(before).isTrue();
        assertThat(engine.getGameWorld().phaseTurn().isOn()).isFalse();
    }

    @Test
    void aRoundSkippedOrJumpedFromEndsABossStandstill() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker"), RoundDefinition.of("walker")), 100));
        boolean beforeTheSkip = standsStillForABoss(engine);

        engine.requestSkipWave();
        engine.applyRequests();
        boolean skipped = engine.getGameWorld().phaseTurn().isOn();
        boolean beforeTheJump = standsStillForABoss(engine);
        engine.requestJumpToWave(3);
        engine.applyRequests();

        assertThat(beforeTheSkip).isTrue();
        assertThat(skipped).isFalse();
        assertThat(beforeTheJump).isTrue();
        assertThat(engine.getGameWorld().phaseTurn().isOn()).isFalse();
    }

    /** Brings a boss on and hurts it into its next phase; whether the game stands still for that. */
    private static boolean standsStillForABoss(GameEngine engine) {
        DefinedEnemyMob boss = EnemyFixtures.liveMob(engine.getGameWorld(), EnemyFixtures.simpleDefinition("boss")
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())));
        engine.doTick(1);
        boss.doDamage(Damage.physical(boss.getHealth() / 2));
        engine.doTick(2);
        return engine.getGameWorld().phaseTurn().isOn();
    }

    @Test
    void jumpingToAWaveClearsTheBoardAndMakesItTheNextToStart() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("2 walker"), RoundDefinition.of("3 walker")), 100));
        engine.nextWave();

        int next = engine.requestJumpToWave(3);
        engine.applyRequests();
        boolean started = engine.nextWave();

        assertThat(next).isEqualTo(3);
        assertThat(started).isTrue();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(3);
        assertThat(engine.getGameWorld().enemies().aliveCount()).isEqualTo(3);
    }

    @Test
    void reloadingALevelRemovesTowersLeftFromThePreviousLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));
        assertThat(engine.cells().at(0, 0).hasTower()).isTrue();

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.getGameWorld().towers().all()).isEmpty();
        assertThat(engine.cells().at(0, 0).hasTower()).isFalse();
    }

    @Test
    void reloadingALevelClearsEnemiesStillAliveFromThePreviousLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        assertThat(engine.getGameWorld().enemies().getEnemies()).isNotEmpty();

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.getGameWorld().enemies().getEnemies()).isEmpty();
    }

    @Test
    void reloadingALevelClearsProjectilesStillInFlightFromThePreviousLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.getGameWorld().projectiles().add(new CannonballProjectile(0, 0, 1000, 0, 1f, (_, _, _) -> {
        }));
        assertThat(engine.getGameWorld().projectiles().getProjectiles()).isNotEmpty();

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.getGameWorld().projectiles().getProjectiles()).isEmpty();
    }

    @Test
    void aProjectileAdvancesOnATickBetweenEnemiesAndTowersMoving() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        CannonballProjectile shell = new CannonballProjectile(0, 0, 100, 0, 10f, (_, _, _) -> {
        });
        engine.getGameWorld().projectiles().add(shell);

        engine.doTick(1);

        assertThat(shell.getX()).isEqualTo(10.0);
    }

    @Test
    void reloadingALevelClearsTheZonesOfThePreviousLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.getGameWorld().zones().add(new Zone(ZoneKind.TAR, 0, 0, 50, 100, ZonePulse.of(100), ZoneOwner.nobody()));

        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));

        assertThat(engine.getGameWorld().zones().zones()).isEmpty();
    }

    @Test
    void aZoneAgesOnEveryTickOfTheEngine() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.getGameWorld().zones().add(new Zone(ZoneKind.TAR, 0, 0, 50, 2, ZonePulse.of(100), ZoneOwner.nobody()));

        engine.doTick(1);
        int afterOneTick = engine.getGameWorld().zones().zones().size();
        engine.doTick(2);

        assertThat(afterOneTick).isEqualTo(1);
        assertThat(engine.getGameWorld().zones().zones()).isEmpty();
    }

    @Test
    void reloadingALevelReseedsCreditsAndLivesFromTheNewLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(0), BoardFixtures.cellCenter(0));

        LevelDefinition next = LevelDefinition.of("Next", 5, 5, List.of(PathDefinition.of(LevelFixtures.STRAIGHT_PATH)), List.of())
                .withStartingCredits(75)
                .withStartingLives(3);
        engine.loadLevel(next);

        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(75);
        assertThat(engine.getGameWorld().economy().getLives()).isEqualTo(3);
    }

    @Test
    void reloadingALevelRewindsTheWaveCounterAndReArmsTheFirstWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);

        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));

        assertThat(engine.getCurrentWaveIndex()).isEqualTo(0);
        assertThat(engine.isWaveReady()).isTrue();
    }

    @Test
    void aWaveRequestedButNotYetStartedDoesNotCarryIntoTheNextLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.requestNextWave();

        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));

        assertThat(engine.doTick(1)).isFalse();
        assertThat(engine.getCurrentWaveIndex()).isZero();
    }

    @Test
    void loadingASmallerLevelWithACellHighlightedFromTheBiggerOneDoesNotCrash() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(), 100));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.highlightCell(BoardFixtures.cellCenter(18), BoardFixtures.cellCenter(14));

        assertThatCode(() -> engine.loadLevel(LevelFixtures.levelWith(List.of(), 100)))
                .doesNotThrowAnyException();
        assertThatCode(() -> engine.doTick(1)).doesNotThrowAnyException();
    }

    @Test
    void loadingASmallerLevelClearsTowersAgainstTheOldBoardRatherThanTheNewOne() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(), 100));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(18), BoardFixtures.cellCenter(14));
        assertThat(engine.cells().at(18, 14).hasTower()).isTrue();

        assertThatCode(() -> engine.loadLevel(LevelFixtures.levelWith(List.of(), 100)))
                .doesNotThrowAnyException();
    }

    @Test
    void enemiesSpawnedWhileTheNextWaveWaitsHoldItBackUntilTheyAreGone() {
        EnemyDefinition post = EnemyDefinition.of("post", "Post", 100, 1, 0f, BodyArchetype.SQUARE);
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100)
                .withCustomEnemies(List.of(post)));
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        dev.spawnWave("post", Rank.GRUNT, 0);

        dev.runPending();
        engine.applyRequests();
        boolean readyWhileHeld = engine.isWaveReady();
        dev.killAll();
        dev.runPending();
        engine.doTick(1);

        assertThat(readyWhileHeld).isFalse();
        assertThat(engine.isWaveReady()).isTrue();
        assertThat(engine.getCurrentWaveIndex()).isZero();
    }

    @Test
    void anEnemyFromTheSpawnBoxThatLeaksCostsNoLife() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        int initialLives = engine.getGameWorld().economy().getLives();
        dev.spawnWave("walker", Rank.GRUNT, 0);

        dev.runPending();
        for (int t = 1; t <= 200; t++) {
            engine.doTick(t);
        }

        assertThat(engine.getGameWorld().enemies().aliveCount()).as("enemies still walking").isZero();
        assertThat(engine.getGameWorld().economy().getLives()).isEqualTo(initialLives);
    }

    @Test
    void debugSkippingAWaveClearsItAndStartsTheNextOneImmediately() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("walker"),
                        RoundDefinition.of("walker")), 100));
        engine.nextWave();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);

        engine.requestSkipWave();
        engine.applyRequests();

        assertThat(engine.getCurrentWaveIndex()).isEqualTo(2);
        assertThat(engine.getGameWorld().enemies().getEnemies()).isNotEmpty(); // the 2nd wave's own enemies
        assertThat(engine.isWaveReady()).isFalse();
    }

    @Test
    void debugSkippingTheFinalWaveClearsTheBoardAndWinsTheLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        assertThat(engine.getGameWorld().enemies().getEnemies()).isNotEmpty();

        engine.requestSkipWave();
        engine.applyRequests();

        assertThat(engine.getGameWorld().enemies().getEnemies()).isEmpty();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
    }

    @Test
    void debugSkippingAWaveCostsNoLivesAndPaysNoCredits() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100));
        engine.nextWave();
        int livesBefore = engine.getGameWorld().economy().getLives();
        int creditsBefore = engine.getGameWorld().economy().getCredits();

        engine.requestSkipWave();
        engine.applyRequests();

        assertThat(engine.getGameWorld().economy().getLives()).isEqualTo(livesBefore);
        assertThat(engine.getGameWorld().economy().getCredits()).isEqualTo(creditsBefore);
    }

    @Test
    void killingTheLastWavesLastEnemyWinsTheLevel() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(WEAKLING)));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        int livesBefore = engine.getGameWorld().economy().getLives();

        engine.nextWave();
        tickUntilOver(engine, 60);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.WON);
        assertThat(engine.getGameWorld().economy().getLives()).isEqualTo(livesBefore);
    }

    @Test
    void killingTheLastWavesLastEnemyDoesNotWinWhileItsOnDeathSpawnIsStillToCome() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition mother = EnemyDefinition.of("mother", "Mother", 1, 7, 1.28f, BodyArchetype.CIRCLE)
                .withAbilities(EnemyFixtures.definitionThatSpawns("mother", "child").abilities());
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("mother")), 100)
                .withCustomEnemies(List.of(mother, EnemyFixtures.simpleDefinition("child"))));
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(2), BoardFixtures.cellCenter(1));
        engine.nextWave();
        EnemyMob killed = engine.getGameWorld().enemies().getEnemies()[0];

        for (int t = 1; t < 60 && !killed.isDead(); t++) {
            engine.doTick(t);
        }

        assertThat(killed.isDead()).isTrue();
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.PLAYING);
        assertThat(engine.getGameWorld().enemies().aliveCount()).isEqualTo(1);
    }

    @Test
    void aRoundEndsOnTheTickAMobFallsWithAllItCalled() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition caller = EnemyFixtures.simpleDefinition("caller").withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnceTrigger(1), new SpawnEnemiesAction("called", 2, false)),
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new FellCalledAction())));
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("caller"), RoundDefinition.of("caller")), 100)
                .withCustomEnemies(List.of(caller, EnemyFixtures.simpleDefinition("called"))));
        engine.nextWave();
        EnemyMob mob = engine.getGameWorld().enemies().getEnemies()[0];
        int tick = 0;
        while (engine.getGameWorld().enemies().aliveCount() < 3) {
            engine.doTick(++tick);
        }

        mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        engine.doTick(++tick);

        assertThat(engine.isWaveReady()).isTrue();
    }

    @Test
    void clearingAWaveThatIsNotTheLastReArmsTheNextInsteadOfWinning() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("walker"), RoundDefinition.of("walker")), 100));

        engine.nextWave();
        for (int t = 1; t <= 200 && !engine.isWaveReady(); t++) {
            engine.doTick(t);
        }

        assertThat(engine.isWaveReady()).isTrue();
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.PLAYING);
    }

    @Test
    void losingTheLastLifeLosesTheLevelBeforeItsLastWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(
                List.of(RoundDefinition.of("walker"), RoundDefinition.of("walker")), 100)
                .withStartingLives(1));

        engine.nextWave();
        tickUntilOver(engine, 200);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);
    }

    @Test
    void theLastEnemyLeakingTheLastLifeLosesRatherThanWins() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100)
                .withStartingLives(1));

        engine.nextWave();
        tickUntilOver(engine, 200);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
    }

    @Test
    void anEnemyThatTakesEveryLifeLosesTheLevelWhenItLeaksWithLivesToSpare() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyDefinition fatal = WEAKLING.withLeakCost(LeakCost.LEVEL);
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("weakling"),
                        RoundDefinition.of("weakling")), 100)
                .withCustomEnemies(List.of(fatal)));

        engine.nextWave();
        tickUntilOver(engine, 200);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
    }

    @Test
    void aGameSavedBetweenRoundsLoadsIntoAnotherEngineWithTheSameTowersEconomyAndNextWave() {
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker"), RoundDefinition.of("walker")), 100_000);
        GameEngine saved = FakeGameHost.newBoundEngine();
        saved.loadLevel(level);
        saved.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        saved.mouseClicked(BoardFixtures.cellCenter(1), BoardFixtures.cellCenter(1));
        saved.startPlacing(TowerFactory.Type.BURST, BurstTower.RANGE);
        saved.mouseClicked(BoardFixtures.cellCenter(1), BoardFixtures.cellCenter(3));
        Tower burst = towerOfType(saved, TowerFactory.Type.BURST);
        burst.earnXp(1_000_000);
        burst.buyPath(burst.upgradeTree().nodes().getLast());
        saved.requestJumpToWave(3);
        saved.applyRequests();
        GameSave save = saved.save().orElseThrow();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(level);

        Optional<String> problem = loaded.restore(
                GameSaveText.read(GameSaveText.write(save)).save().orElseThrow());

        assertThat(problem).isEmpty();
        assertThat(loaded.save()).contains(save);
        assertThat(loaded.getCurrentWaveIndex()).isEqualTo(2);
        assertThat(loaded.getTowers()).extracting(Tower::getSellPrice)
                .containsExactlyElementsOf(saved.getTowers().stream().map(Tower::getSellPrice).toList());
        assertThat(loaded.getGameWorld().playtestRules().upgradeGatesIgnored()).isFalse();
    }

    @Test
    void aSaveNamingAnUpgradeTheTreeNoLongerHasLoadsTheRestAndNamesWhatItCouldNotRebuild() {
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100_000);
        GameEngine saved = FakeGameHost.newBoundEngine();
        saved.loadLevel(level);
        saved.startPlacing(TowerFactory.Type.BURST, BurstTower.RANGE);
        saved.mouseClicked(BoardFixtures.cellCenter(1), BoardFixtures.cellCenter(3));
        Tower burst = towerOfType(saved, TowerFactory.Type.BURST);
        burst.earnXp(1_000_000);
        List<UpgradeNode> chain = burst.upgradeTree().nodes().stream().map(node -> burst.upgradeTree().pathTo(node))
                .filter(path -> path.size() > 1).findFirst().orElseThrow();
        burst.buyPath(chain.getLast());
        GameSave save = saved.save().orElseThrow();
        TowerSave tower = save.towers().getFirst();
        List<String> renamed = tower.nodes().stream()
                .map(id -> id.equals(chain.getFirst().id()) ? "renamed.node" : id).toList();
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(level);

        Optional<String> problem = loaded.restore(GameSave.of(save.level(), save.nextWave(), save.economy(),
                List.of(TowerSave.of(tower.type(), tower.cell(), renamed, tower.tally()))));

        assertThat(problem).hasValueSatisfying(text -> assertThat(text).contains("renamed.node")
                .contains(chain.getLast().id()));
        assertThat(loaded.getTowers()).singleElement().satisfies(rebuilt -> assertThat(rebuilt.upgrades().owns(
                chain.getLast().id())).isFalse());
    }

    @Test
    void underTheRuleATowerCastsOnEnemiesNoWaveSent() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("still")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("still"))));
        SpellAim own = SpellAim.at(new Vec2(BoardFixtures.cellCenter(4), BoardFixtures.cellCenter(4)));
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0).aimingItselfAt(own);
        engine.getGameWorld().towers().add(FakeTower.casting(engine.getGameWorld(), 2, 2, caster));
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(true);
        EnemyFixtures.plainMob(engine.getGameWorld(), 100, 0);

        engine.applyRequests();
        engine.doTick(1);

        assertThat(caster.casts()).containsExactly(own);
    }

    @Test
    void inPlayATowerWhoseSpellIsReadyCastsNothingByItselfOverAWholeWave() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("2 plain")), 1000)
                .withCustomEnemies(List.of(EnemyFixtures.simpleDefinition("plain"))));
        SpellAim own = SpellAim.at(new Vec2(BoardFixtures.cellCenter(4), BoardFixtures.cellCenter(4)));
        FakeSpellCaster caster = FakeSpellCaster.readySince(AimShape.CIRCLE, 0).aimingItselfAt(own);
        engine.getGameWorld().towers().add(FakeTower.casting(engine.getGameWorld(), 2, 2, caster));

        engine.nextWave();
        tickUntilWaveCleared(engine);

        assertThat(caster.casts()).isEmpty();
        assertThat(caster.offer().ready()).isTrue();
    }

    @Test
    void aSaveNamingACellOffTheBoardLoadsTheRestAndNamesTheTowerItCouldNotRebuild() {
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100);
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(level);
        TowerTally untried = TowerTally.of(0, 0L, 0);

        Optional<String> problem = loaded.restore(GameSave.of(level.name(), 1, new EconomyState(50, 0, 5), List.of(
                TowerSave.of(TowerFactory.Type.SNIPER, new Point(99, 1), List.of(), untried),
                TowerSave.of(TowerFactory.Type.SNIPER, new Point(1, 1), List.of(), untried))));

        assertThat(problem).hasValueSatisfying(text -> assertThat(text).contains("99,1"));
        assertThat(loaded.getTowers()).hasSize(1);
        assertThat(loaded.getGameWorld().economy().getCredits()).isEqualTo(50);
        assertThat(loaded.getGameWorld().playtestRules().upgradeGatesIgnored()).isFalse();
    }

    @Test
    void aSaveWithTwoTowersOnOneCellKeepsTheFirstAsSavedAndNamesTheSecond() {
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker"),
                RoundDefinition.of("walker")), 100);
        GameEngine loaded = FakeGameHost.newBoundEngine();
        loaded.loadLevel(level);
        TowerTally first = TowerTally.of(10, 100L, 1);

        Optional<String> problem = loaded.restore(GameSave.of(level.name(), 1, new EconomyState(50, 0, 5), List.of(
                TowerSave.of(TowerFactory.Type.SNIPER, new Point(1, 1), List.of(), first).withPaid(77),
                TowerSave.of(TowerFactory.Type.BURST, new Point(1, 1), List.of(), TowerTally.of(999, 9999L, 9))
                        .withPaid(5))));

        assertThat(problem).hasValueSatisfying(text -> assertThat(text).contains("1,1"));
        assertThat(loaded.getTowers()).singleElement().satisfies(tower -> {
            assertThat(tower.getType()).isEqualTo(TowerFactory.Type.SNIPER);
            assertThat(tower.record().tally()).isEqualTo(first);
            assertThat(tower.record().paid()).isEqualTo(77);
        });
    }

    @Test
    void nothingThatHappensAfterALostLevelChangesItsResult() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.twoPathLevelWith(List.of(RoundDefinition.of("weakling", "weakling"),
                        RoundDefinition.of("weakling", "weakling")))
                .withStartingCredits(100_000)
                .withCustomEnemies(List.of(WEAKLING)));
        Tower tower = placeTower(engine, TowerFactory.Type.MORTAR, 2, 1);
        engine.nextWave();
        int tick = 0;
        while (tick < 200 && engine.getGameWorld().projectiles().getProjectiles().isEmpty()) {
            engine.doTick(++tick);
        }
        Optional<LevelResult> resultInPlay = engine.result();
        loseLevel(engine, ++tick);
        LevelResult resultAtEnd = engine.result().orElseThrow();
        EconomyState economyAtEnd = engine.getGameWorld().economy().state();
        TowerTally tallyAtEnd = tower.record().tally();
        Optional<GameSave> checkpointAtEnd = engine.checkpoint();
        int aliveAtEnd = engine.getGameWorld().enemies().aliveCount();
        long leaksAtEnd = engine.getGameWorld().enemies().leaks();

        engine.requestNextWave();
        boolean waveStarted = false;
        for (int until = tick + 400; tick < until;) {
            waveStarted |= engine.doTick(++tick);
        }
        engine.startPlacing(TowerFactory.Type.SNIPER, SniperTower.RANGE);
        engine.mouseClicked(BoardFixtures.cellCenter(3), BoardFixtures.cellCenter(1));

        assertThat(aliveAtEnd).isEqualTo(2);
        assertThat(engine.getGameWorld().enemies().aliveCount()).isZero();
        assertThat(engine.getGameWorld().enemies().leaks() - leaksAtEnd).as("one shot, one escaped").isEqualTo(1);
        assertThat(resultInPlay).isEmpty();
        assertThat(engine.result()).contains(resultAtEnd);
        assertThat(resultAtEnd.headline().left()).isEqualTo(economyAtEnd);
        assertThat(engine.getGameWorld().economy().state()).isEqualTo(economyAtEnd);
        assertThat(tower.record().tally()).isEqualTo(tallyAtEnd);
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
        assertThat(waveStarted).isFalse();
        assertThat(engine.getCurrentWaveIndex()).isEqualTo(1);
        assertThat(engine.checkpoint()).isEqualTo(checkpointAtEnd);
        assertThat(engine.save()).isEmpty();
        assertThat(engine.cells().at(3, 1).hasTower()).isFalse();
    }

    @Test
    void theLastKillsTowerAndBossAreInTheResultAsTheTowersPanelShowsThem() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("warlord")), 100_000)
                .withCustomRankedEnemies(List.of(RankedEnemy.unique(EnemyFixtures.simpleDefinition("warlord")
                        .withHealthAndPrice(1, 5).withBossScore(new BossScore(100)), 10))));
        Tower tower = placeSniper(engine, 1, 1);
        engine.nextWave();
        int scoreBefore = engine.getGameWorld().economy().getScore();
        int tick = 0;

        while (tick < 500 && !engine.outcome().isOver()) {
            engine.doTick(++tick);
        }

        LevelResult result = engine.result().orElseThrow();
        TowerInspection panel = tower.inspect();
        int scored = engine.getGameWorld().economy().getScore() - scoreBefore;
        assertThat(result.won()).isTrue();
        assertThat(panel.feats().kills()).isEqualTo(1);
        assertThat(panel.feats().damageDealt()).isPositive();
        assertThat(result.towers()).singleElement()
                .returns(panel.feats().damageDealt(), TypeTotals::damage).returns(panel.feats().kills(), TypeTotals::kills);
        assertThat(result.mvp()).get()
                .returns(panel.feats().damageDealt(), BestTower::damage).returns(panel.feats().kills(), BestTower::kills);
        assertThat(result.bosses()).singleElement()
                .returns(BossRow.End.KILLED, BossRow::end).returns(scored, BossRow::score);
    }

    @Test
    void aTowerStartsNoShotOnceTheLevelIsOver() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        EnemyMob target = spawnOnly(engine, EnemyDefinition.of("giant", "Giant", 1_000_000, 1, 0.3f, BodyArchetype.CIRCLE));
        int fullHealth = target.getHealth();
        placeSniper(engine, 1, 1);
        int tick = 0;
        while (tick < 200 && target.getHealth() == fullHealth) {
            engine.doTick(++tick);
        }
        loseLevel(engine, ++tick);
        for (int landed = tick + 20; tick < landed;) {
            engine.doTick(++tick);
        }
        int healthOnceLanded = target.getHealth();

        for (int until = tick + 100; tick < until;) {
            engine.doTick(++tick);
        }

        assertThat(target.isDead()).isFalse();
        assertThat(healthOnceLanded).isLessThan(fullHealth);
        assertThat(target.getHealth()).isEqualTo(healthOnceLanded);
    }

    /** Takes every life left, so that {@code tick} decides the level. */
    private static void loseLevel(GameEngine engine, int tick) {
        EconomyLedger economy = engine.getGameWorld().economy();
        economy.apply(EconomyDelta.leak(0, economy.getLives()));
        engine.doTick(tick);
        assertThat(engine.outcome()).isEqualTo(LevelOutcome.LOST);
    }

    @Test
    void reloadingAnEndedLevelPlaysAgain() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        LevelDefinition level = LevelFixtures.levelWith(List.of(RoundDefinition.of("walker")), 100);
        engine.loadLevel(level);
        engine.nextWave();
        engine.requestSkipWave();
        engine.applyRequests();

        engine.loadLevel(level);

        assertThat(engine.outcome()).isEqualTo(LevelOutcome.PLAYING);
        assertThat(engine.result()).isEmpty();
        assertThat(engine.getGameWorld().economy().doPay(1)).isTrue();
        assertThat(engine.nextWave()).isTrue();
    }

    @Test
    void retryingALostWavePutsBackItsTowersAndCountsAgain() {
        GameEngine engine = engineAfterAWave(7);
        GameSave beforeSending = engine.save().orElseThrow();
        engine.nextWave();
        loseLevel(engine, 3001);

        Optional<String> problem = engine.restartWave();

        assertThat(problem).isEmpty();
        assertThat(engine.result()).isEmpty();
        assertThat(engine.save()).contains(beforeSending);
        assertThat(engine.getGameWorld().economy().doPay(1)).isTrue();
    }

    private static Tower placeSniper(GameEngine engine, int cellX, int cellY) {
        return placeTower(engine, TowerFactory.Type.SNIPER, cellX, cellY);
    }

    private static Tower placeTower(GameEngine engine, TowerFactory.Type type, int cellX, int cellY) {
        engine.startPlacing(type, 0f);
        engine.mouseClicked(BoardFixtures.cellCenter(cellX), BoardFixtures.cellCenter(cellY));
        return engine.cells().at(cellX, cellY).tower().orElseThrow();
    }

    /** Ticks past the wave's last walk, killed or leaked, capped so a stuck wave fails fast. */
    private static void tickUntilWaveCleared(GameEngine engine) {
        for (int t = 2; t < 2000 && engine.getGameWorld().enemies().aliveCount() > 0; t++) {
            engine.doTick(t);
        }
        assertThat(engine.getGameWorld().enemies().aliveCount()).as("enemies still walking").isZero();
    }

    @Test
    void anEnemyHealthPercentScalesEveryEnemyTheNextRoundBrings() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(RoundDefinition.of("2 walker")), 100));
        engine.getGameWorld().playtestRules().setEnemyHealthPercent(150);

        engine.nextWave();

        assertThat(engine.getGameWorld().enemies().getEnemies())
                .extracting(EnemyMob::getHealth)
                .containsOnly(DamageUnits.ofPoints(Math.round(EnemyCatalog.builtIn().get("walker").baseHealth() * 1.5f)));
    }

    @Test
    void aTowersHitOnAnObservedEnemyIsNamedAfterTheTowerAndItsCell() {
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.biggerLevelWith(List.of(RoundDefinition.of(WEAKLING.id())), 1000)
                .withCustomEnemies(List.of(WEAKLING)));
        Tower tower = placeTower(engine, TowerFactory.Type.SNIPER, 1, 1);
        engine.nextWave();
        DefinedEnemyMob mob = engine.getGameWorld().enemies().getEnemies()[0].accept(defined -> defined);

        List<String> lines;
        try (CapturedLog log = new CapturedLog(EnemyObservation.class)) {
            engine.getGameWorld().enemyObservation().observe(mob, "test");
            tickUntilWaveCleared(engine);
            lines = log.atLevel(Level.INFO).stream().map(ILoggingEvent::getFormattedMessage).toList();
        }

        assertThat(lines).anyMatch(line -> line.contains(" HIT from=" + tower.displayName() + "@1,1 "));
    }

    @Test
    void anEnemyFromTheSpawnBoxThatHatchesPassesItsTraceToItsHatchlingInTheSameTick() {
        EnemyDefinition hatchling = EnemyDefinition.of("hatchling", "Hatchling", 100, 1, 0f, BodyArchetype.CIRCLE);
        EnemyDefinition egg = EnemyDefinition.of("egg", "Egg", 100, 1, 0f, BodyArchetype.CIRCLE).withAbilities(
                List.of(new Ability(AbilityTerm.HATCH, new OnceTrigger(5), new SpawnEnemiesAction("hatchling", 1, true))));
        GameEngine engine = FakeGameHost.newBoundEngine();
        engine.loadLevel(LevelFixtures.levelWith(List.of(), 100).withCustomEnemies(List.of(egg, hatchling)));
        DevControls dev = new DevControls(engine.getGameWorld(), engine::cellHighlight, engine::roundsBefore);
        dev.setObserveSpawns(true);
        dev.spawnWave("egg", Rank.GRUNT, 0);

        List<String> lines;
        try (CapturedLog log = new CapturedLog(EnemyObservation.class)) {
            dev.runPending();
            for (int t = 1; t <= 20; t++) {
                engine.doTick(t);
            }
            lines = log.atLevel(Level.INFO).stream().map(ILoggingEvent::getFormattedMessage).toList();
        }

        String eggStart = lines.stream().filter(line -> line.contains("START via=spawn-box")).findFirst().orElseThrow();
        String eggId = traceField(eggStart, 2);
        String hatchlingStart = lines.stream().filter(line -> line.contains("START via=hatched-from:" + eggId))
                .findFirst().orElseThrow();
        String eggEnd = lines.stream().filter(line -> traceField(line, 2).equals(eggId) && line.contains(" END "))
                .findFirst().orElseThrow();
        assertThat(eggEnd).contains("END hatched-into:" + traceField(hatchlingStart, 2));
        assertThat(traceField(hatchlingStart, 1)).isEqualTo(traceField(eggEnd, 1)).isNotEqualTo("t=0");
    }

    /** The {@code index}-th space-separated field of a trace line: {@code 1} its tick, {@code 2} its enemy's id. */
    private static String traceField(String traceLine, int index) {
        return traceLine.split(" ")[index];
    }

    /** Freezes one tower picked, those near the corner, and all that light others. */
    private static void freezeEveryWay(TowerFreezes freezes) {
        freezes.freeze(PICKED, TowerFreeze.onPicked(0, 0, 0, 1_000_000));
        freezes.freezeAround(TowerFreeze.around(0, 0, 10f, 0, 1_000_000));
        freezes.blackouts().putOut(1L, 0, 0, 1_000_000);
    }

    /** Whether a tower far off that was picked, one near the corner, and one that lights others is frozen. */
    private static List<Boolean> frozenEachWay(TowerFreezes freezes) {
        return List.of(freezes.isFrozen(PICKED, 500, 500, 5), freezes.isFrozen(AttackOrigin.fresh(), 0, 0, 5),
                freezes.blackouts().isDark(AttackOrigin.fresh(), 500, 500, 5));
    }
}
