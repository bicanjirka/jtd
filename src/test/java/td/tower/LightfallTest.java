package td.tower;

import org.junit.jupiter.api.Test;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyMob;
import td.fixtures.BoardFixtures;
import td.fixtures.CooldownFixtures;
import td.fixtures.EnemyFixtures;
import td.fixtures.FakeEnemyMob;
import td.fixtures.TowerFixtures;
import td.fixtures.WorldFixtures;
import td.path.Vec2;
import td.stat.DisruptionPenalty;
import td.stat.StatModifiers;
import td.tower.ability.AbilityState;
import td.tower.ability.Cooldown;
import td.tower.beacon.BeaconMechanic;
import td.tower.beacon.BeaconTower;
import td.tower.beacon.LanternMechanic;
import td.tower.beacon.LightfallMechanic;
import td.tower.beacon.SpotlightMechanic;
import td.tower.sniper.SniperTower;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.upgrade.MechanicCatalogue;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.world.GameWorld;
import td.zone.Zone;
import td.zone.ZoneOwner;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static td.tower.upgrade.MechanicCatalogue.entry;

/** Lightfall on a Beacon built here: what shortens its cooldown, and what the light it throws does while it stands. */
class LightfallTest {

    private static final int SCALE = BoardFixtures.SCALE;
    private static final UpgradeNode LANTERN = UpgradeNode.of("test.lantern", "Lantern", 1);
    private static final UpgradeNode LIGHTFALL = UpgradeNode.of("test.lightfall", "Lightfall", 1);
    private static final MechanicCatalogue<BeaconMechanic> MECHANICS = MechanicCatalogue.of(
            entry(LANTERN.id(), LanternMechanic::new),
            entry(LIGHTFALL.id(), LightfallMechanic::new),
            entry("test.spotlight", SpotlightMechanic::new));
    private static final UpgradeNode SPOTLIGHT = UpgradeNode.of("test.spotlight", "Spotlight", 1);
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

    private void turn() {
        this.beacon.beginTick(this.tick);
        this.beacon.doTick(this.tick++);
    }

    /** Throws the light, its cooldown over, onto the far tower. */
    private void throwOntoTheFarTower() {
        this.beacon.readyAbilities();
        this.beacon.beginTick(this.tick);
        assertThat(this.caster().cast(SpellAim.at(new Vec2(this.far.getX(), this.far.getY())))).isTrue();
    }

    @Test
    void eachTowerInItsOwnLightAndItselfTakesTimeOffTheCooldownAsItStartsAndOneOnlyTheThrownLightLightsNone() {
        CooldownFixtures.letRunWith(this.world, FakeEnemyMob.at(this.far.getX(), this.far.getY()));

        this.throwOntoTheFarTower();
        this.turn();
        this.turn();

        assertThat(this.beacon.kind().shinesOn(this.far)).isTrue();
        AbilityState.Cooling cooling = CooldownFixtures.of(this.beacon);
        assertThat(cooling.cooldown().ticks() - cooling.totalTicks())
                .isEqualTo(Cooldown.ticksOf(2 * LightfallMechanic.LIT_SECONDS_OFF));
    }

    @Test
    void theSpotlightHoldsTheClickedEnemyInTheThrownLightToo() {
        GameWorld lane = WorldFixtures.newWorldOnStraightPath();
        DefinedEnemyMob clicked = EnemyFixtures.plainMob(lane, 1_000_000, 0);
        EnemyFixtures.tickEnemies(lane, 1, 2);
        Vec2 at = new Vec2(clicked.getX(), clicked.getY());
        ComposedTower<BeaconTower> away = TowerFixtures.beaconOwning(lane, FAR, 0,
                UpgradeTree.of(LANTERN, LIGHTFALL, SPOTLIGHT), MECHANICS);
        lane.towers().add(away);
        lane.enemySelection().requestAt((int) at.x(), (int) at.y());
        lane.enemySelection().applyRequest(lane.enemies());
        away.beginTick(2);
        away.doTick(2);
        Optional<EnemyMob> heldBefore = away.kind().heldEnemy();

        away.readyAbilities();
        away.beginTick(3);
        away.spellCaster().orElseThrow().cast(SpellAim.at(at));
        away.doTick(3);

        assertThat(heldBefore).isEmpty();
        assertThat(away.kind().heldEnemy()).containsSame(clicked);
    }

    @Test
    void aTowerBuiltInItsLightOnceTheCooldownRunsTakesNothingOffIt() {
        CooldownFixtures.letRunWith(this.world, FakeEnemyMob.at(this.far.getX(), this.far.getY()));
        this.turn();
        int total = CooldownFixtures.of(this.beacon).totalTicks();

        this.place(TowerFixtures.sniper(this.world, 1, 2));
        this.turn();

        assertThat(this.beacon.kind().litTowers()).hasSize(3);
        assertThat(CooldownFixtures.of(this.beacon).totalTicks()).isEqualTo(total);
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
    void theLightItThrowsStartsItsCooldownOver() {
        this.throwOntoTheFarTower();

        assertThat(CooldownFixtures.of(this.beacon).isReady()).isFalse();
    }

    @Test
    void aSecondCastIsRefusedWhileTheLightItThrewStands() {
        this.throwOntoTheFarTower();
        this.beacon.readyAbilities();

        boolean again = this.caster().cast(SpellAim.at(new Vec2(this.lit.getX(), this.lit.getY())));

        assertThat(again).isFalse();
        assertThat(this.caster().offer().ready()).isFalse();
    }
}
