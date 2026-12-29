package td.ui.hud;

import td.economy.EconomyState;
import td.economy.StatusTerm;
import td.level.LevelOutcome;
import td.ui.paint.Hud;
import td.ui.render.SheetTooltip;
import td.ui.render.TooltipKey;
import td.ui.sheet.TooltipLayer;
import td.ui.sheet.TooltipSpot;
import td.util.ThreadConfined;
import td.wave.WaveProgress;

import javax.swing.BorderFactory;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.io.Serial;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;

/**
 * The strip across the top of the game, laid out on the two columns under it. Over the board stand the rounds, from the left,
 * and the lives, the score and the cash, to the right; over the console, in its middle, the {@link SpeedButtons}.
 * It shows the numbers it is given.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelHeader extends JPanel {

    @Serial
    private static final long serialVersionUID = 1L;

    static final int STRIP_HEIGHT = 40;
    private static final int ICON_GAP = 8;
    /** From the edges of the board's column to the figures, as far as a framed panel's content stands from them. */
    private static final int EDGE = PanelParts.MARGIN + 2;

    private final List<StatusIcon> icons = Arrays.stream(StatusTerm.values()).map(StatusIcon::new).toList();
    private final StatusFlash flash = new StatusFlash();
    private final SpeedButtons speeds = new SpeedButtons();

    private TooltipLayer tooltips = null;
    private StatusReadout readout = StatusReadout.empty();
    private RoundStrip rounds = RoundStrip.empty();
    private RoundActs acts = RoundActs.one();
    private StatusCheats cheats = StatusCheats.none();
    private Optional<RoundPopup> roundPopup = Optional.empty();

    public PanelHeader() {
        this.setLayout(new BorderLayout());
        this.setBackground(Hud.BACKGROUND);
        this.setFocusable(false);
        this.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Hud.BORDER_IDLE));

        this.add(this.status(), BorderLayout.CENTER);
        this.add(this.aboveConsole(), BorderLayout.EAST);

        this.setPreferredSize(new Dimension(0, STRIP_HEIGHT));
        this.setMinimumSize(new Dimension(0, STRIP_HEIGHT));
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

    private JPanel aboveConsole() {
        // A grid bag gives the row its own size, in the middle.
        JPanel aboveConsole = new JPanel(new GridBagLayout());
        aboveConsole.setOpaque(false);
        aboveConsole.add(this.speeds);
        aboveConsole.setPreferredSize(new Dimension(PanelGameConsole.WIDTH, STRIP_HEIGHT));
        return aboveConsole;
    }

    /**
     * Each icon's hover is a tooltip of what it counts and its value now, opening under it.
     */
    public void setTooltips(TooltipLayer tooltips) {
        for (StatusIcon icon : this.icons) {
            Supplier<SheetTooltip> says = () -> new SheetTooltip(
                    TooltipKey.ofTerm("status", icon.term()), StatusSheetText.of(icon.term(), this.readout, this.rounds));
            if (icon.term() == StatusTerm.WAVE) {
                tooltips.watchBelow(icon, point -> this.roundPopup.filter(popup -> popup.isOnSkull(icon, point)).isPresent() ? Optional.empty()
                        : Optional.of(new TooltipSpot(says.get(), new Rectangle(icon.getSize()))));
            } else {
                tooltips.watchBelow(icon, () -> Optional.of(says.get()));
            }
        }
        this.speeds.setTooltips(tooltips);
        this.tooltips = tooltips;
    }

    /**
     * Has the round {@code rounds} knows open as a popup on {@code layer}: under its skull, and under the button that sends it
     * while {@code rounds} itself is covered.
     */
    void setRoundPopup(JLayeredPane layer, PanelWaveInfo rounds) {
        RoundPopup popup = new RoundPopup(layer, rounds);
        this.roundPopup = Optional.of(popup);
        popup.watchSkulls(this.icon(StatusTerm.WAVE));
        this.speeds.setRoundPopup(popup);
    }

    /** On the render pulse: moves the enemies of an open popup. */
    void moveRound(int gameTime) {
        this.roundPopup.ifPresent(popup -> popup.doTick(gameTime));
    }

    /** The next {@link #show} is a baseline, not a change: a level is starting or loading. */
    public void reset() {
        this.roundPopup.ifPresent(RoundPopup::close);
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
        this.speeds.showWaiting(WavesReadout.isSendable(progress, waveReady, outcome) ? OptionalInt.of(progress.index()) : OptionalInt.empty());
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

    public SpeedButtons speeds() {
        return this.speeds;
    }

    StatusIcon icon(StatusTerm term) {
        return this.icons.stream().filter(icon -> icon.term() == term).findFirst().orElseThrow();
    }

    private static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    /** The loaded level's colour on the selected speed button. */
    public void setVoice(Color voice) {
        this.speeds.setVoice(voice);
    }
}
