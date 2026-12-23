package td.ui.render;

import java.util.OptionalDouble;

/**
 * What one term icon shows, without AWT: its art, its colours and its live state.
 *
 * @param pictogram the art's key; a key without art paints {@code monogram}
 * @param corner    bottom-right text: a stack count or a node's progress; empty for none
 * @param numeral   top-left text: a perk line's level; empty for none
 * @param elapsed   the share of its clock gone, 0 to 1, shown as a dim sweep; 0 for none
 * @param bar       how full its pool or level is, 0 to 1; empty for no bar
 * @param below     the label under the face; empty for none
 * @param seconds   bottom-left text: the whole seconds left; empty for none
 */
public record IconFace(String pictogram, String monogram, ColorRole tone, Palette frame, String corner, String numeral,
                       float elapsed, OptionalDouble bar, Ward ward, boolean faded, String below, String seconds) {

    /** What keeps the term out: nothing, or all of it. */
    public enum Ward {
        NONE,
        IMMUNE
    }

    public static IconFace of(String pictogram, String monogram, ColorRole tone, Palette frame) {
        return new IconFace(pictogram, monogram, tone, frame, "", "", 0f, OptionalDouble.empty(), Ward.NONE, false, "", "");
    }

    public IconFace withCorner(String corner) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, corner, this.numeral, this.elapsed,
                this.bar, this.ward, this.faded, this.below, this.seconds);
    }

    public IconFace withNumeral(String numeral) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, numeral, this.elapsed,
                this.bar, this.ward, this.faded, this.below, this.seconds);
    }

    public IconFace withElapsed(float elapsed) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral, elapsed,
                this.bar, this.ward, this.faded, this.below, this.seconds);
    }

    public IconFace withBar(double bar) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral,
                this.elapsed, OptionalDouble.of(bar), this.ward, this.faded, this.below, this.seconds);
    }

    public IconFace withWard(Ward ward) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral,
                this.elapsed, this.bar, ward, this.faded, this.below, this.seconds);
    }

    /** Painted at a third of its alpha: only what it leaves behind is left. */
    public IconFace asFaded() {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral,
                this.elapsed, this.bar, this.ward, true, this.below, this.seconds);
    }

    public IconFace withBelow(String below) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral,
                this.elapsed, this.bar, this.ward, this.faded, below, this.seconds);
    }

    public IconFace withSeconds(String seconds) {
        return new IconFace(this.pictogram, this.monogram, this.tone, this.frame, this.corner, this.numeral,
                this.elapsed, this.bar, this.ward, this.faded, this.below, seconds);
    }
}
