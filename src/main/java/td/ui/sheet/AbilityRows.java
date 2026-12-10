package td.ui.sheet;

import td.term.TermNumbers;
import td.ui.control.PaintedIcon;
import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.IconFace;
import td.ui.render.SheetLine;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.util.Optional;
import java.util.OptionalInt;

/** Writes what a tower has loaded: an ability with the bar it charges, what it uses up as a bar, and a magazine's shells in their slots. */
final class AbilityRows {

    private static final int BAR_HEIGHT = HealthRows.BAR_HEIGHT;
    private static final Color BAR_BACKGROUND = HealthRows.BAR_BACKGROUND;
    private static final int UNIT_WIDTH = 22;
    private static final int FILL_GAP = 4;
    /** Over a fill, the part of it that is still to come, and the part about to go. */
    private static final Color COMING = new Color(28, 28, 29, 170);
    private static final Color GOING = new Color(255, 255, 255, 50);
    private static final int UNIT_GLYPH = 11;
    private static final int FILL_ALPHA = 150;
    private static final float UNIT_GLYPH_ALPHA = 0.45f;
    private static final Color UNIT_MARK = new Color(70, 70, 72);
    /** A magazine's slots: at most this wide each, a gap between, the shell this share of a slot round. */
    private static final int SHELL_SLOT_MAX = 26;
    private static final int SHELL_SLOT_GAP = 4;
    /** The next shell's pie: this far past the last slot, this share of a slot across, a payload's rim this deep. */
    private static final int NEXT_MARGIN = 10;
    private static final float NEXT_PIE_SHARE = 0.62f;
    private static final float NEXT_RIM_SHARE = 0.28f;
    private static final float SLOT_SHELL_SHARE = 0.27f;
    private static final Color SLOT_BACKGROUND = new Color(28, 28, 29);
    /** A volley's sneaked Normal: framed in dashes over no slot, since the magazine doesn't hold it. */
    /** Of a magazine's move after a firing, the sent shells fade out over this first share, the new fade in over the last. */
    private static final double SENT_FADE_SHARE = 0.5;
    private static final double NEW_FADE_SHARE = 0.5;
    private static final BasicStroke SNEAKED_SLOT = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
            new float[]{2f, 2f}, 0f);

    private final SheetDocumentWriter writer;
    private final GlyphPainter renderer;
    private final Optional<MagazineShift> shift;

    /** @param shift the move a magazine's row is making after a firing, if it is making one */
    AbilityRows(SheetDocumentWriter writer, GlyphPainter renderer, Optional<MagazineShift> shift) {
        this.writer = writer;
        this.renderer = renderer;
        this.shift = shift;
    }

    /** One embedded icon as wide as the pane, the face and name, the bar at the right edge; the line's end hovers too. */
    void ability(SheetLine.AbilityRow ability) {
        this.writer.hovering(new HoverRun.RowRun(ability.tooltip()));
        Font nameFont = this.writer.font();
        int width = this.writer.width();
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            FaceLine.paint(g2, ability.face(), ability.name(), nameFont, Hud.TEXT_PROSE);
            int barWidth = ability.capacity() * UNIT_WIDTH;
            g2.translate(width - barWidth, (TermIconPainter.ROW - BAR_HEIGHT) / 2.0);
            paintBar(g2, ability, barWidth);
        }));
    }

    /**
     * One embedded icon as wide as the pane: the face and name, and under them the bar, the pane's whole width for the
     * most it can ever hold. What it loses in a second is marked off its end, what it gains in one past it.
     */
    void fill(SheetLine.FillRow fill) {
        this.writer.hovering(new HoverRun.RowRun(fill.tooltip()));
        Font nameFont = this.writer.font();
        int width = this.writer.width();
        int height = TermIconPainter.ROW + FILL_GAP + BAR_HEIGHT;
        int barWidth = Math.round(width * Math.min(1f, fill.capacity() / fill.most()));
        this.writer.icon(new PaintedIcon(width, height, g2 -> {
            g2.translate(-width / 2.0, -height / 2.0);
            FaceLine.paint(g2, fill.face(), fill.name(), nameFont, Hud.TEXT_PROSE);
            g2.translate(0, TermIconPainter.ROW + FILL_GAP);
            float held = fill.held() / fill.capacity();
            float nextSecond = Math.clamp(held + fill.perSecond() / fill.capacity(), 0f, 1f);
            paintFilled(g2, fill.face(), Math.max(held, nextSecond), barWidth);
            paintShare(g2, held, nextSecond, barWidth);
            paintBorder(g2, barWidth);
            String text = TermNumbers.whole(fill.held()) + " / " + TermNumbers.whole(fill.capacity());
            g2.setFont(HealthRows.BAR_FONT);
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(Hud.FOREGROUND);
            g2.drawString(text, (barWidth - metrics.stringWidth(text)) / 2f,
                    (BAR_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2f);
        }));
    }

    /** The next second's share of a bar over its fill: lighter where it drains from, darker where it fills to. */
    private static void paintShare(Graphics2D g2, float held, float nextSecond, int barWidth) {
        g2.setColor(nextSecond > held ? COMING : GOING);
        float from = Math.min(held, nextSecond);
        g2.fill(new Rectangle2D.Float(barWidth * from, 0, barWidth * (Math.max(held, nextSecond) - from), BAR_HEIGHT));
    }

    /**
     * One embedded icon as wide as its slots, so a scrollbar never pushes it past the pane: a slot per shell in the
     * order they are sent, the next firing's in a bright border and a volley's sneaked Normals framed in dashes over no
     * slot, each shell drawn as it is in the bore. Each slot opens its tooltip. Right after a firing the shells move
     * on: what it sent fades out, what the magazine kept slides up and what is new fades in.
     */
    void magazine(SheetLine.MagazineRow magazine) {
        int count = Math.max(1, magazine.slots().size());
        int room = this.writer.width() - SheetDocumentWriter.EDGE_MARGIN * 2 - SHELL_SLOT_GAP * (count - 1)
                - NEXT_MARGIN;
        int slot = Math.max(1, Math.min(SHELL_SLOT_MAX, room / (count + 1)));
        SlotRowLayout layout = new SlotRowLayout(slot, SHELL_SLOT_GAP, NEXT_MARGIN);
        int rowWidth = layout.width(magazine.slots().size());
        Optional<MagazineShift> moving = this.shift.filter(shift -> shift.after().equals(magazine));
        this.writer.hovering(new HoverRun.SlotRowRun(magazine, layout));
        this.writer.icon(new PaintedIcon(rowWidth, slot, g2 -> {
            g2.translate(-rowWidth / 2.0, -slot / 2.0);
            for (int i = 0; i < magazine.slots().size(); i++) {
                int x = i * (slot + SHELL_SLOT_GAP);
                SheetLine.MagazineSlot shell = magazine.slots().get(i);
                if (shell.fromMagazine()) {
                    g2.setColor(SLOT_BACKGROUND);
                    g2.fill(new Rectangle2D.Float(x, 0, slot, slot));
                }
                Stroke solid = g2.getStroke();
                g2.setStroke(shell.fromMagazine() ? solid : SNEAKED_SLOT);
                g2.setColor(i < magazine.loading() ? Hud.FOREGROUND : Hud.BORDER_IDLE);
                g2.draw(new Rectangle2D.Float(x + 0.5f, 0.5f, slot - 1, slot - 1));
                g2.setStroke(solid);
            }
            paintNext(g2, magazine.next(), layout.nextLeft(magazine.slots().size()) + slot / 2f, slot / 2f,
                    slot * NEXT_PIE_SHARE / 2f);
            double progress = moving.map(shift -> shift.progress(System.nanoTime())).orElse(1.0);
            moving.filter(_ -> progress < 1.0).ifPresentOrElse(shift -> this.paintMoving(g2, shift, slot, progress),
                    () -> this.paintShells(g2, magazine, slot));
        }));
        this.writer.hoverEnds();
    }

    /**
     * A pie of what the next shell may be, centred on {@code (x, y)}: a slice per shell in its colour, as wide as its
     * chance, a Normal carrying a payload rimmed in the payload's colour.
     */
    private static void paintNext(Graphics2D g2, SheetLine.NextShells next, float x, float y, float radius) {
        Graphics2D pie = (Graphics2D) g2.create();
        pie.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float start = 90f;
        for (SheetLine.NextSlice slice : next.slices()) {
            float from = start;
            float extent = -360f * slice.share();
            slice.carried().ifPresent(payload -> {
                pie.setColor(RoleColors.colorFor(payload));
                pie.fill(new Arc2D.Float(x - radius, y - radius, radius * 2, radius * 2, from, extent, Arc2D.PIE));
            });
            float inner = slice.carried().isPresent() ? radius * (1f - NEXT_RIM_SHARE) : radius;
            pie.setColor(RoleColors.colorFor(slice.tone()));
            pie.fill(new Arc2D.Float(x - inner, y - inner, inner * 2, inner * 2, start, extent, Arc2D.PIE));
            start += extent;
        }
        pie.setColor(Hud.BORDER_IDLE);
        pie.setStroke(new BasicStroke(1f));
        pie.draw(new Ellipse2D.Float(x - radius, y - radius, radius * 2, radius * 2));
        pie.dispose();
    }

    private void paintShells(Graphics2D g2, SheetLine.MagazineRow magazine, int slot) {
        for (int i = 0; i < magazine.slots().size(); i++) {
            this.paintShell(g2, magazine.slots().get(i), slotCentre(i, slot), slot, 1f);
        }
    }

    /** {@code shift}'s shells {@code progress} of the way through their move. */
    private void paintMoving(Graphics2D g2, MagazineShift shift, int slot, double progress) {
        SheetLine.MagazineRow before = shift.before();
        float leaving = (float) (1 - Easing.out(progress / SENT_FADE_SHARE));
        for (int i = 0; i < Math.min(before.loading(), before.slots().size()); i++) {
            this.paintShell(g2, before.slots().get(i), slotCentre(i, slot), slot, leaving);
        }
        float arriving = (float) Easing.inOut(1 - NEW_FADE_SHARE, 1, progress);
        double slide = Easing.inOut(progress);
        for (int i = 0; i < shift.after().slots().size(); i++) {
            SheetLine.MagazineSlot shell = shift.after().slots().get(i);
            float to = slotCentre(i, slot);
            OptionalInt from = shift.from().get(i);
            if (from.isPresent()) {
                float start = slotCentre(from.getAsInt(), slot);
                this.paintShell(g2, shell, (float) (start + (to - start) * slide), slot, 1f);
            } else {
                this.paintShell(g2, shell, to, slot, arriving);
            }
        }
    }

    private static float slotCentre(int index, int slot) {
        return index * (slot + SHELL_SLOT_GAP) + slot / 2f;
    }

    private void paintShell(Graphics2D g2, SheetLine.MagazineSlot shell, float x, int slot, float alpha) {
        if (alpha <= 0f) {
            return;
        }
        Graphics2D faded = (Graphics2D) g2.create();
        faded.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, alpha)));
        this.renderer.paintShell(faded, shell.shell(), shell.carried(), x, slot / 2f, slot * SLOT_SHELL_SHARE);
        faded.dispose();
    }

    /**
     * The bar with its top-left corner at the origin: the fill in the ability's colour, the currency's picture faint in
     * each unit's cell, a mark between cells and a brighter one where the cost is in.
     */
    private static void paintBar(Graphics2D g2, SheetLine.AbilityRow ability, int barWidth) {
        paintFilled(g2, ability.face(), ability.fill() / ability.capacity(), barWidth);
        IconFace unit = ability.currency();
        for (int i = 0; i < ability.capacity(); i++) {
            Graphics2D cell = (Graphics2D) g2.create();
            cell.translate(i * UNIT_WIDTH + (UNIT_WIDTH - UNIT_GLYPH) / 2.0, (BAR_HEIGHT - UNIT_GLYPH) / 2.0);
            cell.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, UNIT_GLYPH_ALPHA));
            TermIconPainter.paintBareSymbol(cell, unit, UNIT_GLYPH, Hud.FOREGROUND, BAR_BACKGROUND);
            cell.dispose();
        }
        g2.setStroke(new BasicStroke(1f));
        for (int i = 1; i < ability.capacity(); i++) {
            g2.setColor(i == ability.cost() ? Hud.FOREGROUND : UNIT_MARK);
            g2.draw(new Line2D.Float(i * UNIT_WIDTH + 0.5f, 1, i * UNIT_WIDTH + 0.5f, BAR_HEIGHT - 1));
        }
        paintBorder(g2, barWidth);
    }

    /** A bar's ground with its top-left corner at the origin, {@code share} of it filled in {@code face}'s colour. */
    private static void paintFilled(Graphics2D g2, IconFace face, float share, int barWidth) {
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(0, 0, barWidth, BAR_HEIGHT));
        Color tone = TermIconPainter.ink(face.tone());
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), FILL_ALPHA));
        g2.fill(new Rectangle2D.Float(0, 0, barWidth * Math.clamp(share, 0f, 1f), BAR_HEIGHT));
    }

    private static void paintBorder(Graphics2D g2, int barWidth) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Hud.BORDER_IDLE);
        g2.draw(new Rectangle2D.Float(0.5f, 0.5f, barWidth - 1, BAR_HEIGHT - 1));
    }
}
