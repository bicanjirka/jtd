package td.ui.render;

/**
 * A boss's own light, pooled on the ground under it.
 *
 * @param last     whether its last phase burns, whose light may be another
 * @param strength from 0 to 1
 */
public record BossLightDraw(EnemyLook look, float x, float y, float radius, boolean last, float strength) implements BossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
