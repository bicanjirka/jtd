package td.ui.hud;

import td.enemy.EnemyDefinition;
import td.path.PathColor;
import td.ui.board.GroundMarkPainter;
import td.ui.paint.Hud;
import td.ui.paint.KeptPictures;
import td.ui.render.PathMarkerBrightness;
import td.ui.render.PathMarkerDraw;
import td.ui.render.PathMarkerShape;
import td.ui.sheet.TooltipLayer;
import td.util.ThreadConfined;
import td.wave.Wave;
import td.world.GameWorld;

import javax.swing.JPanel;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.Serial;
import java.util.List;

/**
 * One path's part of a round: a swatch in the path's colour and a {@link PanelEnemy} strip of what
 * it spawns.
 */
@ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
final class PathWaveRow extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int SWATCH_WIDTH = 10;
    /** As tall as the mob line, so the chevron points at the mobs rather than their counts. */
    private static final int SWATCH_HEIGHT = 24;

    private final Swatch swatch = new Swatch();
    private final PanelEnemy panelEnemy = new PanelEnemy();
    private GameWorld gameWorld;

    PathWaveRow() {
        initComponents();
    }

    /** Each enemy's hover is a tooltip of what it spawns as. */
    void setTooltips(TooltipLayer tooltips) {
        tooltips.watchSpots(this.panelEnemy, this.panelEnemy::spotAt);
    }

    void setGameWorld(GameWorld world) {
        this.gameWorld = world;
        if (world != null) {
            this.panelEnemy.setCellSize(world.getBoard().scale());
        }
    }

    /**
     * Takes the colour from the installed level by the wave's path index, the one source of a
     * path's colour. With a single path the swatch distinguishes nothing, so it is hidden.
     */
    void setWave(Wave wave) {
        if (this.gameWorld != null && wave.getPathIndex() < this.gameWorld.level().pathCount()) {
            this.swatch.color = this.gameWorld.level().paths().get(wave.getPathIndex()).color();
            this.swatch.setVisible(this.gameWorld.level().pathCount() > 1);
            this.swatch.repaint();
        }
        this.panelEnemy.clearEnemies();
        for (EnemyDefinition e : wave.enemySet()) {
            this.panelEnemy.addEnemy(e, wave.enemyCount(e), wave.rankFor(e));
        }
        this.panelEnemy.recalculateSize();
    }

    void doTick(int gameTime) {
        this.panelEnemy.doTick(gameTime);
    }

    private void initComponents() {
        setLayout(new GridBagLayout());
        setBackground(Hud.BACKGROUND);
        setFocusable(false);

        this.swatch.setPreferredSize(new Dimension(SWATCH_WIDTH, SWATCH_HEIGHT));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        c.insets = new Insets(0, 0, 0, 4);
        add(this.swatch, c);

        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        add(this.panelEnemy, c);
    }

    /** A chevron in the path's colour, drawn like the board's path markers. */
    @ThreadConfined(value = ThreadConfined.Owner.EVENT_DISPATCH_THREAD)
    private static final class Swatch extends JPanel {
        @Serial
        private static final long serialVersionUID = 1L;
        private final GroundMarkPainter marks = new GroundMarkPainter();
        private final KeptPictures pictures = new KeptPictures();
        private PathColor color = PathColor.DEFAULT;

        Swatch() {
            setOpaque(false);
            setFocusable(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float size = Math.min(getWidth(), getHeight()) * 0.6f;
            PathMarkerDraw chevron = new PathMarkerDraw(PathMarkerShape.CHEVRON, PathMarkerBrightness.MOVING, this.color,
                    getWidth() / 2f, getHeight() / 2f, 0.0, size, 1f);
            this.pictures.paint(() -> this.marks.paintPathMarkers(g2, List.of(chevron)));
            g2.dispose();
        }
    }
}
