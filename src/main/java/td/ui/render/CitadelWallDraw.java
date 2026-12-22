package td.ui.render;

/**
 * The half of an eight-sided wall round the Citadel that is behind it, or before it.
 *
 * @param x      the middle of the wall across
 * @param y      the middle of the wall's foot up and down
 * @param radius how far out its corners stand
 * @param height how tall it stands whole
 * @param left   how much of it hits have left, 0 to 1
 * @param risen  how far out of the ground it is, 0 to 1, its far side first
 * @param fallen how far apart it has flown, 0 standing to 1 gone
 * @param flash  how bright a hit on it flares, 0 to 1
 */
public record CitadelWallDraw(Kind kind, float x, float y, float radius, float height, float left, float risen,
                              float fallen, float flash, float alpha, boolean behind) implements CitadelBossDraw {

    /** What stands there: a Bulwark, the one its last phase raised, what is left of one that broke, or its low rampart. */
    public enum Kind { BULWARK, LAST_BULWARK, RUIN, RAMPART }

    @Override
    public DrawHeight drawHeight() {
        // Its far half is solid, so it lies under what stands inside it.
        return this.behind ? DrawHeight.GROUND : DrawHeight.STANDING;
    }
}
