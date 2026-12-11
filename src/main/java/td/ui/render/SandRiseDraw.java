package td.ui.render;

/**
 * Sand drawn back up out of the ground into a body that fell and stands again as time turns back.
 *
 * @param y     its foot
 * @param reach how tall the column of sand stands at its most, in board pixels
 * @param share how far it has gathered, 0 as it starts to 1 once the body stands
 */
public record SandRiseDraw(float x, float y, float reach, float share, float seconds, float alpha) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
