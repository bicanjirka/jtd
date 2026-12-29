package td.ui.enemy;

import td.effect.EffectKind;
import td.ui.render.MarkerLook;

/** The look each effect kind shows by wherever it is drawn: its sign, its rim, its aura, its cast and its term. */
public final class EffectMarkerLooks {

    private EffectMarkerLooks() {
    }

    public static MarkerLook of(EffectKind kind) {
        return switch (kind) {
            case CHILL -> MarkerLook.CHILL;
            case BURN -> MarkerLook.BURN;
            case FREEZE -> MarkerLook.FREEZE;
            case SHIELD -> MarkerLook.SHIELD;
            case INVISIBLE -> MarkerLook.INVISIBLE;
            case HEAL -> MarkerLook.HEAL;
            case VULNERABLE -> MarkerLook.VULNERABLE;
            case REVEALED -> MarkerLook.REVEALED;
            case POISON -> MarkerLook.POISON;
            case IRRADIATED -> MarkerLook.IRRADIATED;
            case SCORCHED -> MarkerLook.SCORCHED;
            case SICKENED -> MarkerLook.SICKENED;
            case SUNDERED -> MarkerLook.SUNDERED;
            case EXPOSED -> MarkerLook.EXPOSED;
            case PRIORITY -> MarkerLook.PRIORITY;
            case DAZED -> MarkerLook.DAZED;
            case DOOM -> MarkerLook.DOOM;
            case BLIGHT -> MarkerLook.BLIGHT;
            case BACKLASH -> MarkerLook.BACKLASH;
            case EFFIGY -> MarkerLook.EFFIGY;
            case SILENCED -> MarkerLook.SILENCED;
            case ANCHORED -> MarkerLook.ANCHORED;
            case UNRAVELED -> MarkerLook.UNRAVELED;
            case TOLL -> MarkerLook.TOLL;
            case DRAGGED -> MarkerLook.DRAGGED;
            case DEAD_ZONE -> MarkerLook.DEAD_ZONE;
            case WITHERED -> MarkerLook.WITHERED;
            case AGES -> MarkerLook.AGES;
            case AMBERED -> MarkerLook.AMBERED;
            case WET -> MarkerLook.WET;
            case CRACKED -> MarkerLook.CRACKED;
            case SINGED -> MarkerLook.SINGED;
            case TARRED -> MarkerLook.TARRED;
            case BLEEDING -> MarkerLook.BLEEDING;
            case SOULFIRE -> MarkerLook.SOULFIRE;
            case SPRINTING -> MarkerLook.SPRINTING;
            case HASTENED -> MarkerLook.HASTENED;
            case SPELLPROOF -> MarkerLook.SPELLPROOF;
            case UNYIELDING -> MarkerLook.UNYIELDING;
            case RESOLVE -> MarkerLook.RESOLVE;
            case EN_GARDE -> MarkerLook.EN_GARDE;
            case KNEELING -> MarkerLook.KNEELING;
            case SEALED -> MarkerLook.SEALED;
        };
    }
}
