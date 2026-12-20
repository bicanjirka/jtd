package td.ui.render;

/**
 * A boss's own light, pooled on the ground under it.
 *
 * @param last     whether its last phase burns, whose light may be another
 * @param stage    how far through its fight's phases it is, 0 in the first to 1 in the last
 * @param strength from 0 to 1
 * @param seconds  the wall clock its idle life runs on
 */
public record BossLightDraw(EnemyLook look, float x, float y, float radius, boolean last, float stage, float strength, float seconds)
        implements BossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
