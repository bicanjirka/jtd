package td.tower.scorcher;

/**
 * How its stream is drawn: the fuel it pours, and the bands its nodes give it, each sized as it pours.
 */
public record StreamLook(ScorcherFuel fuel, FlameBand core, FlameBand middle) {

    /** How many nodes heat its middle band: 0 for none, gold from the first, blue from the second. */
    public int middleHeat() {
        return MiddleFlameMechanic.nodesIn(this.middle);
    }

    /** Whether its middle burns blue. */
    public boolean blueFlame() {
        return this.middleHeat() > 1;
    }
}
