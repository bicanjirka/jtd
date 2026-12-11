package td.ui.render;

/**
 * One arm of the Blackout's mast, its lamp in its hand.
 *
 * @param x      its shoulder
 * @param cell   how big a cell is, which it is drawn by
 * @param raised how far it is raised, 0 as it hangs to 1; below 0 it has dropped
 * @param lit    how bright its lamp is, 0 out to 1
 * @param flare  how strongly its lamp flares as it signals, 0 to 1
 * @param sparks how far through spitting sparks it is, 0 to 1; 1 for an arm that spits none
 * @param loose  how near it is to being torn off, 0 to 1
 */
public record BlackoutArmDraw(int lamp, float x, float y, float cell, float raised, float lit, float flare, float sparks,
                              float loose, float seconds, float alpha) implements BlackoutBossDraw {

    private static final double TO_ELBOW = 0.62;
    private static final double TO_HAND = 0.6;

    /** Whether it hangs to the right of the tower. */
    public boolean isRight() {
        return this.lamp >= LAMPS / 2;
    }

    public boolean isUpper() {
        return this.lamp == 0 || this.lamp == LAMPS - 1;
    }

    public double elbowX() {
        return this.x + this.side() * Math.cos(this.upperLeans()) * TO_ELBOW * this.cell;
    }

    public double elbowY() {
        return this.y - Math.sin(this.upperLeans()) * TO_ELBOW * this.cell;
    }

    public double handX() {
        return this.elbowX() + this.side() * Math.cos(this.foreLeans()) * TO_HAND * this.cell;
    }

    public double handY() {
        return this.elbowY() - Math.sin(this.foreLeans()) * TO_HAND * this.cell;
    }

    private int side() {
        return this.isRight() ? 1 : -1;
    }

    private double upperLeans() {
        double sways = 0.04 * Math.sin(this.seconds * 1.3 + this.lamp * 1.9) + 0.08 * this.loose * Math.sin(this.seconds * 17);
        return (this.isUpper() ? 0.3 : -0.18) + sways + 0.7 * this.raised - 0.6 * this.loose;
    }

    private double foreLeans() {
        return this.upperLeans() + 0.2 + 0.45 * this.raised - 0.3 * this.loose;
    }

    @Override
    public boolean floatsBefore() {
        return true;
    }

    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.LOW_AIR;
    }
}
