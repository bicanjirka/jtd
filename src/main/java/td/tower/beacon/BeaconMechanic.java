package td.tower.beacon;

import td.tower.upgrade.Mechanic;

/** What one owned node does to the Beacon's light; nothing by default. */
public interface BeaconMechanic extends Mechanic {

    default LightSpec refineSpec(LightSpec spec) {
        return spec;
    }
}
