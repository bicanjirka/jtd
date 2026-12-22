package td.ui.render;

/**
 * The frame the Keeper stands held in through its stasis: a pane of glass between two brass posts on a brass foot, a
 * brass lintel over them. Light climbs its posts as the next wave of its horde nears, and all of it flares as one comes.
 *
 * @param foot   where its lowest point stands, in board pixels
 * @param top    where its highest point stands
 * @param reach  how far its sides stand out from the middle
 * @param closed how far it has closed, 0 to 1: its foot first, then its posts, its lintel and its glass
 * @param lit    how far up its posts are lit, 0 to 1
 * @param flare  how strongly it flares from a wave just come, 0 to 1
 */
public record StasisPaneDraw(float x, float foot, float top, float reach, float closed, float lit, float flare, float alpha)
        implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.STANDING;
    }

    /** It stands round the body, its front edges over it. */
    @Override
    public boolean floatsBefore() {
        return true;
    }
}
