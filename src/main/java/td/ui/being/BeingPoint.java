package td.ui.being;

/**
 * A point of a being in its own space, in body radii: {@code x} ahead of its middle, {@code y} to its right, {@code z} up
 * from the ground it stands on.
 */
public record BeingPoint(double x, double y, double z) {

    /** This point with the being turned {@code cos, sin} in plan and raised {@code by}. */
    public BeingPoint turned(double cos, double sin, double by) {
        return new BeingPoint(this.x * cos - this.y * sin, this.x * sin + this.y * cos, this.z + by);
    }

    /** This direction turned in plan, as an axis is: no rise added. */
    public BeingPoint spun(double cos, double sin) {
        return this.turned(cos, sin, 0);
    }

    /** This point with its height scaled by {@code height} and its place in plan by {@code width}. */
    public BeingPoint squashed(double height, double width) {
        return new BeingPoint(this.x * width, this.y * width, this.z * height);
    }

    public double length() {
        return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
    }

    /** How far up the screen from its ground centre this point shows, in body radii. */
    public double screenY() {
        return this.y - BeingPainter.LIFT * this.z;
    }
}
