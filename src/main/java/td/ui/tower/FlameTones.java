package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.EffectLooks;
import td.ui.render.EffectLook;
import td.ui.render.FlameDraw;

import java.awt.Color;

/** The flat tones of each fire, layer by layer, and the tone two fires burn in where they meet. */
final class FlameTones {

    /** What a flame is filled in, from the ground up: each layer of every fire before the next layer of any. */
    enum Layer {
        SHADE(-0.28),
        BODY(0),
        LIGHT(0.25),
        GOLD(0.5),
        BLUE(0.35),
        CORE(0.85);

        /** How far a meeting tone is lifted toward white in this layer, or sunk toward black below 0. */
        private final double lift;

        Layer(double lift) {
            this.lift = lift;
        }
    }

    private static final int FIRES = FlameDraw.Fire.values().length;

    private FlameTones() {
    }

    static Color of(FlameDraw.Fire fire, Layer layer) {
        return EffectLooks.tone(streamOf(fire), layer.ordinal());
    }

    private static EffectLook streamOf(FlameDraw.Fire fire) {
        return switch (fire) {
            case FLAME -> EffectLook.OIL_STREAM;
            case DRAGON -> EffectLook.DRAGON_STREAM;
            case SOUL -> EffectLook.SOUL_STREAM;
            case COLD -> EffectLook.COLD_STREAM;
        };
    }

    /** The tone in which every two fires meet in {@code layer}, and each alone at its own place, by their ordinals. */
    static Color[][] meetings(Layer layer) {
        Color[][] tones = new Color[FIRES][FIRES];
        for (FlameDraw.Fire fire : FlameDraw.Fire.values()) {
            tones[fire.ordinal()][fire.ordinal()] = of(fire, layer);
        }
        meet(tones, layer, FlameDraw.Fire.FLAME, FlameDraw.Fire.DRAGON, EffectLook.OIL_MEETS_DRAGON);
        meet(tones, layer, FlameDraw.Fire.FLAME, FlameDraw.Fire.SOUL, EffectLook.OIL_MEETS_SOUL);
        meet(tones, layer, FlameDraw.Fire.FLAME, FlameDraw.Fire.COLD, EffectLook.OIL_MEETS_COLD);
        meet(tones, layer, FlameDraw.Fire.DRAGON, FlameDraw.Fire.SOUL, EffectLook.DRAGON_MEETS_SOUL);
        meet(tones, layer, FlameDraw.Fire.DRAGON, FlameDraw.Fire.COLD, EffectLook.DRAGON_MEETS_COLD);
        meet(tones, layer, FlameDraw.Fire.SOUL, FlameDraw.Fire.COLD, EffectLook.SOUL_MEETS_COLD);
        return tones;
    }

    private static void meet(Color[][] tones, Layer layer, FlameDraw.Fire a, FlameDraw.Fire b, EffectLook look) {
        Color tone = BeingPainter.mix(EffectLooks.color(look), layer.lift < 0 ? Color.BLACK : Color.WHITE, Math.abs(layer.lift));
        tones[a.ordinal()][b.ordinal()] = tone;
        tones[b.ordinal()][a.ordinal()] = tone;
    }
}
