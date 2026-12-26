package td.dev;

import td.tower.TowerFactory;
import td.wave.RoundDefinition;

import java.util.List;
import java.util.Optional;

/**
 * All the wave panel shows, as one value: the same object as long as nothing of it changed.
 *
 * @param table what is written in the level's file, and what was measured of each round
 * @param live  how the round out goes; empty while none is
 * @param money what the player has beside what they could have had
 * @param stage where the game is, and what became of what was last asked
 */
public record WaveSheet(Level level, Table table, Optional<Live> live, MoneyCheck money, Stage stage) {

    private static final WaveSheet NONE = WaveSheet.of(new Level("", 0, false, false), Table.none(), MoneyCheck.none(), Stage.none());

    /** With no round out. */
    public static WaveSheet of(Level level, Table table, MoneyCheck money, Stage stage) {
        return new WaveSheet(level, table, Optional.empty(), money, stage);
    }

    public WaveSheet withLive(Live now) {
        return new WaveSheet(this.level, this.table, Optional.of(now), this.money, this.stage);
    }

    /** With no level in play, or with Dev off. */
    public static WaveSheet none() {
        return NONE;
    }

    /** How the round out goes, if that is the round opened: another one opened meanwhile is there to be read. */
    public Optional<Live> openLive() {
        return this.live.filter(_ -> this.table.open().filter(now -> now.round() == this.stage.round()).isPresent());
    }

    /** What the game is doing: a field takes input in {@code BREAK} alone. */
    public enum Mode {
        /** There is no game. */
        NONE,
        /** A round waits to be sent. */
        BREAK,
        /** A round is out. */
        RUNNING,
        /** The level is won or lost. */
        OVER
    }

    /**
     * The level as its file says now.
     *
     * @param creditsEdited whether it starts with other credits than when the program started
     * @param editable      whether the file can be written: false in a packaged game
     */
    public record Level(String name, int startingCredits, boolean creditsEdited, boolean editable) {
    }

    /**
     * @param rows one for each round, in their order
     * @param open the round opened to read and edit; empty with no level
     */
    public record Table(List<Row> rows, Optional<OpenRound> open) {

        private static final Table NONE = new Table(List.of(), Optional.empty());

        public Table {
            rows = List.copyOf(rows);
        }

        static Table none() {
            return NONE;
        }
    }

    /**
     * One round of the table.
     *
     * @param round  its number, from 1
     * @param bank   the most a player can have before it
     * @param pays   what it pays with no leak; nothing for the last
     * @param bonus  how much of that is paid only if nothing leaks
     * @param edited whether it is written otherwise than when the program started
     */
    public record Row(int round, RoundMoney bank, RoundMoney pays, int bonus, Kept kept, boolean edited) {

        static Row of(int round, RoundMoney bank, RoundMoney pays, Kept kept) {
            return new Row(round, bank, pays, 0, kept, false);
        }

        Row withBonus(int bonus) {
            return new Row(this.round, this.bank, this.pays, bonus, this.kept, this.edited);
        }

        Row withEdited(boolean edited) {
            return new Row(this.round, this.bank, this.pays, this.bonus, this.kept, edited);
        }
    }

    /**
     * What is kept of a round's last play.
     *
     * @param unspent the cash left as it was sent; empty if it never was
     * @param result  how it went; empty if it was never played to its end
     */
    public record Kept(Optional<Unspent> unspent, Optional<Result> result, GoBack goBack) {
    }

    /** @param stale whether it is of a game with other earlier rounds or starting credits than are written now */
    public record Unspent(int credits, boolean stale) {
    }

    /**
     * How a round went.
     *
     * @param closest for each lane, how far along it the furthest enemy came, in thousandths
     * @param stale   whether it is of a game with that round, an earlier one or the starting credits other than they are written
     *                now, or of a play before the one the round was last sent for
     */
    public record Result(List<Integer> closest, int leaks, boolean stale) {

