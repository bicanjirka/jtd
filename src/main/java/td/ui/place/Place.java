package td.ui.place;

import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.render.BoardDark;
import td.ui.render.PlaceDraw;
import td.ui.render.PlaceStage;
import td.ui.render.SceneryDraw;

import java.awt.Graphics2D;
import java.util.List;
import java.util.Optional;

/**
 * The place a level lies in, seen from above and measured in cells: a still relief for the ground's kept picture, calm on
 * the lanes and cut into few flat tones beside them, and what stirs over it between waves.
 */
sealed interface Place permits StormPlace, HourPlace, RiftPlace, HivePlace {

    /** Draws the relief; {@code g} draws in cells. */
    void paintRelief(Graphics2D g);

    /** Draws what stirs at the moment {@code place} describes, on a ground in {@code dark}; {@code g} draws in cells. */
    void paintLife(Graphics2D g, PlaceDraw place, BoardDark dark);

    /**
     * Draws {@code piece}, one of what stands on it, as it is {@code seen}; {@code g} draws in cells and is not clipped to
     * the board, so a piece may rise over its top edge. Only a place whose stages stand pieces is asked
     * ({@code PlaceStages}), and it draws every one of them.
     */
    default void paintStanding(Graphics2D g, SceneryDraw piece, PlacePainter.Seen seen) {
        throw new IllegalStateException("Nothing stands on " + this.getClass().getSimpleName());
    }

    /**
     * Draws {@code piece} as it turns from what it was on {@code before}, this place in an earlier stage: {@code turned} is how
     * far the ground that spreads has passed it, from 0 to 1. Asked where {@link #paintStanding} is.
     */
    default void paintTurning(Graphics2D g, SceneryDraw piece, Place before, double turned, PlacePainter.Seen seen) {
        throw new IllegalStateException("Nothing stands on " + this.getClass().getSimpleName());
    }

    /** Where on {@code site}, in cells, its ground begins to spread over the stage before it: the middle. */
    default Vec2 spreadsFrom(Site site) {
        return new Vec2(site.wide() / 2, site.tall() / 2);
    }

    /** What a place is cut from: its {@code stage} and the {@code board} it lies on. */
    record Site(PlaceStage stage, PlacePainter.Board board) {

        /** The place on it. */
        Place place() {
            return switch (this.stage.motif()) {
                case RAIN -> new StormPlace(this);
                case DUNES -> new HourPlace(this);
                case FISSURES -> new RiftPlace(this);
                case COMB -> new HivePlace(this);
                case NONE, PLATES, FLAGSTONES -> throw new IllegalArgumentException("No place lies on " + this.stage.motif());
            };
        }

        /** How many cells the board is wide. */
        double wide() {
            return (double) this.board.width() / this.board.scale();
        }

        /** How many cells the board is tall. */
        double tall() {
            return (double) this.board.height() / this.board.scale();
        }

        /** A place on the board given in pixels, in cells. */
        Vec2 inCells(Vec2 at) {
            return new Vec2(at.x() / this.board.scale(), at.y() / this.board.scale());
        }

        /** Where the level's sign marks it, in cells. */
        List<Vec2> marks() {
            return this.stage.marks().stream().map(this::inCells).toList();
        }

        /** Its lanes, measured. */
        List<ArcLengthPath> lanes() {
            return this.stage.lanes().stream().map(ArcLengthPath::of).flatMap(Optional::stream).toList();
        }
    }
}
