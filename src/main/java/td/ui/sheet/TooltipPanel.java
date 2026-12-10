package td.ui.sheet;

import td.term.TermText;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.render.InfoSheet;
import td.ui.render.SheetLine;
import td.util.ThreadConfined;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.text.View;

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/** One tooltip: a bordered {@link SheetPane} sized to its sheet, up to {@link #MAX_WIDTH}. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class TooltipPanel extends JPanel {

    static final int MAX_WIDTH = 240;
    /** The least room between a label and the value aligned right of it. */
    static final int VALUE_GAP = 12;
    /** Text measured to fractions of a pixel wraps in a pane cut to exactly its rounded width. */
    private static final int TEXT_SLACK = 2;
    private static final Color BACKGROUND = Hud.RAISED;
    private static final float EXPIRED_ALPHA = 0.45f;

    @Serial
    private static final long serialVersionUID = 1L;

    private final transient GlyphPainter renderer;
    private final SheetPane pane = new SheetPane();
    private InfoSheet sheet = new InfoSheet(List.of());
    private boolean expired;

    /** A tooltip whose glyphs {@code renderer} paints, so its pictures outlive the tooltip. */
    public TooltipPanel(GlyphPainter renderer) {
        super(new BorderLayout());
        this.renderer = renderer;
        this.setBackground(BACKGROUND);
        this.setBorder(BorderFactory.createCompoundBorder(HudControls.outlineBorder(), new EmptyBorder(4, 6, 4, 6)));
        this.pane.setBackground(BACKGROUND);
        this.add(this.pane, BorderLayout.CENTER);
    }

    SheetPane pane() {
        return this.pane;
    }

    /** The sheet it shows now, without the Expired note. */
    public InfoSheet sheet() {
        return this.sheet;
    }

    /** Shows {@code next}; an identical sheet on a live tooltip is left alone. */
    public void show(InfoSheet next) {
        if (next.equals(this.sheet) && !this.expired) {
            return;
        }
        this.sheet = next;
        this.expired = false;
        this.layOut(next);
    }

    /** Keeps what it showed and says it no longer applies. */
    void showExpired() {
        if (this.expired) {
            return;
        }
        this.expired = true;
        List<SheetLine> lines = new ArrayList<>(this.sheet.lines());
        lines.add(new SheetLine.Prose(TermText.of("Expired")));
        this.layOut(new InfoSheet(lines));
    }

    private void layOut(InfoSheet shown) {
        Insets insets = this.getInsets();
        int inner = MAX_WIDTH - insets.left - insets.right;
        // A size pinned by the last layout would be read back below as this sheet's height.
        this.pane.setPreferredSize(null);
        this.pane.setSize(inner, 1);
        this.pane.show(shown, this.renderer, inner);
        View root = this.pane.getUI().getRootView(this.pane);
        int natural = (int) Math.ceil(root.getPreferredSpan(View.X_AXIS));
        boolean aligned = shown.lines().stream().anyMatch(TooltipPanel::alignsAValue);
        int width = Math.min(inner, Math.max(natural + (aligned ? VALUE_GAP : TEXT_SLACK), 1));
        if (width < inner) {
            this.pane.setSize(width, 1);
            this.pane.show(shown, this.renderer, width);
        }
        this.pane.setSize(width, 1);
        Dimension preferred = this.pane.getPreferredSize();
        this.pane.setPreferredSize(new Dimension(width, preferred.height));
        this.setSize(new Dimension(width + insets.left + insets.right, preferred.height + insets.top + insets.bottom));
        this.revalidate();
        this.repaint();
    }

    /** Whether {@code line} puts a value against the right edge, where a width cut to the text would butt it on its label. */
    private static boolean alignsAValue(SheetLine line) {
        return switch (line) {
            case SheetLine.EnemyHeader header -> !header.rank().isEmpty();
            case SheetLine.TowerHeader header -> !header.value().isEmpty();
            case SheetLine.Title title -> !title.value().isEmpty();
            case SheetLine.IconTitle title -> !title.value().isEmpty();
            case SheetLine.Row row -> !row.value().isEmpty();
            case SheetLine.HealthBar bar -> false;
            case SheetLine.StatTitle title -> false;
            case SheetLine.Prose prose -> false;
            case SheetLine.IconRow row -> false;
            case SheetLine.AbilityRow ability -> false;
            case SheetLine.FillRow fill -> false;
            case SheetLine.MagazineRow magazine -> false;
            case SheetLine.Sentence sentence -> false;
            case SheetLine.Divider divider -> false;
            case SheetLine.Gap gap -> false;
        };
    }

    @Override
    public void paint(Graphics g) {
        if (!this.expired) {
            super.paint(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, EXPIRED_ALPHA));
        super.paint(g2);
        g2.dispose();
    }
}
