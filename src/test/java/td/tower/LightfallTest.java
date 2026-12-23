package td.tower;

import org.junit.jupiter.api.Test;
import td.damage.Damage;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.DisruptionPenalty;
import td.stat.StatModifiers;
import td.tower.beacon.BeaconMechanic;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.LanternMechanic;
import td.tower.beacon.LightfallMechanic;
import td.tower.sniper.SniperTower;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** Lightfall on a Beacon built here: what charges it, and what the light it throws does while it stands. */
class LightfallTest {

    private static final int SCALE = BoardFixtures.SCALE;
    private static final UpgradeNode LANTERN = UpgradeNode.of("test.lantern", "Lantern", 1);
    private static final UpgradeNode LIGHTFALL = UpgradeNode.of("test.lightfall", "Lightfall", 1);
    private static final MechanicCatalogue<BeaconMechanic> MECHANICS = MechanicCatalogue.of(
            entry(LANTERN.id(), LanternMechanic::new),
            entry(LIGHTFALL.id(), LightfallMechanic::new));
    /** A cell well past the Beacon's own light. */
    private static final int FAR = 12;

    private final GameWorld world = WorldFixtures.newWorldOnBoard(SCALE, 20, 20);
    private final ComposedTower<BeaconTower> beacon = this.place(TowerFixtures.beaconOwning(this.world, 1, 1,
            UpgradeTree.of(LANTERN, LIGHTFALL), MECHANICS));
    private final ComposedTower<SniperTower> lit = this.place(TowerFixtures.sniper(this.world, 2, 1));
    private final ComposedTower<SniperTower> far = this.place(TowerFixtures.sniper(this.world, FAR, FAR));
    private int tick = 1;

    private <T extends Tower> T place(T tower) {
        this.world.towers().add(tower);
        return tower;
    }

    private SpellCaster caster() {
        return this.beacon.spellCaster().orElseThrow();
    }

    private float bar() {
        return this.beacon.abilities().getFirst().bar().fill().inUnits();
    }

    private void turn() {
        this.beacon.beginTick(this.tick);
        this.beacon.doTick(this.tick++);
    }

    /** Throws the light, full charged, onto the far tower. */
    private void throwOntoTheFarTower() {
        this.beacon.fillAbilityBars();
        this.beacon.beginTick(this.tick);
        assertThat(this.caster().cast(SpellAim.at(new Vec2(this.far.getX(), this.far.getY())))).isTrue();
    }

    private static void landHits(ComposedTower<SniperTower> tower, int hits) {
        FakeEnemyMob target = FakeEnemyMob.at(tower.getX(), tower.getY());
        for (int i = 0; i < hits; i++) {
            tower.parts().hits().deal(target, Damage.physical(1));
        }
    }

    @Test
    void onlyHitsThatLandFromATowerInItsOwnLightChargeIt() {
        this.turn();
        float before = this.bar();

        FakeEnemyMob target = FakeEnemyMob.at(this.lit.getX(), this.lit.getY());
        for (int i = 0; i < 40; i++) {
            this.lit.parts().hits().dealPeriodic(target, Damage.physical(1));
        }
        landHits(this.far, 40);
        this.turn();
        float afterTicksAndDarkHits = this.bar();
        landHits(this.lit, 40);
        this.turn();

        assertThat(afterTicksAndDarkHits).isEqualTo(before);
        assertThat(this.bar()).isGreaterThan(before);
    }

    @Test
    void aTowerLitOnlyByTheLightItThrewChargesItNothing() {
        this.throwOntoTheFarTower();
        this.turn();
        float spent = this.bar();

        landHits(this.far, 40);
        this.turn();

        assertThat(this.beacon.kind().shinesOn(this.far)).isTrue();
        assertThat(this.bar()).isEqualTo(spent);
    }

    @Test
    void aTowerInTheThrownLightIsLitWhileItStandsAndNotAfter() {
        StatModifiers<TowerStat> dark = this.far.parts().published().stats().received();

        this.throwOntoTheFarTower();
        StatModifiers<TowerStat> whileItStands = this.far.parts().published().stats().received();
        int endsAt = this.beacon.kind().lightfall().thrown().orElseThrow().endsAt();
        this.tick = endsAt - 1;
        this.turn();
        StatModifiers<TowerStat> atItsLastTick = this.far.parts().published().stats().received();
        this.turn();

        assertThat(dark).isEqualTo(StatModifiers.none());
        assertThat(whileItStands).isEqualTo(this.beacon.kind().light());
        assertThat(atItsLastTick).isEqualTo(this.beacon.kind().light());
        assertThat(this.beacon.kind().lightfall().thrown()).isEmpty();
        assertThat(this.far.parts().published().stats().received()).isEqualTo(StatModifiers.none());
    }

    @Test
    void aHiddenEnemyInTheThrownLightIsRevealed() {
        FakeEnemyMob ghost = FakeEnemyMob.ghostAt(this.far.getX(), this.far.getY());
        this.world.enemies().setEnemies(new EnemyMob[]{ghost});

        this.throwOntoTheFarTower();
        this.turn();

        assertThat(ghost.hasEffect(EffectKind.REVEALED)).isTrue();
    }

    @Test
    void theThrownLightGoesOutWithTheWaveAndStandsOnWhileItsBeaconIsFrozen() {
        this.throwOntoTheFarTower();

        this.beacon.standDown(this.tick);
        boolean standsWhileStoodDown = this.beacon.kind().lightfall().thrown().isPresent();
        this.world.towers().endWave();

        assertThat(standsWhileStoodDown).isTrue();
        assertThat(this.beacon.kind().lightfall().thrown()).isEmpty();
        assertThat(this.far.parts().published().stats().received()).isEqualTo(StatModifiers.none());
    }

    @Test
    void asItLandsTheFieldsOverTheTowersItLightsAreCutToTheShareItsLightLetsThrough() {
        DisruptionPenalty penalty = DisruptionPenalty.blinding(0.6f);
        Zone overTheFar = Zone.blinding(this.far.getX(), this.far.getY(), SCALE, Zone.UNTIL_WAVE_END, penalty,
                ZoneOwner.nobody());
        Zone elsewhere = Zone.blinding(this.far.getX() + 5 * SCALE, this.far.getY(), SCALE, Zone.UNTIL_WAVE_END,
                penalty, ZoneOwner.nobody());
        this.world.zones().add(overTheFar);
        this.world.zones().add(elsewhere);
        float share = this.beacon.kind().light().get(TowerStat.DISRUPTION_TAKEN).applyTo(1f);

        this.throwOntoTheFarTower();

        assertThat(share).isLessThan(1f);
        assertThat(overTheFar.penalty().missChance()).isEqualTo(penalty.missChance() * share);
        assertThat(elsewhere.penalty()).isEqualTo(penalty);
    }

    @Test
    void theLightItThrowsSpendsItsCharge() {
        this.throwOntoTheFarTower();

        assertThat(this.bar()).isZero();
    }

    @Test
    void aSecondCastIsRefusedWhileTheLightItThrewStands() {
        this.throwOntoTheFarTower();
        this.beacon.fillAbilityBars();

        boolean again = this.caster().cast(SpellAim.at(new Vec2(this.lit.getX(), this.lit.getY())));

        assertThat(again).isFalse();
        assertThat(this.caster().offer().ready()).isFalse();
    }
}
