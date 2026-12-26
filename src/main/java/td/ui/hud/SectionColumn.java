package td.ui.hud;

import td.ui.control.HudScroll;
import td.ui.paint.Hud;
import td.util.ThreadConfined;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;

/** Sections one under another, each a caption over a faint line and its controls; it scrolls where it has too little height. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class SectionColumn {

    private static final int TOP = 6;
    private static final int SECTION_GAP = 10;
    private static final int CONTENT_GAP = 6;
    private static final int CAPTION_GAP = 2;

    private final JPanel column = new JPanel();
    private final JComponent component;

    /** @param width of the sections, the same whether or not the bar shows, which stands in the margin at their right */
    SectionColumn(int width) {
        this.column.setLayout(new BoxLayout(this.column, BoxLayout.Y_AXIS));
        this.column.setOpaque(false);
        this.column.add(Box.createRigidArea(new Dimension(width, 0)));
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Hud.BACKGROUND);
        content.setBorder(new EmptyBorder(TOP, DevParts.MARGIN, 0, 0));
        content.add(this.column, BorderLayout.WEST);
        this.component = HudScroll.around(content);
    }

    JComponent component() {
        return this.component;
    }

    /** Adds a section at the end and returns it whole, to be shown or hidden. */
    JComponent add(String caption, JComponent content) {
        return this.add(caption, new JLabel(), content);
    }

    /** As {@link #add(String, JComponent)}, with {@code beside} on the caption's line. */
    JComponent add(String caption, JComponent beside, JComponent content) {
        JPanel section = new JPanel(new BorderLayout(0, CONTENT_GAP));
        section.setOpaque(false);
        section.setBorder(new EmptyBorder(0, 0, SECTION_GAP, 0));
        section.add(captionLine(caption, beside), BorderLayout.NORTH);
        section.add(content, BorderLayout.CENTER);
        this.column.add(section);
        return section;
    }

    private static JComponent captionLine(String text, JComponent beside) {
        JLabel name = new JLabel(text);
        name.setFont(Hud.CAPTION_FONT);
        name.setForeground(Hud.TEXT_DIM);
        // Smoothed text can be wider than it measures.
        name.setBorder(new EmptyBorder(0, 0, 0, CAPTION_GAP));
        JPanel line = new JPanel(new BorderLayout(CONTENT_GAP, 0));
        line.setOpaque(false);
        line.add(name, BorderLayout.WEST);
        line.add(beside, BorderLayout.CENTER);
        line.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Hud.BORDER_DISABLED),
                new EmptyBorder(0, 0, CAPTION_GAP, 0)));
        return line;
    }

    /** Folds {@code section} away, or unfolds it and scrolls it into sight. */
    void show(JComponent section, boolean shown) {
        section.setVisible(shown);
        this.component.validate();
        section.scrollRectToVisible(new Rectangle(section.getSize()));
    }
}
