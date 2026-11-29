package td.tower.obelisk;

import td.tower.upgrade.Mechanic;


/**
 * What one owned node does to the Obelisk. A mechanic reshapes the spec the tower reads every tick; it does nothing by
 * default, so a mechanic implements only its own.
 */
public interface ObeliskMechanic extends Mechanic {

    default ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec;
    }

}
