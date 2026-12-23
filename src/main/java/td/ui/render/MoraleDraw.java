package td.ui.render;

/**
 * One half of what Morale shows round an enemy or a tower standing at {@code x}, {@code y}, in board pixels: discs of
 * light that travel along its body, up a tower it lifts and down an enemy it breaks, over a ring at its foot that runs
 * out with the spell's time. The far half stands behind the body and the near half before it.
 *
 * @param radius  how far out of the body's middle the discs reach
 * @param height  how high over its foot they travel
 * @param lifts   whether it lifts a tower rather than breaks an enemy
 * @param near    whether this is the half before the body
 * @param seconds its time so far on the tick clock
 * @param length  how long it lasts, in seconds
 * @param cell    a cell, in board pixels
 */
public record MoraleDraw(float x, float y, float radius, float height, boolean lifts, boolean near, float seconds,
                         float length, float cell) implements LevelSpellDraw {
}
