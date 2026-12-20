package td.ui.tower;

import td.ui.being.BeingPainter;
import td.ui.paint.SpellLooks;
import td.ui.paint.Stamps;
import td.ui.paint.Symbols;
import td.ui.render.SpellLook;
import td.ui.render.TowerGaugeDraw;
import td.util.ThreadConfined;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.util.List;

/** Paints the pips of a tower's spells in its gauge, each in its spell's colour with its mark ({@link SpellLooks}). */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class SpellPipArt {

    /** A charge pip, so far from the next in gauge heights, its edge a share of its radius. */
    private static final float PIP_STEP = 1.2f;
    private static final float PIP_EDGE = 0.18f;
    private static final float PIP_EMPTY = 0.35f;
    /** The rim that fills is this share of a pip's radius wide; the disc in it keeps this much of the spell's colour. */
    private static final float PIP_RIM = 0.3f;
    private static final float PIP_HEART = 0.16f;
    /** A spell's mark against its pip's radius, while it charges and once it is ready, and how lit it is while it waits. */
    private static final float MARK = 0.8f;
    private static final float MARK_READY = 1f;
    private static final float MARK_WAITING = 0.85f;
    /** The white edge of a pip that is ready lies this share of its radius to each side of it. */
    private static final float READY_EDGE = 0.1f;
    private static final int PIE_STEPS = 24;

    private record PipLook(SpellLook spell, int fillSteps, int steps) {
    }

    private SpellPipArt() {
    }

    /** How wide {@code count} pips are, in gauge heights. */
    static float width(int count) {
        return (count - 1) * PIP_STEP + 1f;
    }

    /** {@code pips} centred on ({@code x}, {@code y}), {@code h} high, kept at {@code steps} of it. */
    static void paint(Graphics2D g2, List<TowerGaugeDraw.Pip> pips, float x, float y, float h,
            int steps) {
        float step = PIP_STEP * h;
        float first = x - step * (pips.size() - 1) / 2f;
        for (int i = 0; i < pips.size(); i++) {
            TowerGaugeDraw.Pip pip = pips.get(i);
            int fillSteps = pip.share() >= 1f ? PIE_STEPS
                    : Math.min(PIE_STEPS - 1, Math.round(pip.share() * PIE_STEPS));
            Stamps.paint(g2, new PipLook(pip.spell(), fillSteps, steps), first + i * step, y, h,
                    g -> drawPip(g, pip.spell(), fillSteps, h / 2f));
        }
    }

    /**
     * A spell's mark in a dark disc whose rim fills round it as the spell charges; a spell that is ready is all alight, its
     * mark dark in it, and edged white.
     */
    private static void drawPip(Graphics2D g, SpellLook spell, int fillSteps, float r) {
        Color color = SpellLooks.color(spell);
        g.setColor(Symbols.EDGE);
        g.fill(TowerGaugeArt.disc(0, 0, r * (1f + PIP_EDGE)));
        if (fillSteps == PIE_STEPS) {
            g.setColor(Color.WHITE);
            g.fill(TowerGaugeArt.disc(0, 0, r * (1f + READY_EDGE)));
            g.setColor(color);
            g.fill(TowerGaugeArt.disc(0, 0, r * (1f - READY_EDGE)));
            drawMark(g, spell, r * MARK_READY, Symbols.EDGE);
            return;
        }
        g.setColor(BeingPainter.mix(Color.BLACK, color, PIP_EMPTY));
        g.fill(TowerGaugeArt.disc(0, 0, r));
        if (fillSteps > 0) {
            g.setColor(color);
            g.fill(new Arc2D.Float(-r, -r, 2 * r, 2 * r, 90f, -360f * fillSteps / PIE_STEPS, Arc2D.PIE));
        }
        g.setColor(BeingPainter.mix(Color.BLACK, color, PIP_HEART));
        g.fill(TowerGaugeArt.disc(0, 0, r * (1f - PIP_RIM)));
        drawMark(g, spell, r * MARK, BeingPainter.mix(Color.BLACK, color, MARK_WAITING));
    }

    private static void drawMark(Graphics2D g, SpellLook spell, float size, Color color) {
        g.setColor(color);
        g.fill(AffineTransform.getScaleInstance(size, size).createTransformedShape(SpellLooks.mark(spell)));
    }
}
