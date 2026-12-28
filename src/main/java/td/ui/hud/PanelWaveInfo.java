package td.ui.hud;

import td.level.LevelOutcome;
import td.ui.control.HudControls;
import td.ui.paint.Hud;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.WaveProgress;
import td.world.GameWorld;
import td.world.LoadedLevel;

import javax.swing.JPanel;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.List;
import java.util.Optional;

/**
 * The round to prepare for: a {@link WaveHeading} over the {@link RoundGrid} of what it sends. Pointing at how many
 * enemies the round in play has left shows that round in its place until the pointer leaves.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
public class PanelWaveInfo extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    /** Where the Info pane's content starts too. */
    private static final int SIDE_GAP = 8;
    private static final int HEADING_GAP = 3;
    private static final int CONSOLE_INSET = 2;
    private static final String TITLE = "Waves";

    private final WaveHeading heading = new WaveHeading();
    private final RoundGrid grid;
    private GameWorld gameWorld;
    private transient RoundActs acts = RoundActs.one();
    private transient WavesReadout readout = WavesReadout.of(WaveProgress.none(), true, LevelOutcome.PLAYING, RoundActs.one());

    public PanelWaveInfo() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setBorder(HudControls.panelBorder(TITLE));
        Insets border = getInsets();
        this.grid = new RoundGrid(PanelGameConsole.WIDTH - CONSOLE_INSET - border.left - border.right - 2 * SIDE_GAP);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.insets = new Insets(0, SIDE_GAP, HEADING_GAP, SIDE_GAP);
        add(this.heading, c);
        add(this.grid, c);
        this.heading.onPointed(this::showRound);
    }

    /** The layer the enemies' tooltips, and that of what the round pays, open on. */
    public void setTooltips(TooltipLayer layer) {
        layer.watchSpots(this.heading, this.heading::spotAt);
        layer.watchSpots(this.grid, this.grid::spotAt);
    }

    public void setGameWorld(GameWorld c) {
        this.gameWorld = c;
    }

    /** The acts of the level whose rounds the next {@link #show} shows. */
    void setActs(RoundActs of) {
        this.acts = of;
    }

    public void clearWaves() {
        show(WaveProgress.none(), true, LevelOutcome.PLAYING);
    }

    public void show(WaveProgress progress, boolean waveReady, LevelOutcome outcome) {
        this.readout = WavesReadout.of(progress, waveReady, outcome, this.acts);
        this.showLeft();
        this.showRound();
    }

    /** On the render pulse: moves the enemies, and counts those the round in play has left. */
    public void doTick(int gameTime) {
        this.showLeft();
        this.grid.doTick(gameTime);
    }

    private void showLeft() {
        this.heading.showLeft(this.gameWorld == null ? "" : this.readout.left(this.gameWorld.enemies().aliveCount()));
    }

    private void showRound() {
        Optional<WavesReadout.Round> pointed = this.readout.playing().filter(_ -> this.heading.isLeftPointed());
        Optional<WavesReadout.Round> round = pointed.or(this.readout::shown);
        HudControls.setPanelTitle(this, round.map(shown -> this.acts.titled(TITLE, shown.index())).orElse(TITLE));
        this.heading.show(round, this.readout.sendable());
        LoadedLevel level = this.gameWorld == null ? LoadedLevel.none() : this.gameWorld.level();
        this.grid.show(level, round.map(shown -> level.lanesAt(shown.index())).orElse(List.of()),
                round.map(WavesReadout.Round::waves).orElse(List.of()));
    }
}
