package td.enemy;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageType;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.stat.EnemyStat;
import td.stat.StatModifier;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A stasis: how much of a hit and of damage over time gets through, and how far its armor rises. */
class StasisTraitTest {

    private static final int HIT = 4000;
    private static final float LETS = 0.5f;
    private static final float HARDENS = 50f;
    private static final float ARMOR = 20f;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    private DefinedEnemyMob held(List<Trait> traits) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("held").withHealthAndPrice(1000, 0).withTraits(traits));
    }

    @Test
    void aHitAndATickOfDamageOverTimeEachLoseTheShareItKeepsOutOnce() {
        DefinedEnemyMob mob = this.held(List.of(new StasisTrait(LETS, 0f)));

        HitResult hit = mob.takeHit(Damage.physical(HIT), AttackProfile.none());
        HitResult spell = mob.takeHit(Damage.magic(HIT), AttackProfile.none());
        HitResult tick = mob.takeHit(Damage.magic(HIT), AttackProfile.none().asPeriodic());

        assertThat(hit.landed()).isEqualTo(Damage.physical(HIT / 2));
        assertThat(spell.landed()).isEqualTo(Damage.magic(HIT / 2));
        assertThat(tick.landed()).isEqualTo(Damage.magic(HIT / 2));
    }

    @Test
    void trueDamageLosesTheShareItKeepsOutButNothingToItsArmor() {
        DefinedEnemyMob mob = this.held(List.of(new StasisTrait(LETS, HARDENS)));

        HitResult hit = mob.takeHit(Damage.trueDamage(DamageType.PHYSICAL, HIT), AttackProfile.none());
        HitResult tick = mob.takeHit(Damage.trueDamage(DamageType.PHYSICAL, HIT), AttackProfile.none().asPeriodic());

        assertThat(hit.landed().amount()).isEqualTo(HIT / 2);
        assertThat(tick.landed().amount()).isEqualTo(HIT / 2);
    }

    @Test
    void whatElseRaisesTheDamageItTakesIsMultipliedByItNotAddedTo() {
        DefinedEnemyMob mob = this.held(List.of(new StasisTrait(LETS, 0f),
                new FixedStatTrait(TraitTerm.STASIS, EnemyStat.PHYSICAL_DAMAGE_TAKEN, StatModifier.percent(1f))));

        HitResult hit = mob.takeHit(Damage.physical(HIT), AttackProfile.none());

        assertThat(hit.landed()).isEqualTo(Damage.physical(HIT));
    }

    @Test
    void itsArmorAndMagicResistAreItsOwnAndTheRise() {
        DefinedEnemyMob mob = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("held")
                .withStats(ARMOR, ARMOR, 0f, 0f, 0f, 0f, 0f, 0f).withTraits(List.of(new StasisTrait(LETS, HARDENS))));

        assertThat(mob.stats().value(EnemyStat.ARMOR)).isEqualTo(ARMOR + HARDENS);
        assertThat(mob.stats().value(EnemyStat.MAGIC_RESIST)).isEqualTo(ARMOR + HARDENS);
    }
}
