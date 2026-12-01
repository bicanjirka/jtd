package td.ui.render;

import java.util.List;

/**
 * The hexes on an enemy as a soft glow round its {@code body}'s outline, never over it: each hex an equal sector of it
 * in its colour, at its own strength.
 */
public record HexAuraDraw(EnemyBodyDraw body, List<Glow> glows) implements SpellDraw {

    public HexAuraDraw {
        glows = List.copyOf(glows);
    }

    /**
     * One hex's part of the aura.
     *
     * @param strength how strong the hex is, from {@code 0} to {@code 1}
     * @param flare    how far a strike flares it now, from {@code 0} to {@code 1}
     */
    public record Glow(HexGlyph glyph, float strength, float flare) {
    }
}
