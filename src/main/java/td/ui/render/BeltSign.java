package td.ui.render;

/**
 * One sign in an enemy's belt.
 *
 * @param look     the status it stands for
 * @param strength how full it shows, by the status's stacks
 * @param forward  whether it comes first, as what the selected tower applies
 * @param dimmed   whether it steps back while the player looks elsewhere
 * @param pop      how far its landing has run: 1 when it has settled
 * @param fade     how far its going has run: 0 while it stays
 */
public record BeltSign(MarkerLook look, int strength, boolean forward, boolean dimmed, float pop, float fade) {
}
