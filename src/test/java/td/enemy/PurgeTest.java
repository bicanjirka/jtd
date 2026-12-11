package td.enemy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.HealTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A boss that purges itself of debuffs, heals for those it can't find, and never past a phase it has lost. */
class PurgeTest {

    private static final int LONG = 1000;
    private static final float HEAL = 0.3f;
    private static final int HEAL_TICKS = 2;
    private static final int EVERY = 10;
    private static final float MARK = 0.5f;

    private static final PurgeRule ONE_THEN_THREE = new PurgeRule(List.of(1, 3), HealTemplate.ofHealth(HEAL, HEAL_TICKS));

    private final DefinedEnemyMob boss = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(1000, 1).withBaseSpeed(0f)
                    .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(MARK, BoardMood.calm()).holdingItDown())
                    .withTraits(List.of(new PhasedTrait(PhaseSpan.from(1), new ImmunityTrait(EffectKind.BACKLASH))))
                    .withMechanics(List.of(ONE_THEN_THREE))
                    .withAbilities(List.of(new Ability(AbilityTerm.CLEANSE, PeriodicTrigger.whileBelow(EVERY, 0.99f),
                            new MechanicAction(ONE_THEN_THREE)))));
    private final int fullHealth = this.boss.getHealth();
    private int tick;

    private void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.boss.doTick(++this.tick);
        }
    }

    /** Hurts it down to {@code share} of its health and lets it purge itself once. */
    private void hurtTo(float share) {
        this.boss.doDamage(Damage.physical(this.boss.getHealth() - Math.round(this.fullHealth * share)),
                AttackProfile.none().asPeriodic());
        this.tick(EVERY);
    }

    private void wither() {
        this.boss.applyEffect(Effect.withered(LONG, DamageSink.none()));
    }

    private void hex() {
        this.boss.applyEffect(Effect.hex(EffectKind.DOOM, LONG, DamageSink.none()));
    }

    private void backlash() {
        this.boss.applyEffect(Effect.hex(EffectKind.BACKLASH, LONG, DamageSink.none()));
    }

    @Test
    void itLiftsTheStrongestDebuffAloneAndDoesNotHeal() {
        this.wither();
        this.hex();

        this.hurtTo(0.6f);

        assertThat(this.boss.activeEffectKinds()).containsExactly(EffectKind.WITHERED);
        assertThat(this.boss.getHealthFraction()).isEqualTo(0.6f);
    }

    @Test
    void aLaterPhaseLiftsMoreAndHealsTheShareOfEachItDidNotFind() {
        this.wither();
        this.hex();

        this.hurtTo(0.1f);
        this.tick(HEAL_TICKS);

        assertThat(this.boss.activeEffectKinds()).isEmpty();
        assertThat(this.boss.getHealthFraction()).isCloseTo(0.1f + HEAL / 3, within(0.001f));
    }

    @Test
    void aRevealIsNeitherLiftedNorCounted() {
        this.boss.applyEffect(Effect.revealed(LONG, DamageSink.none()));

        this.hurtTo(0.6f);
        this.tick(HEAL_TICKS);

        assertThat(this.boss.activeEffectKinds()).containsExactly(EffectKind.REVEALED);
        assertThat(this.boss.getHealthFraction()).isCloseTo(0.6f + HEAL, within(0.001f));
    }

    @Test
    void unhurtItPurgesNothing() {
        this.wither();

        this.tick(3 * EVERY);

        assertThat(this.boss.hasEffect(EffectKind.WITHERED)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(floats = {0.45f, 0.49f})
    void noHealTakesItPastTheMarkOfAPhaseItHasCome(float down) {
        this.hurtTo(down);
        this.boss.applyEffect(Effect.heal(this.fullHealth, 2, DamageSink.none()));
        this.tick(3 * EVERY);

        assertThat(this.boss.getHealthFraction()).isEqualTo(MARK);
    }

    @Test
    void aBacklashLandsOnItInItsFirstPhaseAndInNoneAfter() {
        this.backlash();
        boolean first = this.boss.hasEffect(EffectKind.BACKLASH);

        this.hurtTo(0.4f);
        this.backlash();

        assertThat(first).isTrue();
        assertThat(this.boss.hasEffect(EffectKind.BACKLASH)).isFalse();
    }
}
