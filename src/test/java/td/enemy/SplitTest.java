package td.enemy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.effect.EffectKind;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SplitTest {

    private static final float SHARE = 0.5f;
    private static final int HEALTH = 1000;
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
        List<Boolean> halvesTurn = halves.stream().map(SplitTest::turns).toList();
        this.tick();

        this.kill(halves.get(0));
        List<DefinedEnemyMob> first = this.alive().stream().filter(body -> !halves.contains(body)).toList();
        List<Boolean> firstTurn = first.stream().map(SplitTest::turns).toList();
        this.world.phaseTurn().end();
        this.kill(halves.get(1));
        List<DefinedEnemyMob> later = this.alive().stream().filter(body -> !first.contains(body)).toList();

        assertThat(halvesTurn).containsExactly(true, true);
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
        this.tick();
        this.world.phaseTurn().end();

        this.kill(this.whole(whole()));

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
    void aFightPaysAndScoresOnceAsItsLastBodyIsKilled() {
        this.kill(this.whole(whole()));
        List<DefinedEnemyMob> halves = this.alive();
        this.kill(halves.get(0));
        List<DefinedEnemyMob> left = this.alive();
        // The last quarters there are fall beside a half that has yet to break.
        this.kill(left.toArray(DefinedEnemyMob[]::new));
        int before = this.world.economy().getCredits() + this.world.economy().getScore();
        DefinedEnemyMob last = this.alive().get(1);
        this.kill(this.alive().get(0));
        int beforeTheLast = this.world.economy().getCredits() + this.world.economy().getScore();

        this.kill(last);

        assertThat(List.of(before, beforeTheLast)).containsOnly(0);
        assertThat(this.world.economy().getCredits()).isEqualTo(BOUNTY);
        assertThat(this.world.economy().getScore()).isEqualTo(SCORE.at(last.pathShare()));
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
