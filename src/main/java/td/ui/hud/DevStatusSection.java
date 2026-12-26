package td.ui.hud;

import td.dev.DevControls;
import td.dev.WaveSheet.Note;
import td.ui.control.HudButton;
import td.ui.control.HudControls;
import td.ui.control.HudToggleButton;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import static td.ui.hud.DevShortcuts.alt;
import static td.ui.hud.DevShortcuts.altShift;
import static td.ui.hud.PanelParts.button;
import static td.ui.hud.PanelParts.row;
import static td.ui.hud.PanelParts.rows;
import static td.ui.hud.PanelParts.toggle;

/**
 * The foot of the dev panel, always in view: what every control answers, whether the Sound section shows, and the help.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class DevStatusSection {

    private static final int BOTTOM = 6;

    private final NoteLines told = new NoteLines(true);
    private final HudToggleButton soundToggle = toggle("Sound…");
    private final JPanel component;

    private long shownReport;
    private Consumer<String> onInfoText = _ -> {
    };

    /** @param showSounds called with whether the Sound section should show */
    DevStatusSection(DevShortcuts shortcuts, Consumer<Boolean> showSounds) {
        this.soundToggle.addItemListener(_ -> showSounds.accept(this.soundToggle.isSelected()));
        HudButton help = button("? Help", () -> this.onInfoText.accept(DevHelpText.of(shortcuts)));
        JComponent content = rows(this.told, row(this.soundToggle, help));
        content.setBorder(HudControls.ruleAboveBorder(0));
        this.component = new JPanel(new BorderLayout());
        this.component.setOpaque(false);
        this.component.setBorder(new EmptyBorder(0, PanelParts.MARGIN, BOTTOM, PanelParts.MARGIN));
        this.component.add(content, BorderLayout.CENTER);

        shortcuts.bind("Panel", altShift(KeyEvent.VK_O), "show or hide the Sound section", this.soundToggle);
        shortcuts.bind("Panel", alt(KeyEvent.VK_H), "this help", help);
    }

    JComponent component() {
        return this.component;
    }

    void setTooltips(TooltipLayer tooltips) {
        this.told.setTooltips(tooltips);
    }

    /** Called with the help, for the info pane. */
    void onInfoText(Consumer<String> listener) {
        this.onInfoText = listener;
    }

    /** Has the Sound section show, if it does not yet. */
    void showSounds() {
        this.soundToggle.setSelected(true);
    }

    void showMessage(String message) {
        this.told.show(Note.said(message));
    }

    /** Shows what a queued change turned out to do, once the game loop has run it. */
    void showReport(DevControls.Report report) {
        if (report.serial() == this.shownReport) {
            return;
        }
        this.shownReport = report.serial();
        this.showMessage(report.text());
    }
}
