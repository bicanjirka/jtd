package td.enemy;

import td.term.TermNumbers;
import td.util.TickRate;

/** What an ability says of how it is cast: nothing for an instant one, else how long it winds up and how it stands. */
final class CastText {

    private CastText() {
    }

    /** The words after when it fires, with their leading comma; empty for an instant ability. */
    static String of(CastTime cast) {
        if (cast.isInstant()) {
            return "";
        }
        String length = TermNumbers.seconds(cast.windUpTicks() / TickRate.TICKS_PER_SECOND);
        return switch (cast.stance()) {
            case WALKING -> ", casting for " + length;
            case FOCUSED -> ", standing still to cast for " + length;
        };
    }
}
