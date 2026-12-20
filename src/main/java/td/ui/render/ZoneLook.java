package td.ui.render;

/**
 * How a patch of ground zone or field is drawn, keeping the frame model AWT-free; {@code td.ui.paint.ZoneLooks} holds each
 * one's art. Patches are drawn in this order.
 */
public enum ZoneLook implements ColorRole {
    BURNING,
    TAR,
    FROST,
    FALLOUT,
    FLARE,
    HEALING,
    HARDENING,
    RAIN,
    HASTE,
    WARD,
    PARCEL,
    BLINDING,
    JAMMING,
    /** An Obelisk's field, one per stone's rune. */
    FIELD,
    FIELD_AGES,
    FIELD_STILLNESS,
    FIELD_SHADOW;

    /** Whether a patch of it stays as long as a tower does: a tower's field, not a zone that runs out. */
    public boolean lasts() {
        return switch (this) {
            case FIELD, FIELD_AGES, FIELD_STILLNESS, FIELD_SHADOW -> true;
            case BURNING, TAR, FROST, FALLOUT, FLARE, HEALING, HARDENING, RAIN, HASTE, WARD, PARCEL, BLINDING, JAMMING -> false;
        };
    }

    /** Whether an enemy leaves this ground. */
    public boolean isLeftByEnemy() {
        return switch (this) {
            case HEALING, HARDENING, RAIN, HASTE, WARD, PARCEL, BLINDING, JAMMING -> true;
            case BURNING, TAR, FROST, FALLOUT, FLARE, FIELD, FIELD_STILLNESS, FIELD_AGES, FIELD_SHADOW -> false;
        };
    }
}
