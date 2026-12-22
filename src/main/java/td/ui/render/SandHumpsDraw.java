package td.ui.render;

/** The sheet of sand {@code burst} throws up out of the ground. */
public record SandHumpsDraw(SandBurstDraw burst) implements KeeperBossDraw {

    @Override
    public DrawHeight drawHeight() {
        return this.burst.place() == SandBurstDraw.Place.OVER ? DrawHeight.LOW_AIR : DrawHeight.GROUND;
    }
}
