package td.tower.burst;

import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;

/** What a Burst's fork, Arc and hexes are like, as its owned mechanics make them at its range now. */
final class BurstSpecs {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final OwnedMechanics<BurstMechanic> mechanics;

    /** The specs of the Burst at {@code site}, its range read from {@code published}, holding {@code mechanics}. */
    BurstSpecs(TowerSite site, TowerStatPublisher published, OwnedMechanics<BurstMechanic> mechanics) {
        this.site = site;
        this.published = published;
        this.mechanics = mechanics;
    }

    BurstSpec now() {
        return this.of(this.mechanics.all());
    }

    /** As the mechanics in {@code owned}, read once by a caller that also walks them, make it. */
    BurstSpec of(List<BurstMechanic> owned) {
        BurstSpec spec = BurstSpec.from(this.site.viewpoint(this.published.stats().rangeReal()));
        for (BurstMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        return spec;
    }
}
