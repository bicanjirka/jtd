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
                            ? ", once below " + TermNumbers.percent(periodic.maxHealthFraction()) + " health" : "")
                    + phases(periodic));
            case OnceTrigger once -> TermText.of(once.hasWindow()
                    ? "once, after " + TermNumbers.number(once.delayTicks() / TickRate.TICKS_PER_SECOND) + " to "
                            + seconds(once.latestTicks())
                    : "once, after " + seconds(once.delayTicks()));
            case HealthThresholdTrigger threshold -> TermText.of("once, below "
                    + TermNumbers.percent(threshold.fraction()) + " health");
            case OnDeathTrigger _ -> TermText.of("when it dies");
            case TimeSinceLastHitTrigger idle -> TermText.of("after " + seconds(idle.windowTicks())
                    + " without being hit");
            case OnCriticalHitTakenTrigger _ -> TermText.of("each time it survives a crit");
            case OnFirstDamageTakenTrigger _ -> TermText.of("the first time it is hit");
            case OnDodgeTrigger _ -> TermText.of("each time it dodges");
            case KinFallenTrigger kin -> TermText.of("once, if it still stands " + seconds(kin.afterTicks())
                    + " after the " + enemyName.apply(kin.kinId()) + " falls");
            case OnFreezeTrigger _ -> TermText.format("each time a {} lands on it", EffectKind.FREEZE);
            case EffectEndedTrigger ended -> TermText.format("each time its {} ends", ended.kind());
            case KinFallenNearbyTrigger kin -> TermText.of("each time a " + enemyName.apply(kin.kinId())
                    + " falls within " + TermNumbers.cells(kin.radiusCells()));
            case PhaseBeganTrigger began -> TermText.of((began.phase() == 0 ? "as it enters"
                    : "as phase " + TermNumbers.number(began.phase() + 1) + " begins")
                    + (began.eachAfter() ? " and as each later phase begins" : ""));
            case ShieldBrokenTrigger broken -> TermText.format("each time hits, or {} as it goes up, break a {} raised in phase "
                    + TermNumbers.number(broken.phase() + 1), EffectKind.BACKLASH, EffectKind.SHIELD);
            case CandlesLitTrigger lit -> TermText.of("each time the last of its " + lit.candles().count() + " candles lights"
                    + (lit.fromPhase() == 0 ? "" : ", from phase " + TermNumbers.number(lit.fromPhase() + 1) + " on"));
            case ShadowCaughtTrigger caught -> TermText.of("once on each lap after the first, if it catches its shadow, which sets off "
                    + TermNumbers.cells(caught.aheadCells()) + " ahead of it and runs at its own unhurt pace");
            case CrossingTrigger crossing -> TermText.of(switch (crossing.side()) {
                case HALF_WAY -> "each time it is half way along a stretch";
                case LEAVES -> "each time it steps off the board";
                case COMES_BACK -> "each time it is back on the board";
            } + (crossing.firstPhase() == 0 ? "" : ", from phase " + TermNumbers.number(crossing.firstPhase() + 1) + " on"));
        };
    }

    private static String phases(PeriodicTrigger periodic) {
        String first = TermNumbers.number(periodic.firstPhase() + 1);
        if (!periodic.endsWithAPhase()) {
            return periodic.firstPhase() == 0 ? "" : ", from phase " + first + " on";
        }
        return periodic.firstPhase() == periodic.lastPhase() ? ", in phase " + first
                : ", in phases " + first + " to " + TermNumbers.number(periodic.lastPhase() + 1);
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
