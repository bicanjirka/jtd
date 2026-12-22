package td.ui.being;

/**
 * Where and how a kept picture is placed: its ground centre at {@code x, y} in board pixels, its body radius
 * {@code scale} and which of {@code facings} turns it shows; {@code scaleX, scaleY} squash it round its ground centre,
 * {@code turn} turns it round that in radians, as a flat picture, and {@code slideX, slideY} move it off that centre, in board pixels. What it is painted from, its seed included, is
 * its art's.
 */
public record Placement(float x, float y, float scale, int facing, int facings, float scaleX, float scaleY,
        float turn, float slideX, float slideY) {

    /** Placed whole and unmoved. */
    public static Placement at(float x, float y, float scale, int facing, int facings) {
        return new Placement(x, y, scale, facing, facings, 1f, 1f, 0f, 0f, 0f);
    }

    /** This placement squashed a further {@code wide} across and {@code high} up, round its ground centre. */
    public Placement squashed(float wide, float high) {
        return new Placement(this.x, this.y, this.scale, this.facing, this.facings, this.scaleX * wide,
                this.scaleY * high, this.turn, this.slideX, this.slideY);
    }

    /** This placement turned a further {@code radians} round its ground centre: a body thrown over, not one that faces another way. */
    public Placement turned(float radians) {
        return new Placement(this.x, this.y, this.scale, this.facing, this.facings, this.scaleX, this.scaleY,
                this.turn + radians, this.slideX, this.slideY);
    }

    /** This placement moved a further {@code dx, dy} board pixels. */
    public Placement slid(float dx, float dy) {
        return new Placement(this.x, this.y, this.scale, this.facing, this.facings, this.scaleX, this.scaleY,
                this.turn, this.slideX + dx, this.slideY + dy);
    }

    /** Whether its picture is placed other than pixel for pixel. */
    boolean isWarped() {
        return this.scaleX != 1f || this.scaleY != 1f || this.turn != 0f;
    }
}
