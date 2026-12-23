package td.tower.sniper;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.Effect;
import td.effect.EffectDynamics;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.stat.DisruptionPenalty;
import td.term.TermText;
import td.tower.ComposedTower;
import td.tower.TowerModifiers;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.proc.Proc;
import td.tower.proc.ProcPayload;
import td.tower.targeting.ExecuteThreshold;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** How what a mechanic asks for plays out on the board: a hop, a Bleed, an execution, a Grudge across waves. */
class SniperFlightsTest {

    private static final float HOP_REACH_CELLS = 3f;
    /** Ticks enough for a shot and its hops to land, and fewer than the Sniper's wait before its next shot. */
    private static final int SETTLING_TICKS = 20;

    /** Hops once on every crit, as far as {@link #HOP_REACH_CELLS}. */
    private static final class HopOnCrit implements SniperMechanic {

        @Override
        public void react(ShotResult result, ShotActions actions) {
            if (result.critical()) {
                actions.ricochet(result.target(), Ricochet.onCrit(HOP_REACH_CELLS, 1f, 1));
            }
        }

        @Override
        public TermText describe() {
            return TermText.of("hops on a crit");
        }
    }

    /** Ticks the tower once at {@code from}; the next tick. */
    private static int ticks(ComposedTower<SniperTower> tower, int from) {
        tower.beginTick(from);
        tower.doTick(from);
        return from + 1;
    }

    @Test
    void aCritHopsOnceWhenItArrivesToAnEnemyBesideItForTheShotsDamageAndTheHopMayCrit() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(world, 3, 3, HopOnCrit::new);
        float edge = tower.getRangeReal() * 0.85f;
        FakeEnemyMob aimed = FakeEnemyMob.at(tower.getX() + edge, tower.getY()).withProgression(900);
        aimed.landEveryHitCritical();
        float cell = world.getBoard().scale();
        FakeEnemyMob other = FakeEnemyMob.at(aimed.getX() - Math.round((HOP_REACH_CELLS - 1) * cell), aimed.getY());
        FakeEnemyMob outOfRange = FakeEnemyMob.at(aimed.getX() + Math.round((HOP_REACH_CELLS + 2) * cell), aimed.getY());
        world.enemies().setEnemies(new EnemyMob[]{aimed, other, outOfRange});
        int tick = 1;
        while (aimed.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }
        boolean hopArrivedWithTheShot = !other.hits().isEmpty();

        while (other.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }

