package td.ui.render;

import td.board.GroundMotif;
import td.board.Landmark;
import td.path.Path;
import td.path.Vec2;

import java.util.List;

/**
 * How far the place a finished level lies in has come: all that its ground's still relief is cut from, and all that
 * decides what stands on it and how. It shows the round that comes: a lane reads as open from the moment the round before
 * its first is over.
 *
 * @param lanes     every lane of every act as authored, which the relief keeps clear of, however a fight turns them and
 *                  whichever of them are open
 * @param marks     where the level's sign marks the ground, in board pixels: what lightning strikes, what sand falls on
 * @param past      how many of the level's {@code rounds} are over, as far as its ground tells them apart: rounds that change nothing of it count as none
 * @param opened    whether the boss of the level's sign is past, whose fall opens the ground of a level that has one before its end
 * @param act       which of the level's acts is in play in the round that comes, the first being 0
 * @param began     how many rounds were past when that act began: the stage whose {@code past} is as many is the act's
 *                  first
 * @param first     where among {@code lanes} that act's lanes begin
 * @param open      how many of them are open in the round that comes: the first so many of the act's
 * @param landmarks what stands or lies on the level's board, as the level lists it
 */
public record PlaceStage(GroundMotif motif, List<Path> lanes, List<Vec2> marks, int past, int rounds, boolean opened, int act,
                         int began, int first, int open, List<Landmark> landmarks) {

    public PlaceStage {
        lanes = List.copyOf(lanes);
        marks = List.copyOf(marks);
        landmarks = List.copyOf(landmarks);
        if (first < 0 || open < 0 || first + open > lanes.size()) {
            throw new IllegalArgumentException(open + " lanes open from lane " + first + " on, of " + lanes.size());
        }
    }

    /**
     * A place of {@code motif} on a level of {@code rounds} rounds and one act, before its first round, with every one of
     * {@code lanes} open, no mark and no landmark.
     */
    public static PlaceStage of(GroundMotif motif, List<Path> lanes, int rounds) {
        return new PlaceStage(motif, lanes, List.of(), 0, rounds, false, 0, 0, 0, lanes.size(), List.of());
    }

    /** This with the level's sign marking the ground at {@code marks}. */
    public PlaceStage withMarks(List<Vec2> marks) {
        return new PlaceStage(this.motif, this.lanes, marks, this.past, this.rounds, this.opened, this.act, this.began, this.first,
                this.open, this.landmarks);
    }

    /** This with {@code landmarks} on its board. */
    public PlaceStage withLandmarks(List<Landmark> landmarks) {
        return new PlaceStage(this.motif, this.lanes, this.marks, this.past, this.rounds, this.opened, this.act, this.began,
                this.first, this.open, landmarks);
    }

    /** This with {@code past} rounds over, its ground {@code opened} or not. */
    public PlaceStage after(int past, boolean opened) {
        return new PlaceStage(this.motif, this.lanes, this.marks, past, this.rounds, opened, this.act, this.began, this.first,
                this.open, this.landmarks);
    }

    /**
     * This in the act {@code act}, which began with {@code began} rounds past and whose lanes begin at {@code first} among
     * all, {@code open} of them open.
     */
    public PlaceStage inAct(int act, int began, int first, int open) {
        return new PlaceStage(this.motif, this.lanes, this.marks, this.past, this.rounds, this.opened, act, began, first, open,
                this.landmarks);
    }

    /**
     * Whether a game comes to it from {@code before} round by round: it is as far or farther, and where another act began
     * between the two, it is that act's first.
     */
    public boolean follows(PlaceStage before) {
        return this.past >= before.past && (this.act == before.act || this.past == this.began);
    }

    /** Whether the round that comes is the level's last. */
    public boolean isBeforeLast() {
        return this.past == this.rounds - 1;
    }

    /** How far the level has got, from 0 before its first round to 1 after its last. */
    public double grown() {
        return this.rounds == 0 ? 0 : (double) this.past / this.rounds;
    }

    /** The lanes open in the round that comes, in the order its waves take them; every other of {@link #lanes} is closed. */
    public List<Path> openLanes() {
        return this.lanes.subList(this.first, this.first + this.open);
    }
}
