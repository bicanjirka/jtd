package td.tower.beacon;

import td.term.TermText;

/** Daylight: an aura stops at the light's edge. */
public final class DaylightMechanic implements BeaconMechanic {

    @Override
    public LightSpec refineSpec(LightSpec spec) {
        return spec.withEdge(LightSpec.Edge.DAYLIGHT);
    }

    @Override
    public TermText describe() {
        return TermText.of("an enemy in the light gives its allies no aura: no shroud, command, mending, ward or jam reaches out"
                + " of it");
    }
}
