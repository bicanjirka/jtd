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

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import java.util.OptionalInt;
import java.util.function.Consumer;

/** The small parts the dev panel's sections and the wave panel are laid out from. */
final class DevParts {

    /** Space between unrelated controls in a row. */
    static final int CONTROL_GAP = 12;
    private static final int LINE_GAP = 6;
    static final Color MUTED = Hud.TEXT_PROSE;

    private DevParts() {
    }

    static JPanel row(Component... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 1));
        row.setOpaque(false);
        for (Component component : components) {
            row.add(component);
        }
        return row;
    }

    /** Controls one after another as {@link #row}, with no margin of its own round them. */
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

    /** Extra room in a row between controls that do unrelated things. */
    static Component gap() {
        JPanel gap = new JPanel();
        gap.setOpaque(false);
        gap.setPreferredSize(new Dimension(CONTROL_GAP, 1));
        return gap;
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

    /**
     * A long text ends in an ellipsis instead of widening the panel, which would push the window
     * past what the board's layout can fit.
     */
    static void widthFollowsPanel(JLabel label) {
        label.setPreferredSize(new Dimension(1, label.getPreferredSize().height));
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
