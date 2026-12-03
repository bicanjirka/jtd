package td.ui.tower;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import org.slf4j.LoggerFactory;
import td.balance.BookPage;
import td.board.BoardGeometry;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.path.Path;
import td.path.Vec2;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeTier;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.enemy.EnemyPainter;
import td.ui.render.TowerLook;
import td.world.GameHost;
import td.world.GameWorld;

import javax.imageio.ImageIO;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Writes the balance book, {@code target/balance/book.html}: what every stage of the balance pipeline stored and what
 * the content defines, as one page of charts, tables and the game's own pictures. Run it after the stages whose
 * sheets it should show; it measures nothing.
 *
 * <pre>
 * javac -cp "target/classes;$(cat target/runtime-classpath.txt)" -d target/balance-book \
 *     .claude/skills/jtd-balance-tools/td/ui/tower/BalanceBook.java
 * java -cp "target/classes;target/balance-book;$(cat target/runtime-classpath.txt)" td.ui.tower.BalanceBook
 * </pre>
 *
 * The balance tools know no painter, so the pictures are drawn here, with the painters the board uses, and handed to
 * the page. It sits in the painters' package, outside the sources, to draw a tower as a panel does.
 */
public final class BalanceBook {

    private static final int ENEMY_CELL = 36;
    private static final int ENEMY_CELLS = 3;
    private static final int TOWER_PIXELS = 96;
    private static final double TOWER_CELL = 56;
    private static final String PNG = "png";

    private BalanceBook() {
    }

    /** Draws every enemy and every tower at every tier, then writes the book. */
    public static void main(String[] args) {
        ((Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME)).setLevel(Level.WARN);
        System.setProperty("java.awt.headless", "true");
        Map<String, String> pictures = new LinkedHashMap<>();
        for (BookPage.Subject subject : BookPage.enemies()) {
            Rank rank = subject.pictured();
            pictures.putIfAbsent(subject.id(), enemy(subject.catalog().get(subject.id(), rank), rank));
        }
        for (TowerFactory.Type type : TowerFactory.Type.values()) {
            for (int tier = 0; tier < UpgradeTier.standard().size(); tier++) {
                pictures.put(type.name() + ":" + tier, tower(TowerLook.valueOf(type.name()), tier));
            }
        }
        BookPage.publish(pictures);
    }

    private static String enemy(EnemyDefinition definition, Rank rank) {
        int size = ENEMY_CELL * ENEMY_CELLS;
        GameWorld world = new GameWorld(GameHost.noOp());
        world.setBoard(BoardGeometry.of(ENEMY_CELL, 0, 0));
        world.setPath(new Path(List.of(new Vec2(size / 2f, size / 2f))));
        EnemyMob mob = new DefinedEnemyMob(definition, world,
                SpawnParameters.atSlot(0, definition.baseSpeed(), definition.baseHealth(), definition.price()), rank);
        mob.doTick(0);
        EnemyFrameBuilder frame = new EnemyFrameBuilder(0, 1.0);
        mob.accept(frame);
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = pen(image);
        new td.ui.paint.KeptPictures().paint(() -> new EnemyPainter().paintEnemies(pen, frame.build(), frame.buildBadgeRows()));
        pen.dispose();
        return address(image);
    }

    private static String tower(TowerLook look, int tier) {
        BufferedImage image = new BufferedImage(TOWER_PIXELS, TOWER_PIXELS, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = pen(image);
        pen.translate(TOWER_PIXELS / 2.0, TOWER_PIXELS / 2.0);
        TowerSprites.paintStill(pen, look, tier, TOWER_CELL, false);
        pen.dispose();
        return address(image);
    }

    private static Graphics2D pen(BufferedImage image) {
        Graphics2D pen = image.createGraphics();
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return pen;
    }

    /** {@code image} as a data address a page can show with no file beside it. */
    private static String address(BufferedImage image) {
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, PNG, bytes);
            return "data:image/" + PNG + ";base64," + Base64.getEncoder().encodeToString(bytes.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
