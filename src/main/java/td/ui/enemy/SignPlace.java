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
    AURA;

    /** Where {@code kind} shows; every kind is decided here. */
    static SignPlace of(EffectKind kind) {
        return switch (kind) {
            case FREEZE, SHIELD, INVISIBLE, DAZED -> BODY;
            case BURN, SOULFIRE, POISON, BLEEDING, IRRADIATED, HEAL -> RISING;
            case CHILL, TARRED, ANCHORED, DRAGGED, AMBERED, WET -> HOLD;
            case TOLL, EXPOSED, VULNERABLE, PRIORITY, SUNDERED, CRACKED, UNRAVELED, SINGED, SCORCHED, SICKENED, WITHERED,
                 DEAD_ZONE, REVEALED, AGES -> BELT;
            case SPRINTING, HASTENED, SPELLPROOF, UNYIELDING, RESOLVE, EN_GARDE, KNEELING, SEALED -> RIM;
            case SILENCED -> OVER_HEAD;
            case DOOM, BLIGHT, BACKLASH, EFFIGY -> AURA;
        };
    }
}
