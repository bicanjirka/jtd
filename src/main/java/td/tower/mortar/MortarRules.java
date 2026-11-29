package td.tower.mortar;

import td.tower.TowerSite;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.tower.targeting.Viewpoint;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;

/** What a Mortar's mechanics make it: whom it may shell, beyond its dead zone, and how its shells are drawn, fly and land. */
final class MortarRules {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final OwnedMechanics<MortarMechanic> mechanics;

    MortarRules(TowerSite site, TowerStatPublisher published, OwnedMechanics<MortarMechanic> mechanics) {
        this.site = site;
        this.published = published;
        this.mechanics = mechanics;
    }

    /** What the mechanics it owns now make it. */
    MortarSpec now() {
        return this.of(this.mechanics.all());
    }

    /** What the mechanics in {@code owned} would make it, at its stats now. */
    MortarSpec of(List<MortarMechanic> owned) {
        Viewpoint view = this.site.viewpoint(this.published.stats().rangeReal());
        MortarSpec spec = MortarSpec.from(view);
        for (MortarMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec.withReach(spec.reach().withDeadZone(this.published.stats().value(TowerStat.MINIMUM_RANGE) * view.cellSize()));
    }
}
