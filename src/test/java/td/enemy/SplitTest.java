package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Path;
import td.path.Vec2;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class SplitTest {

    private static final float SHARE = 0.5f;
    private static final int HEALTH = 1000;
    private static final int SCALE = 80;
    private static final int BOUNTY = 20;
    private static final BossScore SCORE = new BossScore(100);
    private static final Phases THREE = Phases.startingIn(BoardMood.calm()).thenAtSplit(BoardMood.dark(Darkness.DIM))
            .thenAtSplit(BoardMood.dark(Darkness.BLACK));

    private GameWorld world;
    private int time;

    @BeforeEach
    void aBossOfThreeSizes() {
        this.world = WorldFixtures.newWorldOnStraightPath();
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("half", 1, 0).withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new OnDeathTrigger(),
                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(0.1f), new TwinTarget())),
                split("quarter")))));
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("quarter", 1, 0)));
        this.world.economy().startEconomy(0, 10);
    }

    @Test
    void aBodyThatBreaksLeavesTwoWithTheirShareOfItsFullHealth() {
        DefinedEnemyMob whole = this.whole(whole().withHealthDivisor(2f));

        this.kill(whole);

        assertThat(this.alive()).extracting(EnemyMob::getMaxHealthPoints)
                .containsExactly(Math.round(HEALTH / 2f * SHARE), Math.round(HEALTH / 2f * SHARE));
    }

    @Test
    void theFirstBodiesOfASizeTurnTheGameTogetherAndLaterOnesDoNot() {
        DefinedEnemyMob whole = this.whole(whole());
        this.kill(whole);
        List<DefinedEnemyMob> halves = this.alive();
        this.tick();

        this.kill(halves.get(0));
        List<DefinedEnemyMob> first = this.alive().stream().filter(body -> !halves.contains(body)).toList();
        List<Boolean> firstTurn = first.stream().map(SplitTest::turns).toList();
        this.world.phaseTurn().end();
        this.kill(halves.get(1));
        List<DefinedEnemyMob> later = this.alive().stream().filter(body -> !first.contains(body)).toList();

        assertThat(firstTurn).containsExactly(true, true);
        assertThat(later).hasSize(2).noneMatch(SplitTest::turns);
        assertThat(this.world.phaseTurn().isOn()).isFalse();
        assertThat(later).extracting(body -> body.appearance().phase().mood()).containsOnly(BoardMood.dark(Darkness.BLACK));
    }

    @Test
    void bodiesOfOneSizeBornInOneTickTurnTogether() {
        DefinedEnemyMob whole = this.whole(whole());
        this.kill(whole);
        this.tick();

        this.kill(this.alive().toArray(DefinedEnemyMob[]::new));

        assertThat(this.alive()).hasSize(4).allMatch(SplitTest::turns);
    }

    @Test
    void anotherFightTurnsTheGameOfItsOwn() {
        this.kill(this.whole(whole()));
        this.kill(this.alive().toArray(DefinedEnemyMob[]::new));
        this.tick();
        this.world.phaseTurn().end();
        List<DefinedEnemyMob> first = this.alive();
        this.kill(this.whole(whole()));

        this.kill(this.alive().stream().filter(body -> !first.contains(body)).toArray(DefinedEnemyMob[]::new));

        assertThat(this.world.phaseTurn().isOn()).isTrue();
    }

    @Test
    void whenOneOfTwoBornTogetherBreaksTheOtherAloneIsShielded() {
        this.kill(this.whole(whole()));
        this.kill(this.whole(whole()));
        List<DefinedEnemyMob> halves = this.alive();

        this.kill(halves.get(0));

        assertThat(halves).filteredOn(body -> !body.isDead()).extracting(body -> body.hasEffect(EffectKind.SHIELD))
                .containsExactly(true, false, false);
    }

    @Test
    void oneBlowThatBreaksBothShieldsNeither() {
        this.kill(this.whole(whole()));
        List<DefinedEnemyMob> halves = this.alive();

        this.kill(halves.toArray(DefinedEnemyMob[]::new));

        assertThat(halves).noneMatch(body -> body.hasEffect(EffectKind.SHIELD));
    }

    @Test
    void aFightPaysAndScoresOnceAsItsLastBodyIsKilledByHowFarAnyCame() {
        this.kill(this.whole(whole()));
        List<DefinedEnemyMob> halves = this.alive();
        this.kill(halves.get(0));
        List<DefinedEnemyMob> left = this.alive();
        // The last quarters there are fall beside a half that has yet to break.
        this.kill(left.toArray(DefinedEnemyMob[]::new));
        int before = this.world.economy().getCredits() + this.world.economy().getScore();
        DefinedEnemyMob last = this.alive().get(1);
        DefinedEnemyMob ahead = this.alive().get(0);
        ahead.jumpToDistance(900);
        this.kill(ahead);
        int beforeTheLast = this.world.economy().getCredits() + this.world.economy().getScore();

        this.kill(last);

        assertThat(List.of(before, beforeTheLast)).containsOnly(0);
        assertThat(this.world.economy().getCredits()).isEqualTo(BOUNTY);
        assertThat(this.world.economy().getScore()).isEqualTo(SCORE.at(ahead.pathShare()));
    }

    @Test
    void aSizeThatComesWithoutAPauseIsInItsMoodAtOnceAndHoldsNothingUp() {
        Phases quiet = Phases.startingIn(BoardMood.calm()).thenAtSplit(BoardMood.dark(Darkness.DIM)).withoutPause();
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("quietHalf", 1, 0).withPhases(quiet)));

        this.kill(this.whole(body("quietWhole", HEALTH, BOUNTY).withPhases(quiet).withAbilities(List.of(split("quietHalf")))));

        assertThat(this.world.phaseTurn().isOn()).isFalse();
        assertThat(this.alive()).hasSize(2).noneMatch(body -> body.appearance().phase().isUnborn())
                .extracting(body -> body.appearance().phase().mood()).containsOnly(BoardMood.dark(Darkness.DIM));
    }

    @Test
    void whatASizeStartsWithEveryBodyOfItDoesHoweverLateItIsBorn() {
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("wardedQuarter", 1, 0).withAbilities(List.of(
                new Ability(AbilityTerm.GUARD, new PhaseBeganTrigger(2),
                        new ApplyEffectAction(ShieldTemplate.ofHealthUntilBroken(1f), new SelfTarget()))))));
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("otherHalf", 1, 0).withAbilities(List.of(split("wardedQuarter")))));
        this.kill(this.whole(whole().withAbilities(List.of(split("otherHalf")))));
        List<DefinedEnemyMob> halves = this.alive();

        this.kill(halves.getFirst());
        this.tick();
        this.kill(halves.getLast());
        this.tick();

        assertThat(this.alive()).hasSize(4).allMatch(body -> body.hasEffect(EffectKind.SHIELD));
    }

    @Test
    void theGameStandsStillForTheLastBodyAloneOfAFightThatPausesAtItsEnd() {
        Phases pausing = Phases.startingIn(BoardMood.calm()).thenAtSplit(BoardMood.calm()).withoutPause().pausingAtEnd();
        this.world.getEnemyCatalog().register(RankedEnemy.bossBody(body("lastHalf", 1, 0).withPhases(pausing)));
        this.kill(this.whole(body("pausing", HEALTH, BOUNTY).withPhases(pausing).withAbilities(List.of(split("lastHalf")))));
        List<DefinedEnemyMob> halves = this.alive();

        this.kill(halves.getFirst());
        boolean asOneFalls = this.world.phaseTurn().isOn();
        this.kill(halves.getLast());
        boolean asTheLastDoes = this.world.phaseTurn().isOn();
        this.world.phaseTurn().end();
        this.tick();

        assertThat(asOneFalls).isFalse();
        assertThat(asTheLastDoes).isTrue();
        assertThat(this.world.phaseTurn().isOn()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, 10, 400, 790, 799})
    void bodiesLandTheirWholeWayApartOnTheBoardWhereverTheFightBreaks(double along) {
        GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 10, 10);
        world.getEnemyCatalog().register(RankedEnemy.bossBody(body("quarter", 1, 0)));
        world.setPath(new Path(List.of(new Vec2(-50, 100), new Vec2(850, 100))));
        DefinedEnemyMob whole = EnemyFixtures.liveMob(world, whole());
        whole.jumpToDistance(50 + along);

        List<DefinedEnemyMob> bodies = AbilitySpawnFactory.split(world, whole, new SplitAction("quarter", SHARE, 1f, 4f), 1);

        assertThat(bodies).allMatch(DefinedEnemyMob::validTarget).allMatch(body -> body.distanceToExit() > 0);
        assertThat(bodies.getFirst().getX() - bodies.getLast().getX()).isCloseTo(4 * SCALE, within(1.0 * SCALE));
    }

    private static boolean turns(DefinedEnemyMob body) {
        return body.appearance().phase().turnShare() < 1f;
    }

    private static EnemyDefinition body(String id, int health, int price) {
        return EnemyFixtures.simpleDefinition(id).withHealthAndPrice(health, price).withPhases(THREE);
    }

    private static EnemyDefinition whole() {
        return body("whole", HEALTH, BOUNTY).withAbilities(List.of(split("half"))).withBossScore(SCORE);
    }

    private static Ability split(String id) {
        return new Ability(AbilityTerm.GUARD, new OnDeathTrigger(), new SplitAction(id, SHARE, 1f, 1f));
    }

    private DefinedEnemyMob whole(EnemyDefinition definition) {
        DefinedEnemyMob whole = EnemyFixtures.liveMob(this.world, definition, Rank.BOSS);
        this.tick();
        return whole;
    }

    private List<DefinedEnemyMob> alive() {
        return Arrays.stream(this.world.enemies().getEnemies()).filter(mob -> !mob.isDead())
                .map(mob -> mob.<DefinedEnemyMob>accept(body -> body)).toList();
    }

    /** Kills {@code bodies} in one tick and has them break. */
    private void kill(DefinedEnemyMob... bodies) {
        for (DefinedEnemyMob body : bodies) {
            body.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        }
        this.tick();
    }

    private void tick() {
        this.time++;
        EnemyFixtures.tickEnemies(this.world, this.time, this.time);
    }
}
