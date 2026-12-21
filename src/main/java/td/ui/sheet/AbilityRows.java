package td.ui.sheet;

import td.term.TermNumbers;
import td.ui.control.PaintedIcon;
import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.ColorRole;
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
import java.util.function.Consumer;

/**
 * Writes gauges, each one line: its face and name, then in the {@link GaugeColumn} a tower's ability's bar, what it
 * uses up as a bar, a count's places as cells, or a magazine's shells in their slots, or the bar of an enemy's cast.
 */
final class AbilityRows {

    private static final int BAR_HEIGHT = HealthRows.BAR_HEIGHT;
    private static final Color BAR_BACKGROUND = HealthRows.BAR_BACKGROUND;
    /** Over a fill, the part of it that is still to come, and the part about to go. */
    private static final Color COMING = new Color(28, 28, 29, 170);
    private static final Color GOING = new Color(255, 255, 255, 50);
    private static final int UNIT_GLYPH = 11;
    private static final int FILL_ALPHA = 150;
    private static final float UNIT_GLYPH_ALPHA = 0.45f;
    private static final Color UNIT_MARK = new Color(70, 70, 72);
    /** A count's cell: its fill when held, and what the unit that goes next keeps of it at the end of its wait. */
    private static final int HELD_ALPHA = 190;
    private static final int COMING_ALPHA = 90;
    private static final float FADED = 0.35f;
    private static final int GLYPH_MARGIN = 3;
    private static final int GLYPH_LEAST = 6;
    /** A magazine's slots: a gap between, the shell this share of a slot round. */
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

    /** One embedded icon as wide as the pane: the face and name, then a cell per unit the bar holds. */
    void ability(SheetLine.AbilityRow ability) {
        this.writer.hovering(new HoverRun.RowRun(ability.tooltip()));
        GaugeColumn column = GaugeColumn.of(this.writer.width());
        int barWidth = ability.capacity() * column.cell(ability.capacity());
        this.gaugeLine(ability.face(), ability.name(), column, g2 -> paintBar(g2, ability, barWidth));
    }

    /**
     * One embedded icon as wide as the pane: the face and name, then the bar, the column's whole width for the most it
     * can ever hold. What it loses in a second is marked off its end, what it gains in one past it.
     */
    void fill(SheetLine.FillRow fill) {
        this.writer.hovering(new HoverRun.RowRun(fill.tooltip()));
        GaugeColumn column = GaugeColumn.of(this.writer.width());
        int barWidth = column.bar(fill.capacity() / fill.most());
        this.gaugeLine(fill.face(), fill.name(), column, g2 -> {
            float held = fill.held() / fill.capacity();
            float nextSecond = Math.clamp(held + fill.perSecond() / fill.capacity(), 0f, 1f);
            paintFilled(g2, fill.tone(), Math.max(held, nextSecond), barWidth);
            paintShare(g2, held, nextSecond, barWidth);
            paintBorder(g2, barWidth);
            paintText(g2, TermNumbers.whole(fill.held()) + " / " + TermNumbers.whole(fill.capacity()), barWidth);
        });
    }

    /** One embedded icon as wide as the pane: the face and name, then the wind-up's bar, the column's whole width. */
    void cast(SheetLine.CastRow cast) {
        this.writer.hovering(new HoverRun.RowRun(cast.tooltip()));
        GaugeColumn column = GaugeColumn.of(this.writer.width());
        int barWidth = column.width();
        this.gaugeLine(cast.face(), cast.name(), column, g2 -> {
            paintFilled(g2, cast.face(), cast.fill(), barWidth);
            paintBorder(g2, barWidth);
            paintText(g2, cast.says(), barWidth);
        });
    }

    /**
     * One embedded icon as wide as the pane: the face and name, then a cell per place, each it holds filled in its
     * unit's colour with the unit's picture; the unit that goes next dims through its wait, and the next to come fills
     * the first free cell.
     */
    void count(SheetLine.CountRow count) {
        this.writer.hovering(new HoverRun.RowRun(count.tooltip()));
        GaugeColumn column = GaugeColumn.of(this.writer.width());
        int cell = column.cell(count.places());
        this.gaugeLine(count.face(), count.name(), column, g2 -> paintCells(g2, count, cell));
    }

