import td.TowerDefense;
import td.damage.Damage;
import td.economy.EconomyDelta;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.level.LevelDefinition;
import td.util.GameStartupException;
import td.world.GameWorld;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveScript;

import javax.imageio.ImageIO;
import java.awt.AWTException;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JLabel;

/**
 * In-process REPL driver for jTD (a Swing app, not a browser/Electron app).
 * Reads one command per line from stdin; see SKILL.md in this directory for
 * the command list and why this drives the app in-process rather than via a
 * separate screenshotting process.
 */
public class Driver {

    private static TowerDefense game;
    private static Robot robot;

    public static void main(String[] args) throws Exception {
        // As td.Main does, before anything touches SLF4J: logback.xml names this run's log after it, and
        // `trace` reads that log back.
        System.setProperty("jtd.logTimestamp", "driver-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
        // Nothing of a check may leave the machine's speakers, whatever the player has set.
        System.setProperty("jtd.sound", "off");
        robot = new Robot();
        // On the EDT, exactly as td.Main does it: TowerDefense builds its whole component tree
        // in its constructor, and Swing requires that on the Event Dispatch Thread. It asserts
        // as much, so constructing it on this thread fails outright.
        onEventDispatchThread(() -> game = new TowerDefense());
        // In-process bring-to-front: the app raising its own window. Doing this from a
        // *separate* process via Win32 SetForegroundWindow silently no-ops (Windows
        // foreground-lock) and risks screenshotting whatever unrelated window is actually
        // on top - see GOTCHAS.md.
        game.setAlwaysOnTop(true);
        game.toFront();
        game.requestFocus();
        Thread.sleep(500);
        // toFront alone leaves the OS keyboard focus where it was (Windows' foreground lock), so
        // the first keys would type into whatever window the user had last: take it now.
        ensureKeyboardFocus();

        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String line;
        while ((line = in.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                handle(line);
            } catch (Exception e) {
                System.out.println("ERROR: " + e);
            }
            System.out.flush();
        }
        quit();
    }

    private static int markTick;

    private static void handle(String line) throws Exception {
        String[] parts = line.split("\\s+", 2);
        String cmd = parts[0];
        String rest = parts.length > 1 ? parts[1] : "";
        switch (cmd) {
            case "ss" -> screenshot(rest);
            case "ssboard" -> screenshotBoard(rest.trim());
            case "list" -> list(rest.trim());
            case "enemies" -> enemies();
            case "trace" -> trace(rest.trim());
            case "waitfor" -> waitFor(rest.trim());
            case "click" -> click(Integer.parseInt(rest.trim()));
            case "clicktext" -> clickText(rest.trim());
            case "resize" -> resize(rest.trim());
            case "hover" -> hover(rest);
            case "pointer" -> pointer(rest.trim());
            case "clickat" -> clickAt(rest.trim());
            case "rclickat" -> rightClickAt(rest.trim());
            case "key" -> typeKey(rest.trim());
            case "keydown" -> holdKey(rest.trim(), true);
            case "keyup" -> holdKey(rest.trim(), false);
            case "focus" -> printFocus();
            case "type" -> typeText(rest);
            case "devlabels" -> devLabels();
            case "state" -> state();
            case "boardclick" -> boardClick(rest.trim());
            case "node" -> clickNode(rest.trim());
            case "place" -> place(rest.trim());
            case "gates" -> gates(rest.trim());
            case "dev" -> dev(rest.trim());
            case "mark" -> {
                markTick = gameTime();
                System.out.println("OK mark " + markTick);
            }
            case "at" -> {
                int target = markTick + Integer.parseInt(rest.trim());
                while (gameTime() < target) {
                    Thread.sleep(5);
                }
                System.out.println("OK at " + rest.trim() + " (t=" + (gameTime() - markTick) + ")");
            }
            case "clickenemy" -> clickEnemy(rest.trim());
            case "text" -> printText(Integer.parseInt(rest.trim()));
            case "level" -> selectLevel(Integer.parseInt(rest.trim()));
            case "menu" -> returnToMenu();
            case "setcredits" -> setCredits(rest.trim());
            case "setlives" -> setLives(rest.trim());
            case "spawn" -> spawnEnemy(rest.trim());
            case "script" -> spawnScript(rest.trim());
            case "effect" -> applyEffect(rest.trim());
            case "hurt" -> hurtEnemies(Float.parseFloat(rest.trim()) / 100);
            case "kill" -> killEnemies();
            case "sleep" -> Thread.sleep(Long.parseLong(rest.trim()));
            case "quit" -> quit();
            default -> System.out.println("ERROR: unknown command '" + cmd + "'");
        }
    }

    private static void screenshot(String path) throws IOException {
        Rectangle bounds = new Rectangle(game.getLocationOnScreen(), game.getSize());
        BufferedImage img = robot.createScreenCapture(bounds);
        File file = new File(path);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        ImageIO.write(img, "png", file);
        System.out.println("OK ss " + path + " " + bounds);
    }

    // Clickable = an AbstractButton (JButton/JToggleButton/...) or any component with its
    // own MouseListener (e.g. PanelLevelSelect's level cards, which are plain JPanels with
    // a mouseClicked handler, not buttons). DFS pre-order, so indices are stable across
    // list/click calls within one run. What is open on the popup layer (a question, a tooltip)
    // comes after the content, so it never shifts the content's indices.
    private static List<Component> findClickables() {
        List<Component> out = new ArrayList<>();
        collect(game.getContentPane(), out);
        for (Component popup : game.getLayeredPane().getComponentsInLayer(javax.swing.JLayeredPane.POPUP_LAYER)) {
            if (popup instanceof Container inner) {
                collect(inner, out);
            }
        }
        return out;
    }

    private static void collect(Container container, List<Component> out) {
        for (Component c : container.getComponents()) {
            // Motion listeners count too: a component can be hover-only, with no click
            // behaviour at all. RoundGrid (the Waves panel, which shows an enemy's stats and
            // description on hover) registers only a MouseMotionListener and was invisible to
            // this listing until it was included here.
            if (c instanceof AbstractButton
                    || c.getMouseListeners().length > 0
                    || c.getMouseMotionListeners().length > 0) {
                out.add(c);
            }
            if (c instanceof Container inner) {
                collect(inner, out);
            }
        }
    }

    // An optional filter keeps only lines containing it (case-insensitive), with their real
    // indices, so finding one component doesn't cost the whole ~85-line tree.
    private static void list(String filter) {
        List<Component> clickables = findClickables();
        String needle = filter.toLowerCase();
        for (int i = 0; i < clickables.size(); i++) {
            String line = describe(clickables.get(i));
            if (needle.isEmpty() || line.toLowerCase().contains(needle)) {
                System.out.println(i + ": " + line);
            }
        }
        System.out.println("OK list " + clickables.size());
    }

    // Board-relative crop, scaled up: small glyphs and markers are unreadable in a full-window
    // shot, and a crop costs a fraction of the tokens to look at.
    private static void screenshotBoard(String args) throws Exception {
        String[] p = args.split("\\s+");
        String path = p[0];
        int cellX = Integer.parseInt(p[1]);
        int cellY = Integer.parseInt(p[2]);
        int cellsW = Integer.parseInt(p[3]);
        int cellsH = Integer.parseInt(p[4]);
        int zoom = p.length > 5 ? Integer.parseInt(p[5]) : 3;
        int scale = getGameWorld().getBoard().scale();
        td.ui.hud.BoardZoom view = gameBoard().zoom();
        Point loc = gameBoard().getLocationOnScreen();
        Rectangle bounds = new Rectangle(loc.x + view.toView(cellX * scale), loc.y + gameBoard().headroom() + view.toView(cellY * scale),
                view.toView(cellsW * scale), view.toView(cellsH * scale));
        BufferedImage crop = robot.createScreenCapture(bounds);
        BufferedImage zoomed = new BufferedImage(bounds.width * zoom, bounds.height * zoom, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g2 = zoomed.createGraphics();
        g2.drawImage(crop, 0, 0, zoomed.getWidth(), zoomed.getHeight(), null);
        g2.dispose();
        File file = new File(path);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        ImageIO.write(zoomed, "png", file);
        System.out.println("OK ssboard " + path + " cells " + cellX + "," + cellY + " " + cellsW + "x" + cellsH
                + " x" + zoom);
    }

    // One line per enemy, dead ones included, so a script can assert on who is where without a
    // screenshot. Indices match clickenemy's (which counts alive enemies only) in the alive= column.
    private static void enemies() throws Exception {
        EnemyMob[] mobs = getGameWorld().enemies().getEnemies();
        int alive = 0;
        for (int i = 0; i < mobs.length; i++) {
            EnemyMob mob = mobs[i];
            EnemyInspection inspection = mob.accept(DefinedEnemyMob::inspect);
            String id = mob.accept(m -> m.definition().id());
            String aliveIndex = mob.isDead() ? "-" : String.valueOf(alive++);
            System.out.println(i + ": alive=" + aliveIndex + " #" + mob.accept(DefinedEnemyMob::id) + " " + id + " "
                    + inspection.rank() + " hp "
                    + inspection.health() + "/" + inspection.maxHealth() + " at board px " + Math.round(mob.getX())
                    + "," + Math.round(mob.getY()) + " effects " + mob.activeEffectKinds() + " " + inspection.fate());
        }
        System.out.println("OK enemies " + mobs.length);
    }

    // This run's OBSERVE lines from its session log: every observed enemy's, or one id's ("#12" or "12"). The
    // log's queues write on their own threads, so a short wait lets the last lines land first.
    private static void trace(String args) throws Exception {
        Thread.sleep(300);
        java.nio.file.Path log = java.nio.file.Path.of("logs", "jTD-" + System.getProperty("jtd.logTimestamp") + ".log");
        String id = args.isEmpty() ? "" : " #" + args.replace("#", "") + " ";
        List<String> lines = java.nio.file.Files.readAllLines(log).stream()
                .filter(line -> line.contains(" OBSERVE t="))
                .map(line -> line.substring(line.indexOf("OBSERVE t=")))
                .filter(line -> id.isEmpty() || line.contains(id))
                .toList();
        lines.forEach(System.out::println);
        System.out.println("OK trace " + lines.size());
    }

    // Polls instead of sleeping a guessed wall-clock time, which reads the screen too early when
    // the game runs slower than expected, and wastes time when it runs faster.
    //   waitfor ticks <n> [ms]              - the game clock advanced n ticks (pausing stops it)
    //   waitfor alive <n> [ms]              - exactly n enemies are alive
    //   waitfor text <index> <substring>    - that text component contains the substring
    private static void waitFor(String args) throws Exception {
        String[] p = args.split("\\s+", 3);
        long timeoutMs = 20_000;
        java.util.function.BooleanSupplier condition;
        String what = args;
        switch (p[0]) {
            case "ticks" -> {
                int target = gameTime() + Integer.parseInt(p[1]);
                timeoutMs = p.length > 2 ? Long.parseLong(p[2]) : timeoutMs;
                condition = () -> probe(() -> gameTime() >= target);
                what = "ticks until gameTime " + target;
            }
            case "ready" -> {
                timeoutMs = p.length > 1 ? Long.parseLong(p[1]) : timeoutMs;
                condition = () -> probe(() -> {
                    Field engineField = TowerDefense.class.getDeclaredField("engine");
                    engineField.setAccessible(true);
                    Object engine = engineField.get(game);
                    return (Boolean) call(engine, engine.getClass(), "isWaveReady");
                });
            }
            case "alive" -> {
                int target = Integer.parseInt(p[1]);
                timeoutMs = p.length > 2 ? Long.parseLong(p[2]) : timeoutMs;
                condition = () -> probe(() -> aliveCount() == target);
            }
            case "text" -> {
                int index = Integer.parseInt(p[1]);
                String needle = p[2];
                condition = () -> probe(() -> readText(index).contains(needle));
            }
            default -> {
                System.out.println("ERROR: waitfor " + p[0] + " - use ticks, alive or text");
                return;
            }
        }
        long start = System.currentTimeMillis();
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                System.out.println("TIMEOUT waitfor " + what + " after " + timeoutMs + " ms (gameTime=" + gameTime()
                        + ", alive=" + aliveCount() + ")");
                return;
            }
            Thread.sleep(50);
        }
        System.out.println("OK waitfor " + what + " in " + (System.currentTimeMillis() - start) + " ms");
    }