        assertThat(hopArrivedWithTheShot).isFalse();
        assertThat(other.onlyHitAmount()).isEqualTo(aimed.onlyHitAmount());
        assertThat(other.attackers().getFirst().critChance()).isEqualTo(aimed.attackers().getFirst().critChance());
        assertThat(outOfRange.hits()).isEmpty();
    }

    @Test
    void aHopLandsAsTheRoundTheShotItHoppedFromWasFiredAs() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        List<EnemyMob> landedAsTheRound = new ArrayList<>();
        UpgradeNode everyShotARound = UpgradeNode.of("test.round", "Round", 1).withProc(Proc.everyNthShot(1,
                new ProcPayload.GrantStatus(TowerStatus.primedShot(TowerTerm.HOLLOW_POINT, TowerModifiers.damage(1f)))));
        ComposedTower<SniperTower> tower = TowerFixtures.sniperOwning(world, 3, 3, UpgradeTree.of(everyShotARound),
                MechanicCatalogue.of(MechanicCatalogue.entry(everyShotARound.id(), () -> new SniperMechanic() {
                    @Override
                    public void react(ShotResult result, ShotActions actions) {
                        if (result.firedAs(TowerTerm.HOLLOW_POINT)) {
                            landedAsTheRound.add(result.target());
                        }
                        actions.ricochet(result.target(), Ricochet.always(HOP_REACH_CELLS, 1f));
                    }

                    @Override
                    public TermText describe() {
                        return TermText.of("hops off every hit");
                    }
                })));
        FakeEnemyMob aimed = FakeEnemyMob.at(tower.getX() + tower.getRangeReal() * 0.85f, tower.getY()).withProgression(900);
        FakeEnemyMob other = FakeEnemyMob.at(aimed.getX() - world.getBoard().scale(), aimed.getY());
        world.enemies().setEnemies(new EnemyMob[]{aimed, other});

        ticksUntilHit(tower, other, 1, 1);

        assertThat(landedAsTheRound).containsExactly(aimed, other);
    }

    @Test
    void aHopPicksItsEnemyBesideTheTargetAtRandomNotTheNearest() {
        GameWorld lastPick = WorldFixtures.newWorldOnBoard(() -> 0.99, BoardFixtures.SCALE, 20, 20);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(lastPick, 3, 3, HopOnCrit::new);
        float edge = tower.getRangeReal() * 0.85f;
        FakeEnemyMob aimed = FakeEnemyMob.at(tower.getX() + edge, tower.getY()).withProgression(900);
        aimed.landEveryHitCritical();
        float cell = lastPick.getBoard().scale();
        FakeEnemyMob nearest = FakeEnemyMob.at(aimed.getX() - 10, aimed.getY());
        FakeEnemyMob far = FakeEnemyMob.at(aimed.getX() - Math.round((HOP_REACH_CELLS - 1) * cell), aimed.getY());
        lastPick.enemies().setEnemies(new EnemyMob[]{aimed, nearest, far});

        int tick = 1;
        while (far.hits().isEmpty() && nearest.hits().isEmpty()) {
            tick = ticks(tower, tick);
        }

        assertThat(far.hits()).hasSize(1);
        assertThat(nearest.hits()).isEmpty();
    }

    /** A Sniper at cell 3, 3 holding what {@code mechanic} makes, aiming at {@code aimed} near the edge of its range. */
    private static ComposedTower<SniperTower> aimingAtTheEdge(GameWorld world,
                                                             Supplier<? extends SniperMechanic> mechanic,
                                                             FakeEnemyMob aimed) {
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(world, 3, 3, mechanic);
        aimed.moveTo(tower.getX() + tower.getRangeReal() * 0.85f, tower.getY());
        return tower;
    }

    /** Ticks from {@code from} until {@code enemy} has taken {@code hits} hits; the next tick. */
    private static int ticksUntilHit(ComposedTower<SniperTower> tower, FakeEnemyMob enemy, int hits, int from) {
        int tick = from;
        while (enemy.hits().size() < hits) {
            tick = ticks(tower, tick);
        }
        return tick;
    }

    @Test
    void aChainOfCritsHopsNoMoreThanItsMostAndEachHopDealsItsShareOfTheOneBefore() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        float share = 0.5f;
        FakeEnemyMob aimed = FakeEnemyMob.at(0, 0).withProgression(900);
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world,
                () -> new RicochetMechanic(Ricochet.onCrit(HOP_REACH_CELLS, share, 2)), aimed);
        List<FakeEnemyMob> near = List.of(FakeEnemyMob.at(aimed.getX() - 10, aimed.getY()),
                FakeEnemyMob.at(aimed.getX() - 20, aimed.getY()), FakeEnemyMob.at(aimed.getX() - 30, aimed.getY()));
        List<FakeEnemyMob> all = Stream.concat(Stream.of(aimed), near.stream()).toList();
        all.forEach(FakeEnemyMob::landEveryHitCritical);
        world.enemies().setEnemies(all.toArray(EnemyMob[]::new));
        int tick = ticksUntilHit(tower, aimed, 1, 1);

        for (int i = 0; i < SETTLING_TICKS; i++) {
            tick = ticks(tower, tick);
        }

        List<Integer> amounts = all.stream().flatMap(enemy -> enemy.hits().stream()).map(Damage::amount)
                .sorted(Comparator.reverseOrder()).toList();
        int shot = aimed.onlyHitAmount();
        assertThat(all).allSatisfy(enemy -> assertThat(enemy.hits().size()).isLessThanOrEqualTo(1));
        assertThat(amounts).hasSize(3);
        assertThat((float) amounts.get(1)).isCloseTo(shot * share, within(1f));
        assertThat((float) amounts.get(2)).isCloseTo(shot * share * share, within(1f));
    }

    @Test
    void aChainOfCritsNeverHopsBackToAnEnemyItAlreadyStruck() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        FakeEnemyMob aimed = FakeEnemyMob.at(0, 0).withProgression(900);
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world,
                () -> new RicochetMechanic(Ricochet.onCrit(HOP_REACH_CELLS, 1f, 5)), aimed);
        FakeEnemyMob second = FakeEnemyMob.at(aimed.getX() - 10, aimed.getY());
        FakeEnemyMob third = FakeEnemyMob.at(aimed.getX() - 20, aimed.getY());
        List<FakeEnemyMob> all = List.of(aimed, second, third);
        all.forEach(FakeEnemyMob::landEveryHitCritical);
        world.enemies().setEnemies(all.toArray(EnemyMob[]::new));
        int tick = ticksUntilHit(tower, aimed, 1, 1);

        for (int i = 0; i < SETTLING_TICKS; i++) {
            tick = ticks(tower, tick);
        }

        assertThat(all).allSatisfy(enemy -> assertThat(enemy.hits()).hasSize(1));
    }

    @Test
    void aBleedCostsACellWalkedItsShareOfWhatTheHitDealtPastTheEnemysDefences() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        float share = 0.2f;
        float taken = 0.5f;
        FakeEnemyMob aimed = FakeEnemyMob.at(0, 0).takingShareOfEveryHit(taken);
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world, () -> new SniperMechanic() {
            @Override
            public void react(ShotResult result, ShotActions actions) {
                actions.bleed(result.target(), share, Effect.BLEED_TICKS);
            }

            @Override
            public TermText describe() {
                return TermText.of("bleeds every hit");
            }
        }, aimed);
        world.enemies().setEnemies(new EnemyMob[]{aimed});

        ticksUntilHit(tower, aimed, 1, 1);

        int perCell = aimed.activeEffects().stream().map(Effect::dynamics)
                .flatMap(dynamics -> dynamics instanceof EffectDynamics.Distance distance ? Stream.of(distance)
                        : Stream.empty())
                .findFirst().orElseThrow().perCell().amount();
        assertThat((float) perCell).isCloseTo(aimed.onlyHitAmount() * taken * share, within(1f));
    }

    @Test
    void grudgeBuiltInOneWaveIsGoneInTheNext() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        float step = 0.5f;
        FakeEnemyMob elite = FakeEnemyMob.at(0, 0).ranked(Rank.ELITE);
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world, () -> new HeadhunterMechanic(step, 1f), elite);
        world.enemies().setEnemies(new EnemyMob[]{elite});
        int tick = ticksUntilHit(tower, elite, 2, 1);
        tower.endWave();

        ticksUntilHit(tower, elite, 3, tick);

        List<Integer> amounts = elite.hits().stream().map(Damage::amount).toList();
        assertThat((float) amounts.get(1)).isCloseTo(amounts.getFirst() * (1f + step), within(1f));
        assertThat(amounts.get(2)).isEqualTo(amounts.getFirst());
    }

    /**
     * A Sniper that bought a node of Ricochet and one of a Grudge in the order {@code grudgeFirst} says, at an Elite
     * near the edge of its range with a Grunt beside it; what both took once each holds two hits: the Elite's first
     * hit does not crit and its second does.
     */
    private static List<List<Integer>> hitsWithGrudgeAndRicochetBoughtIn(boolean grudgeFirst, float step) {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        UpgradeNode grudge = UpgradeNode.of("test.grudge", "Grudge", 1);
        UpgradeNode ricochet = UpgradeNode.of("test.ricochet", "Ricochet", 1);
        UpgradeTree tree = grudgeFirst ? UpgradeTree.of(grudge, ricochet) : UpgradeTree.of(ricochet, grudge);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperOwning(world, 3, 3, tree, MechanicCatalogue.of(
                MechanicCatalogue.entry(grudge.id(), () -> new HeadhunterMechanic(step, 1f)),
                MechanicCatalogue.entry(ricochet.id(),
                        () -> new RicochetMechanic(Ricochet.always(HOP_REACH_CELLS, 1f)))));
        FakeEnemyMob elite = FakeEnemyMob.at(0, 0).withProgression(900).ranked(Rank.ELITE);
        elite.moveTo(tower.getX() + tower.getRangeReal() * 0.85f, tower.getY());
        FakeEnemyMob beside = FakeEnemyMob.at(elite.getX() - world.getBoard().scale(), elite.getY());
        world.enemies().setEnemies(new EnemyMob[]{elite, beside});
        int tick = ticksUntilHit(tower, elite, 1, 1);
        elite.landEveryHitCritical();

        ticksUntilHit(tower, beside, 2, ticksUntilHit(tower, elite, 2, tick));

        return Stream.of(elite, beside).map(enemy -> enemy.hits().stream().map(Damage::amount).toList()).toList();
    }

    @Test
    void aHopCarriesTheGrudgeItsShotWasFiredWithWhicheverWasBoughtFirst() {
        float step = 0.5f;

        List<List<Integer>> grudgeFirst = hitsWithGrudgeAndRicochetBoughtIn(true, step);
        List<List<Integer>> ricochetFirst = hitsWithGrudgeAndRicochetBoughtIn(false, step);

        assertThat(List.of(grudgeFirst, ricochetFirst)).allSatisfy(hits -> {
            List<Integer> elite = hits.getFirst();
            assertThat((float) elite.get(1)).isCloseTo(elite.getFirst() * (1f + step), within(1f));
            assertThat(hits.getLast()).isEqualTo(elite);
        });
    }

    @Test
    void aDodgedShotDoesNotHop() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        FakeEnemyMob aimed = FakeEnemyMob.at(0, 0).withProgression(900);
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world,
                () -> new RicochetMechanic(Ricochet.always(HOP_REACH_CELLS, 1f)), aimed);
        FakeEnemyMob beside = FakeEnemyMob.at(aimed.getX() - world.getBoard().scale(), aimed.getY());
        world.enemies().setEnemies(new EnemyMob[]{aimed, beside});
        // A blinded tower's miss lands as a dodge.
        world.zones().add(Zone.blinding(tower.getX(), tower.getY(), BoardFixtures.SCALE / 2f, Zone.UNTIL_WAVE_END,
                DisruptionPenalty.blinding(1f), ZoneOwner.nobody()));
        int tick = 1;
        while (tower.kind().recentShots().isEmpty()) {
            tick = ticks(tower, tick);
        }
        boolean hopped = !tower.kind().hopsInFlight().isEmpty();

        for (int i = 0; i < SETTLING_TICKS; i++) {
            tick = ticks(tower, tick);
            hopped |= !tower.kind().hopsInFlight().isEmpty();
        }

        assertThat(aimed.hits()).isEmpty();
        assertThat(hopped).isFalse();
    }

    @Test
    void anExecutionKillsTheEnemyOutrightAndCreditsTheKillToTheSniper() {
        GameWorld world = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob wounded = EnemyFixtures.plainMob(world, 100, 5);
        ComposedTower<SniperTower> tower = TowerFixtures.sniperBringing(world, 1, 1,
                () -> new CritExecutioner(new ExecuteThreshold(0.9f, Rank.CHAMPION)));

        int tick = 1;
        while (!wounded.isDead() && tick < 200) {
            tick = ticks(tower, tick);
        }

        assertThat(wounded.isDead()).isTrue();
        assertThat(tower.kind().tells().executions()).hasValue(1);
        assertThat(tower.kind().recentExecutions()).isNotEmpty();
        assertThat(tower.inspect().feats().kills()).isEqualTo(1);
    }

    @Test
    void anEnemyThatTakesNoDamageAtThatMomentIsNotExecuted() {
        GameWorld world = WorldFixtures.newWorldOnBoard(BoardFixtures.SCALE, 20, 20);
        FakeEnemyMob untouchable = FakeEnemyMob.at(0, 0).atHealthFraction(0.1f);
        untouchable.landEveryHitCritical();
        ComposedTower<SniperTower> tower = aimingAtTheEdge(world,
                () -> new CritExecutioner(new ExecuteThreshold(0.5f, Rank.CHAMPION)), untouchable);
        world.enemies().setEnemies(new EnemyMob[]{untouchable});

        ticksUntilHit(tower, untouchable, 2, 1);

        assertThat(untouchable.hits().getLast().lethal()).isTrue();
        assertThat(untouchable.isDead()).isFalse();
        assertThat(tower.kind().tells().executions()).hasValue(0);
        assertThat(tower.kind().recentExecutions()).isEmpty();
    }

    /** Executes by {@code line}, with every shot sure to crit. */
    private static final class CritExecutioner implements SniperMechanic {

        private final ExecutionerMechanic executioner;

        private CritExecutioner(ExecuteThreshold line) {
            this.executioner = new ExecutionerMechanic(line);
        }

        @Override
        public SniperShot shape(SniperShot shot, EnemyMob target) {
            return shot.withAttack(attack -> attack.withCritChance(1f));
        }

        @Override
        public ShotResult settle(ShotResult result, ShotActions actions) {
            return this.executioner.settle(result, actions);
        }

        @Override
        public Optional<ExecutionTally> executions() {
            return this.executioner.executions();
        }

        @Override
        public TermText describe() {
            return TermText.of("executes on a sure crit");
        }
    }
}
