package td.enemy;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.util.TickRate;

import java.util.function.Function;

/** When an ability fires, as the player reads it: "every 3 s", "each time it dodges". */
final class TriggerText {

    private TriggerText() {
    }

    /** {@code enemyName} names an enemy by its id. */
    static TermText of(AbilityTrigger trigger, Function<String, String> enemyName) {
        return switch (trigger) {
            case PeriodicTrigger periodic -> TermText.of("every " + seconds(periodic.intervalTicks())
                    + (periodic.minHealthFraction() > 0f
                            ? ", while above " + TermNumbers.percent(periodic.minHealthFraction()) + " health" : "")
                    + (periodic.maxHealthFraction() < 1f
                            ? ", once below " + TermNumbers.percent(periodic.maxHealthFraction()) + " health" : ""));
            case OnceTrigger once -> TermText.of(once.hasWindow()
                    ? "once, after " + TermNumbers.number(once.delayTicks() / TickRate.TICKS_PER_SECOND) + " to "
                            + seconds(once.latestTicks())
                    : "once, after " + seconds(once.delayTicks()));
            case HealthThresholdTrigger threshold -> TermText.of("once, below "
                    + TermNumbers.percent(threshold.fraction()) + " health");
            case OnDeathTrigger _ -> TermText.of("when it dies");
            case TimeSinceLastHitTrigger idle -> TermText.of("after " + seconds(idle.windowTicks())
                    + " without being hit");
            case OnFirstDamageTakenTrigger _ -> TermText.of("the first time it is hit");
            case KinFallenTrigger kin -> TermText.of("once, if it still stands " + seconds(kin.afterTicks())
                    + " after " + withArticle(enemyName.apply(kin.kinId())) + " falls, counting only while no ").plus(EffectKind.FREEZE).plus(" or ")
                    .plus(EffectKind.SILENCED).plus(" is on it");
            case OnFreezeTrigger _ -> TermText.format("each time a {} lands on it", EffectKind.FREEZE);
            case EffectEndedTrigger ended -> TermText.format("each time its {} ends", ended.kind());
            case KinFallenNearbyTrigger kin -> TermText.of("each time a " + enemyName.apply(kin.kinId())
                    + " falls within " + TermNumbers.cells(kin.radiusCells()));
            case PhaseBeganTrigger began -> TermText.of(began.phase() == 0 ? "as it enters"
                    : "as phase " + TermNumbers.number(began.phase() + 1) + " begins");
            case ShieldBrokenTrigger broken -> TermText.format("each time hits, or {} as it goes up, break a {} raised in phase "
                    + TermNumbers.number(broken.phase() + 1), EffectKind.BACKLASH, EffectKind.SHIELD);
            case MomentTrigger moment -> TermText.of(moment.told());
            case MomentCameTrigger came -> TermText.of(came.told());
        };
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }

    /** {@code name} with "the" before it, once: a boss's own name may begin with it. */
    private static String withArticle(String name) {
        return name.startsWith("The ") ? "the " + name.substring("The ".length()) : "the " + name;
    }
}
