package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

/**
 * Yesterday: every so many turns the stone's sun runs backward, and its shadow puts back along its lane each enemy it
 * passes, by the Toll it carries.
 */
final class YesterdayMechanic implements ObeliskMechanic {

    private static final int EVERY_DAYS = 7;
    private static final int FULL_AT_START = 3;
    private static final int STEP_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    private static final int MOST_TICKS = Math.round(5 * TickRate.TICKS_PER_SECOND);

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withYesterday(YesterdaySpec.every(EVERY_DAYS, FULL_AT_START, STEP_TICKS, MOST_TICKS));
    }

    @Override
    public TermText describe() {
        return TermText.of("every " + TermNumbers.ordinal(EVERY_DAYS) + " turn the ").plus(TowerTerm.SUNDIAL)
                .plus(" runs backward: every enemy its shadow passes then, but a Boss, is put back to where it stood "
                        + seconds(STEP_TICKS) + " before for each stack of ").plus(EffectKind.TOLL)
                .plus(" it carries, " + seconds(MOST_TICKS) + " at most, once that turn however many stones. "
                        + "Notches on the stone count the turns, " + FULL_AT_START + " full as a wave starts");
    }

    private static String seconds(int ticks) {
        return TermNumbers.seconds(ticks / TickRate.TICKS_PER_SECOND);
    }
}
