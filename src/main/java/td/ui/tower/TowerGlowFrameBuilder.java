package td.ui.tower;

import td.ui.render.PlacedDraw;
import td.ui.render.TowerGlowDraw;
import td.ui.render.TowerLife;
import td.ui.render.TowerSpriteDraw;

import java.util.List;

/** Describes the glow round a tower the enemies jam or blind, from what its life already carries. */
public final class TowerGlowFrameBuilder {

    /** A blinding glows as a jam this hard would. */
    private static final float BLINDED_STRENGTH = 0.6f;

    private TowerGlowFrameBuilder() {
    }

    /** Adds the glow round {@code sprite} to {@code placed}, at its foot, when something jams or blinds it. */
    public static void addGlow(TowerSpriteDraw sprite, List<PlacedDraw> placed) {
        TowerGlowDraw glow = glowOf(sprite);
        if (glow != null) {
            placed.add(PlacedDraw.of(glow, sprite.centerY()));
        }
    }

    /** The glow round {@code sprite}; {@code null} when nothing jams or blinds it. */
    static TowerGlowDraw glowOf(TowerSpriteDraw sprite) {
        TowerLife life = sprite.life();
        if (life.drained() <= 0f && !life.blinded()) {
            return null;
        }
        float strength = Math.max(life.drained(), life.blinded() ? BLINDED_STRENGTH : 0f);
        return new TowerGlowDraw(sprite, Math.min(strength, 1f), life.blinded());
    }
}
