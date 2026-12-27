package td.sound.listen;

import td.board.BoardGeometry;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What one pulse has heard so far, the newest of each cue and source, and how a mark of the world is said in a
 * {@link Sounding}'s terms. A reader adds every mark it finds, in any order.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SoundingList {

    /** How long one of many alike stays listed, however much longer the game keeps its mark: a second at normal speed. */
    static final int CROWD_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    private final int time;
    private final BoardGeometry board;
    /** In the order of first adding, which is the scene's. */
    private final Map<Key, Sounding> heard = new LinkedHashMap<>();

    SoundingList(int time, BoardGeometry board) {
        this.time = time;
        this.board = board;
    }

    /**
     * Keeps {@code sounding} unless its cue is held from its source already. Then the one with the higher number stays,
     * in the place of the first; one without a number never takes another's place.
     */
    void add(Sounding sounding) {
        this.heard.merge(new Key(sounding.cue(), sounding.source()), sounding, SoundingList::newerOf);
    }

    /**
     * Adds what happened at {@code tick} on the board's pixel column {@code x}, one of many alike, unless that is longer
     * ago than {@link #CROWD_TICKS}.
     */
    void addRecent(Cue cue, SoundSource source, long tick, double x) {
        if (this.isRecent(tick)) {
            this.addKept(cue, source, tick, x);
        }
    }

    /**
     * Adds what happened on the board's pixel column {@code x}, for as long as the game keeps its mark or it goes on.
     * {@code number} is higher for the next happening, as its tick is, or a count of them. One that picks a take instead may
     * be lower for the next, which is then heard only if this one was gone from the list for some pulses between the two: what
     * lies between two such happenings must be well longer than either stays listed.
     */
    void addKept(Cue cue, SoundSource source, long number, double x) {
        this.add(Sounding.happened(cue, source, number).at(this.across(x)));
    }

    /** Adds what is so for now, on the board's pixel column {@code x}. */
    void addStanding(Cue cue, SoundSource source, double x) {
        this.add(Sounding.stands(cue, source).at(this.across(x)));
    }

    /** {@code sounding} on the board's pixel column {@code x}. */
    Sounding placed(Sounding sounding, double x) {
        return sounding.at(this.across(x));
    }

    /** Whether {@code tick} has come, and no longer ago than one of many alike stays listed. */
    boolean isRecent(long tick) {
        return tick <= this.time && this.time - tick <= CROWD_TICKS;
    }

    private static Sounding newerOf(Sounding held, Sounding sounding) {
        return isNewer(sounding, held) ? sounding : held;
    }

    private static boolean isNewer(Sounding sounding, Sounding held) {
        return sounding.number().isPresent()
                && (held.number().isEmpty() || sounding.number().getAsLong() > held.number().getAsLong());
    }

    /** The tick of the pulse, for a query that asks for it. */
    int time() {
        return this.time;
    }

    /**
     * The tick of what happened {@code ticksSince} ticks ago: a number that stands still while the game does, and is
     * higher for the next happening.
     */
    long tickOf(int ticksSince) {
        return (long) this.time - ticksSince;
    }

    /** How far across the board the pixel {@code x} is; what is past an edge is at the edge. */
    private double across(double x) {
        return Math.clamp(x / this.board.pixelWidth(), 0.0, 1.0);
    }

    /** The tower that stands at {@code at}, as whose sound it is. */
    SoundSource towerAt(TowerPosition at) {
        return new SoundSource.TowerCell(this.board.cellX(at.getX()), this.board.cellY(at.getY()));
    }

    List<Sounding> all() {
        return List.copyOf(this.heard.values());
    }

    /** What a sounding is held by. */
    private record Key(Cue cue, SoundSource source) {
    }
}
