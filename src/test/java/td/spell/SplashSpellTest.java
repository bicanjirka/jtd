package td.spell;

import org.junit.jupiter.api.Test;
import td.board.Landmark;
import td.board.LandmarkKind;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.Rank;
import td.fixtures.BoardFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import static org.assertj.core.api.Assertions.assertThat;

class SplashSpellTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick;
    private final SplashSpell splash = new SplashSpell(this.world.enemies(), this.world::level, () -> this.tick, new RoundCast(() -> true));

    @Test
    void everyoneWithinReachOfThePondIsWetAndHeldABossTooAndNobodyBeyond() {
        this.world.installLevel(this.world.level().withGround(BoardFixtures.groundWith(Landmark.at(LandmarkKind.POND, 0, 0))));
        DefinedEnemyMob far = this.mob(Rank.GRUNT);
        while (far.getX() <= (SplashSpell.RADIUS_CELLS + 1) * this.world.getBoard().scale()) {
            this.tick++;
            EnemyFixtures.tickEnemies(this.world, this.tick, this.tick);
        }
        DefinedEnemyMob boss = this.mob(Rank.BOSS);
        EnemyFixtures.tickEnemies(this.world, this.tick + 1, this.tick + 1);

        boolean cast = this.splash.cast(SpellAim.at(new Vec2(0, 0)));
        EnemyFixtures.tickEnemies(this.world, this.tick + 2, this.tick + 2);

        assertThat(cast).isTrue();
        assertThat(boss.hasEffect(EffectKind.WET)).isTrue();
        assertThat(boss.getSpeed()).isZero();
        assertThat(far.hasEffect(EffectKind.WET)).isFalse();
        assertThat(far.getSpeed()).isPositive();
    }

    @Test
    void itWashesOffTheHealAnEnemyHasAndLeavesItsShield() {
        this.world.installLevel(this.world.level().withGround(BoardFixtures.groundWith(Landmark.at(LandmarkKind.POND, 0, 0))));
        DefinedEnemyMob mended = this.mob(Rank.GRUNT);
        mended.applyEffect(Effect.heal(1, 100, DamageSink.none()));
        mended.applyEffect(Effect.shield(50, 100, DamageSink.none()));

        this.splash.cast(SpellAim.at(new Vec2(0, 0)));

        assertThat(mended.hasEffect(EffectKind.HEAL)).isFalse();
        assertThat(mended.hasEffect(EffectKind.SHIELD)).isTrue();
    }

    @Test
    void whereNoPondLiesItIsRefused() {
        this.mob(Rank.GRUNT);

        assertThat(this.splash.cast(SpellAim.at(new Vec2(0, 0)))).isFalse();
    }

    private DefinedEnemyMob mob(Rank rank) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("walker").withHealthAndPrice(1000, 0), rank);
    }
}
