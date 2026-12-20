package td.tower.scorcher;

import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;

/**
 * Golden Flame and Blue Flame: the middle of the cone burns in a hotter colour and pours more, all the way out to its
 * reach, on top of the Core; in any kind of fire. Each node that brings it adds its share to the same band.
 */
final class MiddleFlameMechanic implements ScorcherMechanic {

    private static final float SHARE = 0.6f;
    private static final float MORE = 0.25f;

    private final String colour;

    MiddleFlameMechanic(String colour) {
        this.colour = colour;
    }

    /** How many nodes heat {@code middle}, each having added its share. */
    static int nodesIn(FlameBand middle) {
        return Math.round(middle.more() / MORE);
    }

    @Override
    public ScorcherSpec refineSpec(ScorcherSpec spec) {
        return spec.withMiddle(new FlameBand(SHARE, spec.middle().more() + MORE));
    }

    @Override
    public TermText describe() {
        return TermText.of("the middle " + TermNumbers.percent(SHARE) + " of the cone's width pours "
                + TermNumbers.percent(MORE) + " more ").plus(TowerTerm.FLAME).plus(", on top of the ")
                .plus(TowerTerm.CORE).plus(", and shines " + this.colour);
    }
}
