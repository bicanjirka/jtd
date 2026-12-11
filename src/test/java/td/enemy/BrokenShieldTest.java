package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.HealTemplate;
import td.effect.ShieldTemplate;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A shield a boss raises as a phase begins, as a share of its health, and what it does once hits break it. */
class BrokenShieldTest {

    private static final int HEALTH_POINTS = 1000;
    private static final float SHARE = 0.1f;
    private static final int HEAL_TICKS = 10;

    /** At each of its two marks it raises a shield; breaking the first mark's Dazes it, the second's heals it. */
    private final DefinedEnemyMob boss = EnemyFixtures.liveMob(WorldFixtures.newWorldOnStraightPath(),
            EnemyFixtures.simpleDefinition("boss").withHealthAndPrice(HEALTH_POINTS, 1).withBaseSpeed(0f)
                    .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.75f, BoardMood.calm())
                            .thenAtHealth(0.5f, BoardMood.calm()))
                    .withTraits(List.of(ShieldedImmunityTrait.unstoppable()))
                    .withAbilities(List.of(onItself(new PhaseBeganTrigger(1), ShieldTemplate.ofHealthUntilBroken(SHARE).breakingUnderBacklash()),
                            onItself(new PhaseBeganTrigger(2), ShieldTemplate.ofHealthUntilBroken(SHARE)),
                            onItself(new ShieldBrokenTrigger(1), new DazeTemplate(100)),
                            onItself(new ShieldBrokenTrigger(2), HealTemplate.ofHealth(SHARE, HEAL_TICKS)))));
    private final int fullHealth = this.boss.getHealth();
    private int tick;

    private static Ability onItself(AbilityTrigger trigger, EffectTemplate template) {
        return new Ability(AbilityTerm.GUARD, trigger, new ApplyEffectAction(template, new SelfTarget()));
    }

    private void tick() {
        this.boss.doTick(++this.tick);
    }

    /** Takes {@code share} of its full health past any shield. */
    private void wound(float share) {
        this.boss.doDamage(Damage.physical(Math.round(this.fullHealth * share)), AttackProfile.none().asPeriodic());
    }

    /** One hit as large as {@code shields} of its shields. */
    private void hit(int shields) {
        this.boss.doDamage(Damage.physical(Math.round(this.fullHealth * SHARE * shields)));
    }

    @Test
    void aShieldAndAHealGivenAsSharesAreSizedByTheirCastersFullHealth() {
        this.wound(0.5f);
        this.tick();
        float shield = this.boss.appearance().shield().max();
        this.hit(2);
        for (int i = 0; i < HEAL_TICKS + 2; i++) {
            this.tick();
        }

        assertThat(shield).isEqualTo(2 * SHARE * HEALTH_POINTS);
        assertThat(this.boss.getHealth()).isEqualTo(Math.round(this.fullHealth * (0.5f + SHARE)));
    }

    @Test
    void aBrokenStackIsAnsweredForTheShieldRaisedFirst() {
        this.tick();
        this.wound(0.3f);
        this.tick();
        this.wound(0.3f);
        this.tick();

        this.hit(1);
        this.tick();
        boolean dazedByTheFirst = this.boss.hasEffect(EffectKind.DAZED);
        this.hit(1);
        this.tick();

        assertThat(dazedByTheFirst).isFalse();
        assertThat(this.boss.hasEffect(EffectKind.DAZED)).isTrue();
        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isFalse();
    }

    @Test
    void aShieldRaisedOnceTheLastBrokeIsAnsweredForItself() {
        this.wound(0.3f);
        this.tick();
        this.hit(1);
        this.tick();
        this.wound(0.3f);
        this.tick();

        this.hit(1);
        this.tick();

        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isTrue();
    }

    @Test
    void aShieldAnotherGivesItInAPhaseThatWasAnsweredIsNotAnsweredAgain() {
        this.wound(0.3f);
        this.tick();
        this.hit(1);
        this.tick();
        boolean answered = this.boss.hasEffect(EffectKind.DAZED);
        this.boss.clearEffects();
        this.boss.applyEffect(Effect.shield(1f, 1000, DamageSink.none()));
        this.tick();

        this.hit(1);
        this.tick();

        assertThat(answered).isTrue();
        assertThat(this.boss.hasEffect(EffectKind.DAZED)).isFalse();
    }

    @Test
    void aShieldKeptFromTheOpeningPhaseLeavesTheAnswerToTheFirstMark() {
        this.boss.applyEffect(Effect.shield(1f, 1000, DamageSink.none()));
        this.tick();
        this.wound(0.3f);
        this.tick();

        this.hit(2);
        this.tick();

        assertThat(this.boss.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void theAnswerComesThoughTheHitThatBrokeTheShieldStoppedIt() {
        this.wound(0.3f);
        this.tick();

        this.hit(1);
        this.boss.applyEffect(Effect.freeze(100, DamageSink.none()));
        this.boss.applyEffect(Effect.silenced(100, DamageSink.none()));
        this.tick();

        assertThat(this.boss.hasEffect(EffectKind.DAZED)).isTrue();
    }

    @Test
    void aBacklashBreaksAsItGoesUpOnlyAShieldThatSaysSo() {
        this.boss.applyEffect(Effect.hex(EffectKind.BACKLASH, 100, this.boss::doDamage));
        this.wound(0.3f);
        this.tick();
        boolean dazedByTheFirst = this.boss.hasEffect(EffectKind.DAZED);
        this.wound(0.3f);
        this.tick();

        assertThat(dazedByTheFirst).isTrue();
        assertThat(this.boss.hasEffect(EffectKind.HEAL)).isFalse();
        assertThat(this.boss.hasEffect(EffectKind.SHIELD)).isFalse();
    }

    @Test
    void aShieldLiftsWhatAlreadyHoldsItsUnstoppableCarrier() {
        this.boss.applyEffect(Effect.freeze(100, DamageSink.none()));
        this.boss.applyEffect(Effect.silenced(100, DamageSink.none()));

        this.boss.applyEffect(Effect.shield(1f, 100, DamageSink.none()));

        assertThat(this.boss.hasEffect(EffectKind.FREEZE)).isFalse();
        assertThat(this.boss.hasEffect(EffectKind.SILENCED)).isTrue();
    }
}
