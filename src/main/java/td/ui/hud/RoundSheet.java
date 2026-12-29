package td.ui.hud;

import td.util.ThreadConfined;
import td.world.LoadedLevel;

import javax.swing.JPanel;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.Serial;
import java.util.List;
import java.util.Optional;

/** One round to look at: a {@link WaveHeading} over the {@link RoundGrid} of what it sends. */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class RoundSheet extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int HEADING_GAP = 3;

    private final WaveHeading heading = new WaveHeading();
    private final RoundGrid grid;

    /** {@code width} pixels wide, on {@code ground}. */
    RoundSheet(int width, Color ground) {
        this.setLayout(new GridBagLayout());
        this.setBackground(ground);
        this.grid = new RoundGrid(width);
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.fill = GridBagConstraints.HORIZONTAL;
        row.weightx = 1.0;
        row.insets = new Insets(0, 0, HEADING_GAP, 0);
        this.add(this.heading, row);
        this.add(this.grid, row);
    }

    WaveHeading heading() {
        return this.heading;
    }

    RoundGrid grid() {
        return this.grid;
    }

    /** Shows {@code round} of {@code level}, or nothing with no round. */
    void show(LoadedLevel level, Optional<WavesReadout.Round> round) {
        this.heading.show(round);
        this.grid.show(level, round.map(shown -> level.lanesAt(shown.index())).orElse(List.of()),
                round.map(WavesReadout.Round::waves).orElse(List.of()));
    }

    /** On the render pulse: moves the enemies. */
    void doTick(int gameTime) {
        this.grid.doTick(gameTime);
    }
}
