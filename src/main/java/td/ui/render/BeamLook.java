package td.ui.render;

/** A beam of light a tower throws: what it is, and the role its colour is kept under. */
public enum BeamLook {
    /** A hairline to an enemy the light reveals. */
    REVEAL_RAY(EffectLook.REVEAL_RAY),
    /** A Spotlight's beam on the enemy it holds, one a pick. */
    SEARCHLIGHT(EffectLook.SPOTLIGHT),
    LAST_LIGHT(EffectLook.SPOTLIGHT_EMBER),
    RINGLEADER(EffectLook.SPOTLIGHT_GOLD),
    /** The Watchman's beam on the tower it watches over. */
    WATCH(EffectLook.WATCH_BEAM);

    private final EffectLook role;

    BeamLook(EffectLook role) {
        this.role = role;
    }

    public EffectLook role() {
        return this.role;
    }
}