    /**
     * The face and name, then {@code gauge} painted with its top-left at the column's start, a bar's height down; the
     * line's end hovers too.
     */
    private void gaugeLine(IconFace face, String name, GaugeColumn column, Consumer<Graphics2D> gauge) {
        Font nameFont = this.writer.font();
        int width = this.writer.width();
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            FaceLine.paint(g2, face, name, nameFont, Hud.TEXT_PROSE);
            g2.translate(column.left(), (TermIconPainter.ROW - BAR_HEIGHT) / 2.0);
            gauge.accept(g2);
        }));
    }

    /** A count's cells with the top-left at the origin, each {@code cell} wide. */
    private static void paintCells(Graphics2D g2, SheetLine.CountRow count, int cell) {
        int barWidth = cell * count.places();
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(0, 0, barWidth, BAR_HEIGHT));
        int held = count.units().size();
        for (int i = 0; i < held; i++) {
            float strength = i == held - 1 ? 1f - count.fading() * (1f - FADED) : 1f;
            paintCell(g2, count.units().get(i), i * cell, cell, 1f, Math.round(HELD_ALPHA * strength), strength);
        }
        if (held < count.places() && count.coming() > 0f) {
            paintCell(g2, count.face(), held * cell, cell, count.coming(), COMING_ALPHA, 0f);
        }
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(UNIT_MARK);
        for (int i = 1; i < count.places(); i++) {
            g2.draw(new Line2D.Float(i * cell + 0.5f, 1, i * cell + 0.5f, BAR_HEIGHT - 1));
        }
        paintBorder(g2, barWidth);
    }

    /**
     * One cell at {@code x}: {@code share} of it filled in {@code unit}'s colour at {@code alpha}, its picture over the
     * fill at {@code strength}, none at 0 or where the cell is too narrow for it.
     */
    private static void paintCell(Graphics2D g2, IconFace unit, int x, int cell, float share, int alpha,
                                  float strength) {
        Color tone = TermIconPainter.ink(unit.tone());
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), alpha));
        g2.fill(new Rectangle2D.Float(x, 0, cell * share, BAR_HEIGHT));
        int glyph = Math.min(UNIT_GLYPH, cell - GLYPH_MARGIN);
        if (strength <= 0f || glyph < GLYPH_LEAST) {
            return;
        }
        Graphics2D picture = (Graphics2D) g2.create();
        picture.translate(x + (cell - glyph) / 2.0, (BAR_HEIGHT - glyph) / 2.0);
        picture.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1f, strength)));
        TermIconPainter.paintBareSymbol(picture, unit, glyph, Hud.FOREGROUND, BAR_BACKGROUND);
        picture.dispose();
    }

    /** The next second's share of a bar over its fill: lighter where it drains from, darker where it fills to. */
    private static void paintShare(Graphics2D g2, float held, float nextSecond, int barWidth) {
        g2.setColor(nextSecond > held ? COMING : GOING);
        float from = Math.min(held, nextSecond);
        g2.fill(new Rectangle2D.Float(barWidth * from, 0, barWidth * (Math.max(held, nextSecond) - from), BAR_HEIGHT));
    }

    /**
     * One embedded icon as wide as the pane: the face and name, then in the column a slot per shell in the order they are
     * sent, the next firing's in a bright border and a volley's sneaked Normals framed in dashes over no
     * slot, each shell drawn as it is in the bore. Each slot opens its tooltip. Right after a firing the shells move
     * on: what it sent fades out, what the magazine kept slides up and what is new fades in.
     */
    void magazine(SheetLine.MagazineRow magazine) {
        int count = Math.max(1, magazine.slots().size());
        GaugeColumn column = GaugeColumn.of(this.writer.width());
        int room = column.width() - SHELL_SLOT_GAP * (count - 1) - NEXT_MARGIN;
        int slot = Math.max(1, Math.min(TermIconPainter.ROW, room / (count + 1)));
        SlotRowLayout layout = new SlotRowLayout(slot, SHELL_SLOT_GAP, NEXT_MARGIN);
        int top = (TermIconPainter.ROW - slot) / 2;
        Optional<MagazineShift> moving = this.shift.filter(shift -> shift.after().equals(magazine));
        Font nameFont = this.writer.font();
        int width = this.writer.width();
        this.writer.hovering(new HoverRun.SlotRowRun(magazine, layout, column.left(), top));
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            FaceLine.paint(g2, magazine.face(), magazine.name(), nameFont, Hud.TEXT_PROSE);
            g2.translate(column.left(), top);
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
        int cellWidth = barWidth / Math.max(1, ability.capacity());
        int glyph = Math.min(UNIT_GLYPH, cellWidth - GLYPH_MARGIN);
        paintFilled(g2, ability.face(), ability.fill() / ability.capacity(), barWidth);
        IconFace unit = ability.currency();
        for (int i = 0; glyph >= GLYPH_LEAST && i < ability.capacity(); i++) {
            Graphics2D cell = (Graphics2D) g2.create();
            cell.translate(i * cellWidth + (cellWidth - glyph) / 2.0, (BAR_HEIGHT - glyph) / 2.0);
            cell.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, UNIT_GLYPH_ALPHA));
            TermIconPainter.paintBareSymbol(cell, unit, glyph, Hud.FOREGROUND, BAR_BACKGROUND);
            cell.dispose();
        }
        g2.setStroke(new BasicStroke(1f));
        for (int i = 1; i < ability.capacity(); i++) {
            g2.setColor(i == ability.cost() ? Hud.FOREGROUND : UNIT_MARK);
            g2.draw(new Line2D.Float(i * cellWidth + 0.5f, 1, i * cellWidth + 0.5f, BAR_HEIGHT - 1));
        }
        paintBorder(g2, barWidth);
    }

    /** A bar's ground with its top-left corner at the origin, {@code share} of it filled in {@code face}'s colour. */
    private static void paintFilled(Graphics2D g2, IconFace face, float share, int barWidth) {
        paintFilled(g2, face.tone(), share, barWidth);
    }

    private static void paintFilled(Graphics2D g2, ColorRole role, float share, int barWidth) {
        g2.setColor(BAR_BACKGROUND);
        g2.fill(new Rectangle2D.Float(0, 0, barWidth, BAR_HEIGHT));
        Color tone = TermIconPainter.ink(role);
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), FILL_ALPHA));
        g2.fill(new Rectangle2D.Float(0, 0, barWidth * Math.clamp(share, 0f, 1f), BAR_HEIGHT));
    }

    /** {@code text} in the middle of a bar whose top-left corner is the origin. */
    private static void paintText(Graphics2D g2, String text, int barWidth) {
        g2.setFont(HealthRows.BAR_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(Hud.FOREGROUND);
        g2.drawString(text, (barWidth - metrics.stringWidth(text)) / 2f,
                (BAR_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2f);
    }

    private static void paintBorder(Graphics2D g2, int barWidth) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Hud.BORDER_IDLE);
        g2.draw(new Rectangle2D.Float(0.5f, 0.5f, barWidth - 1, BAR_HEIGHT - 1));
    }
}
