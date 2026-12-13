package td.enemy;

import td.effect.AgilityShieldTemplate;
import td.effect.CrackTemplate;
import td.effect.DazeTemplate;
import td.effect.Effect;
import td.effect.EffectKind;
import td.effect.EffectTemplate;
import td.effect.EnGardeTemplate;
import td.effect.HealTemplate;
import td.effect.InvisibleTemplate;
import td.effect.KneelTemplate;
import td.effect.ResolveTemplate;
import td.effect.SealTemplate;
import td.effect.ShieldTemplate;
import td.effect.SpellproofTemplate;
import td.effect.SprintTemplate;
import td.effect.UnyieldingTemplate;
import td.effect.WitherTemplate;
import td.stat.EnemyStat;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.Locale;

/** What an effect an ability gives says: its kind, how much of it and for how long. */
final class GivenEffectText {

    private GivenEffectText() {
    }

    static TermText of(EffectTemplate template) {
        return switch (template) {
            case ShieldTemplate shield -> TermText.of(EffectKind.SHIELD)
                    .plus(" of " + size(shield.points(), shield.healthShare()) + against(shield)
                            + (shield.durationTicks() == Effect.LASTING_TICKS ? " until broken" : lasting(shield.durationTicks())));
            case AgilityShieldTemplate shield -> TermText.of(EffectKind.SHIELD).plus(" of "
                    + TermNumbers.number(100f * shield.healthSharePerPoint()) + "% of its full health for each point of ")
                    .plus(EnemyStat.AGILITY).plus(" it has, until broken");
            case HealTemplate heal -> TermText.of(EffectKind.HEAL)
                    .plus(" of " + healOf(heal));
            case SprintTemplate sprint -> TermText.of(EffectKind.SPRINTING).plus(lasting(sprint.durationTicks()));
            case SpellproofTemplate spellproof -> TermText.of(EffectKind.SPELLPROOF)
                    .plus(" of " + TermNumbers.number(spellproof.stacks()) + " stacks");
            case ResolveTemplate resolve -> TermText.of(EffectKind.RESOLVE)
                    .plus(" of " + TermNumbers.number(resolve.stacks()) + " stacks" + lasting(resolve.durationTicks()));
            case UnyieldingTemplate unyielding -> TermText.of(EffectKind.UNYIELDING)
                    .plus(lasting(unyielding.durationTicks()));
            case EnGardeTemplate _ -> TermText.of("a stack of ").plus(EffectKind.EN_GARDE).plus(lasting(Effect.LASTING_TICKS));
            case InvisibleTemplate invisible -> TermText.of(EffectKind.INVISIBLE)
                    .plus(invisible.durationTicks() == Effect.LASTING_TICKS ? " until it is lifted" : lasting(invisible.durationTicks()));
            case CrackTemplate crack -> TermText.of(EffectKind.CRACKED)
                    .plus(" of " + TermNumbers.number(crack.stacks()) + " stacks" + lasting(EffectKind.CRACKED_TICKS));
            case WitherTemplate wither -> TermText.of(EffectKind.WITHERED).plus(lasting(wither.durationTicks()));
            case DazeTemplate daze -> TermText.of(EffectKind.DAZED)
                    .plus(lasting(daze.durationTicks()) + ", shortened by tenacity");
            case KneelTemplate kneel -> TermText.of(EffectKind.KNEELING).plus(lasting(kneel.durationTicks()));
            case SealTemplate seal -> TermText.of(EffectKind.SEALED).plus(lasting(seal.durationTicks()));
        };
    }

    /** How much {@code heal} gives, and for how long. */
    static String healOf(HealTemplate heal) {
        return size(heal.pointsPerTick() * heal.durationTicks(), heal.healthShare()) + " over " + seconds(heal.durationTicks());
    }

    /** How much it gives: {@code points}, or a share of its caster's full health. */
    private static String size(float points, float healthShare) {
        return healthShare > 0f ? TermNumbers.percent(healthShare) + " of its full health" : TermNumbers.number(points);
    }

    private static String against(ShieldTemplate shield) {
        if (shield.holdsAll()) {
            return " against all damage, even what goes past other shields,";
        }
        return shield.restrictedTo().map(restricted -> " against " + restricted.name().toLowerCase(Locale.ROOT)).orElse("");
    }

    private static String lasting(int ticks) {
        return ticks == Effect.LASTING_TICKS ? " for good" : " for " + seconds(ticks);
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
