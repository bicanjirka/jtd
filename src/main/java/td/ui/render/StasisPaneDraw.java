package td.ui.render;

/**
 * The pane the Keeper stands held in through its stasis: a tall flat six-sided outline round its body, still once it
 * has closed round it facet by facet.
 *
 * @param foot   where its lowest point stands, in board pixels
 * @param top    where its highest point stands
 * @param reach  how far its sides stand out from the middle
 * @param closed how far it has closed, 0 to 1: how many of its facets stand
 */
public record StasisPaneDraw(float x, float foot, float top, float reach, float closed, float alpha) implements KeeperBossDraw {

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
