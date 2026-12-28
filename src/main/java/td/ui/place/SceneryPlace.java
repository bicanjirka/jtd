package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.render.PlaceDraw;
import td.ui.render.SceneryDraw;

import java.awt.Graphics2D;
import java.util.function.ToDoubleFunction;

/** What stands on a {@link Place} whose stages stand pieces ({@code PlaceStages}): it draws every one of them. */
sealed interface SceneryPlace permits HivePlace {

    /** One paint of what stands: at the moment {@code place} describes, on ground of whose tone the dark covers {@code cover} at a point in cells. */
    record Moment(PlaceDraw place, ToDoubleFunction<Vec2> cover) {
    }

    /**
     * Draws on the ground the light of what stands that changes within a stage, which the relief cannot hold: a landmark's as
     * strongly as {@code shown} says, by how far this stage's ground has come there and the dark has not; {@code g} draws in cells.
     */
    void paintLight(Graphics2D g, PlaceDraw place, ToDoubleFunction<Landmark> shown);

    /**
     * Draws {@code piece}, one of what stands on it, at this {@code moment}; {@code g} draws in cells and is not clipped to
     * the board, so a piece may rise over its top edge.
     */
    void paintStanding(Graphics2D g, SceneryDraw piece, Moment moment);

    /**
     * Draws {@code piece} as it turns from what it was on {@code before}, this place in an earlier stage: {@code turned} is how
     * far the ground that spreads has passed it, from 0 to 1.
     */
    void paintTurning(Graphics2D g, SceneryDraw piece, SceneryPlace before, double turned, Moment moment);
}
