package td.ui.being;

/**
 * Where and how a kept picture is placed: its ground centre at {@code x, y} in board pixels, its body radius
 * {@code scale}, which of {@code facings} turns it shows and the {@code seed} its uneven paint comes from;
 * {@code scaleX, scaleY} squash it round its ground centre and {@code slideX, slideY} move it off that centre, in board
 * pixels.
 */
public record Placement(float x, float y, float scale, int facing, int facings, long seed, float scaleX, float scaleY,
        float slideX, float slideY) {

    /** Placed whole and unmoved. */
    public static Placement at(float x, float y, float scale, int facing, int facings, long seed) {
        return new Placement(x, y, scale, facing, facings, seed, 1f, 1f, 0f, 0f);
    }

    /** This placement squashed a further {@code wide} across and {@code high} up, round its ground centre. */
    public Placement squashed(float wide, float high) {
        return new Placement(this.x, this.y, this.scale, this.facing, this.facings, this.seed, this.scaleX * wide,
                this.scaleY * high, this.slideX, this.slideY);
    }

    /** This placement moved a further {@code dx, dy} board pixels. */
    public Placement slid(float dx, float dy) {
        return new Placement(this.x, this.y, this.scale, this.facing, this.facings, this.seed, this.scaleX, this.scaleY,
                this.slideX + dx, this.slideY + dy);
    }

    boolean isSquashed() {
        return this.scaleX != 1f || this.scaleY != 1f;
    }
}
