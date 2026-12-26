package td.ui.hud;

import td.dev.WaveSheet;
import td.dev.WaveSheet.GoBack;
import td.dev.WaveSheet.Kept;
import td.dev.WaveSheet.Mode;
import td.dev.WaveSheet.Row;
import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudButton;
import td.ui.render.SheetTooltip;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;

import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.io.Serial;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.stream.Stream;

/**
 * What can be done with the round opened, and the button that sends the one that waits or, once it is out, starts it again.
 * All of it always has its place: what a round does not offer is disabled and says why.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundActions extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final String BACK = "Go back";
    private static final String JUMP = "Jump here";
    private static final String UNDO = "Undo";
    private static final ControlFace SENDS = ControlFace.button().withChip(GameKey.PAUSE.chip());
    private static final ControlFace AGAIN = ControlFace.button().withChip(GameKey.RESTART.chip());

    private final HudButton back = PanelParts.button(BACK, () -> this.onGoBack.accept(this.open));
    private final HudButton jump = PanelParts.button(JUMP, () -> this.onJump.accept(this.open));
    private final HudButton undo = PanelParts.button(UNDO, () -> this.onUndo.accept(this.open));
    private final HudButton send = PanelParts.button("", this::send);
    private final JPanel ofTheRound = PanelParts.line(this.back, this.jump, this.undo);
    /** The round opened, from 1. */
    private int open;
    /** Whether the round that would be sent is out or over already. */
    private boolean isSent;
    /** What is to be known of going back to it, or why that can't be. */
    private String ofBack = "";
    private String whyNoJump = "";
    private String whyNoUndo = "";
    private transient IntConsumer onGoBack = _ -> {
    };
    private transient IntConsumer onJump = _ -> {
    };
    private transient IntConsumer onUndo = _ -> {
    };
    private transient Runnable onSend = () -> {
    };
    private transient Runnable onStartAgain = () -> {
    };

    RoundActions() {
        super(new BorderLayout());
        this.setOpaque(false);
        // As wide as its longest text, so it never moves.
        this.send.setPreferredSize(Stream.of(this.sized("Send round 00", SENDS), this.sized(WavePanelText.AGAIN, AGAIN),
                this.sized("Start round 00 again", AGAIN)).reduce(new Dimension(), RoundActions::larger));
        this.add(this.ofTheRound, BorderLayout.WEST);
        this.add(this.send, BorderLayout.EAST);
    }

    private Dimension sized(String text, ControlFace face) {
        this.send.setText(text);
        this.send.setFace(face);
        return this.send.getPreferredSize();
    }

    private static Dimension larger(Dimension one, Dimension other) {
        return new Dimension(Math.max(one.width, other.width), Math.max(one.height, other.height));
    }

    void onGoBack(IntConsumer listener) {
        this.onGoBack = listener;
    }

    void onJump(IntConsumer listener) {
        this.onJump = listener;
    }

    void onUndo(IntConsumer listener) {
        this.onUndo = listener;
    }

    void onSend(Runnable listener) {
        this.onSend = listener;
    }

    void onStartAgain(Runnable listener) {
        this.onStartAgain = listener;
    }

    private void send() {
        (this.isSent ? this.onStartAgain : this.onSend).run();
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchButton(this.back, () -> Optional.of(tooltip("Go back to this round", this.ofBack,
                "Puts back the towers and the cash the round was last sent with. The break you leave is kept.")));
        tooltips.watchButton(this.jump, () -> Optional.of(tooltip("Jump to this round", this.whyNoJump,
                "The game goes on before this round. The towers stay; the cash becomes what a player could have"
                        + " had by then, less what the towers cost; every tower gets the earlier rounds' XP; and Morale the casts"
                        + " of the rounds skipped.",
                "The break you leave is kept. A round that is out is given up.")));
        tooltips.watchButton(this.undo, () -> Optional.of(tooltip("Undo edits", this.whyNoUndo,
                "Writes the round as it was when the game was started.")));
        tooltips.watchButton(this.send, () -> Optional.of(this.isSent
                ? NamedTooltip.of("Start again", "Puts back the towers and the cash the round was sent with, and waits for you to send it.")
                : NamedTooltip.of("Send", List.of("Sends the round that waits, whichever is open here. What is typed is applied first."))));
    }

    /** What a button does, and under it {@code more}, if there is any. */
    private static SheetTooltip tooltip(String title, String more, String... does) {
        return NamedTooltip.of(title, Stream.concat(Stream.of(does), Stream.of(more).filter(text -> !text.isEmpty())).toList());
    }

    /** @param locked whether nothing can be edited now */
    void show(WaveSheet sheet, boolean locked) {
        Optional<Row> row = sheet.table().open().map(now -> sheet.table().rows().get(now.round() - 1));
        Optional<GoBack> back = row.map(Row::kept).map(Kept::goBack);
        Mode mode = sheet.stage().mode();
        this.open = row.map(Row::round).orElse(0);
        this.isSent = mode == Mode.RUNNING || mode == Mode.OVER;
        this.ofBack = back.map(GoBack::why).orElse("");
        this.whyNoJump = mode == Mode.OVER ? "The level is over: go back to a round first."
                : this.open > sheet.stage().round() ? "" : "Only a round ahead of the game can be jumped to.";
        this.whyNoUndo = locked ? "Nothing can be edited now." : row.filter(Row::edited).isPresent() ? "" : "It is as it was then.";
        this.back.setEnabled(back.filter(GoBack::possible).isPresent());
        this.jump.setEnabled(this.whyNoJump.isEmpty());
        this.undo.setEnabled(this.whyNoUndo.isEmpty());
        // The round followed has nothing of its own: going back to it is starting it again.
        this.ofTheRound.setVisible(sheet.openLive().isEmpty());
        this.send.setFace(this.isSent ? AGAIN : SENDS);
        this.send.setText(WavePanelText.send(sheet));
        this.send.setEnabled(mode != Mode.NONE);
    }
}
