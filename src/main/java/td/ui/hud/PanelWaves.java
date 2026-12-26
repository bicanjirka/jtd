package td.ui.hud;

import td.dev.DevControls;
import td.dev.WaveSheet;
import td.dev.WaveSheet.Mode;
import td.dev.WaveSheet.Typing;
import td.ui.control.HudControls;
import td.ui.control.HudScroll;
import td.ui.control.HudSwitch;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.RoundDefinition;
import td.world.GameWorld;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.io.Serial;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/**
 * The rounds of the level in play: a table of all of them, one opened to read and edit or, while it is out, to follow, and what the player has beside what
 * they could have. It shows a {@link WaveSheet} and says what the player asks for; only the switch of the towers' XP it
 * turns itself.
 * <p>
 * Every part keeps its place and its height whatever it says, and only the open round's lanes scroll.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public final class PanelWaves extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int WIDTH = 392;
    private static final int MARGIN = 10;
    private static final int GAP = 6;

    private final JLabel level = DevParts.label("");
    private final JLabel creditsLabel = DevParts.label("Start credits");
    private final CreditsField credits;
    private final JLabel creditsEdited = DevParts.label("•");
    private final JLabel locked = DevParts.label("");
    private final RoundTable table = new RoundTable();
    private final RoundPane round;
    private final HudSwitch earlierXp = new HudSwitch("Towers have earlier rounds' XP");
    private final MoneyLines money = new MoneyLines();
    private final NoteLines told = new NoteLines(false);
    private final RoundActions actions = new RoundActions();

    private transient WaveSheet sheet = WaveSheet.none();
    private transient Optional<DevControls> dev = Optional.empty();
    private boolean creditsTyped;

    private transient BiConsumer<Integer, RoundDefinition> onTypedRound = (_, _) -> {
    };
    private transient BiPredicate<Integer, RoundDefinition> onApplyRound = (_, _) -> true;
    private transient IntConsumer onTypedCredits = _ -> {
    };
    private transient IntPredicate onApplyCredits = _ -> true;
    private transient Runnable onDrop = () -> {
    };
    private transient Runnable onReleaseFocus = () -> {
    };

    PanelWaves() {
        super(new BorderLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setBorder(HudControls.panelBorder("Waves dev"));
        Insets frame = this.getInsets();
        int width = WIDTH - frame.left - frame.right - 2 * MARGIN;
        this.credits = new CreditsField("", new TypedField.Acts(this::creditsTyped, this::creditsEntered, this::applyCredits,
                this::creditsDropped));
        this.round = new RoundPane(width, new RoundEditor.Acts((number, to) -> this.onTypedRound.accept(number, to),
                (number, to) -> this.onApplyRound.test(number, to), () -> this.onDrop.run(), () -> this.onReleaseFocus.run()));
        this.level.setFont(Hud.font(Font.BOLD, Hud.BODY));
        this.locked.setForeground(Hud.TEXT_DIM);
        this.earlierXp.addActionListener(_ -> this.dev.ifPresent(controls ->
                controls.earlierRoundsXp().setOn(this.earlierXp.isSelected())));

        this.add(column(MARGIN, this.title(), Box.createVerticalStrut(2), this.table), BorderLayout.NORTH);
        this.round.setBorder(new EmptyBorder(GAP, MARGIN, GAP, MARGIN - HudScroll.BAR_WIDTH));
        this.add(this.round, BorderLayout.CENTER);
        this.add(column(MARGIN, line(this.earlierXp, new JLabel()), Box.createVerticalStrut(GAP), rule(), this.money, this.told,
                Box.createVerticalStrut(GAP), this.actions, Box.createVerticalStrut(GAP)), BorderLayout.SOUTH);
        this.setPreferredSize(new Dimension(WIDTH, 0));
        this.setMinimumSize(new Dimension(WIDTH, 0));
        this.refresh();
    }

    private JComponent title() {
        JPanel left = DevParts.line(this.level, this.creditsLabel, this.credits.component(), this.creditsEdited);
        JPanel line = line(left, this.locked);
        // As tall with no field in it.
        line.setPreferredSize(new Dimension(0, line.getPreferredSize().height));
        return line;
    }

    private static JPanel line(JComponent left, JComponent right) {
        JPanel line = new JPanel(new BorderLayout());
        line.setOpaque(false);
        line.add(left, BorderLayout.WEST);
        line.add(right, BorderLayout.EAST);
        return line;
    }

    private static JComponent rule() {
        JPanel rule = new JPanel();
        rule.setOpaque(false);
        rule.setBorder(HudControls.ruleAboveBorder(GAP));
        rule.setPreferredSize(new Dimension(0, GAP + 1));
        return rule;
    }

    private static JPanel column(int margin, Component... parts) {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setOpaque(false);
        column.setBorder(new EmptyBorder(0, margin, 0, margin));
        for (Component part : parts) {
            column.add(part);
        }
        return column;
    }

    // What the player asks for.

    /** The open round's fields say this by now; nothing is to change yet. */
    public void onTypedRound(BiConsumer<Integer, RoundDefinition> listener) {
        this.onTypedRound = listener;
    }

    /** The round is to be this; answers whether that is settled, false for an edit at fault, which stays open. */
    public void onApplyRound(BiPredicate<Integer, RoundDefinition> listener) {
        this.onApplyRound = listener;
    }

    /** As {@link #onTypedRound}, for the starting credits. */
    public void onTypedCredits(IntConsumer listener) {
        this.onTypedCredits = listener;
    }

    /** As {@link #onApplyRound}, for the starting credits. */
    public void onApplyCredits(IntPredicate listener) {
        this.onApplyCredits = listener;
    }

    /** What is typed is given up. */
    public void onDrop(Runnable listener) {
        this.onDrop = listener;
    }

    /** Another round is to be opened. */
    public void onOpenRound(IntConsumer listener) {
        this.table.onOpen(listener);
    }

    /** The game is to go back to before this round. */
    public void onGoBack(IntConsumer listener) {
        this.actions.onGoBack(listener);
    }

    /** The game is to go on before this round, not reached yet. */
    public void onJump(IntConsumer listener) {
        this.actions.onJump(listener);
    }

    /** The round sent last is to start again. */
    public void onStartAgain(Runnable listener) {
        this.actions.onStartAgain(listener);
    }

    /** The round is to be as it was when the program started. */
    public void onUndo(IntConsumer listener) {
        this.actions.onUndo(listener);
    }

    /** The round that waits is to be sent. */
    public void onSend(Runnable listener) {
        this.actions.onSend(listener);
    }

    /** The keys are to go back to the board. */
    public void onReleaseFocus(Runnable listener) {
        this.onReleaseFocus = listener;
    }

    // What it shows.

    public void setGameWorld(GameWorld world, DevControls controls) {
        this.dev = Optional.of(controls);
        this.round.setGameWorld(world, controls);
    }

    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchSpots(this.table, this.table::spotAt);
        tooltips.watchSpots(this.money, _ -> Optional.of(this.money.spot()));
        tooltips.watchSpots(this.told, _ -> this.told.tooltip().map(tooltip -> DevParts.spot(this.told, tooltip)));
        tooltips.watchSpots(this.creditsLabel, _ -> Optional.of(DevParts.spot(this.creditsLabel, NamedTooltip.of("Start credits",
                "What the level starts with, from its next start on. A dot after it: it was changed since the game was started."))));
        tooltips.watchSpots(this.locked, _ -> Optional.of(this.sheet.level()).filter(now -> !now.editable())
                .map(_ -> DevParts.spot(this.locked, NamedTooltip.of("Read only", WavePanelText.WHY_READ_ONLY))));
        tooltips.watchSpots(this.earlierXp, _ -> Optional.of(DevParts.spot(this.earlierXp, NamedTooltip.of("Earlier rounds' XP",
                "Every tower has at least the XP it would have earned standing where it stands from the first round on. Each round"
                        + " brings it up again."))));
        this.actions.setTooltips(tooltips);
        this.round.setTooltips(tooltips);
    }

    void setVoice(Color voice) {
        HudControls.setPanelTitleColor(this, voice);
        this.table.setVoice(voice);
        this.earlierXp.setAccent(voice);
    }

    /** Shows {@code now}; what the player is typing stays as long as {@code now} says that edit is open. */
    public void show(WaveSheet now) {
        if (now == this.sheet) {
            return;
        }
        if (!now.level().name().equals(this.sheet.level().name())) {
            this.round.forget();
        }
        this.sheet = now;
        this.refresh();
    }

    private void refresh() {
        String lock = WavePanelText.locked(this.sheet);
        boolean isLocked = !lock.isEmpty();
        if (isLocked && holdsFocus(this)) {
            this.onReleaseFocus.run();
        }
        this.level.setText(this.sheet.level().name());
        this.locked.setText(lock);
        this.creditsLabel.setVisible(!isLocked);
        this.credits.component().setVisible(!isLocked);
        this.creditsEdited.setVisible(!isLocked && this.sheet.level().creditsEdited());
        if (this.sheet.stage().edits().typing() != Typing.CREDITS) {
            this.creditsTyped = false;
            this.credits.fill(Optional.of(this.sheet.level().startingCredits()));
        }
        this.table.show(this.sheet);
        this.round.show(this.sheet, isLocked);
        this.earlierXp.setSelected(this.sheet.stage().xpOfEarlier());
        this.earlierXp.setEnabled(this.sheet.stage().mode() == Mode.BREAK);
        this.money.show(this.sheet.money());
        this.told.show(WavePanelText.told(this.sheet.stage()));
        this.actions.show(this.sheet, isLocked);
    }

    /** Whether the keyboard focus is in {@code panel}. */
    static boolean holdsFocus(JComponent panel) {
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return owner != null && SwingUtilities.isDescendingFrom(owner, panel);
    }

    // The starting credits' field.

    private void creditsTyped() {
        this.creditsTyped = true;
        this.credits.credits().ifPresent(this.onTypedCredits::accept);
    }

    private void applyCredits() {
        if (this.creditsTyped) {
            this.credits.credits().ifPresentOrElse(this.onApplyCredits::test, this.onDrop);
        }
    }

    private void creditsEntered() {
        this.applyCredits();
        this.onReleaseFocus.run();
    }

    private void creditsDropped() {
        this.creditsTyped = false;
        this.onDrop.run();
        this.onReleaseFocus.run();
    }
}
