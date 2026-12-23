package td.ui.render;

/**
 * Pieces of what a boss of {@code look} wore, broken off it and thrown out over the ground round ({@code x, y}).
 *
 * @param reach how far the farthest lands
 * @param out   how far they have flown, 0 to 1
 * @param left  how much of them is left where they lie, 1 to 0
 * @param cooled how far what glowed in them has gone dull, 0 to 1
 */
public record BossDebrisDraw(EnemyLook look, float x, float y, float reach, float out, float left, float cooled) implements BossDraw {

    /** These pieces, their glow {@code share} gone. */
    public BossDebrisDraw cooled(float share) {
        return new BossDebrisDraw(this.look, this.x, this.y, this.reach, this.out, this.left, share);
    }

    @Override
    public DrawHeight drawHeight() {
        return this.out < 1f ? DrawHeight.HIGH_AIR : DrawHeight.GROUND;
    }
}
