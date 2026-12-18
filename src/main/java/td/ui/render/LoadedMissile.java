package td.ui.render;

/** The missile an Aerie holds in its nest and flies: one drawing in both places. */
public enum LoadedMissile {
    FROST,
    RUBY,
    SHADE,
    /** The Moonstone's. */
    MOONSTONE;

    /** The tone it is drawn in, and the frost it leaves round what it holds. */
    public EffectLook look() {
        return switch (this) {
            case FROST -> EffectLook.MISSILE;
            case RUBY -> EffectLook.RUBY;
            case SHADE -> EffectLook.SHADE;
            case MOONSTONE -> EffectLook.PEARL;
        };
    }
}
