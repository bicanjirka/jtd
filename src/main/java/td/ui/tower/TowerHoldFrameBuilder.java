package td.ui.tower;

import td.ui.render.PlacedDraw;
import td.ui.render.TowerBandDraw;
import td.ui.render.TowerLife;
import td.ui.render.TowerSnagDraw;
import td.ui.render.TowerSpriteDraw;

import java.util.List;

/** Describes a tower with what shows that enemies jam or blind it, or that the player selected it, from what its sprite carries. */
public final class TowerHoldFrameBuilder {

    private TowerHoldFrameBuilder() {
    }

    /** Adds {@code sprite} to {@code placed} at its foot, over the bands round it and under what holds it. */
    public static void add(TowerSpriteDraw sprite, List<PlacedDraw> placed) {
        TowerLife life = sprite.life();
        boolean held = life.jammed() || life.blinded();
        if (held || sprite.selected()) {
            placed.add(PlacedDraw.of(new TowerBandDraw(sprite), sprite.centerY()));
        }
        placed.add(PlacedDraw.of(sprite, sprite.centerY()));
        if (held) {
            placed.add(PlacedDraw.of(new TowerSnagDraw(sprite), sprite.centerY()));
        }
    }
}