        public Result {
            closest = List.copyOf(closest);
        }

        /** How far the furthest enemy of all lanes came, in thousandths. */
        public int furthest() {
            return this.closest.stream().mapToInt(Integer::intValue).max().orElse(0);
        }
    }

    /**
     * Whether the game can go back to a round.
     *
     * @param stale whether what is kept is of a game with other earlier rounds or starting credits than are written now
     * @param why   why it can't, or what is to be known of what is kept; empty where there is nothing to say
     */
    public record GoBack(boolean possible, boolean stale, String why) {
    }

    /**
     * The round opened.
     *
     * @param written the round as the file says now, which an edit begins from
     */
    public record OpenRound(int round, RoundDefinition written, RoundSplit split) {
    }

    /**
     * How the round out goes, by the rounds it was sent with.
     *
     * @param closest for each lane, how far along it the furthest enemy came so far, in thousandths; all of it once one leaked
     * @param damage  what each type of tower dealt in it: every type that stands or dealt any, in the shop's order
     */
    public record Live(Fallen fallen, List<Integer> closest, Paid paid, List<Dealt> damage) {

        public Live {
            closest = List.copyOf(closest);
            damage = List.copyOf(damage);
        }

        /** What all the towers dealt in it, in hundredths. */
        public long dealt() {
            return this.damage.stream().mapToLong(Dealt::damage).sum();
        }
    }

    /**
     * What became of the enemies of the round out.
     *
     * @param left those still alive, those yet to walk in too
     */
    public record Fallen(int kills, int leaks, int left) {

        /** All of them so far: a fight may bring more than the scripts hold. */
        public int all() {
            return this.kills + this.leaks + this.left;
        }
    }

    /**
     * What the round out paid.
     *
     * @param soFar  what its kills paid
     * @param number how the number it is set to pay splits up; empty where it has none
     */
    public record Paid(int soFar, Optional<RoundSplit> number) {
    }

    /** @param damage what the towers of {@code type} dealt, in hundredths */
    public record Dealt(TowerFactory.Type type, long damage) {
    }

    /**
     * @param round       the round out or, while none is, the one that waits; the last once the level is won
     * @param xpOfEarlier whether towers have earlier rounds' XP
     */
    public record Stage(Mode mode, int round, Edits edits, boolean xpOfEarlier, Note note) {

        private static Stage none() {
            return new Stage(Mode.NONE, 0, new Edits(Typing.NOTHING, false), false, Note.none());
        }
    }

    /**
     * What of the player's edits the game does not play.
     *
     * @param typing  what is being typed and is not in the file yet
     * @param waiting whether the file holds rounds the game does not play yet: it takes them up once the round out is over, or
     *                as a game is put back or the level restarted
     */
    public record Edits(Typing typing, boolean waiting) {
    }

    /** Whose fields say something the file does not say yet; every other field shows the file. */
    public enum Typing {
        NOTHING,
        /** The open round's. */
        ROUND,
        /** The starting credits'. */
        CREDITS
    }

    /**
     * What became of what was asked.
     *
     * @param text  it in a few words
     * @param whole all there is to say of it, in one paragraph a line
     */
    public record Note(String text, String whole, boolean problem) {

        private static final Note NONE = new Note("", "", false);

        public static Note none() {
            return NONE;
        }

        public static Note said(String text) {
            return new Note(text, text, false);
        }

        public static Note problem(String text) {
            return problem(text, text);
        }

        public static Note problem(String text, String whole) {
            return new Note(text, whole, true);
        }

        /** Both, this one first; a problem if either is. */
        public Note and(Note next) {
            if (this.text.isEmpty() || next.text.isEmpty()) {
                return this.text.isEmpty() ? next : this;
            }
            return new Note(this.text + ". " + next.text, this.whole + "\n" + next.whole, this.problem || next.problem);
        }
    }
}
