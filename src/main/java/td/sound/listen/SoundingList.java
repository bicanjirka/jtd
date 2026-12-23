package td.sound.listen;

import td.board.BoardGeometry;
import td.sound.scene.Cue;
import td.sound.scene.SoundSource;
import td.sound.scene.Sounding;
import td.tower.TowerPosition;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * What one pulse has heard so far, the newest of each cue and source, and how a mark of the world is said in a
 * {@link Sounding}'s terms. A reader adds every mark it finds, in any order.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SoundingList {

    /** How long one of many alike stays listed, however much longer the game keeps its mark: a second at normal speed. */
    static final int CROWD_TICKS = Math.round(TickRate.TICKS_PER_SECOND);

    /** Room for what a full board lets be heard at once, so that the list seldom grows as it fills. */
    private static final int USUAL_SIZE = 64;

    private final int time;
    private final BoardGeometry board;
    private final List<Sounding> heard = new ArrayList<>(USUAL_SIZE);
    /** The place of the first entry of each source. Only looked up, never walked. */
    private final Map<SoundSource, Integer> firstOf = new HashMap<>(USUAL_SIZE);
    /** For each entry the place of the next one of its source; 0 for the last, as the first of all is nobody's next. */
    private int[] nextOf = new int[USUAL_SIZE];
    /** The column asked for last and how far across it is: most of what a tower lets be heard is where it stands. */
    private double lastX = Double.NaN;
    private OptionalDouble lastAcross = OptionalDouble.empty();

    SoundingList(int time, BoardGeometry board) {
        this.time = time;
        this.board = board;
    }

    /**
     * Keeps {@code sounding} unless its cue is held from its source already. Then the one with the higher number stays,
     * in the place of the first; one without a number never takes another's place.
     */
    void add(Sounding sounding) {
        int place = this.placeFor(sounding.cue(), sounding.source());
        if (this.isFree(place) || sounding.number().isPresent() && this.isHigher(sounding.number().getAsLong(), place)) {
            this.put(place, sounding);
        }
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
     * {@code number} is higher for the next happening, as its tick is, or a count of them.
     */
    void addKept(Cue cue, SoundSource source, long number, double x) {
        int place = this.placeFor(cue, source);
        if (this.isFree(place) || this.isHigher(number, place)) {
            this.put(place, new Sounding(cue, source, OptionalLong.of(number), this.across(x)));
        }
    }

    /** Adds what is so for now, on the board's pixel column {@code x}. */
    void addStanding(Cue cue, SoundSource source, double x) {
        int place = this.placeFor(cue, source);
        if (this.isFree(place)) {
            this.put(place, new Sounding(cue, source, OptionalLong.empty(), this.across(x)));
        }
    }

    /** Whether {@code tick} has come, and no longer ago than one of many alike stays listed. */
    private boolean isRecent(long tick) {
        return tick <= this.time && this.time - tick <= CROWD_TICKS;
    }

    /**
     * Where {@code cue} from {@code source} is held; where it is not, the end of the list, chained to its source already:
     * the caller puts it there.
     */
    private int placeFor(Cue cue, SoundSource source) {
        int end = this.heard.size();
        Integer first = this.firstOf.putIfAbsent(source, end);
        if (first == null) {
            return end;
        }
        int place = first;
        while (this.heard.get(place).cue() != cue) {
            if (this.nextOf[place] == 0) {
                this.nextOf[place] = end;
                return end;
            }
            place = this.nextOf[place];
        }
        return place;
    }

    private boolean isFree(int place) {
        return place == this.heard.size();
    }

    /** Whether {@code number} is higher than that of the entry at {@code place}, as any is where that has none. */
    private boolean isHigher(long number, int place) {
        OptionalLong held = this.heard.get(place).number();
        return held.isEmpty() || number > held.getAsLong();
    }

    private void put(int place, Sounding sounding) {
        if (!this.isFree(place)) {
            this.heard.set(place, sounding);
            return;
        }
        this.heard.add(sounding);
        if (this.heard.size() > this.nextOf.length) {
            this.nextOf = Arrays.copyOf(this.nextOf, this.nextOf.length * 2);
        }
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
    private OptionalDouble across(double x) {
        if (x != this.lastX) {
            this.lastX = x;
            this.lastAcross = OptionalDouble.of(Math.clamp(x / this.board.pixelWidth(), 0.0, 1.0));
        }
        return this.lastAcross;
    }

    /** The tower that stands at {@code at}, as whose sound it is. */
    SoundSource towerAt(TowerPosition at) {
        return new SoundSource.TowerCell(this.board.cellX(at.getX()), this.board.cellY(at.getY()));
    }

    List<Sounding> all() {
        return List.copyOf(this.heard);
    }
}
