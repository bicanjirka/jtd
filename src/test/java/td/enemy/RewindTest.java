package td.enemy;

import org.junit.jupiter.api.Test;
import td.board.BoardMood;
import td.damage.Damage;
import td.effect.DamageSink;
import td.effect.Effect;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Point;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A rewind on a live mob: how far back it reaches, whom it reaches, and what keeps it out or turns it round. */
class RewindTest {

    private static final int WINDOW = 10;
    private static final int CAST = 2 * WINDOW;
    private static final int LONG = 1000;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private DefinedEnemyMob rewinding(EffectTarget target) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("caster").withAbilities(List.of(
                new Ability(AbilityTerm.REWIND, new PeriodicTrigger(CAST), new RewindAction(WINDOW, target)))));
    }

    /** Lives until just before {@code CAST - WINDOW}, takes {@code damage}, then lives through the cast. */
    private void hurtBeforeTheWindowThenCast(DefinedEnemyMob target, int damage) {
        EnemyFixtures.tickEnemies(this.world, 1, CAST - WINDOW);
        target.doDamage(Damage.physical(damage));
        EnemyFixtures.tickEnemies(this.world, CAST - WINDOW + 1, CAST);
    }

    @Test
    void aRewindTurnsHealthBackToWhatItWasBeforeTheWindow() {
        DefinedEnemyMob caster = this.rewinding(new SelfTarget());
        int full = caster.getHealth();

        this.hurtBeforeTheWindowThenCast(caster, full / 2);

        assertThat(caster.getHealth()).isEqualTo(full);
    }

    @Test
    void damageFromBeforeTheWindowStays() {
        DefinedEnemyMob caster = this.rewinding(new SelfTarget());
        int full = caster.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, WINDOW / 2);
        caster.doDamage(Damage.physical(full / 2));

        EnemyFixtures.tickEnemies(this.world, WINDOW / 2 + 1, CAST);

        assertThat(caster.getHealth()).isEqualTo(full - full / 2);
    }

    @Test
    void aRewindAtARadiusReachesTheAlliesNearItAndNotItself() {
        DefinedEnemyMob caster = this.rewinding(new RadiusTarget(2.5f));
        DefinedEnemyMob ally = EnemyFixtures.plainMob(this.world, 100, 1);
        int allyFull = ally.getHealth();
        int casterFull = caster.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, CAST - WINDOW);
        ally.doDamage(Damage.physical(allyFull / 2));
        caster.doDamage(Damage.physical(casterFull / 2));

        EnemyFixtures.tickEnemies(this.world, CAST - WINDOW + 1, CAST);

        assertThat(ally.getHealth()).isEqualTo(allyFull);
        assertThat(caster.getHealth()).isEqualTo(casterFull - casterFull / 2);
    }

    @Test
    void aRewindIsWorthNothingAtTheLowestSpirit() {
        DefinedEnemyMob caster = this.rewinding(new SelfTarget());
        int full = caster.getHealth();
        caster.applyEffect(Effect.deadZone(LONG, DamageSink.none()));

        this.hurtBeforeTheWindowThenCast(caster, full / 2);

        assertThat(caster.getHealth()).isEqualTo(full - full / 2);
    }

    @Test
    void aRewindGivesBackWhatSpiritMakesItWorth() {
        DefinedEnemyMob caster = this.rewinding(new SelfTarget());
        int full = caster.getHealth();
        int lost = full / 2;
        caster.applyEffect(Effect.sickened(50));

        this.hurtBeforeTheWindowThenCast(caster, lost);

        float worth = StatCurves.restoreFactor(caster.stats().value(EnemyStat.SPIRIT));
        assertThat(worth).isBetween(0f, 1f);
        assertThat(caster.getHealth()).isEqualTo(full - lost + Math.round(lost * worth));
    }

    @Test
    void underBacklashWhatARewindWouldGiveBackIsDealtAsMagic() {
        DefinedEnemyMob caster = this.rewinding(new SelfTarget());
        int full = caster.getHealth();
        List<Damage> credited = new ArrayList<>();
        caster.applyEffect(Effect.backlash(LONG, Float.MAX_VALUE, damage -> credited.add(damage)));

        this.hurtBeforeTheWindowThenCast(caster, full / 4);

        assertThat(credited).containsExactly(Damage.magic(full / 4));
    }

    @Test
    void aBossRewindingTheWholeBoardTurnsBackItsOwnHealthButNoOtherBosses() {
        EnemyDefinition rewindingAll = EnemyFixtures.simpleDefinition("caster").withAbilities(List.of(
                new Ability(AbilityTerm.REWIND, new PeriodicTrigger(CAST), new RewindAction(WINDOW, BoardTarget.unlessInDaylight()))));
        DefinedEnemyMob caster = EnemyFixtures.liveMob(this.world, rewindingAll, Rank.BOSS);
        DefinedEnemyMob otherBoss = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("other"), Rank.BOSS);
        int casterFull = caster.getHealth();
        int otherFull = otherBoss.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, CAST - WINDOW);
        caster.doDamage(Damage.physical(casterFull / 2));
        otherBoss.doDamage(Damage.physical(otherFull / 2));

        EnemyFixtures.tickEnemies(this.world, CAST - WINDOW + 1, CAST);

        assertThat(caster.getHealth()).isEqualTo(casterFull);
        assertThat(otherBoss.getHealth()).isEqualTo(otherFull - otherFull / 2);
    }

    @Test
    void aRewindNearABossThatStandsAtItsStandTurnsItsHealthBackNoFurtherThanItsPhasesMarkAndNoOtherBosss() {
        int hurtAt = 6;
        DefinedEnemyMob standing = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("stander").withBaseSpeed(10f)
                .withMechanics(List.of(new StandRule(1, List.of(new Point(3, 0)), 0.25f)))
                .withPhases(Phases.startingIn(BoardMood.calm()).thenAtHealth(0.5f, BoardMood.calm())
                        .thenAtHealth(0.25f, BoardMood.calm()).holdingItDown()), Rank.BOSS);
        DefinedEnemyMob walking = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("marcher"), Rank.BOSS);
        EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("rewinder").withBaseSpeed(0f).withAbilities(List.of(
                new Ability(AbilityTerm.REWIND, new PeriodicTrigger(CAST), new RewindAction(CAST - 2, new RadiusTarget(100f))))));
        int full = standing.getHealth();
        EnemyFixtures.tickEnemies(this.world, 1, hurtAt);
        standing.doDamage(Damage.physical(full * 6 / 10));
        walking.doDamage(Damage.physical(full * 6 / 10));
        EnemyFixtures.tickEnemies(this.world, hurtAt + 1, CAST - 1);
        boolean stoodBeforeTheCast = standing.mechanics().find(MobStand.class).orElseThrow().isStanding();

        EnemyFixtures.tickEnemies(this.world, CAST, CAST);

        assertThat(stoodBeforeTheCast).isTrue();
        assertThat(standing.getHealth()).isGreaterThan(full - full * 6 / 10).isLessThanOrEqualTo(full / 2);
        assertThat(walking.getHealth()).isEqualTo(full - full * 6 / 10);
    }
}
