package td.tower.burst;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.DamageUnits;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.enemy.StasisTrait;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** What a held Doom is told to take, which the player reads on the health bar, against what it takes. */
class DoomForecastTest {

    private static final int TERM = 5;
    private static final int HEALTH = 1000;

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();

    @Test
    void aDoomTellsWhatItWillTakeOfAnEnemyWhoseGuardCutsTrueDamage() {
        DefinedEnemyMob guarded = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("guarded")
                .withHealthAndPrice(HEALTH, 1).withTraits(List.of(new StasisTrait(0.5f, 0f))));
        this.world.enemies().setEnemies(new EnemyMob[]{guarded});
        TowerlessHexCaster caster = new TowerlessHexCaster(this.world.enemies(), () -> 1, AttackProfile.none());
        guarded.applyEffect(Effect.hex(EffectKind.DOOM, TERM, DamageSink.none()));
        caster.record(guarded, EffectKind.DOOM);
        guarded.doDamage(Damage.physical(DamageUnits.ofPoints(HEALTH * 0.8f)));

        float told = caster.heldHexes().getFirst().strength();
        float before = guarded.getHealthFraction();
        for (int tick = 0; tick <= TERM; tick++) {
            guarded.doTick(tick);
            caster.doTick();
        }

        assertThat(before - guarded.getHealthFraction()).isPositive().isCloseTo(told, within(0.001f));
    }
}
