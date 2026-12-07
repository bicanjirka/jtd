package td.ui.render;

/** The missile an Aerie holds in its nest and flies: one drawing in both places. */
public enum LoadedMissile {
    /** A blue dart. */
    FROST,
    /** A red diamond shard. */
    RUBY,
    /** A pale green wisp with a dark eye and a fading tail. */
    SHADE;

    /** The tone it is drawn in, and the frost it leaves round what it holds. */
    public EffectLook look() {
        return switch (this) {
            case FROST -> EffectLook.MISSILE;
            case RUBY -> EffectLook.RUBY;
            case SHADE -> EffectLook.SHADE;
        };
    }
}
