package td.ui.render;

/**
 * A ring of a boss's light running out over the ground, {@code radius} wide by now: a phase beginning, a shield
 * breaking, its fall.
 *
 * @param last     whether its last phase burns, whose light may be another
 * @param strength from 1 as it leaves the boss to 0 when gone
 */
public record BossWaveDraw(EnemyLook look, float x, float y, float radius, boolean last, float strength) implements BossDraw {
    @Override
    public DrawHeight drawHeight() {
        return DrawHeight.GROUND;
    }
}
