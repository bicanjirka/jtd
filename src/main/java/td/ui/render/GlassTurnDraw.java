package td.ui.render;

/**
 * The Keeper's glass over it as it turns the board back far and its lanes turn: the frame it stood in closing to an
 * hourglass that fills with sand, then swung end over end about its waist, its sand running back.
 *
 * @param y        its waist
 * @param reach    how far each end reaches from the waist, in board pixels
 * @param wide     how far its posts stand out from the middle, in board pixels
 * @param gathered how far it has filled and its waist has closed, 0 to 1
 * @param turned   how far through its swing and its sand's run it is, 0 upright to 1 upside down
 */
public record GlassTurnDraw(float x, float y, float reach, float wide, float gathered, float turned, float alpha)
        implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }

    /** It hangs before the body. */
    @Override
    public boolean floatsBefore() {
        return true;
    }
}
