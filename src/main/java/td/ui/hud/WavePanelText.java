package td.ui.hud;

import td.dev.MoneyCheck;
import td.dev.RoundSplit;
import td.dev.WaveSheet;
import td.dev.WaveSheet.Note;
import td.dev.WaveSheet.Stage;

import java.util.Optional;

/** What the wave panel says round its table. Pure. */
final class WavePanelText {

    static final String NO_NUMBER = "none";

    static final String WHY_READ_ONLY = "The game was not started from its sources, so there is no wave file to write.";

    static final String AGAIN = "Start this round again";

    private static final String READ_ONLY = "Read only";
    private static final Note WAITING = Note.said("What was edited is played once this round is over or put back");

    private WavePanelText() {
    }

    /** Why nothing can be edited now; empty while it can. */
    static String locked(WaveSheet sheet) {
        if (!sheet.level().editable()) {
            return READ_ONLY;
        }
        return switch (sheet.stage().mode()) {
            case NONE, BREAK -> "";
            case RUNNING -> "Edit again when the round is over";
            case OVER -> "Go back to a round to edit";
        };
    }

    /** What is told now: what became of what was asked, else that an edit waits. */
    static Note told(Stage stage) {
        return stage.note().text().isEmpty() && stage.edits().waiting() ? WAITING : stage.note();
    }

    /** The button that sends the round that waits or starts the last one again: it names it, unless it is the one followed. */
    static String send(WaveSheet sheet) {
        int round = sheet.stage().round();
        return switch (sheet.stage().mode()) {
            case NONE -> "Send";
            case BREAK -> "Send round " + round;
            case RUNNING, OVER -> sheet.openLive().isPresent() ? AGAIN : "Start round " + round + " again";
        };
    }

    /** How what a round pays splits up; {@code number} is what it is set to pay in all, if it is. */
    static String split(RoundSplit split, Optional<Integer> number, boolean last) {
        if (last) {
            return "The last round pays nothing";
        }
        if (number.isEmpty()) {
            return split.kills() + " from kills, and what the fight brings";
        }
        if (split.bonus() > 0) {
            return split.kills() + " from kills + " + split.bonus() + " if nothing leaks";
        }
        return split.kills() + " from kills" + (split.kills() < split.worth() ? ", worth " + split.worth() : "");
    }

    static String have(MoneyCheck money) {
        return Integer.toString(money.have());
    }

    static String could(MoneyCheck money) {
        return " of " + about(money) + money.could();
    }

    static String difference(MoneyCheck money) {
        int difference = money.difference();
        return difference == 0 ? "just what the rounds pay"
                : about(money) + Math.abs(difference) + (difference < 0 ? " under" : " over") + " what the rounds pay";
    }

    static String where(MoneyCheck money) {
        return money.inTowers() + " in towers · " + money.cash() + " in hand";
    }

    /** The cheats that are on, by name; empty for none. */
    static String cheats(MoneyCheck money) {
        return money.cheats().isEmpty() ? "" : "With " + String.join(", ", money.cheats());
    }

    private static String about(MoneyCheck money) {
        return money.estimated() ? "~" : "";
    }
}