    private static boolean probe(ReflectiveCondition condition) {
        try {
            return condition.test();
        } catch (Exception e) {
            return false;
        }
    }

    // The tick count lives with the loop's driver since the window stopped holding it.
    private static Object loopDriverGameTime() throws Exception {
        Field driverField = TowerDefense.class.getDeclaredField("driver");
        driverField.setAccessible(true);
        Object driver = driverField.get(game);
        Field gameTimeField = driver.getClass().getDeclaredField("gameTime");
        gameTimeField.setAccessible(true);
        return gameTimeField.get(driver);
    }

    private static int gameTime() throws Exception {
        return (int) loopDriverGameTime();
    }

    private static int aliveCount() throws Exception {
        return (int) java.util.Arrays.stream(getGameWorld().enemies().getEnemies()).filter(m -> !m.isDead()).count();
    }

    private static String readText(int index) throws Exception {
        Component c = findClickables().get(index);
        if (!(c instanceof javax.swing.text.JTextComponent text)) {
            throw new IllegalArgumentException(c.getClass().getSimpleName() + " is not a text component");
        }
        String[] content = new String[1];
        onEventDispatchThread(() -> content[0] = text.getText());
        return content[0];
    }

    private static td.ui.hud.GameBoard gameBoard() throws Exception {
        Field gameBoardField = TowerDefense.class.getDeclaredField("gameBoard");
        gameBoardField.setAccessible(true);
        return (td.ui.hud.GameBoard) gameBoardField.get(game);
    }

