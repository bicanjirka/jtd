package td.ui.board;

import td.board.BoardMood;
import td.ui.board.GroundMotifs.Opening;
import td.ui.paint.ColorAlpha;
import td.util.ThreadConfined;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.util.Optional;

/**
 * Lays a boss's dark over the ground's picture: the floor sinks toward black in its own hue, and where the fight opens
 * the ground, its motif tears wide and lights what is left, or is washed from the floor, in the light as in the dark.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class GroundDark {

    private static final float BLACKEST = 0.95f;
    /** What is left of the floor's colour in the black. */
    private static final float HUE_LEFT = 0.14f;
    /** How much of a motif turned over stays seen in the black: what turned with the lanes must not sink with the floor. */
    private static final float TURNED_LEFT = 0.6f;

    private GroundDark() {
    }

    /**
     * How {@code mood} opens the ground of {@code layout}, worked out once: its tears, where it tears, cost more than
     * all the rest of laying the dark, so they are worked out a little at a time where there is time.
     */
    record Dark(BoardMood mood, Opening opening, Optional<GroundTears> tears) {

        static Dark of(GroundPainter.Layout layout, BoardMood mood) {
            float share = mood.darkness().share();
            Opening opening = openingOf(layout, mood);
            Optional<GroundTears> tears = switch (opening) {
                case Opening.Torn(Shape lines, double mouth) when share > 0f -> Optional.of(new GroundTears(layout, lines, mouth, share));
                case Opening.Torn _, Opening.Washed _, Opening.Unwalled _, Opening.TurnedOver _, Opening.Kept _ ->
                        Optional.empty();
            };
            return new Dark(mood, opening, tears);
        }

        private static Opening openingOf(GroundPainter.Layout layout, BoardMood mood) {
            if (mood.groundOpened()) {
                return GroundMotifs.opened(layout, mood.darkness().share());
            }
            return mood.groundTurned() ? GroundMotifs.turnedOver(layout.ground()) : new Opening.Kept();
        }

        /** Works it out one step further; whether nothing of that is left. */
        boolean workOn() {
            return this.tears.map(GroundTears::tearOn).orElse(true);
        }
    }

    /** {@code g2} draws in the board pixels of {@code layout}, which {@code dark} was worked out for. */
    static void lay(Graphics2D g2, GroundPainter.Layout layout, Dark dark) {
        float share = dark.mood().darkness().share();
        switch (dark.opening()) {
            case Opening.Washed _ -> GroundPainter.paintWashed(g2, layout);
            case Opening.TurnedOver _ -> GroundPainter.paintTurnedOver(g2, layout);
            case Opening.Unwalled _ -> GroundPainter.paintUnwalled(g2, layout);
            case Opening.Torn _, Opening.Kept _ -> {
            }
        }
        if (share == 0f) {
            return;
        }
        int floor = layout.ground().floorRgb();
        Color black = new Color(Math.round((floor >> 16 & 0xFF) * HUE_LEFT), Math.round((floor >> 8 & 0xFF) * HUE_LEFT),
                Math.round((floor & 0xFF) * HUE_LEFT));
        g2.setColor(ColorAlpha.withAlpha(black, Math.round(255 * BLACKEST * share * (1.5f - 0.5f * share))));
        g2.fillRect(0, 0, layout.width() + 1, layout.height() + 1);
        dark.tears().ifPresent(tears -> tears.paint(g2));
        switch (dark.opening()) {
            case Opening.TurnedOver _ -> layTurnedMotif(g2, layout, share);
            case Opening.Torn _, Opening.Washed _, Opening.Unwalled _, Opening.Kept _ -> {
            }
        }
    }

    private static void layTurnedMotif(Graphics2D g2, GroundPainter.Layout layout, float share) {
        Composite composite = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, TURNED_LEFT * share));
        GroundPainter.paintMotif(g2, layout, true);
        g2.setComposite(composite);
    }
}
