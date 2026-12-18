package td.tower.scorcher;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Blue Flame: the middle of the cone glows white and pours more, all the way out to its reach, on top of the Core,
 * whose fire turns blue; in either kind of fire. Each node that brings it adds its share to the same band.
 */
final class BlueFlameMechanic implements ScorcherMechanic {

    private static final float SHARE = 0.6f;
    private static final float MORE = 0.25f;

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withMiddle(new FlameBand(SHARE, spec.middle().more() + MORE));
    }

    @Override
    public TermText describe() {
        return TermText.of("the middle " + TermNumbers.percent(SHARE) + " of the cone's width pours "
                + TermNumbers.percent(MORE) + " more ").plus(TowerTerm.FLAME).plus(", on top of the ")
                .plus(TowerTerm.CORE).plus(", and shines white round a blue ").plus(TowerTerm.CORE);
    }
}
