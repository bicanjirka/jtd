package td.ui.paint;

import java.awt.Color;

/** A boss's colours: its light and that of its last phase, the dark it opens and is hollow with, and what it is made of. */
public record BossLook(Color light, Color lastLight, Color dark, Material material) {

    /** What breaks off it: its tones, and how long a piece is beside its width. */
    public record Material(Color dark, Color lit, double length) {
    }

    public Color light(boolean last) {
        return last ? this.lastLight : this.light;
    }
}
