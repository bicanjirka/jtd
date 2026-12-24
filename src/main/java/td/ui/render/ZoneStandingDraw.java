package td.ui.render;

/**
 * One piece on a zone, standing at {@code x, y}, {@code sizeCells} tall, in its {@code variant}; {@code fade} runs 0
 * to 1 as the zone goes, {@code phase} is where it is in its own motion, {@code stir} how far the enemies on the zone stir it up.
 */
public record ZoneStandingDraw(ZoneLook look, StandingPiece piece, float x, float y, float sizeCells, int variant,
                               float fade, float phase, float stir) implements OnZoneDraw {

    /** Whether it lies on the ground, so what walks over it hides it: a shell lands it on the lane itself. */
    boolean lies() {
        return this.piece == FlatPiece.FLARE;
    }
}