    // Prints a text component's whole content, since a scrolled panel hides lines a screenshot can't show.
    private static void printText(int index) throws Exception {
        System.out.println("--- text " + index + "\n" + readText(index) + "\n--- OK text");
    }

    private static String describe(Component c) {
        String label = null;
        if (c instanceof AbstractButton b) {
            label = b.getText();
        } else if (c instanceof Container container) {
            label = firstLabelText(container);
        }
        return c.getClass().getSimpleName() + (label != null && !label.isBlank() ? " \"" + label + "\"" : "")
                + " visible=" + c.isVisible();
    }

    private static String firstLabelText(Container container) {
        for (Component c : container.getComponents()) {
            if (c instanceof JLabel l) {
                return l.getText();
            }
            if (c instanceof Container inner) {
                String found = firstLabelText(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // Resizes the window, as dragging its edge would, and waits for the layout.
    private static void resize(String args) throws Exception {
        String[] parts = args.split("\s+");
        int width = Integer.parseInt(parts[0]);
        int height = Integer.parseInt(parts[1]);
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            game.setSize(width, height);
            game.validate();
        });
        Thread.sleep(300);
        System.out.println("OK resize " + width + "x" + height);
    }

    // Clicks the first button whose text contains the substring: for a button whose index isn't
    // known ahead, such as a confirmation's.
    private static void clickText(String text) throws Exception {
        List<Component> clickables = findClickables();
        for (int i = 0; i < clickables.size(); i++) {
            if (clickables.get(i) instanceof AbstractButton button && button.isShowing() && button.getText() != null
                    && button.getText().contains(text)) {
                click(i);
                return;
            }
        }
        System.out.println("ERROR: no showing button with text containing \"" + text + "\"");
    }

    private static void click(int index) throws Exception {
        List<Component> clickables = findClickables();
        if (index < 0 || index >= clickables.size()) {
            System.out.println("ERROR: index " + index + " out of range (0.." + (clickables.size() - 1) + ")");
            return;
        }
        Component target = clickables.get(index);
        if (target instanceof AbstractButton button) {
            // On the EDT, as a real click is: off it, the click races the render pulse's panel refresh.
            javax.swing.SwingUtilities.invokeAndWait(button::doClick);
            System.out.println("OK click " + index + " (doClick)");
            return;
        }
        Point loc = target.getLocationOnScreen();
        int cx = loc.x + target.getWidth() / 2;
        int cy = loc.y + target.getHeight() / 2;
        robot.mouseMove(cx, cy);
        Thread.sleep(80);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(60);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        System.out.println("OK click " + index + " (robot at " + cx + "," + cy + ")");
    }

    // Walks the pointer to a point of the window in small steps, as a hand would, so every pane and
    // popup it crosses sees it enter and leave. For what has no component of its own, such as a popup.
    private static void pointer(String args) throws InterruptedException {
        String[] parts = args.split("\s+");
        Point origin = game.getLocationOnScreen();
        Point from = java.awt.MouseInfo.getPointerInfo().getLocation();
        int toX = origin.x + Integer.parseInt(parts[0]);
        int toY = origin.y + Integer.parseInt(parts[1]);
        int steps = 12;
        for (int i = 1; i <= steps; i++) {
            robot.mouseMove(from.x + (toX - from.x) * i / steps, from.y + (toY - from.y) * i / steps);
            Thread.sleep(15);
        }
        Thread.sleep(60);
        System.out.println("OK pointer " + parts[0] + "," + parts[1]);
    }

    // Walks the pointer to a window pixel, then clicks there: for a popup with no component index.
    private static void clickAt(String args) throws InterruptedException {
        pointer(args);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(60);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(80);
        System.out.println("OK clickat " + args);
    }

    // Walks the pointer to a window pixel, then right-clicks there.
    private static void rightClickAt(String args) throws InterruptedException {
        pointer(args);
        robot.mousePress(InputEvent.BUTTON3_DOWN_MASK);
        Thread.sleep(60);
        robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK);
        Thread.sleep(80);
        System.out.println("OK rclickat " + args);
    }

    // Moves the pointer onto a component without clicking, so its mouseEntered fires. jTD opens
    // a tooltip of a tower's stats on toolbar hover, which click() cannot reach: a JToggleButton is an AbstractButton, so click() takes the
    // doClick() path and never generates a mouse-entered event at all.
    private static void hover(String args) throws AWTException, InterruptedException {
        String[] parts = args.trim().split("\s+");
        int index = Integer.parseInt(parts[0]);
        List<Component> clickables = findClickables();
        if (index < 0 || index >= clickables.size()) {
            System.out.println("ERROR: index " + index + " out of range (0.." + (clickables.size() - 1) + ")");
            return;
        }
        Component target = clickables.get(index);
        Point loc = target.getLocationOnScreen();
        // Default to the centre; an optional dx/dy targets a point inside the component instead.
        // Some panels map the pointer to a specific item - RoundGrid finds the enemy whose slot
        // the pointer is in - so a centre-only hover can
        // land past every item and fire nothing.
        int cx = loc.x + (parts.length > 1 ? Integer.parseInt(parts[1]) : target.getWidth() / 2);
        int cy = loc.y + (parts.length > 2 ? Integer.parseInt(parts[2]) : target.getHeight() / 2);
        // Away first: moving from wherever the pointer already sits onto the target is what
        // generates mouseEntered. If it happens to be resting on the target already, a move to
        // the same point produces no event and the hover silently does nothing.
        robot.mouseMove(loc.x - 5, loc.y - 5);
        Thread.sleep(60);
        robot.mouseMove(cx, cy);
        Thread.sleep(120);
        System.out.println("OK hover " + index + " (robot at " + cx + "," + cy + ")");
    }

    // Simulates a real keypress through Robot, since the frame's shortcuts are a KeyListener and
    // key bindings, not buttons. A chord joins keys with '+' (alt+c, ctrl+shift+d, alt+period).
    // Every part resolves before anything is pressed: an unknown name used to fall back to its
    // first letter, so alt+period silently pressed alt+p.
    private static void typeKey(String chord) throws Exception {
        if (!ensureKeyboardFocus()) {
            return;
        }
        List<Integer> codes = new ArrayList<>();
        // Split on a '+' that something follows, so "alt++" and "+" name the plus key itself.
        for (String part : chord.split("\\+(?=.)")) {
            int code = keyCode(part);
            if (code == KeyEvent.VK_UNDEFINED) {
                System.out.println("ERROR: key '" + part + "' in '" + chord + "' is not a key - use one"
                        + " character (a, 5, ., ,), a modifier (ctrl, shift, alt) or a KeyEvent name without"
                        + " VK_ (enter, esc, tab, space, period, comma, minus, equals, left, f5, delete)");
                return;
            }
            codes.add(code);
        }
        List<Integer> pressed = new ArrayList<>();
        try {
            for (int code : codes) {
                robot.keyPress(code);
                pressed.add(code);
            }
        } catch (IllegalArgumentException e) {
            // Robot rejects a code with no key of its own on this keyboard, such as '<' or '+' on
            // a US layout; those are a shifted key.
            System.out.println("ERROR: this keyboard has no key for '" + KeyEvent.getKeyText(codes.get(pressed.size()))
                    + "' in '" + chord + "' - press the key it is on, with shift if it is shifted");
            return;
        } finally {
            for (int i = pressed.size() - 1; i >= 0; i--) {
                robot.keyRelease(pressed.get(i));
            }
        }
        Thread.sleep(80);
        System.out.println("OK key " + chord);
    }

    // Presses or releases one key and leaves it so, for what shows only while a key is held (Alt).
    private static void holdKey(String part, boolean down) throws Exception {
        if (down && !ensureKeyboardFocus()) {
            return;
        }
        int code = keyCode(part);
        if (code == KeyEvent.VK_UNDEFINED) {
            System.out.println("ERROR: key '" + part + "' is not a key");
            return;
        }
        if (down) {
            robot.keyPress(code);
        } else {
            robot.keyRelease(code);
        }
        Thread.sleep(80);
        System.out.println("OK key" + (down ? "down " : "up ") + part);
    }

    // Robot keys go to the window the OS focuses, not to this one: a run that starts while the
    // terminal or IDE has the focus typed its tower keys there. When the window lacks it, one click
    // on its own title bar takes it, which the foreground lock allows since it is real input. Never
    // presses a key while another window has the focus.
    private static boolean ensureKeyboardFocus() throws Exception {
        if (game.isFocused()) {
            return true;
        }
        Point loc = game.getLocationOnScreen();
        int titleY = loc.y + Math.max(4, game.getInsets().top / 2);
        robot.mouseMove(loc.x + game.getWidth() / 2, titleY);
        Thread.sleep(60);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(40);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        for (int i = 0; i < 40 && !game.isFocused(); i++) {
            Thread.sleep(25);
        }
        if (!game.isFocused()) {
            System.out.println("ERROR: the jTD window has no keyboard focus, so no key was pressed (another window "
                    + "keeps it); click into the game window once and run again; click and gates need no focus");
            return false;
        }
        onEventDispatchThread(() -> {
            if (!(java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner()
                    instanceof javax.swing.text.JTextComponent)) {
                game.requestFocusInWindow();
            }
        });
        System.out.println("OK focus taken: the window had lost the keyboard focus");
        return true;
    }

    // place <type> [x y]: picks the tower with its shop key, robot-clicks the cell, waits until the tower
    // stands there and clicks it again to select it. Without a cell it takes the free buildable cell
    // nearest the path a few cells after it enters the board, so spawned enemies reach it at once.
    private static void place(String args) throws Exception {
        String[] p = args.split("\\s+");
        td.tower.TowerFactory.Type type = td.tower.TowerFactory.Type.valueOf(p[0].toUpperCase());
        GameWorld world = getGameWorld();
        td.cell.CellGrid grid = world.cells();
        Point cell = p.length >= 3 ? new Point(Integer.parseInt(p[1]), Integer.parseInt(p[2])) : entranceCell(world);
        if (cell == null) {
            System.out.println("ERROR place: no free buildable cell");
            return;
        }
        if (!grid.at(cell.x, cell.y).buildable() || grid.at(cell.x, cell.y).hasTower()) {
            System.out.println("ERROR place: cell " + cell.x + "," + cell.y + " is not free to build on");
            return;
        }
        int credits = world.economy().getCredits();
        typeKey(String.valueOf(type.placementKey));
        boardClick(cell.x + " " + cell.y);
        for (int i = 0; i < 120 && !grid.at(cell.x, cell.y).hasTower(); i++) {
            Thread.sleep(25);
        }
        if (!grid.at(cell.x, cell.y).hasTower()) {
            System.out.println("ERROR place: no " + type + " at " + cell.x + "," + cell.y + " after 3 s (credits "
                    + credits + ")");
            return;
        }
        Thread.sleep(150);
        boardClick(cell.x + " " + cell.y);
        Thread.sleep(300);
        System.out.println("OK place " + type + " at " + cell.x + "," + cell.y + ", selected (credits "
                + world.economy().getCredits() + ")");
    }

    // The free buildable cell nearest the first path where it has run a few cells onto the board.
    private static Point entranceCell(GameWorld world) {
        td.cell.CellGrid grid = world.cells();
        int scale = world.getBoard().scale();
        java.util.List<td.path.Vec2> points = world.level().laneAt(0).path().points();
        int width = grid.width() * scale;
        int height = grid.height() * scale;
        double travelled = -1;
        td.path.Vec2 target = points.getLast();
        outer:
        for (int i = 1; i < points.size(); i++) {
            td.path.Vec2 a = points.get(i - 1);
            td.path.Vec2 b = points.get(i);
            double length = Math.hypot(b.x() - a.x(), b.y() - a.y());
            for (double d = 0; d < length; d += scale / 4.0) {
                double x = a.x() + (b.x() - a.x()) * d / length;
                double y = a.y() + (b.y() - a.y()) * d / length;
                if (travelled < 0 && x >= 0 && y >= 0 && x < width && y < height) {
                    travelled = 0;
                }
                if (travelled >= 0) {
                    travelled += scale / 4.0;
                    if (travelled >= 3 * scale) {
                        target = new td.path.Vec2(x, y);
                        break outer;
                    }
                }
            }
        }
        Point best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                if (grid.at(x, y).buildable() && !grid.at(x, y).hasTower()) {
                    double d = Math.hypot((x + 0.5) * scale - target.x(), (y + 0.5) * scale - target.y());
                    if (d < bestDistance) {
                        bestDistance = d;
                        best = new Point(x, y);
                    }
                }
            }
        }
        return best;
    }

    // gates off|on: the dev panel's Ignore gates toggle, through doClick, so every tier's nodes are buyable at once.
    private static void gates(String arg) throws Exception {
        boolean ignore = arg.equalsIgnoreCase("off");
        if (toggle("Ignore gates", ignore)) {
            System.out.println("OK gates " + (ignore ? "off (every tier open)" : "on"));
        }
    }

    // dev on|off: the settings' Developer tools switch, through doClick, whether the settings are open or not.
    private static void dev(String arg) throws Exception {
        boolean on = arg.equalsIgnoreCase("on");
        Field screenField = TowerDefense.class.getDeclaredField("screen");
        screenField.setAccessible(true);
        td.ui.hud.SettingsPanel settings = ((td.ui.hud.GameScreen) screenField.get(game)).settings();
        Field devField = td.ui.hud.SettingsPanel.class.getDeclaredField("dev");
        devField.setAccessible(true);
        AbstractButton toggle = (AbstractButton) devField.get(settings);
        onEventDispatchThread(() -> {
            if (toggle.isSelected() != on) {
                toggle.doClick();
            }
        });
        System.out.println("OK dev " + (on ? "on" : "off"));
    }

    // Has the toggle that says exactly this be on or off; false, and an error, if there is none.
    private static boolean toggle(String text, boolean on) throws Exception {
        AbstractButton toggle = null;
        for (Component c : findClickables()) {
            if (c instanceof AbstractButton b && text.equals(b.getText())) {
                toggle = b;
            }
        }
        if (toggle == null) {
            System.out.println("ERROR: no toggle \"" + text + "\"");
            return false;
        }
        AbstractButton found = toggle;
        onEventDispatchThread(() -> {
            if (found.isSelected() != on) {
                found.doClick();
            }
        });
        return true;
    }

    // Prints what has the keyboard focus: a dev panel field, or the frame itself.
    private static void printFocus() throws Exception {
        onEventDispatchThread(() -> {
            Component owner = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
            System.out.println("OK focus " + (owner == null ? "none" : describe(owner)));
        });
    }

    /** The key code a chord part names, or {@code VK_UNDEFINED}. */
    private static int keyCode(String part) {
        if (part.length() == 1) {
            return KeyEvent.getExtendedKeyCodeForChar(Character.toLowerCase(part.charAt(0)));
        }
        String name = switch (part.toLowerCase()) {
            case "ctrl" -> "CONTROL";
            case "esc" -> "ESCAPE";
            case "del" -> "DELETE";
            case "dot" -> "PERIOD";
            case "plus" -> "ADD";
            default -> part.toUpperCase();
        };
        try {
            return KeyEvent.class.getField("VK_" + name).getInt(null);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            return KeyEvent.VK_UNDEFINED;
        }
    }

    // Prints every text of the dev panel that is no control: captions, cells, a script's problem, the last answer.
    private static void devLabels() throws Exception {
        Field screenField = TowerDefense.class.getDeclaredField("screen");
        screenField.setAccessible(true);
        Container panel = ((td.ui.hud.GameScreen) screenField.get(game)).column().dev();
        List<String> texts = new ArrayList<>();
        onEventDispatchThread(() -> collectLabels(panel, texts));
        texts.forEach(text -> System.out.println("  " + text));
        System.out.println("OK devlabels");
    }

    private static void collectLabels(Container container, List<String> texts) {
        for (Component child : container.getComponents()) {
            if (child instanceof JLabel label && label.getText() != null && !label.getText().isBlank()) {
                texts.add(label.getText());
            } else if (child.isVisible() && child.getClass().getSimpleName().equals("NoteLines")) {
                texts.add(noteOf(child));
            } else if (child instanceof Container nested) {
                collectLabels(nested, texts);
            }
        }
    }

    // The whole of what a NoteLines tells; the class is the panel's own, so by reflection.
    private static String noteOf(Component lines) {
        try {
            Field note = lines.getClass().getDeclaredField("note");
            note.setAccessible(true);
            return ((td.dev.WaveSheet.Note) note.get(lines)).whole();
        } catch (ReflectiveOperationException e) {
            return "ERROR: " + e;
        }
    }

    // Replaces the focused text field's content, as if typed after selecting all.
    private static void typeText(String text) throws Exception {
        onEventDispatchThread(() -> {
            if (java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager()
                    .getFocusOwner() instanceof javax.swing.text.JTextComponent field) {
                field.setText(text);
                System.out.println("OK type " + text);
            } else {
                System.out.println("ERROR: no text field has the focus");
            }
        });
        Thread.sleep(80);
    }

    // Reflects into TowerDefense's private engine field rather than adding test-only public
    // getters to production code just for this driver.
    private static void state() throws Exception {
        Field engineField = TowerDefense.class.getDeclaredField("engine");
        engineField.setAccessible(true);
        Object engine = engineField.get(game);
        Class<?> engineClass = engine.getClass();

        // GameEngine.cells() returns a td.cell.CellGrid, which owns the board and never
        // hands out its backing array - ask it for its dimensions rather than indexing.
        Object cellGrid = call(engine, engineClass, "cells");
        Class<?> gridClass = cellGrid.getClass();
        String gridDims = Boolean.TRUE.equals(call(cellGrid, gridClass, "isLoaded"))
                ? call(cellGrid, gridClass, "width") + "x" + call(cellGrid, gridClass, "height")
                : "not loaded";
        Object context = call(engine, engineClass, "getGameWorld");
        Class<?> contextClass = context.getClass();

        System.out.println("gameTime=" + loopDriverGameTime());
        System.out.println("cellGrid=" + gridDims);
        System.out.println("wave=" + call(engine, engineClass, "getCurrentWaveIndex")
                + "/" + call(engine, engineClass, "getWaveCount"));
        System.out.println("waveReady=" + call(engine, engineClass, "isWaveReady"));
        // GameWorld hands its collaborators out rather than wrapping them, so the economy
        // getters live on EconomyLedger now - reflect through economy() to reach them.
        Object ledger = call(context, contextClass, "economy");
        Class<?> ledgerClass = ledger.getClass();
        System.out.println("credits=" + call(ledger, ledgerClass, "getCredits"));
        System.out.println("lives=" + call(ledger, ledgerClass, "getLives"));
        System.out.println("score=" + call(ledger, ledgerClass, "getScore"));
        System.out.println("OK state");
    }

    private static Object call(Object target, Class<?> type, String method) throws Exception {
        Method m = type.getMethod(method);
        return m.invoke(target);
    }

    // Reflects into TowerDefense's private gameWorld field once - shared by boardClick and the
    // state-cheat commands below, all of which need the real (public) GameWorld to call typed
    // methods on rather than going through the generic zero-arg call() helper.
    private static GameWorld getGameWorld() throws Exception {
        Field gameWorldField = TowerDefense.class.getDeclaredField("gameWorld");
        gameWorldField.setAccessible(true);
        return (GameWorld) gameWorldField.get(game);
    }

    // Clicks a board cell (not a Swing component, so not reachable via click(int)) by
    // reflecting into TowerDefense's private gameBoard field and using GameWorld.getBoard()'s
    // scale and the board's zoom to turn a cell coordinate into a screen point.
    private static void boardClick(String args) throws Exception {
        String[] p = args.split("\\s+");
        int cellX = Integer.parseInt(p[0]);
        int cellY = Integer.parseInt(p[1]);

        int scale = getGameWorld().getBoard().scale();
        td.ui.hud.BoardZoom view = gameBoard().zoom();
        Point loc = gameBoard().getLocationOnScreen();
        int cx = loc.x + view.toView(cellX * scale + scale / 2);
        int cy = loc.y + gameBoard().headroom() + view.toView(cellY * scale + scale / 2);
        robot.mouseMove(cx, cy);
        Thread.sleep(80);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(60);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        System.out.println("OK boardclick " + cellX + "," + cellY + " (robot at " + cx + "," + cy + ")");
    }

    // Robot-clicks the selected tower's upgrade node with this id, as a player clicks it in the Upgrades panel.
    private static void clickNode(String id) throws Exception {
        Point[] at = new Point[1];
        onEventDispatchThread(() -> {
            td.ui.upgrade.PanelUpgradeTree panel = findTree(game.getContentPane());
            Field towerField = td.ui.upgrade.PanelUpgradeTree.class.getDeclaredField("tower");
            towerField.setAccessible(true);
            td.tower.Tower tower = (td.tower.Tower) towerField.get(panel);
            if (tower == null || !panel.isShowing()) {
                return;
            }
            td.tower.upgrade.UpgradeNode node = tower.upgradeTree().nodes().stream()
                    .filter(n -> n.id().equals(id)).findFirst().orElseThrow();
            Method bounds = td.ui.upgrade.PanelUpgradeTree.class.getDeclaredMethod("boundsOf", td.tower.upgrade.UpgradeNode.class);
            bounds.setAccessible(true);
            java.awt.Rectangle r = (java.awt.Rectangle) bounds.invoke(panel, node);
            Point loc = panel.getLocationOnScreen();
            at[0] = new Point(loc.x + (int) r.getCenterX(), loc.y + (int) r.getCenterY());
        });
        if (at[0] == null) {
            System.out.println("ERROR: no tower selected for node " + id);
            return;
        }
        robot.mouseMove(at[0].x, at[0].y);
        Thread.sleep(80);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(60);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(60);
        System.out.println("OK node " + id);
    }

    private static td.ui.upgrade.PanelUpgradeTree findTree(Container container) {
        for (Component c : container.getComponents()) {
            if (c instanceof td.ui.upgrade.PanelUpgradeTree tree) {
                return tree;
            }
            if (c instanceof Container inner) {
                td.ui.upgrade.PanelUpgradeTree found = findTree(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // Robot-clicks where the n-th alive enemy is right now, so selecting a moving enemy goes through
    // the board's real mouse listener instead of guessing its cell.
    private static void clickEnemy(String args) throws Exception {
        int index = args.isEmpty() ? 0 : Integer.parseInt(args);
        List<EnemyMob> mobs = java.util.Arrays.stream(getGameWorld().enemies().getEnemies()).filter(m -> !m.isDead()).toList();
        if (index >= mobs.size()) {
            System.out.println("FAILED clickenemy " + index + ": only " + mobs.size() + " alive");
            return;
        }
        EnemyMob mob = mobs.get(index);
        td.ui.hud.BoardZoom view = gameBoard().zoom();
        Point loc = gameBoard().getLocationOnScreen();
        int cx = loc.x + view.toView((int) Math.round(mob.getX()));
        int cy = loc.y + gameBoard().headroom() + view.toView((int) Math.round(mob.getY()));
        robot.mouseMove(cx, cy);
        Thread.sleep(40);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        Thread.sleep(40);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        System.out.println("OK clickenemy " + index + " " + mob.activeEffectKinds() + " at board px " + Math.round(mob.getX())
                + "," + Math.round(mob.getY()));
    }

    // Reflects into TowerDefense's private startSelectedLevel(LevelDefinition) rather than
    // clicking a PanelLevelSelect card via Robot - a card is a plain JPanel with its own
    // MouseListener, not a button, and a Robot click at its on-screen center did not reliably
    // register in this environment (see GOTCHAS.md; button doClick() is unaffected).
    private static void selectLevel(int index) throws Exception {
        // The menu's own card: a level built anew need not equal it, and the menu then has no card to leave by.
        Field screenField = TowerDefense.class.getDeclaredField("screen");
        screenField.setAccessible(true);
        Field levelsField = td.ui.hud.PanelLevelSelect.class.getDeclaredField("levels");
        levelsField.setAccessible(true);
        List<?> levels = (List<?>) levelsField.get(((td.ui.hud.GameScreen) screenField.get(game)).levelSelect());
        LevelDefinition level = (LevelDefinition) levels.get(index);

        Method startSelectedLevel = TowerDefense.class.getDeclaredMethod("startSelectedLevel", LevelDefinition.class);
        startSelectedLevel.setAccessible(true);
        // On the EDT, because that is where a real level-card click would call it from, and
        // TowerDefense asserts it. The call only *starts* the change: the loop is stopped on a
        // lifecycle thread and the level installed on a later EDT pulse. Waiting here for the new
        // LoadedLevel snapshot makes the command synchronous, so scripts need no guessed sleep.
        Object before = getGameWorld().level();
        onEventDispatchThread(() -> startSelectedLevel.invoke(game, level));
        long start = System.currentTimeMillis();
        while (getGameWorld().level() == before || !getGameWorld().level().isLoaded()) {
            if (System.currentTimeMillis() - start > 10_000) {
                System.out.println("TIMEOUT level " + index + ": not installed after 10 s");
                return;
            }
            Thread.sleep(50);
        }
        // The menu lies over the level until it has faded, and would take the next click.
        while (Arrays.stream(game.getLayeredPane().getComponents()).anyMatch(c -> c.isVisible() && c.getClass().getSimpleName().equals("LevelEntrance"))) {
            Thread.sleep(50);
        }
        onEventDispatchThread(() -> { });
        System.out.println("OK level " + index + " (" + level.name() + ") in " + (System.currentTimeMillis() - start)
                + " ms");
    }

    // Reflects into TowerDefense's private returnToMenu() directly rather than
    // requestReturnToMenu() - the latter can pop a real JOptionPane confirm dialog mid-level,
    // which would block this call forever with no way to answer it non-interactively. Testing
    // the confirm dialog itself needs a human (or Robot clicking the dialog), not this driver.
    private static void returnToMenu() throws Exception {
        Method method = TowerDefense.class.getDeclaredMethod("returnToMenu");
        method.setAccessible(true);
        // EDT, and asynchronous, for the same reasons as selectLevel above.
        onEventDispatchThread(() -> method.invoke(game));
        System.out.println("OK menu - asynchronous, sleep before asserting");
    }

    /**
     * Runs a reflective call on the Event Dispatch Thread and rethrows whatever it threw, so a
     * TowerDefense method that asserts EDT ownership can be driven from this stdin loop. The
     * driver's own thread is not the EDT, and calling these directly is what the assertion in
     * LevelLifecycle.stopLoopThen exists to catch.
     */
    private static void onEventDispatchThread(ReflectiveCall call) throws Exception {
        java.util.concurrent.atomic.AtomicReference<Exception> failure =
                new java.util.concurrent.atomic.AtomicReference<>();
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            try {
                call.run();
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) {
            throw failure.get();
        }
    }

    // Playtesting cheats: jump straight to an economy value instead of buying/selling towers
    // or surviving/leaking waves to get there. GameWorld.apply is safe to call from this thread -
    // it's already designed to be reachable from both the EDT and the game-loop thread (see
    // economyChanged's Javadoc on PanelTowerSelector), so a third caller is nothing new.
    private static void setCredits(String arg) throws Exception {
        GameWorld context = getGameWorld();
        int target = Integer.parseInt(arg.trim());
        context.economy().apply(EconomyDelta.credits(target - context.economy().getCredits()));
        System.out.println("OK setcredits " + target + " (credits=" + context.economy().getCredits() + ")");
    }

    private static void setLives(String arg) throws Exception {
        GameWorld context = getGameWorld();
        int target = Integer.parseInt(arg.trim());
        context.economy().apply(EconomyDelta.lives(target - context.economy().getLives()));
        System.out.println("OK setlives " + target + " (lives=" + context.economy().getLives() + ")");
    }

    // Spawns one instance of an exact EnemyCatalog id at an optional rank (defaults to GRUNT).
    // Format: spawn <id> [rank] where rank is one of: GRUNT, SOLDIER, VETERAN, ELITE, BOSS
    // Unlike the game's own 'x' debug keybinding (GameEngine.debugSpawnNextCatalogEnemy), which
    // cycles through EnemyCatalog.ids() in registration order and needs counting keypresses to
    // reach a specific one, this goes straight to the id asked for. Mirrors debugSpawnNextCatalogEnemy's
    // mechanism (the requested rank's own baseHealth/price, delay 0) rather than inventing a second
    // spawn path. Must resolve the definition at `rank`, not catalog.get(id)'s always-GRUNT one -
    // otherwise every non-Grunt spawn gets the mob's real rank-scaled traits/appearance but the
    // Grunt's health/price, which made higher ranks die in one hit during manual testing.
    private static void spawnEnemy(String args) throws Exception {
        String[] parts = args.split("\\s+", 2);
        String id = parts[0];
        Rank rank = parts.length > 1 ? Rank.valueOf(parts[1].toUpperCase()) : Rank.GRUNT;

        GameWorld context = getGameWorld();
        EnemyCatalog catalog = context.getEnemyCatalog();
        EnemyDefinition definition = catalog.get(id, rank);
        EnemyMob mob = catalog.spawn(id, context, 0, definition.baseHealth(), definition.price(), rank);
        context.enemies().add(mob);
        System.out.println("OK spawn " + id + " at rank " + rank);
    }

    // Spawns a wave script on the first path as the dev panel's spawn box does, Grunt by default, so a
    // brackets, affixes and shapes reach the live game: script <wave script>. A bad script prints the problem.
    private static void spawnScript(String script) throws Exception {
        GameWorld context = getGameWorld();
        WaveContent content;
        try {
            content = WaveScript.parse(script, Rank.GRUNT, context.getEnemyCatalog());
        } catch (GameStartupException e) {
            System.out.println("ERROR script: " + e.getMessage());
            return;
        }
        for (EnemyMob mob : new Wave(context, content, 1).withPath(0, 1f).spawn()) {
            context.enemies().add(mob);
        }
        System.out.println("OK script " + content.enemyCount() + " enemies");
    }

    // Puts an effect on every alive enemy, as a tower would: effect <kind> [ticks].
    private static void applyEffect(String args) throws Exception {
        System.out.println(EffectCommand.apply(args, getGameWorld().enemies().getEnemies()));
    }

    // Deals lethal damage to every currently-alive enemy through the same doDamage path a
    // tower's hit uses, so an on-death ability (the Warden's egg-spawn, via
    // spawnAtSamePositionAs) fires exactly as it would in real combat - useful for reaching
    // an ability-driven spawn without needing towers built or a real kill.
    /** {@code hurt <percent>}: hits every enemy, shields included, until no more than that share of its health is left. */
    private static void hurtEnemies(float share) throws Exception {
        int held = 0;
        for (EnemyMob mob : getGameWorld().enemies().getEnemies()) {
            int unmoved = 0;
            // A boss's lock holds its health where a phase begins, until its next tick.
            while (mob.validTarget() && mob.getHealthFraction() > share && unmoved < 50) {
                int before = mob.getHealth();
                mob.doDamage(Damage.physical(Math.max(20_000, Math.round(before * 0.02f))));
                unmoved = mob.getHealth() < before ? 0 : unmoved + 1;
            }
            held += mob.validTarget() && mob.getHealthFraction() > share ? 1 : 0;
        }
        System.out.println("OK hurt" + (held > 0 ? " (" + held + " held above it)" : ""));
    }

    private static void killEnemies() throws Exception {
        GameWorld context = getGameWorld();
        for (EnemyMob mob : context.enemies().getEnemies()) {
            mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
        }
        System.out.println("OK kill");
    }

    private static void quit() {
        game.setAlwaysOnTop(false);
        System.out.println("OK quit");
        System.exit(0);
    }

    /**
     * A reflective invocation, which unlike Runnable is allowed to throw.
     */
    private interface ReflectiveCall {
        void run() throws Exception;
    }

    private interface ReflectiveCondition {
        boolean test() throws Exception;
    }
}
