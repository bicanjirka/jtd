package td.ui.render;

/**
 * The banner of the Grandmaster's order, upright, its cloth of squares flying to the side.
 *
 * @param x     the foot of its pole
 * @param tall  how tall its pole stands, in board pixels
 * @param flown how far its cloth is unfurled, 0 to 1
 * @param side  the way its cloth flies, -1 to 1
 * @param torn  how much of its cloth is gone, 0 to 1
 */
public record GrandmasterBannerDraw(float x, float y, float tall, float flown, float side, float torn, Ledger ledger,
                                    float seconds, float alpha) implements GrandmasterBossDraw {
}
