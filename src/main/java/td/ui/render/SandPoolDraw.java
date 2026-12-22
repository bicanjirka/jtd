package td.ui.render;

/**
 * Sand lying on the ground where the Keeper's sand breaks up or gathers.
 *
 * @param reach how far it lies, in board pixels
 */
public record SandPoolDraw(float x, float y, float reach, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
