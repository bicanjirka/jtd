package td.ui.enemy;

import td.effect.EffectKind;

/** Where on or around an enemy a status shows itself, if anywhere. */
enum SignPlace {
    /** The body itself changes: a wash over it, or something wrapped round it. */
    BODY,
    /** Something rises off the body, or falls from it. */
    RISING,
    /** Something grips the body from outside. */
    HOLD,
    /** A sign in the row under the body. */
    BELT,
    /** A rim along the body's edge. */
    RIM,
    /** A mark over the head. */
    OVER_HEAD,
    /** The aura its caster draws round it. */
    AURA,
    /** Nowhere on the board: the Info pane, or the field on the ground, says it. */
    NONE;

    /** Where {@code kind} shows; every kind is decided here. */
    static SignPlace of(EffectKind kind) {
        return switch (kind) {
            case FREEZE, SHIELD, INVISIBLE, DAZED, CHILL -> BODY;
            case BURN, SOULFIRE, POISON, BLEEDING, HEAL -> RISING;
            case VULNERABLE, SUNDERED, CRACKED, SINGED, TARRED, UNRAVELED, IRRADIATED, WITHERED, PRIORITY,
                 SPRINTING, HASTENED, SPELLPROOF, UNYIELDING, RESOLVE, TOLL, EXPOSED -> BELT;
            case SILENCED -> OVER_HEAD;
            case DOOM, BLIGHT, BACKLASH -> AURA;
            case SCORCHED, SICKENED, REVEALED, ANCHORED, DRAGGED, DEAD_ZONE -> NONE;
        };
    }
}
