package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.board.Darkness;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.SealTemplate;
import td.enemy.MobMoments.Moment;
import td.fixtures.EnemyClock;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** A boss that seals itself as its second phase begins, and the kin that feed it there. */
class SealTest {

    private static final int TERM = 40;
    private static final float SHELL = 0.1f;
    private static final float REGROWS = 0.06f;
    private static final float FEED = 0.04f;
    private static final int MOST = 2;
    private static final String KIN = "kin";
    private static final SealRule SEAL = new SealRule(new SealTemplate(TERM), SHELL, REGROWS,
            new SealRule.Feeding(new SealRule.Kin(KIN, "Kin"), 2f, MOST, FEED));
    private static final SealRule FED_ONLY = new SealRule(new SealTemplate(TERM), SHELL, 0f,
            new SealRule.Feeding(new SealRule.Kin(KIN, "Kin"), 2f, MOST, FEED));
    private static final Phases ONE_SEAL = Phases.startingIn(BoardMood.calm())
            .thenAtHealth(0.5f, BoardMood.dark(Darkness.BLACK)).thenAtMoment(Moment.HATCHED, BoardMood.calm());
    private static final Phases TWO_SEALS = ONE_SEAL.thenAtHealth(0.25f, BoardMood.dark(Darkness.BLACK))
            .thenAtMoment(Moment.HATCHED, BoardMood.calm());

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private final EnemyClock clock = EnemyClock.over(this.world);

    private DefinedEnemyMob boss(SealRule rule, Phases phases) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("queen").withHealthAndPrice(10_000, 1)
                .withPhases(phases).withMechanics(List.of(rule))
                .withAbilities(List.of(new Ability(AbilityTerm.AMBER_SEAL, new PhaseBeganTrigger(1), new MechanicAction(rule)),
                        new Ability(AbilityTerm.AMBER_SEAL, new PhaseBeganTrigger(3), new MechanicAction(rule)))));
    }

    /** One that stands where it comes on the board. */
    private void standing(String id) {
        EnemyFixtures.liveMob(this.world, EnemyDefinition.of(id, id, 100, 1, 0f, BodyArchetype.CIRCLE));
    }

    private static void woundTo(DefinedEnemyMob mob, float share) {
        mob.doDamage(Damage.physical(mob.getHealth() - DamageUnits.ofPoints(mob.getMaxHealthPoints() * share)));
    }

    /** Enters, is wounded past its first mark, and seals itself on the tick after. */
    private void sealAt(DefinedEnemyMob boss, float share) {
        this.clock.tick(1);
        woundTo(boss, share);
        this.clock.tick(1);
    }

    private static MobSeal seals(DefinedEnemyMob boss) {
        return boss.mechanics().find(MobSeal.class).orElseThrow();
    }

    @Test
    void sealedItStandsForItsTermThenWalksOnAndTheSameMarkNeverSealsItAgain() {
        DefinedEnemyMob boss = this.boss(SEAL, ONE_SEAL);
        this.sealAt(boss, 0.4f);
        double stood = boss.getX();

        this.clock.tick(TERM);
        double asItHatches = boss.getX();
        this.clock.tick(3 * TERM);

        assertThat(asItHatches).isEqualTo(stood);
        assertThat(boss.getX()).isGreaterThan(stood);
        assertThat(seals(boss).eggs()).hasSize(1);
        assertThat(boss.hasEffect(EffectKind.SEALED)).isFalse();
    }

    @Test
    void anUnbrokenSealRegrowsItsShareOverItsTerm() {
        DefinedEnemyMob boss = this.boss(SEAL, ONE_SEAL);
        this.sealAt(boss, 0.4f);

        this.clock.tick(TERM);

        assertThat(boss.getHealthFraction()).isEqualTo(0.4f + REGROWS, within(0.001f));
    }

    @Test
    void aKinStandingWithinReachFeedsItOnceAndAnotherKindNothing() {
        DefinedEnemyMob boss = this.boss(FED_ONLY, ONE_SEAL);
        this.standing(KIN);
        this.standing("stranger");
        this.sealAt(boss, 0.4f);

        this.clock.tick(TERM);

        assertThat(boss.getHealthFraction()).isEqualTo(0.4f + FEED, within(0.001f));
    }

    @Test
    void aKinOutOfReachFeedsNothing() {
        DefinedEnemyMob boss = this.boss(FED_ONLY, ONE_SEAL);
        this.standing(KIN);
        this.clock.tick(5 * TERM);

        this.sealAt(boss, 0.4f);
        this.clock.tick(TERM);

        assertThat(boss.getHealthFraction()).isEqualTo(0.4f, within(0.001f));
    }

    @Test
    void feedsStopAtTheMost() {
        DefinedEnemyMob boss = this.boss(FED_ONLY, ONE_SEAL);
        for (int kin = 0; kin <= MOST; kin++) {
            this.standing(KIN);
        }
        this.sealAt(boss, 0.4f);

        this.clock.tick(TERM);

        assertThat(boss.getHealthFraction()).isEqualTo(0.4f + MOST * FEED, within(0.001f));
    }

    @Test
    void aBrokenShellGivesNothingMoreAndTheSealStillRunsItsTerm() {
        DefinedEnemyMob boss = this.boss(SEAL, ONE_SEAL);
        this.standing(KIN);
        this.sealAt(boss, 0.4f);
        double stood = boss.getX();

        woundTo(boss, 0.4f - SHELL);
        this.clock.tick(TERM - 1);
        boolean stillSealed = boss.hasEffect(EffectKind.SEALED);
        this.clock.tick(1);

        assertThat(stillSealed).isTrue();
        assertThat(boss.getX()).isEqualTo(stood);
        assertThat(boss.getHealthFraction()).isEqualTo(0.4f - SHELL, within(0.001f));
    }

    @Test
    void aSecondSealHasAWholeShellAndIsFedAgainByAKinThatFedTheFirst() {
        DefinedEnemyMob boss = this.boss(SEAL, TWO_SEALS);
        this.standing(KIN);
        this.sealAt(boss, 0.4f);
        this.clock.tick(1);

        woundTo(boss, 0.2f);
        this.clock.tick(2 * TERM + 1);

        assertThat(seals(boss).eggs()).hasSize(2);
        assertThat(seals(boss).eggs().getLast().brokenAt()).isEmpty();
        assertThat(boss.getHealthFraction()).isEqualTo(0.2f + FEED + REGROWS, within(0.001f));
    }

    @Test
    void aFreezeNeitherBreaksNorLengthensASeal() {
        DefinedEnemyMob boss = this.boss(SEAL, ONE_SEAL);
        this.sealAt(boss, 0.4f);
        boss.applyEffect(Effect.freeze(10 * TERM, DamageSink.none()));

        this.clock.tick(TERM - 1);
        boolean sealed = boss.hasEffect(EffectKind.SEALED);
        this.clock.tick(1);

        assertThat(sealed).isTrue();
        assertThat(boss.hasEffect(EffectKind.SEALED)).isFalse();
        assertThat(boss.getHealthFraction()).isEqualTo(0.4f + REGROWS, within(0.001f));
    }
}
