package td.ui.render;

/**
 * One piece standing on a zone at {@code x, y}, {@code sizeCells} tall, in its {@code variant}; {@code fade} runs 0
 * to 1 as the zone goes, {@code phase} is where it is in its own motion.
 */
public record ZoneStandingDraw(ZoneLook look, StandingPiece piece, float x, float y, float sizeCells, int variant,
                               float fade, float phase) implements BoardDraw {
}
