package td.ui.render;

/**
 * A tower: its look standing on the footing of {@code tier} in {@code pose}, its head (for a look that aims) turned
 * to {@code headingRadians} ({@code 0} along {@code +X}, toward {@code +Y}), its range ring when {@code selected}, with
 * a ring for its dead zone of {@code minimumRangeReal} (0 for none), and
 * the upgrade arrow when {@code upgradeReady}: it can buy an upgrade now.
 * <p>
 * {@code riseProgress} runs 0..1 as a new tier rises, and
 * {@code buildProgress} 0..1 as a tower just placed settles onto its cell; both rest at 1. {@code lifeSeconds} is the
 * wall clock the tower's own lights breathe on, offset so neighbours never breathe as one. {@code life} is what it
 * shows of its life.
 */
public record TowerSpriteDraw(TowerLook look, int tier, TowerPose pose, int boardX, int boardY, boolean selected,
                              float centerX, float centerY, float rangeReal, float minimumRangeReal, float headingRadians,
                              boolean upgradeReady, float riseProgress, float buildProgress,
                              float lifeSeconds, TowerLife life) implements BoardDraw {

    /** A settled tower at rest: nothing rising, nothing held. */
    public static TowerSpriteDraw still(TowerLook look, int tier, int boardX, int boardY, float centerX, float centerY,
                                        float rangeReal) {
        return new TowerSpriteDraw(look, tier, TowerPose.idle(), boardX, boardY, false, centerX, centerY, rangeReal, 0f, 0f,
                false, 1f, 1f, 0f, TowerLife.awake());
    }

    /** This tower {@code down} board pixels lower, its head turned to {@code heading}. */
    public TowerSpriteDraw lowered(float down, float heading) {
        return new TowerSpriteDraw(this.look, this.tier, this.pose, this.boardX, this.boardY, this.selected, this.centerX,
                this.centerY + down, this.rangeReal, this.minimumRangeReal, heading, this.upgradeReady, this.riseProgress,
                this.buildProgress, this.lifeSeconds, this.life);
    }

    /** Whether it stands as it will: neither landing on its cell nor rising to its tier, so its shadow holds still. */
    public boolean settled() {
        return this.buildProgress >= 1f && this.riseProgress >= 1f;
    }
}
