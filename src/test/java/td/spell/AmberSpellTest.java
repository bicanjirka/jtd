package td.spell;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.GroundTrait;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AmberSpellTest {

    private final GameWorld world = WorldFixtures.newWorldOnStraightPath();
    private int tick;
    private final CastStock stock = new CastStock(() -> false);
    private final AmberSpell amber = new AmberSpell(this.world.enemies(), this.world::level, () -> this.tick, this.stock);

    private DefinedEnemyMob mob(String id) {
        return EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition(id).withHealthAndPrice(1000, 0));
    }

    private void play(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.tick++;
            EnemyFixtures.tickEnemies(this.world, this.tick, this.tick);
            this.amber.settle(this.tick, true);
        }
    }

    private static void kill(DefinedEnemyMob mob) {
        mob.takeHit(Damage.physical(Integer.MAX_VALUE / 2), AttackProfile.none());
    }

    @Test
    void theFirstToTouchItCarriesItAndTheOneBehindTakesItWhereThatOneIsKilled() {
        DefinedEnemyMob first = this.mob("first");
        this.play(40);
        DefinedEnemyMob second = this.mob("second");
        this.play(1);

        boolean cast = this.amber.cast(SpellAim.at(new Vec2(first.getX() + 40, 0)));
        this.play(40);
        boolean firstCarries = first.hasEffect(EffectKind.AMBERED);
        boolean secondCarries = second.hasEffect(EffectKind.AMBERED);
        kill(first);
        Vec2 fell = first.position();
        this.play(1);
        Vec2 lies = this.amber.marks().getFirst().at();
        while (second.getX() < fell.x()) {
            this.play(1);
        }

        assertThat(cast).isTrue();
        assertThat(firstCarries).isTrue();
        assertThat(secondCarries).isFalse();
        assertThat(lies).isEqualTo(fell);
        assertThat(second.hasEffect(EffectKind.AMBERED)).isTrue();
        assertThat(this.amber.marks()).hasSize(1);
    }

    @Test
    void lyingUntouchedItIsGoneOnceItsTimeIsOverAndTakesNobodyAfter() {
        this.amber.cast(SpellAim.at(new Vec2(500, 0)));
        this.play(AmberSpell.LIES_TICKS - 1);
        int before = this.amber.marks().size();
        this.play(1);

        assertThat(before).isEqualTo(1);
        assertThat(this.amber.marks()).isEmpty();
    }

    @Test
    void eachPieceSticksToAnotherEnemyAndAFlierTakesNone() {
        DefinedEnemyMob flier = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("flier")
                .withHealthAndPrice(1000, 0).withTraits(List.of(GroundTrait.airborne())));
        DefinedEnemyMob one = this.mob("one");
        DefinedEnemyMob other = this.mob("other");
        this.play(20);
        this.stock.roundWon();

        this.amber.cast(SpellAim.at(one.position()));
        this.amber.cast(SpellAim.at(one.position()));

        assertThat(List.of(one, other)).allMatch(mob -> mob.hasEffect(EffectKind.AMBERED));
        assertThat(flier.hasEffect(EffectKind.AMBERED)).isFalse();
    }

    @Test
    void aCleanseDoesNotRidItsCarrierOfIt() {
        DefinedEnemyMob carrier = this.mob("carrier");
        this.play(20);
        this.amber.cast(SpellAim.at(carrier.position()));

        carrier.lift(Cleanse.everyDebuff());
        this.play(1);

        assertThat(carrier.hasEffect(EffectKind.AMBERED)).isTrue();
    }

    @Test
    void offEveryLaneItIsRefusedAndSpendsNothing() {
        int held = this.stock.held();

        boolean cast = this.amber.cast(SpellAim.at(new Vec2(500, 500)));

        assertThat(cast).isFalse();
        assertThat(this.stock.held()).isEqualTo(held);
    }

    @Test
    void whatLiesAsTheRoundEndsIsGoneBeforeItsTime() {
        this.amber.cast(SpellAim.at(new Vec2(500, 0)));
        this.amber.roundOver(this.tick);
        this.play(AmberSpell.LIES_TICKS / 2);

        assertThat(this.amber.marks()).isEmpty();
    }
}
