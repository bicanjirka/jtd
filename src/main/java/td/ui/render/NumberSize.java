package td.ui.render;

/** How large a damage number is beside a regular one: a shield's share smaller, a crit's larger. */
public enum NumberSize {
    SMALL(0.75f),
    REGULAR(1f),
    LARGE(1.5f);

    private final float scale;

    NumberSize(float scale) {
        this.scale = scale;
    }

    /** Its height as a share of a regular number's. */
    public float scale() {
        return this.scale;
    }
}
