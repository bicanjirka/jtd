package td.ui.hud;

import td.dev.WaveSheet.Dealt;
import td.dev.WaveSheet.Fallen;
import td.dev.WaveSheet.Live;
import td.dev.WaveSheet.Paid;
import td.term.TermNumbers;

/** What the wave panel says of the round out. Pure. */
final class LiveRoundText {

    /** In thousandths, as far as an enemy can come. */
    static final int WHOLE_LANE = 1_000;

    private LiveRoundText() {
    }

    static String killed(Fallen fallen) {
        return fallen.kills() + " of " + fallen.all() + " killed · ";
    }

    static String leaked(Fallen fallen) {
        return fallen.leaks() + " leaked";
    }

    /** Whole percents, never more than were reached. */
    static String closest(int thousandths) {
        return thousandths * 100 / WHOLE_LANE + "%";
    }

    /** What {@code type}'s towers dealt of all the towers did, from 0 to 1. */
    static double share(Live live, Dealt type) {
        return (double) type.damage() / Math.max(1, live.dealt());
    }

    static String shareText(Live live, Dealt type) {
        return TermNumbers.share(share(live, type));
    }

    /** What comes after the credits paid so far: all the round should pay; empty where it is set to pay no number. */
    static String should(Paid paid) {
        return paid.number().map(split -> " of " + (split.kills() + split.bonus())).orElse("");
    }

    /** What else there is to say of its pay. */
    static String payNote(Live live, boolean last) {
        if (last) {
            return "The last round pays nothing";
        }
        return live.paid().number().map(split -> {
            if (split.bonus() == 0) {
                return "";
            }
            return live.fallen().leaks() == 0 ? split.bonus() + " of it if nothing leaks" : split.bonus() + " of it lost by the leak";
        }).orElse("Every kill pays its price");
    }
}
