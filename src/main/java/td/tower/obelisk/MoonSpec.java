package td.tower.obelisk;

/**
 * The moon's shadow, opposite the Sundial's: it hits as the sun's does, and an enemy that carries Revealed takes
 * {@code revealedToll} Toll from it instead of one. {@link #none()} rises no moon.
 */
public record MoonSpec(int revealedToll) {

    private static final MoonSpec NONE = new MoonSpec(0);

    public static MoonSpec none() {
        return NONE;
    }

    public static MoonSpec rising(int revealedToll) {
        return new MoonSpec(revealedToll);
    }

    public boolean rises() {
        return this.revealedToll > 0;
    }
}
