package td.ui.hud;

import td.dev.WaveSheet;
import td.dev.WaveSheet.GoBack;
import td.dev.WaveSheet.Kept;
import td.dev.WaveSheet.Mode;
import td.dev.WaveSheet.Row;
import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;

/** What can be done with the round opened, and the button that sends the one that waits. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundActions extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private final HudButton goBack = DevParts.button("Go back to this round", () -> this.onGoBack.accept(this.open));
    private final HudButton undo = DevParts.button("Undo edits", () -> this.onUndo.accept(this.open));
    private final HudButton send = DevParts.button("Send round 00", () -> this.onSend.run());
    /** The round opened, from 1. */
    private int open;
    private String whyNotBack = "";
    private transient IntConsumer onGoBack = _ -> {
    };
    private transient IntConsumer onUndo = _ -> {
    };
    private transient Runnable onSend = () -> {
    };

    RoundActions() {
        super(new BorderLayout());
        this.setOpaque(false);
        this.send.setFace(ControlFace.button().withChip(GameKey.PAUSE.chip()));
        // As wide as its longest text, so it never moves.
        this.send.setPreferredSize(this.send.getPreferredSize());
        this.add(DevParts.line(this.goBack, this.undo), BorderLayout.WEST);
        this.add(this.send, BorderLayout.EAST);
    }

    void onGoBack(IntConsumer listener) {
        this.onGoBack = listener;
    }

    void onUndo(IntConsumer listener) {
        this.onUndo = listener;
    }

    void onSend(Runnable listener) {
        this.onSend = listener;
    }

    void setTooltips(TooltipLayer tooltips) {
        String back = "Puts back the towers and the cash the round was last sent with. The break you leave is kept.";
        tooltips.watchButton(this.goBack, () -> Optional.of(NamedTooltip.of("Go back to this round",
                this.whyNotBack.isEmpty() ? List.of(back) : List.of(back, this.whyNotBack))));
        tooltips.watchButton(this.undo, () -> Optional.of(NamedTooltip.of("Undo edits",
                "Writes the round as it was when the game was started.")));
        tooltips.watchButton(this.send, () -> Optional.of(NamedTooltip.of("Send", "Sends the round that waits, whichever is open here."
                + " What is typed is applied first.")));
    }

    /** @param locked whether nothing can be edited now */
    void show(WaveSheet sheet, boolean locked) {
        Optional<Row> row = sheet.table().open().map(now -> sheet.table().rows().get(now.round() - 1));
        Optional<GoBack> back = row.map(Row::kept).map(Kept::goBack);
        this.open = row.map(Row::round).orElse(0);
        this.whyNotBack = back.map(GoBack::why).orElse("");
        this.goBack.setEnabled(back.filter(GoBack::possible).isPresent());
        this.undo.setEnabled(!locked && row.filter(Row::edited).isPresent());
        this.send.setText(WavePanelText.send(sheet.stage()));
        this.send.setEnabled(sheet.stage().mode() == Mode.BREAK);
    }
}
