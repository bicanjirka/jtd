package td.tower.obelisk;

import td.effect.EffectKind;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;

/**
 * The Sundial: the stone's shadow turns around it all the time, a turn a day, hitting every enemy it passes, hidden
 * ones too, and giving it a stack of Toll once a day.
 */
final class SundialMechanic implements ObeliskMechanic {

    private static final float REACH_CELLS = 4f;
    private static final float DAMAGE_POINTS = 33f;

    @Override
    public ObeliskSpec refineSpec(ObeliskSpec spec) {
        return spec.withSundial(SundialSpec.turning(REACH_CELLS, DAMAGE_POINTS));
    }

    @Override
    public TermText describe() {
        return TermText.of("the ").plus(TowerTerm.SUNDIAL).plus(" turns around the stone once every "
                        + TermNumbers.seconds(SunClock.DAY_TICKS / TickRate.TICKS_PER_SECOND) + ", out to "
                        + TermNumbers.cells(REACH_CELLS) + ": every enemy it passes, hidden ones too, takes "
                        + TermNumbers.whole(DAMAGE_POINTS) + " ").plus(TowerTerm.SHADOW)
                .plus(" damage, which it cannot dodge, and a stack of ").plus(EffectKind.TOLL)
                .plus(", one a turn however many stones there are");
    }
}
