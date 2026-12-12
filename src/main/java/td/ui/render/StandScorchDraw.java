package td.ui.render;

/**
 * The place the Keeper stood, scorched pale on the ground once it walked on or fell.
 *
 * @param reach how far the scorch reaches, in board pixels
 */
public record StandScorchDraw(float x, float y, float reach, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
