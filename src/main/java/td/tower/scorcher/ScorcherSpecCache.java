package td.tower.scorcher;

import td.tower.TowerSite;
import td.tower.TowerStatPublisher;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;

import java.util.List;

/**
 * Whom a Scorcher aims at and what it pours, as its owned mechanics make it: built again only once they or its range
 * change, since a spec is only its nodes' data on its range.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class ScorcherSpecCache {

    private final TowerSite site;
    private final TowerStatPublisher published;
    private final OwnedMechanics<ScorcherMechanic> mechanics;
    /** The spec made last, with the mechanics and the range it was made from. */
    private ScorcherSpec built;
    private List<ScorcherMechanic> builtFrom = List.of();
    private float builtOn = Float.NaN;

    /** The spec of the Scorcher at {@code site}, its range read from {@code published}, holding {@code mechanics}. */
    ScorcherSpecCache(TowerSite site, TowerStatPublisher published, OwnedMechanics<ScorcherMechanic> mechanics) {
        this.site = site;
        this.published = published;
        this.mechanics = mechanics;
    }

    ScorcherSpec now() {
        return this.of(this.mechanics.all());
    }

    /** As the mechanics in {@code owned}, read once by a caller that also walks them, make it. */
    ScorcherSpec of(List<ScorcherMechanic> owned) {
        float range = this.published.stats().rangeReal();
        if (owned == this.builtFrom && range == this.builtOn) {
            return this.built;
        }
        ScorcherSpec spec = ScorcherSpec.from(this.site.viewpoint(range));
        for (ScorcherMechanic mechanic : owned) {
            spec = mechanic.refineSpec(spec);
        }
        this.builtFrom = owned;
        this.builtOn = range;
        this.built = spec;
        return spec;
    }
}
