package td.ui.render;

/**
 * Pieces of what a boss of {@code look} wore, broken off it and thrown out over the ground round ({@code x, y}).
 *
 * @param reach how far the farthest lands
 * @param out   how far they have flown, 0 to 1
 * @param left  how much of them is left where they lie, 1 to 0
 */
public record BossDebrisDraw(EnemyLook look, float x, float y, float reach, float out, float left) implements BossDraw {
    @Override
    public DrawHeight drawHeight() {
        return this.out < 1f ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
