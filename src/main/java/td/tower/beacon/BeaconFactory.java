package td.tower.beacon;

import td.enemy.EnemyRegistry;
import td.enemy.EnemySelection;
import td.stat.DaylightField;
import td.tower.TowerParts;
import td.tower.TowerRoster;
import td.tower.upgrade.OwnedMechanics;
import td.zone.ZoneRoster;

/** Puts a Beacon together from its parts: its light, what the light does and the light it throws. */
public final class BeaconFactory {

    private BeaconFactory() {
    }

    /**
     * A Beacon from {@code parts}, holding {@code mechanics}: it lights {@code towers}, adds to {@code daylight},
     * shines on {@code enemies}, points its Spotlight where {@code pointing} says and eases the fields in {@code zones} where its thrown light lands.
     */
    public static BeaconTower of(TowerParts parts, OwnedMechanics<BeaconMechanic> mechanics, TowerRoster towers,
                                 DaylightField daylight, EnemyRegistry enemies, EnemySelection pointing,
                                 ZoneRoster zones) {
        BeaconLight light = new BeaconLight(mechanics, parts.published());
        BeaconLightfall lightfall = new BeaconLightfall(parts.cooldowns(), parts.clock(), parts.published(),
                parts.hits(), parts.site(), light, towers, enemies, zones);
        return new BeaconTower(parts.site(), parts.published(), parts.hits(), towers, daylight, enemies, mechanics, light,
                new BeaconPrism(parts.site(), parts.hits()), new BeaconSheet(light),
                new BeaconSpotlight(parts.site(), parts.hits(), pointing, BeaconTower.LINGER_TICKS), lightfall);
    }
}
