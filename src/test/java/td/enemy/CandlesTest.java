package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** The candles a boss keeps, which what weakens it lights. */
class CandlesTest {

    private static final int REST = 10;
    private static final int OUT = 30;
    private static final int LONG = 1000;
    private static final CandleRule TWO = new CandleRule(2, REST, OUT, 1);

    /** The last candle heals it for a long while; they are over once half its health is gone. */
    private final DefinedEnemyMob boss = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1).withBaseSpeed(0f)
                    .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm()))
                    .withMechanics(List.of(TWO))
                    .withAbilities(List.of(new Ability(AbilityTerm.GUARD, TWO.lit(),
                            new ApplyEffectAction(HealTemplate.ofHealth(0.1f, LONG), new SelfTarget())))));
    private final EnemyClock clock = EnemyClock.of(this.boss);

    private int lit() {
        return this.boss.mechanics().find(MobCandles.class).orElseThrow().lit();
    }

    private void wither(int ticks) {
        this.boss.applyEffect(Effect.withered(ticks, DamageSink.none()));
    }

    private void mark(int ticks) {
        this.boss.applyEffect(Effect.priority(ticks, DamageSink.none()));
    }

    @Test
    void manyStacksOfOneDebuffLightOneCandle() {
        this.boss.applyEffect(Effect.sundered(5));
        this.boss.applyEffect(Effect.sundered(5));
        this.clock.tick(3 * REST);

        assertThat(this.lit()).isEqualTo(1);
    }

    @Test
    void onlyOneCandleLightsWithinItsRest() {
        this.wither(LONG);
        this.mark(LONG);

        this.clock.tick(REST);
        int beforeItsRest = this.lit();
        this.clock.tick(1);

        assertThat(beforeItsRest).isEqualTo(1);
        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aCandleGoesOutWhenItsDebuffEnds() {
        this.wither(5);

        this.clock.tick(4);
        int meanwhile = this.lit();
        this.clock.tick(2);

        assertThat(meanwhile).isEqualTo(1);
        assertThat(this.lit()).isZero();
    }

    @Test
    void anEffectThatDoesNotWeakenTheBossLightsNone() {
        this.boss.applyEffect(Effect.chill(0.5f, LONG, DamageSink.none()));

        this.clock.tick(3 * REST);

        assertThat(this.lit()).isZero();
    }

    @Test
    void theLastCandleFiresOnceAndKeepsThemOutForTheirTime() {
        this.wither(LONG);
        this.mark(LONG);
        this.clock.tick(1 + REST);
        boolean fired = this.boss.hasEffect(EffectKind.HEAL);
        this.boss.clearEffects();
        this.wither(LONG);

        this.clock.tick(OUT - 1);
        int whileOut = this.lit();
        boolean firedAgain = this.boss.hasEffect(EffectKind.HEAL);
        this.clock.tick(1);

        assertThat(fired).isTrue();
        assertThat(whileOut).isZero();
        assertThat(firedAgain).isFalse();
        assertThat(this.lit()).isEqualTo(1);
    }

    @Test
    void theLastCandleIsAnsweredThoughItIsStopped() {
        this.wither(LONG);
        this.mark(LONG);
        this.boss.applyEffect(Effect.freeze(LONG, DamageSink.none()));

        this.clock.tick(1 + REST);

        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void noCandleLightsWhileAShieldIsOnIt() {
        this.boss.applyEffect(new ShieldTemplate(10f, LONG).toEffect(DamageSink.none()));
        this.wither(LONG);

        this.clock.tick(3 * REST);

        assertThat(this.lit()).isZero();
    }

    @Test
    void theCandlesAreOverInTheBossesLastPhase() {
        this.wither(LONG);
        this.mark(LONG);
        this.clock.tick(1);
        this.boss.doDamage(Damage.physical(this.boss.getHealth() / 2 + 1));

        this.clock.tick(3 * REST);

        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isFalse();
    }
}
