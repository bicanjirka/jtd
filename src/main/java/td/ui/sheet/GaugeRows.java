package td.ui.sheet;

import td.term.TermNumbers;
import td.ui.control.PaintedIcon;
import td.ui.paint.Easing;
import td.ui.paint.Hud;
import td.ui.paint.MarkerLooks;
import td.ui.paint.RoleColors;
import td.ui.paint.TermIconPainter;
import td.ui.render.GaugeReadout;
import td.ui.render.GaugeReadout.Cells;
import td.ui.render.GaugeReadout.Health;
import td.ui.render.GaugeReadout.Meter;
import td.ui.render.GaugeReadout.Shells;
import td.ui.render.IconFace;
import td.ui.render.MarkerLook;
import td.ui.render.Palette;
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
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * Writes gauges, each one line in one embedded icon as wide as the pane: its face, its name on one line or two, and from
 * one place on every sheet to the line's end its readout.
 */
final class GaugeRows {

    /** Where every readout starts: past the face and the widest word of a name. */
    static final int LEFT = 106;
    private static final int NAME_X = TermIconPainter.ROW + 6;
    private static final int NAME_ROOM = LEFT - NAME_X - 6;
    private static final Font NAME_FONT = Hud.font(Font.PLAIN, Hud.CAPTION);
    private static final int BAR_HEIGHT = 16;
    private static final int BAR_TOP = (TermIconPainter.ROW - BAR_HEIGHT) / 2;
    private static final Color GROUND = new Color(28, 28, 29);
    private static final Color UNIT_MARK = new Color(70, 70, 72);
    private static final int FILL_ALPHA = 150;
    /** Over a fill, the part of it still to come, and the part about to go. */
    private static final Color COMING = new Color(28, 28, 29, 170);
    private static final Color GOING = new Color(255, 255, 255, 50);
    /** The shields along the foot of a health bar: any, physical only, magic only. */
    private static final int SHIELD_HEIGHT = 4;
    private static final Color SHIELD_ANY = MarkerLooks.color(MarkerLook.SHIELD);
    private static final Color SHIELD_PHYSICAL = RoleColors.colorFor(Palette.DAMAGE_PHYSICAL);
    private static final Color SHIELD_MAGIC = RoleColors.colorFor(Palette.DAMAGE_MAGIC);
    private static final int GONE_ALPHA = 60;
    /** A held cell's fill, the filling one's, and what the unit that goes next keeps of both at the end of its wait. */
    private static final int HELD_ALPHA = 150;
    private static final int COMING_ALPHA = 80;
    private static final float FADED = 0.35f;
    private static final int UNIT_GLYPH = 11;
    private static final int GLYPH_X = 4;
    private static final float UNIT_GLYPH_ALPHA = 0.45f;
    /** Under the words at a bar's end, so they read over any fill. */
    private static final Color PLATE = new Color(18, 18, 19, 190);
    private static final int PLATE_PAD = 4;
    private static final int SHELL_SLOT = 20;
    private static final int SHELL_SLOT_GAP = 4;
    private static final int NEXT_MARGIN = 6;
    private static final float NEXT_PIE_SHARE = 0.7f;
    /** The rim a payload takes of the next shell's pie. */
    private static final float NEXT_RIM_SHARE = 0.28f;
    private static final float SLOT_SHELL_SHARE = 0.3f;
    /** Of a magazine's move after a firing, the sent shells fade out over this first share, the new fade in over the last. */
    private static final double SENT_FADE_SHARE = 0.5;
    private static final double NEW_FADE_SHARE = 0.5;
    /** A volley's sneaked Normal: framed in dashes over no slot, since the magazine doesn't hold it. */
    private static final BasicStroke SNEAKED_SLOT = new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
            new float[]{2f, 2f}, 0f);

    private final SheetDocumentWriter writer;
    private final GlyphPainter renderer;
    private final Optional<MagazineShift> shift;

    /** @param shift the move a magazine's row is making after a firing, if it is making one */
    GaugeRows(SheetDocumentWriter writer, GlyphPainter renderer, Optional<MagazineShift> shift) {
        this.writer = writer;
        this.renderer = renderer;
        this.shift = shift;
    }

    void gauge(SheetLine.Gauge gauge) {
        int width = Math.max(1, this.writer.width() - LEFT);
        switch (gauge.readout()) {
            case Meter meter -> this.bar(gauge, g2 -> paintMeter(g2, meter,
                    meter.tone().map(TermIconPainter::ink).orElseGet(this.renderer::voice), width));
            case Health health -> this.bar(gauge, g2 -> paintHealth(g2, health, TermIconPainter.ink(gauge.face().tone()), width));
            case Cells cells -> this.bar(gauge, g2 -> paintCells(g2, cells, TermIconPainter.ink(gauge.face().tone()), width));
            case Shells shells -> this.magazine(gauge, shells, width);
        }
    }

    /** The whole line hovers, to its end. */
    private void bar(SheetLine.Gauge gauge, Consumer<Graphics2D> readout) {
        this.writer.hovering(new HoverRun.RowRun(gauge.tooltip()));
        this.line(gauge, BAR_TOP, readout);
    }

    /** The face and name, then {@code readout} painted with its top left {@link #LEFT} in and {@code top} down. */
    private void line(SheetLine.Gauge gauge, int top, Consumer<Graphics2D> readout) {
        int width = this.writer.width();
        this.writer.icon(new PaintedIcon(width, TermIconPainter.ROW, g2 -> {
            g2.translate(-width / 2.0, -TermIconPainter.ROW / 2.0);
            Graphics2D face = (Graphics2D) g2.create();
            TermIconPainter.paint(face, gauge.face(), TermIconPainter.ROW);
            face.dispose();
            paintName(g2, gauge.name());
            g2.translate(LEFT, top);
            readout.accept(g2);
        }));
    }

    private static void paintName(Graphics2D g2, String name) {
        g2.setFont(NAME_FONT);
        g2.setColor(Hud.TEXT_PROSE);
        FontMetrics metrics = g2.getFontMetrics();
        List<String> lines = TwoLineName.of(name, NAME_ROOM, metrics::stringWidth);
        int pitch = TermIconPainter.ROW / 2;
        float first = (TermIconPainter.ROW - pitch * (lines.size() - 1) + metrics.getAscent() - metrics.getDescent()) / 2f;
        for (int i = 0; i < lines.size(); i++) {
            g2.drawString(lines.get(i), NAME_X, first + i * pitch);
        }
    }

    /** A bar with its top left at the origin: its fill, the next second's share of it, its units and its words. */
    private static void paintMeter(Graphics2D g2, Meter meter, Color ink, int width) {
        paintGround(g2, width);
        paintFill(g2, ink, 0f, width * Math.clamp(Math.max(meter.fill(), meter.next()), 0f, 1f), FILL_ALPHA);
        float from = Math.min(meter.fill(), meter.next());
        g2.setColor(meter.next() > meter.fill() ? COMING : GOING);
        g2.fill(new Rectangle2D.Float(width * from, 0, width * (Math.max(meter.fill(), meter.next()) - from), BAR_HEIGHT));
        meter.units().ifPresent(units -> {
            float cell = (float) width / units.count();
            for (int i = 0; i < units.count(); i++) {
                paintGlyph(g2, units.face(), i * cell, UNIT_GLYPH_ALPHA);
                paintMark(g2, i * cell, i == units.cost() ? Hud.FOREGROUND : UNIT_MARK);
            }
        });
        paintBorder(g2, width, meter.units().filter(GaugeReadout.Units::ready).isPresent());
        paintWords(g2, meter.says(), width);
    }

    /** Health and, against the same scale unless they hold more than all of it, its shields; dimmed once the enemy is gone. */
    private static void paintHealth(Graphics2D g2, Health bar, Color ink, int width) {
        paintGround(g2, width);
        boolean gone = bar.fate().isPresent();
        paintFill(g2, ink, 0f, width * Math.clamp((float) bar.health() / Math.max(1, bar.most()), 0f, 1f),
                gone ? GONE_ALPHA : FILL_ALPHA);
        GaugeReadout.Shields shields = bar.shields();
        String says = TermNumbers.whole(bar.health()) + " / " + TermNumbers.whole(bar.most());
        if (!gone && shields.total() > 0f) {
            float scale = width / Math.max(bar.most(), shields.total());
            float physical = shields.any() * scale;
            float magic = physical + shields.physicalOnly() * scale;
            paintShield(g2, SHIELD_ANY, 0f, physical);
            paintShield(g2, SHIELD_PHYSICAL, physical, magic);
            paintShield(g2, SHIELD_MAGIC, magic, shields.total() * scale);
            says += "  +" + TermNumbers.whole(Math.round(shields.total()));
        }
        paintBorder(g2, width, false);
        paintWords(g2, bar.fate().orElse(says), width);
    }

    private static void paintShield(Graphics2D g2, Color ink, float from, float to) {
        g2.setColor(ink);
        g2.fill(new Rectangle2D.Float(from, BAR_HEIGHT - SHIELD_HEIGHT, to - from, SHIELD_HEIGHT));
    }

    /**
     * Cells with their top left at the origin, each held one filled in its unit's colour with the unit's picture; the unit
     * that goes next dims through its wait, and the next to come fills the first free cell in {@code own}.
     */
    private static void paintCells(Graphics2D g2, Cells cells, Color own, int width) {
        paintGround(g2, width);
        float cell = (float) width / Math.max(1, cells.places());
        int held = cells.units().size();
        for (int i = 0; i < held; i++) {
            float strength = i == held - 1 ? 1f - cells.fading() * (1f - FADED) : 1f;
            paintFill(g2, TermIconPainter.ink(cells.units().get(i).tone()), i * cell, cell, Math.round(HELD_ALPHA * strength));
            paintGlyph(g2, cells.units().get(i), i * cell, strength);
        }
        if (held < cells.places()) {
            paintFill(g2, own, held * cell, cell * cells.coming(), COMING_ALPHA);
        }
        for (int i = 1; i < cells.places(); i++) {
            paintMark(g2, i * cell, UNIT_MARK);
        }
        paintBorder(g2, width, false);
        paintWords(g2, held + " / " + cells.places(), width);
    }

    private static void paintGround(Graphics2D g2, int width) {
        g2.setColor(GROUND);
        g2.fill(new Rectangle2D.Float(0, 0, width, BAR_HEIGHT));
    }

    private static void paintFill(Graphics2D g2, Color tone, float x, float width, int alpha) {
        g2.setColor(new Color(tone.getRed(), tone.getGreen(), tone.getBlue(), alpha));
        g2.fill(new Rectangle2D.Float(x, 0, width, BAR_HEIGHT));
    }

    /** {@code unit}'s picture at the start of the cell at {@code x}, where the words at the bar's end leave it seen. */
    private static void paintGlyph(Graphics2D g2, IconFace unit, float x, float alpha) {
        Graphics2D picture = (Graphics2D) g2.create();
        picture.translate(x + GLYPH_X, (BAR_HEIGHT - UNIT_GLYPH) / 2.0);
        picture.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.clamp(alpha, 0f, 1f)));
        TermIconPainter.paintBareSymbol(picture, unit, UNIT_GLYPH, Hud.FOREGROUND, GROUND);
        picture.dispose();
    }

    private static void paintMark(Graphics2D g2, float x, Color color) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(color);
        float at = Math.round(x) + 0.5f;
        g2.draw(new Line2D.Float(at, 1, at, BAR_HEIGHT - 1));
    }

    private static void paintBorder(Graphics2D g2, int width, boolean lit) {
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(lit ? Hud.FOREGROUND : Hud.BORDER_IDLE);
        g2.draw(new Rectangle2D.Float(0.5f, 0.5f, width - 1, BAR_HEIGHT - 1));
    }

    /** {@code words} at the end of a bar whose top left is the origin. */
    private static void paintWords(Graphics2D g2, String words, int width) {
        g2.setFont(NAME_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        float left = width - 2 * PLATE_PAD - metrics.stringWidth(words);
        g2.setColor(PLATE);
        g2.fill(new RoundRectangle2D.Float(left - PLATE_PAD + 2, 2, width - left, BAR_HEIGHT - 4, 4, 4));
        g2.setColor(Hud.FOREGROUND);
        g2.drawString(words, left + 1, (BAR_HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2f);
    }

    /**
     * A slot per shell in the order they are sent, the next firing's in a bright border and a volley's sneaked Normals
     * framed in dashes over no slot, each shell drawn as it is in the bore. Each slot opens its tooltip. Right after a
     * firing the shells move on: what it sent fades out, what the magazine kept slides up and what is new fades in.
     */
    private void magazine(SheetLine.Gauge gauge, Shells magazine, int width) {
        int count = Math.max(1, magazine.slots().size());
        int room = width - SHELL_SLOT_GAP * (count - 1) - NEXT_MARGIN;
        int slot = Math.clamp(room / (count + 1), 1, SHELL_SLOT);
        SlotRowLayout layout = new SlotRowLayout(slot, SHELL_SLOT_GAP, NEXT_MARGIN);
        int top = (TermIconPainter.ROW - slot) / 2;
        Optional<MagazineShift> moving = this.shift.filter(shift -> shift.after().equals(magazine));
        this.writer.hovering(new HoverRun.SlotRowRun(gauge.tooltip(), magazine, layout, top));
        this.line(gauge, top, g2 -> {
            for (int i = 0; i < magazine.slots().size(); i++) {
                paintSlot(g2, magazine.slots().get(i), layout.left(i), slot, i < magazine.loading());
            }
            paintNext(g2, magazine.next(), layout.nextLeft(magazine.slots().size()) + slot / 2f, slot / 2f,
                    slot * NEXT_PIE_SHARE / 2f);
            double progress = moving.map(shift -> shift.progress(System.nanoTime())).orElse(1.0);
            moving.filter(_ -> progress < 1.0).ifPresentOrElse(shift -> this.paintMoving(g2, shift, slot, progress),
                    () -> this.paintShells(g2, magazine, slot));
        });
        this.writer.hoverEnds();
    }

    private static void paintSlot(Graphics2D g2, SheetLine.MagazineSlot shell, int x, int slot, boolean loading) {
        if (shell.fromMagazine()) {
            g2.setColor(GROUND);
            g2.fill(new Rectangle2D.Float(x, 0, slot, slot));
        }
        Stroke solid = g2.getStroke();
        g2.setStroke(shell.fromMagazine() ? solid : SNEAKED_SLOT);
        g2.setColor(loading ? Hud.FOREGROUND : Hud.BORDER_IDLE);
        g2.draw(new Rectangle2D.Float(x + 0.5f, 0.5f, slot - 1, slot - 1));
        g2.setStroke(solid);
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

    private void paintShells(Graphics2D g2, Shells magazine, int slot) {
        for (int i = 0; i < magazine.slots().size(); i++) {
            this.paintShell(g2, magazine.slots().get(i), slotCentre(i, slot), slot, 1f);
        }
    }

    /** {@code shift}'s shells {@code progress} of the way through their move. */
    private void paintMoving(Graphics2D g2, MagazineShift shift, int slot, double progress) {
        Shells before = shift.before();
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
}
