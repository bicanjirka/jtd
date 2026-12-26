package td;

import td.dev.DevControls;
import td.dev.LiveRound;
import td.dev.LiveRoundMeter;
import td.dev.RoundBasis;
import td.dev.WrittenRounds;
import td.save.GameSave;
import td.save.RoundLog;
import td.save.RoundLog.Played;
import td.save.RoundLog.Sent;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.PlaytestRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

/**
 * Sees when a round is sent and when it ends, and has the notebook keep the state it was sent with and how it went. What it
 * went by is noted as it is sent: the rounds may be others by the time its end is told.
 * <p>
 * The game in play goes by the rounds it really played, not by those written now. Its basis grows with each round sent, is
 * kept with every state, and comes back with a state put back.
 * <p>
 * A round given up, or one the dev panel had a hand in, has no result: its figures would not be the round's.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundWatch {

    private static final int THOUSANDTHS = 1_000;

    private final GameEngine engine;
    private final DevControls devControls;
    private final LiveRoundMeter meter;
    private final RoundNotebook notebook;

    private Optional<GameSave> seenSent = Optional.empty();
    private LiveRound seenOver = LiveRound.none();
    /** What the game in play goes by, through the round sent last. */
    private String basis = RoundLog.UNKNOWN_BASIS;
    /** What it went by as that round was sent. */
    private String basisSentWith = RoundLog.UNKNOWN_BASIS;
    /** The round sent last and the one before it, whose end may be told only after the next is out. */
    private List<Out> sent = List.of();
    /** How many waves had started as the last round was given up: the plays up to that one count no more. */
    private long givenUp;
    /** The game as it was put in play, which is not worth keeping while it stands so; none for one joined on its way. */
    private Optional<GameSave> arrived = Optional.empty();

    /** A round sent, and what it went by. */
    private record Out(int round, String through, String alone, long interventions) {
    }

    /**
     * What came to light.
     *
     * @param sent     the round just sent, if one was
     * @param problems what could not be kept or measured, and why
     */
    record News(OptionalInt sent, List<String> problems) {
    }

    RoundWatch(GameEngine engine, DevControls devControls, LiveRoundMeter meter, RoundNotebook notebook) {
        this.engine = engine;
        this.devControls = devControls;
        this.meter = meter;
        this.notebook = notebook;
    }

    /** Whether a round was sent or ended since the last {@link #note}. */
    boolean hasNews() {
        return this.engine.checkpoint() != this.seenSent || this.meter.finished() != this.seenOver;
    }

    /** Has what is new kept; {@code played} are the rounds the game plays, with the credits it started from. */
    News note(WrittenRounds played) {
        LiveRound over = this.meter.finished();
        Optional<GameSave> checkpoint = this.engine.checkpoint();
        Optional<GameSave> newlySent = checkpoint.filter(_ -> checkpoint != this.seenSent);
        List<String> problems = new ArrayList<>();
        newlySent.flatMap(state -> this.keepSent(state, played)).ifPresent(problems::add);
        if (over != this.seenOver) {
            this.keepResult(over).ifPresent(problems::add);
        }
        this.seenSent = checkpoint;
        this.seenOver = over;
        return new News(newlySent.stream().mapToInt(GameSave::nextWave).findFirst(), problems);
    }

    /**
     * Keeps the break as it stands, if a round waits and anything was done since the game was put in play. No tick may run
     * meanwhile.
     *
     * @return why it is not kept, if it had to be
     */
    Optional<String> keepBreak() {
        if (this.engine.round().phase() == RoundState.Phase.OCCUPIED) {
            return Optional.of("The break left is not kept: enemies from the dev panel stood on the board");
        }
        return this.engine.breakSave().filter(state -> !this.arrived.equals(Optional.of(state)))
                .flatMap(state -> this.notebook.keep(state.nextWave(), state, this.sentOf(state)));
    }

    /** The game put in play goes by {@code basis}, as far as it was played. */
    void goesBy(String basis) {
        this.basis = basis;
    }

    /** The game put in play is the one the last round was sent from. */
    void goesByLastSent() {
        this.basis = this.basisSentWith;
    }

    /** Another game was put in play: the round out in the one before is given up. No tick may run meanwhile. */
    void startOver() {
        this.giveUp();
        this.seenSent = this.engine.checkpoint();
        this.seenOver = this.meter.finished();
        this.arrived = this.engine.save();
    }

    /**
     * A game of the level {@code name}, kept in the folder {@code id}, was put in play at its start. No tick may run meanwhile.
     *
     * @return why what is kept of the level can't be read, if it can't
     */
    Optional<String> begin(String id, String name, WrittenRounds played) {
        Optional<String> unread = this.notebook.open(id, name, played.count());
        this.startOver();
        this.goesBy(played.basisBefore(1));
        return unread;
    }

    /**
     * Watches the game in play from here on, whether ticks run or not. Once a round of it was sent, nobody noted what it was
     * played with.
     *
     * @return what of the level can't be read or measured, and why
     */
    List<String> join(String id, String name, WrittenRounds played) {
        Optional<String> unread = this.notebook.open(id, name, played.count());
        this.giveUp();
        this.seenSent = this.engine.checkpoint();
        this.seenOver = this.meter.finished();
        this.arrived = Optional.empty();
        this.goesBy(this.seenSent.isEmpty() ? played.basisBefore(1) : RoundLog.UNKNOWN_BASIS);
        this.basisSentWith = this.basis;
        Optional<String> unmeasured = Optional.of(this.engine.getCurrentWaveIndex())
                .filter(_ -> this.engine.round().phase() == RoundState.Phase.RUNNING)
                .map(out -> "Round " + out + " is not measured: it was out before the developer tools were on");
        return Stream.concat(unread.stream(), unmeasured.stream()).toList();
    }

    /** The round out, if one is, comes to no result of its own. */
    private void giveUp() {
        this.givenUp = this.engine.getGameWorld().waves().started();
        this.sent = List.of();
    }

    /** What the kills of the round out paid so far; 0 until it is measured. */
    int paidByRoundOut() {
        LiveRound live = this.meter.live();
        return this.isOut(live) ? live.paid() : 0;
    }

    /** How the round out stands; empty until it is measured. */
    Optional<LiveRoundMeter.Standing> standing() {
        return Optional.of(this.meter.standing()).filter(now -> this.isOut(now.round()));
    }

    private boolean isOut(LiveRound measured) {
        return measured.sent() > this.givenUp && measured.round() == this.engine.getCurrentWaveIndex();
    }

    /** {@code share} of a lane as the notebook and the panel hold it. */
    static int thousandths(float share) {
        return (int) (share * THOUSANDTHS);
    }

    private Optional<String> keepSent(GameSave state, WrittenRounds played) {
        int round = state.nextWave();
        RoundDefinition sentNow = played.rounds().get(round - 1);
        this.basisSentWith = this.basis;
        Sent how = this.sentOf(state);
        this.basis = RoundBasis.after(this.basis, sentNow);
        Out out = new Out(round, this.basis, RoundBasis.of(sentNow), this.devControls.interventions());
        this.sent = Stream.concat(this.sent.stream().skip(Math.max(0, this.sent.size() - 1)), Stream.of(out)).toList();
        return this.notebook.keep(round, state, how);
    }

    private Sent sentOf(GameSave state) {
        return new Sent(this.basis, state.economy().credits());
    }

    private Optional<String> keepResult(LiveRound over) {
        return this.sent.stream().filter(out -> out.round() == over.round() && over.sent() > this.givenUp).findFirst()
                .flatMap(out -> this.isGenuine(out)
                        ? this.notebook.played(over.round(), this.resultOf(over, out))
                        : Optional.of("Round " + over.round() + " is not measured: the dev panel had a hand in it"));
    }

    /** Whether the dev panel left it alone. A change of the enemies' health is counted, so what it is now it was all along. */
    private boolean isGenuine(Out out) {
        return out.interventions() == this.devControls.interventions()
                && this.devControls.enemyHealthPercent() == PlaytestRules.FULL_HEALTH_PERCENT;
    }

    private Played resultOf(LiveRound over, Out out) {
        return Played.of(out.through(), out.alone(), over.closest().stream().map(RoundWatch::thousandths).toList())
                .withLeaks(over.leaks()).withPaid(over.paid());
    }
}
