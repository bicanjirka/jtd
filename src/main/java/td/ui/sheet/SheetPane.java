package td.ui.sheet;

import td.ui.paint.Hud;
import td.ui.paint.TermIconPainter;
import td.ui.render.InfoSheet;
import td.ui.render.SheetIcon;
import td.ui.render.SheetLine;
import td.util.ThreadConfined;

import javax.swing.JTextPane;
import javax.swing.Timer;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.Element;
import javax.swing.text.Position;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Shows an {@link InfoSheet} and finds what its pointer rests on. Mentions, icon rows and rows that open a
 * tooltip are marked in the laid-out document; this pane turns a point into the {@link HoverTarget} there and
 * brightens it.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class SheetPane extends JTextPane {

    private static final Color HIGHLIGHT = new Color(255, 255, 255, 36);
    private static final int HIGHLIGHT_ARC = 6;
    /** How often a magazine's row is painted again while its shells move. */
    private static final int MOTION_FRAME_MS = 16;

    @Serial
    private static final long serialVersionUID = 1L;

    private final Timer motion = new Timer(MOTION_FRAME_MS, _ -> this.moveMagazine());

    private Optional<Point> lastPoint = Optional.empty();
    private Optional<HoverTarget> highlighted = Optional.empty();
    private Optional<SheetLine.MagazineRow> lastMagazine = Optional.empty();
    private Optional<MagazineShift> shift = Optional.empty();
    /** The sheet last shown, while the pane still shows its document. */
    private Optional<InfoSheetDocument.WrittenSheet> written = Optional.empty();

    public SheetPane() {
        this.setEditable(false);
        this.setBackground(Hud.BACKGROUND);
        this.setForeground(Hud.FOREGROUND);
        this.setFont(Hud.BODY_FONT);
        this.setBorder(null);
        this.setFocusable(false);
        // Nothing types here, and a caret that followed a sheet written over in place would scroll the pane to it.
        ((DefaultCaret) this.getCaret()).setUpdatePolicy(DefaultCaret.NEVER_UPDATE);
    }

    /**
     * Lays {@code sheet} out for {@code width}, over the sheet shown where only some of its lines changed; a pointer at
     * rest keeps its highlight on the new sheet.
     */
    public void show(InfoSheet sheet, GlyphPainter renderer, int width) {
        this.followMagazine(sheet);
        InfoSheetDocument.Pen pen = new InfoSheetDocument.Pen(renderer, width, this.getFontMetrics(this.getFont()));
        Optional<InfoSheetDocument.WrittenSheet> shown = this.written
                .filter(before -> before.document() == this.getStyledDocument());
        // Forgotten while it is written over, so a write that fails halfway is never written over again.
        this.written = Optional.empty();
        InfoSheetDocument.WrittenSheet next = shown.map(before -> InfoSheetDocument.over(before, sheet, pen, this.shift))
                .orElseGet(() -> InfoSheetDocument.of(sheet, pen, this.shift));
        this.written = Optional.of(next);
        if (next.document() != this.getStyledDocument()) {
            this.setStyledDocument(next.document());
        }
        this.setCaretPosition(0);
        this.highlight(this.lastPoint.flatMap(this::hoverAt));
    }

    /**
     * Starts the move of {@code sheet}'s magazine row when it is the last one shown a firing on; keeps a move under way
     * while the row stays the same; drops it for any other row.
     */
    private void followMagazine(InfoSheet sheet) {
        long now = System.nanoTime();
        Optional<SheetLine.MagazineRow> row = sheet.lines().stream()
                .filter(SheetLine.MagazineRow.class::isInstance).map(SheetLine.MagazineRow.class::cast).findFirst();
        Optional<MagazineShift> started = this.lastMagazine
                .flatMap(before -> row.flatMap(after -> MagazineShift.between(before, after, now)));
        this.shift = started.or(() -> this.shift.filter(shift -> row.equals(Optional.of(shift.after()))
                && shift.running(now)));
        this.lastMagazine = row;
        if (this.shift.isEmpty()) {
            this.motion.stop();
        } else {
            this.motion.start();
        }
    }

    private void moveMagazine() {
        if (this.shift.filter(shift -> shift.running(System.nanoTime())).isEmpty()) {
            this.shift = Optional.empty();
            this.motion.stop();
        }
        this.repaint();
    }

    /** Forgets where the pointer was, as it has left the pane. */
    void clearPointer() {
        this.lastPoint = Optional.empty();
        this.highlight(Optional.empty());
    }

    /** What {@code point} rests on; remembers it for the next {@link #show}. */
    Optional<HoverTarget> hoverAt(Point point) {
        this.lastPoint = Optional.of(point);
        int position = this.viewToModel2D(point);
        if (position < 0) {
            return Optional.empty();
        }
        Element element = this.getStyledDocument().getCharacterElement(position);
        Object run = element.getAttributes().getAttribute(HoverKey.INSTANCE);
        if (run == null && position > 0) {
            // Past the middle of one wide icon the position is the one after it, the line's end.
            Element before = this.getStyledDocument().getCharacterElement(position - 1);
            Object prior = before.getAttributes().getAttribute(HoverKey.INSTANCE);
            if (switch (prior) {
                case HoverRun.IconRowRun row -> true;
                case HoverRun.TermGroupRun group -> true;
                case HoverRun.KeyFiguresRun figures -> true;
                case HoverRun.SlotRowRun row -> true;
                case null, default -> false;
            }) {
                element = before;
                run = prior;
            }
        }
        try {
            return switch (run) {
                case HoverRun.MentionRun mention -> this.mentionAt(point, element, mention);
                case HoverRun.IconRowRun row -> this.iconAt(point, element, row);
                case HoverRun.TermGroupRun group -> this.termAt(point, element, group);
                case HoverRun.KeyFiguresRun figures -> this.figureAt(point, element, figures);
                case HoverRun.SlotRowRun row -> this.slotAt(point, element, row);
                case HoverRun.RowRun row -> Optional.of(this.rowTarget(element, row));
                case null, default -> Optional.empty();
            };
        } catch (BadLocationException e) {
            return Optional.empty();
        }
    }

    /** Brightens {@code target}, or nothing. */
    void highlight(Optional<HoverTarget> target) {
        if (!target.equals(this.highlighted)) {
            this.highlighted = target;
            this.repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        this.highlighted.ifPresent(target -> {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(HIGHLIGHT);
            target.areas().forEach(area -> g2.fillRoundRect(area.x, area.y, area.width, area.height, HIGHLIGHT_ARC,
                    HIGHLIGHT_ARC));
            g2.dispose();
        });
    }

    private Optional<HoverTarget> mentionAt(Point point, Element element, HoverRun.MentionRun run)
            throws BadLocationException {
        Element paragraph = element.getParentElement();
        int start = Integer.MAX_VALUE;
        int end = Integer.MIN_VALUE;
        for (int i = 0; i < paragraph.getElementCount(); i++) {
            Element sibling = paragraph.getElement(i);
            if (sibling.getAttributes().getAttribute(HoverKey.INSTANCE) == run) {
                start = Math.min(start, sibling.getStartOffset());
                end = Math.max(end, sibling.getEndOffset());
            }
        }
        if (start >= end) {
            return Optional.empty();
        }
        List<Rectangle> lines = this.lineBoxes(start, end);
        return lines.stream().filter(line -> line.contains(point)).findFirst()
                .map(line -> new HoverTarget.Mention(run.mention(), line, lines));
    }

    /**
     * One box per line the text from {@code start} to {@code end} covers, each only as wide as that text: a wrapped
     * mention's two halves, not the block both lines span.
     */
    private List<Rectangle> lineBoxes(int start, int end) throws BadLocationException {
        List<Rectangle2D> boxes = new ArrayList<>();
        for (int at = start; at < end; at++) {
            Rectangle2D left = this.getUI().modelToView2D(this, at, Position.Bias.Forward);
            // Backward bias keeps the edge after the last character of a line on that line, not the next one's start.
            Rectangle2D right = this.getUI().modelToView2D(this, at + 1, Position.Bias.Backward);
            Rectangle2D character = new Rectangle2D.Double(left.getX(), left.getY(),
                    Math.max(1, right.getX() - left.getX()), left.getHeight());
            Rectangle2D last = boxes.isEmpty() ? null : boxes.getLast();
            if (last != null && last.getY() < character.getMaxY() && character.getY() < last.getMaxY()) {
                boxes.set(boxes.size() - 1, last.createUnion(character));
            } else {
                boxes.add(character);
            }
        }
        return boxes.stream().map(Rectangle2D::getBounds).toList();
    }

    private Optional<HoverTarget> iconAt(Point point, Element element, HoverRun.IconRowRun run)
            throws BadLocationException {
        Rectangle box = this.modelToView2D(element.getStartOffset()).getBounds();
        return run.layout().iconAt(point.x - box.x, point.y - box.y).stream()
                .mapToObj(index -> iconTarget(run, box, index)).findFirst();
    }

    /** Icon {@code index} of {@code run}, laid out in {@code box}. */
    private static HoverTarget iconTarget(HoverRun.IconRowRun run, Rectangle box, int index) {
        Point cell = run.layout().cell(index);
        return new HoverTarget.Icon(run.row().icons().get(index),
                new Rectangle(box.x + cell.x, box.y + cell.y, TermIconPainter.ROW, TermIconPainter.ROW));
    }

    private Optional<HoverTarget> termAt(Point point, Element element, HoverRun.TermGroupRun run)
            throws BadLocationException {
        Rectangle box = this.modelToView2D(element.getStartOffset()).getBounds();
        return run.layout().termAt(point.x - box.x, point.y - box.y).stream()
                .mapToObj(index -> this.cellTarget(run.group().terms().get(index).icon(), box, run.layout().cell(index)))
                .findFirst();
    }

    private Optional<HoverTarget> figureAt(Point point, Element element, HoverRun.KeyFiguresRun run)
            throws BadLocationException {
        Rectangle box = this.modelToView2D(element.getStartOffset()).getBounds();
        return run.layout().figureAt(point.x - box.x, point.y - box.y).stream()
                .mapToObj(index -> this.cellTarget(run.figures().figures().get(index).icon(), box, run.layout().cell(index)))
                .findFirst();
    }

    /** {@code icon} in {@code cell} of what is laid out in {@code box}. */
    private HoverTarget cellTarget(SheetIcon icon, Rectangle box, Rectangle cell) {
        cell.translate(box.x, box.y);
        return new HoverTarget.Cell(icon, new Rectangle(0, cell.y, this.getWidth(), cell.height), cell);
    }

    private Optional<HoverTarget> slotAt(Point point, Element element, HoverRun.SlotRowRun run)
            throws BadLocationException {
        Rectangle box = this.modelToView2D(element.getStartOffset()).getBounds();
        List<SheetLine.MagazineSlot> slots = run.row().slots();
        if (point.x - box.x < run.left()) {
            Rectangle label = new Rectangle(box.x, box.y, run.left(), TermIconPainter.ROW);
            return Optional.of(new HoverTarget.Row(run.row().label(), label));
        }
        int x = point.x - box.x - run.left();
        int y = point.y - box.y - run.top();
        if (run.layout().onNext(x, y, slots.size())) {
            int slot = run.layout().slot();
            Rectangle bounds = new Rectangle(box.x + run.left() + run.layout().nextLeft(slots.size()),
                    box.y + run.top(), slot, slot);
            return run.row().next().tooltip().map(tooltip -> new HoverTarget.Row(tooltip, bounds));
        }
        return run.layout().slotAt(x, y, slots.size()).stream()
                .mapToObj(index -> slotTarget(run, box, index)).flatMap(Optional::stream).findFirst();
    }

    /** Slot {@code index} of {@code run}, laid out in {@code box}, if it has a tooltip. */
    private static Optional<HoverTarget> slotTarget(HoverRun.SlotRowRun run, Rectangle box, int index) {
        int slot = run.layout().slot();
        Rectangle bounds = new Rectangle(box.x + run.left() + run.layout().left(index), box.y + run.top(), slot, slot);
        return run.row().slots().get(index).tooltip().map(tooltip -> new HoverTarget.Row(tooltip, bounds));
    }

    /**
     * The row's own cell: from its first character to its last, and on to the pane's edge when nothing follows it on
     * the line, so a row in a column of stat rows lights up only its column.
     */
    private HoverTarget rowTarget(Element element, HoverRun.RowRun run) {
        Element paragraph = element.getParentElement();
        int start = element.getStartOffset();
        int end = element.getEndOffset();
        for (int i = 0; i < paragraph.getElementCount(); i++) {
            Element sibling = paragraph.getElement(i);
            if (sibling.getAttributes().getAttribute(HoverKey.INSTANCE) == run) {
                start = Math.min(start, sibling.getStartOffset());
                end = Math.max(end, sibling.getEndOffset());
            }
        }
        try {
            Rectangle2D first = this.modelToView2D(start);
            // The place after the paragraph's last character is already on the next line.
            Rectangle2D last = this.modelToView2D(Math.min(end, paragraph.getEndOffset() - 1));
            Rectangle bounds = first.createUnion(last).getBounds();
            if (end >= paragraph.getEndOffset() - 1) {
                bounds.width = Math.max(bounds.width, this.getWidth() - bounds.x);
            }
            return new HoverTarget.Row(run.tooltip(), bounds);
        } catch (BadLocationException e) {
            throw new IllegalStateException("A run of the sheet lies outside its document", e);
        }
    }
}
