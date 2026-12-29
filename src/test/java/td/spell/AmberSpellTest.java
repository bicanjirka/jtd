package td.spell;

import org.junit.jupiter.api.Test;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.Cleanse;
import td.effect.EffectKind;
import td.enemy.Ability;
import td.enemy.AbilitySpawnShape;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.FloorErrands;
import td.enemy.GroundTrait;
import td.enemy.PeriodicTrigger;
import td.enemy.SendInPlaceAction;
import td.enemy.SpawnEnemiesAction;
import td.fixtures.EnemyFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.tower.spell.SpellAim;
import td.world.GameWorld;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AmberSpellTest {

    private static final int LONG_TICKS = 1000;
    private static final int SENDS_AFTER = 40;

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
    void lyingUntouchedItStaysUntilTheRoundIsOverAndThenGoes() {
        this.amber.cast(SpellAim.at(new Vec2(500, 0)));
        this.play(LONG_TICKS);
        int before = this.amber.marks().size();

        this.amber.roundOver(this.tick);
        this.play(LONG_TICKS);

        assertThat(before).isEqualTo(1);
        assertThat(this.amber.marks()).isEmpty();
    }

    @Test
    void aCarrierThatStepsOffForOthersToFightLeavesItForThemAndIsRidOfIt() {
        this.world.getEnemyCatalog().register(EnemyFixtures.simpleDefinition("standIn"));
        DefinedEnemyMob sender = EnemyFixtures.liveMob(this.world, EnemyFixtures.simpleDefinition("sender").withHealthAndPrice(1000, 0)
                .withAbilities(List.of(new Ability(AbilityTerm.GUARD, new PeriodicTrigger(SENDS_AFTER), new SendInPlaceAction(
                        new SpawnEnemiesAction("standIn", new AbilitySpawnShape(1, 0), false), 1f, 0f).behind(1f)))));
        this.play(SENDS_AFTER / 2);
        this.amber.cast(SpellAim.at(sender.position()));
        boolean carriedIt = sender.hasEffect(EffectKind.AMBERED);

        while (sender.validTarget()) {
            this.play(1);
        }
        this.play(1);
        boolean stillHasIt = sender.hasEffect(EffectKind.AMBERED);
        Vec2 lies = this.amber.marks().getFirst().at();
        DefinedEnemyMob standIn = EnemyFixtures.bodiesOf(this.world, "standIn").getFirst();
        while (standIn.getX() < lies.x()) {
            this.play(1);
        }

        assertThat(carriedIt).isTrue();
        assertThat(stillHasIt).isFalse();
        assertThat(lies).isEqualTo(sender.position());
        assertThat(standIn.hasEffect(EffectKind.AMBERED)).isTrue();
    }

    @Test
    void aCarrierTakenAwayForAWhileKeepsIt() {
        DefinedEnemyMob carrier = this.mob("carrier");
        this.play(20);
        this.amber.cast(SpellAim.at(carrier.position()));

        boolean taken = FloorErrands.take(carrier, 10);
        this.play(5);
        boolean away = !carrier.validTarget();
        this.play(10);

        assertThat(taken && away).isTrue();
        assertThat(this.amber.marks()).allMatch(mark -> mark.carrier().isPresent());
        assertThat(carrier.hasEffect(EffectKind.AMBERED)).isTrue();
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
}
