package td.ui.render;

/**
 * The Keeper's glass over it as it turns the board back far and its lanes turn: a pale outline of an hourglass, held
 * upright and then swung end over end about its waist.
 *
 * @param y        its waist
 * @param reach    how far each bulb reaches from the waist, in board pixels
 * @param share    how far it has turned, 0 upright to 1 upside down
 * @param strength how brightly it shows, 0 to 1
 */
public record GlassTurnDraw(float x, float y, float reach, float share, float strength, float seconds, float alpha)
        implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
