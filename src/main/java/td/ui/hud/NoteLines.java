package td.ui.hud;

import td.dev.WaveSheet.Note;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** What is told in two lines at most, so its place never grows; its hover says all of it. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class NoteLines extends JComponent {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final int LINES = 2;
    private static final int LINE_HEIGHT = 15;
    static final int HEIGHT = LINES * LINE_HEIGHT + 2;

    /** Whether one line alone stands on the lower one's place. */
    private final boolean low;
    private transient Note note = Note.none();

    NoteLines(boolean low) {
        this.low = low;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(0, HEIGHT);
    }

    void show(Note told) {
        if (!told.equals(this.note)) {
            this.note = told;
            repaint();
        }
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchSpots(this, _ -> this.tooltip().map(tooltip -> PanelParts.spot(this, tooltip)));
    }

    /** All there is to say, where the lines don't hold it. */
    private Optional<SheetTooltip> tooltip() {
        boolean cut = !this.note.whole().equals(this.note.text()) || this.lines(getFontMetrics(Hud.BODY_FONT)).cut();
        return Optional.of(NamedTooltip.of(this.note.problem() ? "Problem" : "Done", this.note.whole().lines().toList())).filter(_ -> cut);
    }

    private record Lines(List<String> texts, boolean cut) {
    }

    /** Broken between words; what is past the last line is cut off with an ellipsis. */
    private Lines lines(FontMetrics metrics) {
        List<String> lines = new ArrayList<>();
        String rest = this.note.text();
        while (!rest.isEmpty() && lines.size() < LINES - 1 && metrics.stringWidth(rest) > getWidth()) {
            int end = rest.length();
            while (end > 0 && metrics.stringWidth(rest.substring(0, end)) > getWidth()) {
                end = rest.lastIndexOf(' ', end - 1);
            }
            if (end <= 0) {
                break;
            }
            lines.add(rest.substring(0, end));
            rest = rest.substring(end + 1);
        }
        String last = HudControls.fitted(rest, getWidth(), metrics);
        lines.add(last);
        return new Lines(lines, !last.equals(rest));
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (this.note.text().isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(Hud.BODY_FONT);
        g2.setColor(this.note.problem() ? Hud.SHORT : Hud.TEXT_DIM);
        FontMetrics metrics = g2.getFontMetrics();
        List<String> lines = this.lines(metrics).texts();
        int baseline = metrics.getAscent() + (this.low ? LINES - lines.size() : 0) * LINE_HEIGHT;
        for (String line : lines) {
            g2.drawString(line, 0, baseline);
            baseline += LINE_HEIGHT;
        }
        g2.dispose();
    }
}
