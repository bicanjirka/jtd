package td.ui.hud;

import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipSpot;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.util.OptionalInt;
import java.util.function.Consumer;

/** The small parts the panels beside and over the board are laid out from. */
final class PanelParts {

    /** The room left free between a panel's edge and what it shows. */
    static final int MARGIN = 10;
    private static final int LINE_GAP = 6;
    private static final int CAPTION_GAP = 2;
    static final Color MUTED = Hud.TEXT_PROSE;

    private PanelParts() {
    }

    /** Controls one after another from the left, each at its own size however wide the row is. */
    static JPanel row(Component... components) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(line(components), BorderLayout.WEST);
        return row;
    }

    /** One under another, each as wide as the widest. */
    static JPanel rows(JComponent... components) {
        JPanel rows = new JPanel(new GridBagLayout());
        rows.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        for (JComponent component : components) {
            rows.add(component, c);
            c.insets = new Insets(LINE_GAP, 0, 0, 0);
        }
        return rows;
    }

    /** Controls one after another, close together. */
    static JPanel line(Component... components) {
        JPanel line = new JPanel();
        line.setLayout(new BoxLayout(line, BoxLayout.X_AXIS));
        line.setOpaque(false);
        for (Component component : components) {
            if (line.getComponentCount() > 0) {
                line.add(Box.createHorizontalStrut(LINE_GAP));
            }
            line.add(component);
        }
        return line;
    }

    static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Hud.LABEL_FONT);
        label.setForeground(Hud.FOREGROUND);
        return label;
    }

    /** A caption over a faint line, {@code beside} at its right. */
    static JComponent captionLine(String text, JComponent beside) {
        JLabel name = new JLabel(text);
        name.setFont(Hud.CAPTION_FONT);
        name.setForeground(Hud.TEXT_DIM);
        // Smoothed text can be wider than it measures.
        name.setBorder(new EmptyBorder(0, 0, 0, CAPTION_GAP));
        JPanel line = new JPanel(new BorderLayout(LINE_GAP, 0));
        line.setOpaque(false);
        line.add(name, BorderLayout.WEST);
        line.add(beside, BorderLayout.CENTER);
        line.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Hud.BORDER_DISABLED),
                new EmptyBorder(0, 0, CAPTION_GAP, 0)));
        return line;
    }

    static HudButton button(String text, Runnable action) {
        HudButton button = new HudButton(text);
        button.addActionListener(_ -> action.run());
        return button;
    }

    static HudToggleButton toggle(String text) {
        HudToggleButton toggle = new HudToggleButton();
        toggle.setText(text);
        return toggle;
    }

    /** A name as wide as the panel lets it be, a longer one ending in an ellipsis. */
    static JLabel name() {
        JLabel name = label(" ");
        name.setPreferredSize(new Dimension(1, name.getPreferredSize().height));
        return name;
    }

    /** {@code component}, all of it, as the spot that opens {@code tooltip}. */
    static TooltipSpot spot(JComponent component, SheetTooltip tooltip) {
        return new TooltipSpot(tooltip, new Rectangle(component.getSize()));
    }

    /** The whole number typed in {@code field}; text that is none says so on {@code status}. */
    static OptionalInt parsed(HudTextField field, Consumer<String> status) {
        try {
            return OptionalInt.of(Integer.parseInt(field.getText().trim()));
        } catch (NumberFormatException e) {
            status.accept("Not a number: " + field.getText());
            return OptionalInt.empty();
        }
    }
}
