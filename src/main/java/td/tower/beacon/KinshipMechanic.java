package td.tower.beacon;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/** Kinship: Tier I's own node. A mixed cluster learns faster, beside any lesson bought. */
public final class KinshipMechanic implements BeaconMechanic {

    /** The XP share each other tower type in the light adds. */
    public static final float XP_PER_TYPE = 0.05f;
    /** The most other types it counts. */
    public static final int TYPE_CAP = 5;

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withKinship();
    }

    /** The XP share it adds for {@code otherTypes} other tower types in the light. */
    public static float xpFor(int otherTypes) {
        return XP_PER_TYPE * Math.min(TYPE_CAP, otherTypes);
    }

    @Override
    public TermText describe() {
        return TermText.of(TowerTerm.KINSHIP).plus(": ").plus(TowerTerm.LIT).plus(" towers, the Beacon too, earn "
                + TermNumbers.signedPercent(XP_PER_TYPE) + " XP for each other tower type in the light, the Beacon "
                + "counted, up to " + TYPE_CAP);
    }
}
