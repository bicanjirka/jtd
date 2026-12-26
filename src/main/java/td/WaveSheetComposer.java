package td;

import td.dev.DevControls;
import td.dev.MoneyCheck;
import td.dev.RoundMoney;
import td.dev.WaveSheet;
import td.dev.WaveSheet.Edits;
import td.dev.WaveSheet.Mode;
import td.dev.WaveSheet.Note;
import td.dev.WaveSheet.Stage;
import td.dev.WaveSheet.Typing;
import td.dev.WrittenRounds;
import td.tower.Tower;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import java.util.List;

/**
 * Makes the wave panel's sheet of the rounds as they are written, what the notebook has of them and the game as it stands.
 * The table is worked out only as the first two change, for a sheet is asked for with every render pulse.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WaveSheetComposer {

    private final GameEngine engine;
    private final GameWorld world;
    private final DevControls devControls;
    private final RoundNotebook notebook;
    private final RoundWatch watch;

    /** What each round pays, and the table made with it. */
    private List<RoundMoney> pays = List.of();
    private WaveSheet.Table table = WaveSheet.none().table();
    private WaveSheet sheet = WaveSheet.none();

    WaveSheetComposer(GameEngine engine, DevControls devControls, RoundNotebook notebook, RoundWatch watch) {
        this.engine = engine;
        this.world = engine.getGameWorld();
        this.devControls = devControls;
        this.notebook = notebook;
        this.watch = watch;
    }

    /**
     * The file, the notebook or the round opened changed.
     *
     * @param first the rounds as they were when the program started
     * @param open  the round opened, from 1
     */
    void tabulate(WrittenRounds written, List<RoundDefinition> first, int open) {
        this.pays = written.pays(this.notebook.log());
        this.table = written.table(first, this.notebook.log(), round -> this.notebook.state(round).problem(), open);
    }

    /**
     * The sheet as of now; the one before if nothing of it changed.
     *
     * @param startedWith the credits the game in play began with; the level's own may have been edited since
     * @param typing  what the player is typing
     * @param waiting whether the game has edits yet to take up
     */
    WaveSheet compose(WaveSheet.Level level, int startedWith, Typing typing, boolean waiting, Note note) {
        RoundState round = this.engine.round();
        Stage stage = new Stage(modeOf(round.phase()), Math.min(round.roundsBefore() + 1, this.pays.size()),
                new Edits(typing, waiting),
                this.devControls.earlierRoundsXp().isOn(), note);
        WaveSheet now = new WaveSheet(level, this.table, this.money(startedWith, round), stage);
        if (!now.equals(this.sheet)) {
            this.sheet = now;
        }
        return this.sheet;
    }

    private MoneyCheck money(int startedWith, RoundState round) {
        int next = round.roundsBefore() + 1;
        int paidNow = switch (round.phase()) {
            case RUNNING, LOST -> this.watch.paidByRoundOut();
            case READY, OCCUPIED, WON -> 0;
        };
        return new MoneyCheck(this.world.economy().getCredits(), this.world.towers().all().stream().mapToInt(Tower::cost).sum(),
                MoneyCheck.bank(startedWith, this.pays, next) + paidNow, MoneyCheck.isBankEstimated(this.pays, next),
                this.devControls.cheatsOn());
    }

    private static Mode modeOf(RoundState.Phase phase) {
        return switch (phase) {
            case READY, OCCUPIED -> Mode.BREAK;
            case RUNNING -> Mode.RUNNING;
            case WON, LOST -> Mode.OVER;
        };
    }
}
