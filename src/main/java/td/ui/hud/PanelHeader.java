package td.ui.hud;

import td.economy.EconomyState;
import td.economy.StatusTerm;
import td.level.LevelOutcome;
import td.ui.control.ControlFace;
import td.ui.control.GameKey;
import td.ui.control.HudToggleButton;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.util.TickSpeed;
import td.wave.WaveProgress;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The strip across the top of the game, laid out on the two columns under it. Over the board stand the rounds, from the left,
 * and the lives, the score and the cash, to the right; over the console, in its middle, the speed buttons. Those are a radio showing the speed it is told; a click only reports, so what a click does and which one is
 * selected stay with the owner. It shows the numbers it is given.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelHeader extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int STRIP_HEIGHT = 40;
    private static final int ICON_GAP = 8;
    /** From the edges of the board's column to the figures, as far as a framed panel's content stands from them. */
    private static final int EDGE = PanelParts.MARGIN + 2;
    private static final int SPEED_GAP = 6;
    private static final Dimension SPEED_BUTTON = new Dimension(90, 28);

    private final List<StatusIcon> icons = Arrays.stream(StatusTerm.values()).map(StatusIcon::new).toList();
    private final StatusFlash flash = new StatusFlash();
    private final HudToggleButton pause = speedButton("❚❚", GameKey.PAUSE);
    private final HudToggleButton play = speedButton("▶", GameKey.PLAY);
    private final HudToggleButton fast = speedButton("▶▶", GameKey.FAST);
    private final HudToggleButton superFast = speedButton("▶▶▶", GameKey.SUPER_FAST);

    private TooltipLayer tooltips = null;
    private StatusReadout readout = StatusReadout.empty();
    private RoundStrip rounds = RoundStrip.empty();
    private RoundActs acts = RoundActs.one();
    private StatusCheats cheats = StatusCheats.none();
    private Runnable onPlay = () -> {
    };
    private Runnable onPause = () -> {
    };
    private Runnable onFast = () -> {
    };
    private Runnable onSuperFast = () -> {
    };

    public PanelHeader() {
        this.setLayout(new BorderLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setFocusable(false);
        this.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Hud.BORDER_IDLE));

        this.add(this.status(), BorderLayout.CENTER);
        this.add(this.speedButtons(), BorderLayout.EAST);

        this.setPreferredSize(new Dimension(0, STRIP_HEIGHT));
        this.setMinimumSize(new Dimension(0, STRIP_HEIGHT));
        this.play.addActionListener(_ -> this.onPlay.run());
        this.pause.addActionListener(_ -> this.onPause.run());
        this.fast.addActionListener(_ -> this.onFast.run());
        this.superFast.addActionListener(_ -> this.onSuperFast.run());
    }

    private static HudToggleButton speedButton(String glyph, GameKey key) {
        HudToggleButton button = new HudToggleButton();
        button.setText(glyph);
        button.setFont(Hud.GLYPH_FONT);
        button.setFace(ControlFace.button().withChip(key.chip()));
        return button;
    }

    /** The rounds take all the room the other figures leave. */
    private JPanel status() {
        JPanel figures = new JPanel(new GridBagLayout());
        figures.setOpaque(false);
        GridBagConstraints each = new GridBagConstraints();
        each.insets = new Insets(0, ICON_GAP, 0, 0);
        this.icons.stream().filter(icon -> icon.term() != StatusTerm.WAVE).forEach(icon -> figures.add(icon, each));
        JPanel status = new JPanel(new BorderLayout());
        status.setOpaque(false);
        status.setBorder(new EmptyBorder(0, EDGE - StatusIcon.PADDING, 0, EDGE - StatusIcon.PADDING));
        status.add(this.icon(StatusTerm.WAVE), BorderLayout.CENTER);
        status.add(figures, BorderLayout.EAST);
        return status;
    }

    private JPanel speedButtons() {
        JPanel row = new JPanel(new GridLayout(1, 0, SPEED_GAP, 0));
        row.setOpaque(false);
        for (HudToggleButton button : List.of(this.pause, this.play, this.fast, this.superFast)) {
            button.setPreferredSize(SPEED_BUTTON);
            row.add(button);
        }
        // A grid bag gives the row its own size, in the middle.
        JPanel aboveConsole = new JPanel(new GridBagLayout());
        aboveConsole.setOpaque(false);
        aboveConsole.add(row);
        aboveConsole.setPreferredSize(new Dimension(PanelGameConsole.WIDTH, STRIP_HEIGHT));
        return aboveConsole;
    }

    /**
     * Each icon's hover is a tooltip of what it counts and its value now, opening under it; each speed button's, what
     * it does.
     */
    public void setTooltips(TooltipLayer tooltips) {
        for (StatusIcon icon : this.icons) {
            tooltips.watchBelow(icon, () -> Optional.of(new SheetTooltip(
                    TooltipKey.ofTerm("status", icon.term()), StatusSheetText.of(icon.term(), this.readout, this.rounds))));
        }
        tooltips.watchButton(this.pause, () -> tooltip("Pause",
                "Pauses the game. While paused or between waves, plays on at the last speed and sends the next wave."));
        tooltips.watchButton(this.play, () -> tooltip("Play", "Normal speed. Sends the next wave if it is waiting."));
        tooltips.watchButton(this.fast, () -> tooltip("Fast", "Fast speed. Sends the next wave if it is waiting."));
        tooltips.watchButton(this.superFast, () -> tooltip("Super fast",
                "The fastest speed. Sends the next wave if it is waiting."));
        this.tooltips = tooltips;
    }

    private static Optional<SheetTooltip> tooltip(String name, String what) {
        return Optional.of(NamedTooltip.of(name, what));
    }

    /** The next {@link #show} is a baseline, not a change: a level is starting or loading. */
    public void reset() {
        this.flash.reset();
        this.icons.forEach(StatusIcon::reset);
        this.readout = StatusReadout.empty();
        this.rounds = RoundStrip.empty();
    }

    /** The acts of the level whose rounds the next {@link #show} shows. */
    void setActs(RoundActs of) {
        this.acts = of;
    }

    /** Shows the level's progress and the economy; skips what has not changed. */
    public void show(WaveProgress progress, boolean waveReady, LevelOutcome outcome, EconomyState state) {
        this.show(new StatusReadout(progress.index(), progress.count(), waveReady, outcome.isOver(), state.lives(),
                state.score(), state.credits()).withCheats(this.cheats),
                RoundStrip.of(progress, waveReady, outcome, this.acts));
    }

    /**
     * Which dev panel cheats the next {@link #show} shows: they stay on with the panel hidden, so the bar is where they
     * show.
     */
    public void setCheats(boolean livesUnlimited, boolean freeBuild) {
        this.cheats = new StatusCheats(livesUnlimited, freeBuild);
    }

    private void show(StatusReadout next, RoundStrip nextRounds) {
        if (next.equals(this.readout) && nextRounds.equals(this.rounds)) {
            return;
        }
        boolean bonusPaid = nextRounds.bonusesPaid() > this.rounds.bonusesPaid();
        this.readout = next;
        this.rounds = nextRounds;
        this.flash.observe(next, nowMillis());
        if (bonusPaid) {
            this.flash.bonusPaid(nowMillis());
        }
        this.icons.forEach(icon -> icon.show(next));
        this.icon(StatusTerm.WAVE).showRounds(nextRounds, nowMillis());
        this.pulse();
        if (this.tooltips != null) {
            this.tooltips.refreshButtons();
        }
    }

    /** Flashes the cash icon: a purchase was refused for want of cash. */
    public void cashRefused() {
        this.flash.refused(nowMillis());
        this.pulse();
    }

    /** Called every render pulse: lets a flash fade and the round skulls move. */
    public void pulse() {
        long now = nowMillis();
        for (StatusIcon icon : this.icons) {
            icon.flash(this.flash.strength(icon.term(), now));
        }
        this.icon(StatusTerm.WAVE).animate(now);
    }

    StatusIcon icon(StatusTerm term) {
        return this.icons.stream().filter(icon -> icon.term() == term).findFirst().orElseThrow();
    }

    private static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    /** The loaded level's colour on the selected speed button. */
    public void setVoice(Color voice) {
        List.of(this.pause, this.play, this.fast, this.superFast)
                .forEach(button -> button.setFace(button.face().withSelectedColor(voice)));
    }

    /** Selects the button of {@code speed}; none for a rate between the presets, as the dev panel can dial. */
    public void showSpeed(TickSpeed speed) {
        this.pause.setSelected(speed.equals(TickSpeed.PAUSED));
        this.play.setSelected(speed.equals(TickSpeed.NORMAL));
        this.fast.setSelected(speed.equals(TickSpeed.FAST));
        this.superFast.setSelected(speed.equals(TickSpeed.SUPER_FAST));
    }

    /** Whether the speed is the player's to choose; if not, the speed buttons and their chips are dim. */
    public void setSpeedEnabled(boolean enabled) {
        for (HudToggleButton button : List.of(this.pause, this.play, this.fast, this.superFast)) {
            button.setEnabled(enabled);
        }
    }

    public void onPlay(Runnable r) {
        this.onPlay = r;
    }

    public void onPause(Runnable r) {
        this.onPause = r;
    }

    public void onFast(Runnable r) {
        this.onFast = r;
    }

    public void onSuperFast(Runnable r) {
        this.onSuperFast = r;
    }
}
