package td.tower.aerie;

import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.upgrade.OwnedMechanics;

import java.util.List;

/**
 * Whom an Aerie may hunt and what its freezes, nest and ice do, as its owned mechanics make them at its range now: kept
 * while the mechanics and the range stay as they were last read. A frame asks it of every Aerie several times and the
 * tick on every turn and landing; the sheet may ask it from the EDT, so it is one value replaced whole.
 */
final class AerieSpecCache {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final OwnedMechanics<AerieMechanic> mechanics;
    private volatile MadeSpec made;

    /** The spec of the Aerie at {@code site}, its range read from {@code published}, holding {@code mechanics}. */
    AerieSpecCache(TowerSite site, TowerStatPublisher published, OwnedMechanics<AerieMechanic> mechanics) {
        this.site = site;
        this.published = published;
        this.mechanics = mechanics;
        this.made = MadeSpec.of(site, mechanics.all(), published.stats().rangeReal());
    }

    /** The spec its mechanics and range make now. */
    AerieSpec now() {
        List<AerieMechanic> now = this.mechanics.all();
        float range = this.published.stats().rangeReal();
        MadeSpec last = this.made;
        if (last.mechanics() == now && last.range() == range) {
            return last.spec();
        }
        MadeSpec fresh = MadeSpec.of(this.site, now, range);
        this.made = fresh;
        return fresh.spec();
    }

    /** A spec, with the mechanics and the range in pixels it was made from. */
    private record MadeSpec(List<AerieMechanic> mechanics, float range, AerieSpec spec) {

        /** The spec of an Aerie at {@code site} holding {@code mechanics}, its range {@code range} pixels. */
        static MadeSpec of(TowerSite site, List<AerieMechanic> mechanics, float range) {
            AerieSpec spec = AerieSpec.from(site.viewpoint(range));
            for (AerieMechanic mechanic : mechanics) {
                spec = mechanic.refineSpec(spec);
            }
            return new MadeSpec(mechanics, range, spec);
        }
    }
}
