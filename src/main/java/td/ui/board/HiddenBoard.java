package td.ui.board;

import td.cell.CellHighlight;
import td.enemy.EnemyMob;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.enemy.EnemySprites;
import td.ui.paint.KeptPictures;
import td.ui.render.RenderFrame;
import td.util.ThreadConfined;
import td.world.GameWorld;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Optional;

/**
 * A board nobody sees, painted to have what a game's first frames need loaded and run in before one is shown. All it
 * paints with is its own, so it may live on any one thread.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
public final class HiddenBoard {

    private final GameWorld world;
    private final BoardRenderer frames;
    private final Java2DFrameRenderer painter = new Java2DFrameRenderer(PaintClock.none());
    private final KeptPictures panels = new KeptPictures();

    /** The board of {@code world}, before any of its rounds is sent. */
    public HiddenBoard(GameWorld world) {
        this.world = world;
        this.frames = new BoardRenderer(world, CellHighlight::none, Optional::empty, List::of, () -> 0);
    }

    /** Paints it as it is at {@code tick}. */
    public void paint(int tick) {
        RenderFrame frame = this.frames.buildFrame(tick, 0, 0);
        Graphics2D g = new BufferedImage(frame.maxX(), frame.maxY(), BufferedImage.TYPE_INT_RGB).createGraphics();
        this.painter.paint(g, frame);
        g.dispose();
        // The panels fit an enemy into its place by its outline, which the board itself does not ask for.
        this.panels.paint(() -> {
            for (EnemyMob enemy : this.world.enemies().getEnemies()) {
                EnemySprites.silhouette(EnemyFrameBuilder.bodyOf(enemy, 1.0));
            }
        });
    }
}
