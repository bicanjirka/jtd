package td.enemy;

import td.effect.AgilityShieldTemplate;
import td.effect.CrackTemplate;
import td.effect.DazeTemplate;
import td.effect.EffectTemplate;
import td.effect.EnGardeTemplate;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.KneelTemplate;
import td.effect.ResolveTemplate;
import td.effect.ShieldTemplate;
import td.effect.SpellproofTemplate;
import td.effect.SprintTemplate;
import td.effect.UnyieldingTemplate;
import td.effect.WitherTemplate;

/** What kind of thing an ability does, as the player reads its wind-up and its release. */
public enum CastFamily {
    /** Gives health back. */
    HEAL,
    /** Protects with a shield. */
    WARD,
    /** Puts a timed status on itself or its allies: a sprint, haste, a proofing, resolve, invisibility, or a weakness. */
    BOON,
    /** Calls or becomes other enemies. */
    SUMMON,
    /** Pushes its allies along. */
    SHOVE,
    /** Turns health back in time. */
    REWIND,
    /** Strikes at the towers. */
    HEX,
    /** Freezes towers. */
    FROST;

    /** The family of what {@code action} does. */
    public static CastFamily of(AbilityAction action) {
        return switch (action) {
            case ApplyEffectAction apply -> of(apply.template());
            case BirthAction _, FellCalledAction _ -> SUMMON;
            case ShoveAlliesAction _ -> SHOVE;
            case RewindAction _ -> REWIND;
            case CleanseAction _, PurgeAction _, AbsorbShadowAction _, MistAction _ -> HEAL;
            case CutAttackersAction _, BlackoutAction _ -> HEX;
            case SignalAction _ -> BOON;
            case FreezeAttackersAction _, FreezeNearAction _ -> FROST;
            case LeaveZoneAction zone -> switch (zone.kind()) {
                case HEALING_GROUND -> HEAL;
                case HASTE_GROUND -> BOON;
                case WARD_MINE -> WARD;
                case BLINDING_FIELD, JAMMING_FIELD -> HEX;
                case HARDENING_GROUND, RAIN -> HEAL;
                case PARCEL -> BOON;
            };
        };
    }

    private static CastFamily of(EffectTemplate template) {
        return switch (template) {
            case HealTemplate _, KneelTemplate _ -> HEAL;
            case ShieldTemplate _, AgilityShieldTemplate _ -> WARD;
            case SprintTemplate _, SpellproofTemplate _, ResolveTemplate _, UnyieldingTemplate _, InvisibleTemplate _,
                 EnGardeTemplate _, CrackTemplate _, WitherTemplate _, DazeTemplate _ -> BOON;
        };
    }
}
