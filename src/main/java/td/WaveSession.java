package td;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.dev.DevControls;
import td.dev.LiveRoundMeter;
import td.dev.WaveSheet;
import td.dev.WaveSheet.Note;
import td.dev.WaveSheet.Typing;
import td.dev.WrittenRounds;
import td.level.LevelDefinition;
import td.level.LevelEdit;
import td.level.LevelWaveFiles;
import td.level.LevelWaveFiles.Written;
import td.save.GameSave;
import td.save.GameSaveText;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * Keeps the rounds of the level in play as its file says them: read at every start, and with Dev on again at every stop of
 * the loop, written by an edit, and handed to the engine while no tick runs (ADR 0059). The file is the truth, so what one
 * stop was asked for and another did instead is lost to neither.
 * <p>
 * An edit made while a round is out, or once the level is over, is written at once and waits: the round out takes what it
 * pays from the rounds it was sent with. The game takes the edit up once that round is over, or as a game is put back or
 * the level started over.
 * <p>
 * With Dev off nothing is written, measured or kept, and the file is read as a level starts only.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class WaveSession {

    private static final Logger LOG = LoggerFactory.getLogger(WaveSession.class);
    private static final String TYPED = "\nWhat was typed:\n";

    private final GameEngine engine;
    private final GameWorld world;
    private final DevControls devControls;
    private final LevelWaveFiles files;
    private final RoundNotebook notebook;
    private final Loop loop;
    private final LiveRoundMeter meter;
    private final RoundWatch watch;
    private final WaveSheetComposer composer;
    /** Each level as it was read first since the program started: what undoing an edit goes back to. */
    private final Map<String, LevelDefinition> first = new HashMap<>();

    private boolean dev;
    /** The level as its file said when it was last read without a fault; empty with no level open. */
    private Optional<Taken> written = Optional.empty();
    /** The rounds last offered to the engine. */
    private List<RoundDefinition> offered = List.of();
    /** Whether the file's rounds are others than those {@link #offered}, for the engine to take up once it may. */
    private boolean waiting;
    /** What the game plays: the rounds the engine holds and the credits it started from; empty with no game. */
    private Optional<WrittenRounds> played = Optional.empty();
    private Optional<OpenEdit> open = Optional.empty();
    private int openRound = 1;
    /** The loop is being stopped for an edit. */
    private boolean changing;
    /** A round was sent while the loop was being stopped for an edit it is to be sent with. */
    private boolean sendAfterChange;
    private Note note = Note.none();

    /**
     * Has something done while no tick runs. A later stop takes the place of one still on its way.
     */
    @FunctionalInterface
    interface Rebuild {
        /** Runs {@code rebuild} once the loop has stopped, starts it again and hands {@code then} what {@code rebuild} answered. */
        void run(Supplier<Optional<String>> rebuild, Consumer<Optional<String>> then);
    }

    /**
     * The game loop as the session needs it.
     *
     * @param isRunning whether a level is in play and no stop is on its way
     * @param change    stops it for a change the game goes on through
     * @param putBack   stops it for another game to be put in play
     */
    record Loop(BooleanSupplier isRunning, Rebuild change, Rebuild putBack) {
    }

    /** A level that can be loaded, and its rounds with what they are worth. */
    private record Taken(LevelDefinition level, WrittenRounds rounds) {
    }

    /** An edit not applied yet, and the level as its file said when the edit began. */
    private record OpenEdit(LevelEdit edit, LevelDefinition from) {

        /** Whether it leaves what it began from as it was. */
        private boolean isIdle() {
            return this.edit.in(this.from).equals(this.from);
        }
    }

    WaveSession(GameEngine engine, DevControls devControls, LevelWaveFiles files, RoundNotebook notebook, Loop loop) {
        this.engine = engine;
        this.world = engine.getGameWorld();
        this.devControls = devControls;
        this.files = files;
        this.notebook = notebook;
        this.loop = loop;
        this.meter = new LiveRoundMeter(this.world, engine::getCurrentWaveIndex);
        this.world.enemies().addWalkEndListener(this.meter);
        this.world.playtestHooks().add(this.meter::doTick);
        this.watch = new RoundWatch(engine, devControls, this.meter, notebook);
        this.composer = new WaveSheetComposer(engine, devControls, notebook, this.watch);
    }

    // Dev.

    /**
     * Turns all of it on or off, and with it refunds in full; turning it off ends every cheat and applies an edit still open.
     * Turned on in a level, it takes up the game as it stands: a round already out is not measured.
     *
     * @return what of the edit could not be written, as {@link #close} says it
     */
    Optional<String> setDev(boolean on) {
        Optional<String> lost = Optional.empty();
        if (on && !this.dev) {
            this.dev = true;
            this.meter.setOn(true);
            this.devControls.setRefundsInFull(true);
            this.played.ifPresent(this::joinGame);
        } else if (!on && this.dev) {
            lost = this.leaveEdit();
            this.playWritten(Note.none());
            this.dev = false;
            this.meter.setOn(false);
            this.devControls.endCheats();
        }
        return lost;
    }

    private void joinGame(WrittenRounds game) {
        this.begin();
        this.watch.join(this.files.id(this.level().name()), this.level().name(), game).stream().map(Note::problem).forEach(this::tell);
        this.openRound = Math.min(this.engine.roundsBefore() + 1, game.count());
        this.tabulate();
    }

    boolean isDev() {
        return this.dev;
    }

    /** Game-loop thread, once a frame: a round's end is told though no tick comes after it. */
    void doFrame() {
        this.meter.doFrame();
    }

    // The way of a level: opened, loaded, closed.

    /**
     * Reads the level {@code levelName} for a game to be started: {@link #level} is what its file says now. The game in play
     * goes on until {@link #load}.
     *
     * @return why it can't be started; all is as it was then
     */
    Optional<String> open(String levelName) {
        this.begin();
        this.settleOpenEdit();
        Written read = this.files.read(levelName);
        Optional<String> problem = read.level().map(this::faultOf).orElseGet(() -> Optional.of(read.problem()));
        problem.map(Note::problem).ifPresentOrElse(this::tell, () -> read.level().ifPresent(level -> {
            // An editor that added a round moved the ones after it: another count has no round to go back to.
            this.first.merge(levelName, level, (was, now) -> was.rounds().size() == now.rounds().size() ? was : now);
            this.written = Optional.of(this.taken(level));
        }));
        return problem;
    }

    /** The level opened, as its file said when it was last read. */
    LevelDefinition level() {
        return this.taken().level();
    }

    /** Starts a game of the level opened, in place of the one in play. No tick may run meanwhile. */
    void load() {
        this.catchUp();
        LevelDefinition level = this.level();
        this.engine.loadLevel(level);
        this.played = Optional.of(this.taken().rounds());
        this.offered = level.rounds();
        this.waiting = false;
        this.changing = false;
        this.sendAfterChange = false;
        this.openRound = 1;
        if (this.dev) {
            this.watch.begin(this.files.id(level.name()), level.name(), this.taken().rounds()).map(Note::problem).ifPresent(this::tell);
        }
        this.tabulate();
    }

    /**
     * Leaves the level for the menu. No tick may run meanwhile.
     *
     * @return what of an edit still open could not be written, why, and what was typed, since no field holds it any more
     */
    Optional<String> close() {
        Optional<String> lost = this.leaveEdit();
        this.catchUp();
        this.written = Optional.empty();
        this.played = Optional.empty();
        this.changing = false;
        this.begin();
        return lost;
    }

    /** Settles an edit still open for good; answers what of it is lost. */
    private Optional<String> leaveEdit() {
        Optional<OpenEdit> typed = this.open;
        typed.ifPresent(_ -> {
            this.begin();
            this.settleOpenEdit();
        });
        return typed.filter(_ -> this.note.problem()).map(edit -> this.note.text() + TYPED + edit.edit().typed());
    }

    /** Whether a level was opened and not left since. */
    boolean isOpen() {
        return this.written.isPresent();
    }

    // Edits.

    /**
     * The field of round {@code round} says {@code to} by now. Nothing changes yet, but no action loses the typing any more,
     * and an editor's change of the round meanwhile will be seen.
     */
    void typed(int round, RoundDefinition to) {
        this.typed(new LevelEdit.OfRound(round, to));
    }

    /** The field of the starting credits says {@code to} by now. */
    void typedStartingCredits(int to) {
        this.typed(new LevelEdit.OfCredits(to));
    }

    /** The typing is given up. */
    void dropEdit() {
        this.begin();
        this.open = Optional.empty();
    }

    /**
     * Has round {@code round} be {@code to}, in the file and in the game.
     *
     * @return whether the edit is settled, written or refused by the file; false for one at fault, which stays open and has
     *     changed nothing
     */
    boolean applyRound(int round, RoundDefinition to) {
        return this.apply(new LevelEdit.OfRound(round, to));
    }

    /** Has the level start with {@code to} credits, in the file and from its next start on; answers as {@link #applyRound}. */
    boolean applyStartingCredits(int to) {
        return this.apply(new LevelEdit.OfCredits(to));
    }

    /** Has round {@code round} be again what it was as the program started; what is typed in it is given up. */
    void undo(int round) {
        if (this.canEdit()) {
            LevelEdit back = new LevelEdit.OfRound(round, this.first.get(this.level().name()).rounds().get(round - 1));
            this.open = this.open.filter(typing -> !typing.edit().what().equals(back.what()));
            this.apply(back);
        }
    }

    /**
     * Applies an edit that is still open, before anything that would leave it behind. One at fault is dropped, and the sheet
     * says so.
     */
    void settle() {
        this.leaveEdit();
        this.playWritten(Note.none());
    }

    /** Opens round {@code round} to read and edit; nothing else changes. */
    void openRound(int round) {
        this.settle();
        this.openRound = round;
        this.tabulate();
    }

    private boolean canEdit() {
        return this.dev && this.written.isPresent();
    }

    private void typed(LevelEdit edit) {
        if (!this.canEdit()) {
            LOG.warn("No level is open for an edit of {}: {}", edit.what(), edit);
            return;
        }
        if (this.open.filter(typing -> typing.edit().what().equals(edit.what())).isEmpty()) {
            // A problem stays: it may hold what is being typed again.
            if (!this.note.problem()) {
                this.begin();
            }
            this.settleOpenEdit();
            this.open = Optional.of(new OpenEdit(edit, this.level()));
        }
        this.open = this.open.map(typing -> new OpenEdit(edit, typing.from()));
    }

    private boolean apply(LevelEdit edit) {
        this.begin();
        this.typed(edit);
        Optional<Note> fault = this.open.flatMap(this::faultOf);
        fault.ifPresent(this::tell);
        if (fault.isEmpty()) {
            this.settleOpenEdit();
            this.playWritten(Note.none());
        }
        return fault.isEmpty();
    }

    private void settleOpenEdit() {
        Optional<OpenEdit> settled = this.open;
        this.open = Optional.empty();
        settled.ifPresent(edit -> this.faultOf(edit).ifPresentOrElse(fault -> this.lose(edit, fault), () -> this.write(edit)));
    }

    private void write(OpenEdit edit) {
        if (edit.isIdle() || edit.edit().in(this.level()).equals(this.level())) {
            return;
        }
        Optional<String> unusable = this.takeUp(this.files.read(edit.from().name()));
        unusable.map(Note::problem).ifPresentOrElse(why -> this.lose(edit, why), () -> {
            Written then = edit.edit().write(this.files, edit.from());
            Optional<String> faulty = this.takeUp(then);
            if (then.problem().isEmpty()) {
                this.tell(faulty.map(Note::problem).orElseGet(() -> Note.said(this.savedText(edit.edit()))));
            } else {
                this.lose(edit, Note.problem(then.problem()));
            }
        });
    }

    /** An edit does not reach the file: the player is told why, and what they typed, since the field says the file's again. */
    private void lose(OpenEdit edit, Note why) {
        String what = edit.edit().what();
        String lost = what.substring(0, 1).toUpperCase(Locale.ROOT) + what.substring(1) + " is not saved: ";
        String whole = lost + why.whole() + TYPED + edit.edit().typed();
        LOG.warn("{}: {}", edit.from().name(), whole);
        this.tell(Note.problem(lost + why.text(), whole));
    }

    private String savedText(LevelEdit edit) {
        return switch (edit) {
            case LevelEdit.OfCredits _ -> "Saved. Counts from the next level start";
            case LevelEdit.OfRound _ when !this.waiting || this.isBetweenRounds() -> "Saved";
            case LevelEdit.OfRound _ when this.engine.outcome().isOver() -> "Saved: it is played as a round is put back or the level restarted";
            case LevelEdit.OfRound _ -> "Saved: it is played once the round out is over or put back";
        };
    }

    // Going back, jumping ahead, and what a round is sent through.

    /** Puts back the game round {@code round} was sent with and plays it as it is written now; the break left is kept. */
    void goBack(int round) {
        if (!this.canEdit() || !this.canPutBack()) {
            return;
        }
        this.begin();
        GameSaveText.Read kept = this.notebook.state(round);
        // Read now: the break left takes their place where it is one before this same round.
        String basis = this.notebook.log().basisOf(round);
        if (!this.canKeepBreak()) {
            return;
        }
        kept.save().ifPresentOrElse(state -> this.putBack(() -> {
            this.watch.goesBy(basis);
            return this.engine.restore(state);
        }, backBefore(state)),
                () -> this.tell(Note.problem(kept.problem())));
    }

    /**
     * Has round {@code round} be the next, with the towers that stand and the cash a player could have had by then less what
     * those cost, and the casts of Morale the rounds passed over would have given. From here on every tower has the earlier
     * rounds' XP. The break left is kept, and a round out is given up.
     */
    void jumpTo(int round) {
        if (!this.canEdit() || !this.canPutBack()) {
            return;
        }
        this.begin();
        if (this.canKeepBreak()) {
            this.putBack(() -> this.jumpWhileStopped(round), "Jumped to round " + round);
        }
    }

    /** Done to its end before a tick runs: the first one may send the round, whose checkpoint must have all of it. */
    private Optional<String> jumpWhileStopped(int round) {
        int skipped = round - 1 - this.engine.roundsBefore();
        if (this.engine.requestJumpToWave(round) == 0) {
            return Optional.of("The level is over: go back to a round first");
        }
        this.engine.applyRequests();
        this.world.levelSpells().roundsSkipped(skipped);
        this.played.ifPresent(game -> {
            this.devControls.setCredits(this.composer.cashBefore(game.startingCredits(), round));
            this.watch.goesBy(game.basisBefore(round));
        });
        this.devControls.earlierRoundsXp().setOn(true);
        this.devControls.earlierRoundsXp().doTick();
        return Optional.empty();
    }

    /** Whether the break, if this is one, can be kept as it is left; tells why not. */
    private boolean canKeepBreak() {
        boolean occupied = this.engine.round().phase() == RoundState.Phase.OCCUPIED;
        if (occupied) {
            this.tell(Note.problem("Enemies from the dev panel stand on the board: clear it first, or what was bought in this break is lost"));
        }
        return !occupied;
    }

    /** Puts the last round sent back as it was sent. */
    void restartRound() {
        this.putBack(() -> {
            this.watch.goesByLastSent();
            return this.engine.restartWave();
        }, this.engine.checkpoint().map(WaveSession::backBefore).orElse(""));
    }

    private static String backBefore(GameSave state) {
        return "Back before round " + state.nextWave();
    }

    /** Sends the round that waits, with an edit still open or on its way to the engine. */
    void sendRound() {
        this.settle();
        if (this.loop.isRunning().getAsBoolean()) {
            this.engine.requestNextWave();
        } else {
            this.sendAfterChange = true;
        }
    }

    private void putBack(Supplier<Optional<String>> game, String done) {
        if (!this.canPutBack()) {
            return;
        }
        this.begin();
        this.settleOpenEdit();
        this.loop.putBack().run(this.dev ? () -> this.putBackWhileStopped(game) : game, missing ->
                this.tell(missing.map(Note::problem).orElseGet(() -> Note.said(done))));
    }

    /** A stop on its way for an edit gives way: the file is read again for the game put back. No other does. */
    private boolean canPutBack() {
        return this.changing || this.loop.isRunning().getAsBoolean();
    }

    private Optional<String> putBackWhileStopped(Supplier<Optional<String>> game) {
        this.changing = false;
        this.catchUp();
        this.watch.keepBreak().map(Note::problem).ifPresent(this::tell);
        this.takeUpFile().map(Note::problem).ifPresent(this::tell);
        Optional<String> missing = game.get();
        this.sendAfterChange = false;
        this.watch.startOver();
        this.openRound = Math.min(this.engine.roundsBefore() + 1, this.level().rounds().size());
        this.tabulate();
        return missing;
    }

    // The file, the engine and the notebook, kept in step.

    /** With every render pulse: keeps a round that was sent or ended, and has the engine take up rounds that wait for it. */
    void pulse() {
        if (!this.dev || this.played.isEmpty()) {
            return;
        }
        if (this.watch.hasNews()) {
            this.noteNews();
        }
        if (this.waiting) {
            this.playWritten(Note.said("The rounds are played as written now"));
        }
    }

    private void noteNews() {
        this.played.map(this.watch::note).ifPresent(news -> {
            news.sent().ifPresent(round -> {
                // A problem stays until the player does something: they may not have read it yet.
                this.note = this.note.problem() ? this.note : Note.none();
                this.openRound = round;
            });
            news.problems().stream().map(Note::problem).forEach(this::tell);
            this.tabulate();
        });
    }

    /** What the last ticks brought before the loop stopped, noted while the game they were of is still in play. */
    private void catchUp() {
        this.meter.doFrame();
        if (this.dev && this.watch.hasNews()) {
            this.noteNews();
        }
    }

    /** Whether the engine may take other rounds without another game being put in play. */
    private boolean isBetweenRounds() {
        return switch (this.engine.round().phase()) {
            case READY, OCCUPIED -> true;
            case RUNNING, WON, LOST -> false;
        };
    }

    /** Has the engine take the file's rounds, if they wait and it may. A stop already on its way takes them up itself. */
    private void playWritten(Note done) {
        if (this.waiting && this.isBetweenRounds() && this.loop.isRunning().getAsBoolean()) {
            this.changing = true;
            this.loop.change().run(this::changeWhileStopped, problem -> this.tell(problem.map(Note::problem).orElse(done)));
        }
    }

    private Optional<String> changeWhileStopped() {
        this.changing = false;
        this.catchUp();
        boolean send = this.sendAfterChange;
        this.sendAfterChange = false;
        if (!this.isBetweenRounds()) {
            return Optional.of("The round was sent before the edit reached it: it is played once that round is over or put back");
        }
        Optional<String> problem = this.takeUpFile();
        if (send) {
            this.engine.requestNextWave();
        }
        return problem;
    }

    /** Takes the rounds anew from the file and hands them to the engine; answers why the file's are not in play. */
    private Optional<String> takeUpFile() {
        Optional<String> unusable = this.takeUp(this.files.read(this.level().name()));
        if (!this.waiting) {
            return unusable;
        }
        LevelDefinition level = this.level();
        Optional<String> refused = this.engine.changeRounds(level);
        this.offered = level.rounds();
        this.waiting = false;
        if (refused.isEmpty()) {
            WrittenRounds now = this.taken().rounds();
            this.played = this.played.map(before -> new WrittenRounds(before.startingCredits(), now.rounds(), now.worths()));
        }
        return unusable.or(() -> refused);
    }

    /** Takes {@code read} for what the file says, unless the game can't play it: then answers why. */
    private Optional<String> takeUp(Written read) {
        return read.level().map(this::takeUp).orElseGet(() -> Optional.of(read.problem()));
    }

    private Optional<String> takeUp(LevelDefinition level) {
        LevelDefinition known = this.level();
        if (level.equals(known)) {
            return Optional.empty();
        }
        if (level.rounds().size() != known.rounds().size()) {
            return Optional.of("The file has " + level.rounds().size() + " rounds now, the game " + known.rounds().size() + ": restart the level");
        }
        Optional<String> fault = this.faultOf(level);
        if (fault.isEmpty()) {
            this.written = Optional.of(this.taken(level));
            this.waiting = !level.rounds().equals(this.offered);
            this.tabulate();
        }
        return fault;
    }

    private Optional<Note> faultOf(OpenEdit edit) {
        return edit.edit().fault(this.level()).map(Note::problem).or(() -> this.scriptFaultOf(edit.edit()))
                .or(() -> this.faultOf(edit.edit().in(this.level())).map(Note::problem));
    }

    /** A script's fault as the fields it was typed in show it, before the whole level is tried. */
    private Optional<Note> scriptFaultOf(LevelEdit edit) {
        return switch (edit) {
            case LevelEdit.OfRound(int round, RoundDefinition to) -> this.devControls.checkRound(round, to).problem();
            case LevelEdit.OfCredits _ -> Optional.empty();
        };
    }

    private Optional<String> faultOf(LevelDefinition level) {
        return LevelBuilder.faultOf(level, this.world);
    }

    private Taken taken(LevelDefinition level) {
        LoadedLevel built = LevelBuilder.build(level, this.world);
        return new Taken(level, new WrittenRounds(level.startingCredits(), level.rounds(),
                IntStream.range(0, built.waveCount()).mapToObj(built::worthAt).toList()));
    }

    private Taken taken() {
        return this.written.orElseThrow(() -> new IllegalStateException("No level is open"));
    }

    // What the panel shows.

    /** All the wave panel shows; the same object while nothing of it changed. */
    WaveSheet sheet() {
        if (!this.dev || this.written.isEmpty()) {
            return WaveSheet.none();
        }
        return this.played.map(this::sheetOf).orElseGet(WaveSheet::none);
    }

    private WaveSheet sheetOf(WrittenRounds game) {
        LevelDefinition level = this.level();
        boolean creditsEdited = level.startingCredits() != this.first.get(level.name()).startingCredits();
        return this.composer.compose(new WaveSheet.Level(level.name(), level.startingCredits(), creditsEdited, this.files.editable()),
                game, this.typing(), this.waiting, this.note);
    }

    private Typing typing() {
        return this.open.map(typed -> switch (typed.edit()) {
            case LevelEdit.OfRound _ -> Typing.ROUND;
            case LevelEdit.OfCredits _ -> Typing.CREDITS;
        }).orElse(Typing.NOTHING);
    }

    private void tabulate() {
        if (this.dev && this.played.isPresent()) {
            WrittenRounds rounds = this.taken().rounds();
            this.composer.tabulate(rounds, this.first.get(this.level().name()).rounds(), Math.min(this.openRound, rounds.count()));
        }
    }

    /** A new action of the player: what was said of the one before goes. */
    private void begin() {
        this.note = Note.none();
    }

    private void tell(Note more) {
        this.note = this.note.and(more);
    }
}
