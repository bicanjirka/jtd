package td.ui.render;

/**
 * An arm the Blackout lost, its lamp still lit.
 *
 * @param x    where it is now, in the air or lying
 * @param fall how far it has fallen, 0 to 1
 */
public record BlackoutLostArmDraw(int lamp, float x, float y, float cell, float fall, float seconds) implements BlackoutBossDraw {
}
