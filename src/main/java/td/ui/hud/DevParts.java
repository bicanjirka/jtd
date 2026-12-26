package td.ui.hud;

import td.ui.control.HudButton;
import td.ui.control.HudTextField;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipSpot;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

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

/** The small parts the dev panel's sections and the wave panel are laid out from. */
final class DevParts {

    /** The room left free at either side of a panel of the column. */
    static final int MARGIN = 10;
    private static final int LINE_GAP = 6;
    static final Color MUTED = Hud.TEXT_PROSE;

    private DevParts() {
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
