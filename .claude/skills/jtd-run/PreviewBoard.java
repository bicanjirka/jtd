import td.GameEngine;
import td.Standstill;
import td.cell.CellGrid;
import td.damage.Damage;
import td.effect.DamageSink;
import td.economy.EconomyDelta;
import td.enemy.EnemyCatalog;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.Rank;
import td.level.BuiltInLevelCatalog;
import td.level.LevelDefinition;
import td.path.Vec2;
import td.spell.AimInput;
import td.spell.CastRequest;
import td.spell.SpellSource;
import td.stat.DisruptionPenalty;
import td.tower.Tower;
import td.tower.TowerFactory;
import td.tower.upgrade.UpgradeCluster;
import td.tower.upgrade.UpgradeNode;
import td.tower.upgrade.UpgradeTree;
import td.ui.board.BoardRenderer;
import td.ui.board.Headroom;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.enemy.TurnLengths;
import td.ui.render.RenderFrame;
import td.world.GameWorld;
import td.world.PlaytestRules;
import td.util.RandomSource;
import td.util.TickRate;
import td.wave.Wave;
import td.wave.WaveContent;
import td.wave.WaveScript;
import td.zone.Zone;
import td.zone.ZoneKind;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Optional;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * In-process, headless REPL for composing and rendering any board scene - a level's cells/path
 * with any mix of placed towers, spawned enemies at any rank, and mid-combat projectiles - to a
 * PNG. No {@code TowerDefense}, no {@code JFrame}, no {@code Robot}, no display required at all:
 * unlike {@code Driver.java}, everything here goes through {@link GameEngine} (itself already
 * headless and display-free by design - see its own doc comment) and the exact same
 * {@link BoardRenderer}/{@link Java2DFrameRenderer} pipeline the real board paints through, so a
 * rendered scene can't drift from the real in-game look. Reads one command per line from stdin;
 * see SKILL.md in this directory for the command list.
 * <p>
 * The balance harnesses already proved this shape (headless {@code GameEngine} + real tower
 * placement) for balance simulation; this reuses the same recipe, adding {@code spawn} for exact
 * enemy ids/ranks and a {@code render} step through the actual painting pipeline instead of a
 * text report.
 */
public class PreviewBoard {

    private static GameEngine engine;
    private static int gameTime = 0;
    private static boolean cellGrid = false;
    private static double zoom = 1;
    private static boolean squint = false;
    private static int path = 0;
    private static int[] crop = null;
    // While set, every frame is cropped to this many board pixels round the enemy, where it is drawn.
    private static EnemyMob followed = null;
    private static int[] followSize = null;
    private static boolean onStage = false;
    // One painter a level, as the live board has: it keeps the painted ground, which is most of a frame's work here.
    private static Java2DFrameRenderer painter = new Java2DFrameRenderer(PaintClock.none());
    // While damage numbers are on, one renderer keeps them for the session, on a wall clock of its own.
    private static BoardRenderer numbersRenderer = null;
    private static double wallClock = 0;
    /** Whether a recording runs, which plays the board as the live loop does, on the wall clock. */
    private static boolean filming = false;
    private static final double PAINTS_PER_SECOND = 60;
    private static double pace = 1;
    // The spell in the player's hand, as the window hands it to the board.
    private static Optional<CastRequest> aiming = Optional.empty();

    public static void main(String[] args) throws Exception {
        engine = newEngine();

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
    }

    private static void handle(String line) throws Exception {
        String[] parts = line.split("\\s+", 2);
        String cmd = parts[0];
        String rest = parts.length > 1 ? parts[1] : "";
        switch (cmd) {
            case "say" -> System.out.println("SAID " + rest);
            case "levels" -> listLevels();
            case "stage" -> stage(rest.trim());
            case "put" -> put(rest.trim());
            case "follow" -> follow(rest.trim());
            case "click" -> clickEnemy(rest.trim());
            case "enemies" -> enemies();
            case "level" -> loadLevel(rest.trim());
            case "credits" -> setCredits(rest.trim());
            case "lives" -> setLives(rest.trim());
            case "place" -> placeTower(rest.trim());
            case "upgrade" -> upgradeTower(rest.trim());
            case "ready" -> readyAbilities(rest.trim());
            case "tier" -> openTier(rest.trim());
            case "nodes" -> listNodes(rest.trim());
            case "select" -> selectTower(rest.trim());
            case "sell" -> sellTower(rest.trim());
            case "crit" -> critEnemies();
            case "unselect" -> {
                engine.unSelectTower();
                System.out.println("OK unselect");
            }
            case "spawn" -> spawnEnemy(rest.trim());
            case "script" -> spawnScript(rest.trim());
            case "effect" -> applyEffect(rest.trim());
            case "zone" -> addZone(rest.trim());
            case "wave" -> startWave();
            case "jump" -> jumpToWave(Integer.parseInt(rest.trim()));
            case "tick" -> tick(Integer.parseInt(rest.trim()));
            case "kill" -> killEnemies(rest.trim());
            case "hurt" -> hurtEnemies(Float.parseFloat(rest.trim()) / 100);
            case "render" -> render(rest.trim());
            case "record" -> record(rest.trim());
            case "zoom" -> {
                zoom = Double.parseDouble(rest.trim());
                System.out.println("OK zoom " + zoom);
            }
            case "path" -> {
                path = Integer.parseInt(rest.trim());
                System.out.println("OK path " + path);
            }
            case "squint" -> {
                squint = !rest.trim().equals("off");
                System.out.println("OK squint " + (squint ? "on" : "off"));
            }
            case "crop" -> setCrop(rest.trim());
            case "ground" -> tryGround(rest.trim());
            case "grid" -> {
                cellGrid = !rest.trim().equals("off");
                System.out.println("OK grid " + (cellGrid ? "on" : "off"));
            }
            case "gates" -> {
                boolean waived = rest.trim().equals("off");
                engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(waived);
                System.out.println("OK gates " + (waived ? "off" : "on"));
            }
            case "selfcast" -> {
                boolean themselves = !rest.trim().equals("off");
                engine.getGameWorld().playtestRules().setSpellsCastThemselves(themselves);
                System.out.println("OK selfcast " + (themselves ? "on" : "off"));
            }
            case "hoverplace" -> hoverPlace(rest.trim());
            case "aim" -> aim(rest.trim());
            case "cast" -> {
                if (rest.isBlank()) {
                    aiming.ifPresent(engine.getGameWorld().spells()::request);
                    aiming = Optional.empty();
                    System.out.println("OK cast, lands on the next tick");
                } else {
                    castSpell(rest.trim());
                }
            }
            case "state" -> state();
            case "numbers" -> numbers(rest.trim());
            case "pace" -> {
                pace = Double.parseDouble(rest.trim());
                System.out.println("OK pace " + pace);
            }
            case "still" -> still(Double.parseDouble(rest.trim()));
            case "quit" -> {
                return;
            }
            default -> System.out.println("ERROR: unknown command '" + cmd + "'");
        }
    }

    private static void listLevels() {
        List<LevelDefinition> levels = new BuiltInLevelCatalog().levels();
        for (int i = 0; i < levels.size(); i++) {
            System.out.println(i + ": " + levels.get(i).name()
                    + String.format(Locale.ROOT, ", floor #%06X", levels.get(i).ground().floorRgb()));
        }
    }

    private static int levelIndex = 0;

    /** {@code level <n> [floor=<level>]}: level {@code n}, on another's floor and in its light if one is named. */
    private static void loadLevel(String args) {
        String[] parts = args.split("\\s+");
        int index = Integer.parseInt(parts[0]);
        levelIndex = index;
        onStage = false;
        followed = null;
        List<LevelDefinition> levels = new BuiltInLevelCatalog().levels();
        LevelDefinition level = levels.get(index);
        engine.loadLevel(level.withGround(levels.get(levelOf(parts, "floor=").orElse(index)).ground()));
        painter = new Java2DFrameRenderer(PaintClock.none());
        gameTime = 0;
        GameWorld world = engine.getGameWorld();
        System.out.println("OK level " + index + " (" + level.name() + "), board " + world.getBoard().maxX()
                + "x" + world.getBoard().maxY() + " scale " + world.getBoard().scale());
    }

    // Same absolute-value-via-delta shape as Driver.java's setCredits/setLives.
    /**
     * {@code stage <w> <h> [floor=<level>] [enemies=<level>]}: a board of its own, {@code w} by {@code h} cells, with one straight lane along
     * its middle row, that level's floor and light, every level's own enemies (with {@code enemies=} that level's alone) and spells. Its one round sends nothing, so only what is put or spawned walks,
     * and every other cell takes a tower.
     */
    private static void stage(String args) {
        String[] parts = args.split("\\s+");
        int width = Integer.parseInt(parts[0]);
        int height = Integer.parseInt(parts[1]);
        int floor = levelOf(parts, "floor=").orElse(0);
        int row = height / 2;
        List<LevelDefinition> levels = new BuiltInLevelCatalog().levels();
        LevelDefinition looks = levels.get(floor);
        LevelDefinition stage = LevelDefinition.of("Stage", width, height,
                        List.of(td.wave.PathDefinition.of(List.of(new td.path.Point(0, row), new td.path.Point(width - 1, row)))),
                        List.of(td.wave.RoundDefinition.of("e")))
                .withCustomRankedEnemies(levelOf(parts, "enemies=").stream().mapToObj(levels::get).findFirst().map(List::of).orElse(levels)
                        .stream().flatMap(level -> level.customRankedEnemies().stream()).toList())
                .withSpells(td.spell.LevelSpellSet.basic(td.spell.LevelSpell.MORALE).withAdvanced(td.spell.LevelSpell.BREACH, 0))
                .withGround(looks.ground()).withStartingCredits(999_999).withStartingLives(999_999);
        levelIndex = floor;
        // An engine of its own, so a stage's luck does not hang on what was played before it.
        PlaytestRules rules = engine.getGameWorld().playtestRules();
        engine = newEngine();
        engine.getGameWorld().playtestRules().setUpgradeGatesIgnored(rules.upgradeGatesIgnored());
        engine.getGameWorld().playtestRules().setSpellsCastThemselves(rules.spellsCastThemselves());
        engine.loadLevel(stage);
        painter = new Java2DFrameRenderer(PaintClock.none());
        gameTime = 0;
        followed = null;
        onStage = true;
        System.out.println("OK stage " + width + "x" + height + ", lane on row " + row + ", floor of " + looks.name());
    }

    /** Seeded, so the same commands show the same fight: an old look beside a new one. A sold tower's cell is cleared as the window does it. */
    private static GameEngine newEngine() {
        return GameEngine.housePlayed((x, y) -> engine.clearCell(x, y), RandomSource.seeded(1));
    }

    /** The level named after {@code word} (as {@code floor=}) in {@code parts}, if any. */
    private static java.util.OptionalInt levelOf(String[] parts, String word) {
        return java.util.Arrays.stream(parts).filter(p -> p.startsWith(word)).mapToInt(p -> Integer.parseInt(p.substring(word.length()))).findFirst();
    }

    /**
     * {@code put <id> [rank] [at=<cell>] [side=<cells>] [speed=<share>]}: an enemy on the lane, {@code at} cells along it
     * and {@code side} cells to its side, walking at that share of its speed: 0, the default, stands still in one pose.
     * On a stage the first one sends its round, so towers wake for it as in a fight.
     */
    private static void put(String args) {
        String[] parts = args.split("\\s+");
        String id = parts[0];
        Rank rank = parts.length > 1 && !parts[1].contains("=") ? Rank.valueOf(parts[1].toUpperCase(Locale.ROOT)) : Rank.GRUNT;
        double at = 0;
        double side = 0;
        float speed = 0f;
        for (String part : parts) {
            String[] kv = part.split("=", 2);
            switch (kv.length == 2 ? kv[0] : "") {
                case "at" -> at = Double.parseDouble(kv[1]);
                case "side" -> side = Double.parseDouble(kv[1]);
                case "speed" -> speed = Float.parseFloat(kv[1]);
                default -> {
                }
            }
        }
        if (onStage && engine.isWaveReady()) {
            engine.nextWave();
        }
        GameWorld world = engine.getGameWorld();
        int scale = world.getBoard().scale();
        EnemyDefinition definition = world.getEnemyCatalog().get(id, rank);
        td.enemy.SpawnParameters spawn = td.enemy.SpawnParameters.of(0, definition.baseSpeed(), definition.baseHealth(),
                definition.price(), 1f, speed, new td.path.Vec2(at * scale, side * scale));
        world.enemies().add(new td.enemy.DefinedEnemyMob(definition, world, spawn, rank));
        System.out.println("OK put " + id + " " + rank + " at " + at + " side " + side + " speed " + speed
                + " (alive index " + (world.enemies().aliveCount() - 1) + ")");
    }

    /**
     * {@code follow <i> [w h]} | {@code follow off}: crops every frame to {@code w} by {@code h} cells (3 by 3 by default)
     * round the alive enemy {@code i}, where it is drawn between ticks, so it holds still in the picture while it walks.
     * It stays on that enemy once it dies.
     */
    private static void follow(String args) {
        if (args.equals("off")) {
            followed = null;
            System.out.println("OK follow off");
            return;
        }
        String[] parts = args.split("\\s+");
        int index = Integer.parseInt(parts[0]);
        List<EnemyMob> alive = java.util.Arrays.stream(engine.getGameWorld().enemies().getEnemies())
                .filter(mob -> !mob.isDead()).toList();
        if (index >= alive.size()) {
            System.out.println("ERROR follow " + index + ": " + alive.size() + " enemies are alive");
            return;
        }
        int scale = engine.getGameWorld().getBoard().scale();
        double w = parts.length > 2 ? Double.parseDouble(parts[1]) : 3;
        double h = parts.length > 2 ? Double.parseDouble(parts[2]) : 3;
        followed = alive.get(index);
        followSize = new int[] {(int) Math.round(w * scale), (int) Math.round(h * scale)};
        System.out.println("OK follow " + index + " (" + followSize[0] + "x" + followSize[1] + " board pixels)");
    }

    /** {@code click <i>}: alive enemy {@code i} clicked, as the player points it out to a Beacon's Spotlight. */
    private static void clickEnemy(String args) {
        int index = Integer.parseInt(args);
        List<EnemyMob> alive = java.util.Arrays.stream(engine.getGameWorld().enemies().getEnemies())
                .filter(mob -> !mob.isDead()).toList();
        if (index >= alive.size()) {
            System.out.println("ERROR click " + index + ": " + alive.size() + " enemies are alive");
            return;
        }
        EnemyMob enemy = alive.get(index);
        engine.requestEnemySelectionAt(Math.round((float) enemy.getX()), Math.round((float) enemy.getY()));
        engine.getGameWorld().enemySelection().applyRequest(engine.getGameWorld().enemies());
        System.out.println("OK click " + index);
    }

    /** {@code enemies}: a line per enemy, as the Driver's: alive index, id, rank, health, board pixel, effects, fate. */
    private static void enemies() {
        EnemyMob[] mobs = engine.getGameWorld().enemies().getEnemies();
        int alive = 0;
        for (EnemyMob mob : mobs) {
            td.enemy.EnemyInspection inspection = mob.accept(td.enemy.DefinedEnemyMob::inspect);
            System.out.println((mob.isDead() ? "-" : String.valueOf(alive++)) + " #" + mob.accept(td.enemy.DefinedEnemyMob::id)
                    + " " + mob.accept(m -> m.definition().id()) + " " + inspection.rank() + " hp " + inspection.health() + "/"
                    + inspection.maxHealth() + " at board px " + Math.round(mob.getX()) + "," + Math.round(mob.getY())
                    + " effects " + mob.activeEffectKinds() + " " + inspection.fate());
        }
        System.out.println("OK enemies " + mobs.length);
    }

    private static void setCredits(String arg) {
        GameWorld world = engine.getGameWorld();
        int target = Integer.parseInt(arg.trim());
        world.economy().apply(EconomyDelta.credits(target - world.economy().getCredits()));
        System.out.println("OK credits " + target);
    }

    private static void setLives(String arg) {
        GameWorld world = engine.getGameWorld();
        int target = Integer.parseInt(arg.trim());
        world.economy().apply(EconomyDelta.lives(target - world.economy().getLives()));
        System.out.println("OK lives " + target);
    }

    // Places through the real input surface (startPlacing + mouseClicked at the cell's pixel
    // centre), the same path TowerDefense's own mouse listener uses - not by reaching into engine state directly - so affordability/buildability are the
    // real rules, not reimplemented here. Range 0f: only used for the placement-preview
    // highlight radius, never the built tower's own stats (see TowerPlacement.start).
    private static void placeTower(String args) {
        String[] parts = args.split("\\s+");
        TowerFactory.Type type = TowerFactory.Type.valueOf(parts[0].toUpperCase(Locale.ROOT));
        int cellX = Integer.parseInt(parts[1]);
        int cellY = Integer.parseInt(parts[2]);
        int scale = engine.getGameWorld().getBoard().scale();

        engine.startPlacing(type, 0f);
        engine.mouseClicked(cellX * scale + scale / 2, cellY * scale + scale / 2);

        CellGrid grid = engine.cells();
        boolean placed = grid.at(cellX, cellY).hasTower();
        System.out.println((placed ? "OK place " : "FAILED place (unbuildable or unaffordable) ")
                + type + " at " + cellX + "," + cellY);
    }

    // Resolves the definition at `rank`, not the always-GRUNT catalog.get(id) overload - see the
    // fix applied to Driver.java's own spawnEnemy for why that distinction matters.
    private static void spawnEnemy(String args) {
        String[] parts = args.split("\\s+", 2);
        String id = parts[0];
        Rank rank = parts.length > 1 ? Rank.valueOf(parts[1].trim().toUpperCase()) : Rank.GRUNT;

        GameWorld world = engine.getGameWorld();
        EnemyCatalog catalog = world.getEnemyCatalog();
        EnemyDefinition definition = catalog.get(id, rank);
        EnemyMob mob = catalog.spawn(id, world, 0, definition.baseHealth(), definition.price(), rank);
        world.enemies().add(mob);
        System.out.println("OK spawn " + id + " at rank " + rank);
    }

    /** {@code script <wave script>}: spawns it on the path {@code path} last named, the first to begin with, as the dev panel's spawn box does, Grunt by default. */
    private static void spawnScript(String script) {
        GameWorld world = engine.getGameWorld();
        WaveContent content = WaveScript.parse(script, Rank.GRUNT, world.getEnemyCatalog());
        for (EnemyMob mob : new Wave(world, content, 1).withPath(path, 1f).spawn()) {
            world.enemies().add(mob);
        }
        System.out.println("OK script " + content.enemyCount() + " enemies");
    }

    /** {@code effect <kind> [ticks]}: puts the effect on every enemy, as a tower would. */
    private static void applyEffect(String args) {
        System.out.println(EffectCommand.apply(args, engine.getGameWorld().enemies().getEnemies()));
    }

    /** {@code zone <kind> <cellX> <cellY> [radiusCells=1] [ticks=200]}: a ground zone no tower owns. */
    private static void addZone(String args) {
        String[] parts = args.split("\s+");
        ZoneKind kind = ZoneKind.valueOf(parts[0].toUpperCase());
        int scale = engine.getGameWorld().getBoard().scale();
        double x = Integer.parseInt(parts[1]) * scale + scale / 2.0;
        double y = Integer.parseInt(parts[2]) * scale + scale / 2.0;
        float radius = (parts.length > 3 ? Float.parseFloat(parts[3]) : 1f) * scale;
        int ticks = parts.length > 4 ? Integer.parseInt(parts[4]) : 200;
        engine.getGameWorld().zones().add(switch (kind) {
            case JAMMING_FIELD -> Zone.jamming(x, y, radius, ticks, new DisruptionPenalty(0.4f, 0.8f), td.zone.ZoneOwner.nobody());
            case BLINDING_FIELD -> Zone.blinding(x, y, radius, ticks, DisruptionPenalty.blinding(0.75f), td.zone.ZoneOwner.nobody());
            default -> new Zone(kind, x, y, radius, ticks, td.zone.ZonePulse.of(100), td.zone.ZoneOwner.nobody());
        });
        System.out.println("OK zone " + kind);
    }

    private static void startWave() {
        if (!engine.isWaveReady()) {
            System.out.println("FAILED wave (not ready - already in progress)");
            return;
        }
        if (engine.getCurrentWaveIndex() >= engine.getWaveCount()) {
            System.out.println("FAILED wave (no more waves)");
            return;
        }
        engine.nextWave();
        System.out.println("OK wave " + engine.getCurrentWaveIndex());
    }

    private static void tick(int count) {
        for (int i = 0; i < count; i++) {
            gameTime++;
            engine.doTick(gameTime);
            if (numbersRenderer != null) {
                wallClock += 1 / (TickRate.TICKS_PER_SECOND * pace);
                numbersRenderer.buildFrame(gameTime, 1.0, wallClock);
            }
        }
        System.out.println("OK tick (gameTime=" + gameTime + ")" + numbersShown());
    }

    /**
     * Buys the named node for the tower at a cell, with every node and tier unlock it needs, through the real
     * mechanism, so its tier's XP must be met first (tick a fight, or {@code gates off}); a refusal prints why.
     */
    private static void upgradeTower(String args) {
        String[] parts = args.split("\s+", 3);
        Tower tower = engine.cells().at(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).tower().orElseThrow();
        String name = parts[2];
        UpgradeNode node = tower.upgradeTree().nodes().stream().filter(n -> n.displayName().equals(name))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("no node named " + name));
        var path = tower.upgradeTree().planPath(node, tower, engine.getGameWorld());
        if (tower.buyPath(node)) {
            System.out.println("OK upgrade " + name);
        } else {
            System.out.println("FAILED upgrade " + name + ": " + path.block().map(block -> block.at().displayName()
                    + " " + block.reason()).orElse("credits " + engine.getGameWorld().economy().getCredits()));
        }
    }

    /** {@code ready <x> <y>}: makes the abilities of the tower at a cell ready, as the dev panel does, so what it casts itself casts on its next turn. */
    private static void readyAbilities(String args) {
        String[] parts = args.split("\\s+");
        Tower tower = engine.cells().at(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).tower().orElseThrow();
        tower.readyAbilities();
        System.out.println("OK ready " + tower.abilities().size() + " abilities");
    }

    /**
     * {@code cast <tower> <x> <y> [<x2> <y2>]}: the player casts the spell of a tower type at a cell's middle, or along a
     * line from one cell's middle to another's; it lands on the next tick with enemies out.
     */
    private static void castSpell(String args) {
        String[] parts = args.split("\\s+");
        int scale = engine.getGameWorld().getBoard().scale();
        td.path.Vec2 at = new td.path.Vec2(Float.parseFloat(parts[1]) * scale + scale / 2f,
                Float.parseFloat(parts[2]) * scale + scale / 2f);
        td.spell.AimInput aim = parts.length > 4
                ? new td.spell.AimInput.Drawn(at, new td.path.Vec2(Float.parseFloat(parts[3]) * scale + scale / 2f,
                        Float.parseFloat(parts[4]) * scale + scale / 2f))
                : new td.spell.AimInput.AtPoint(at);
        engine.getGameWorld().spells().request(new td.spell.CastRequest(
                new td.spell.SpellSource.OfTower(td.tower.TowerFactory.Type.valueOf(parts[0].toUpperCase(Locale.ROOT))), 0, aim));
        System.out.println("OK cast " + args);
    }

    /** {@code tier <x> <y> <n>}: gives the tower at a cell the XP that opens tier {@code n}, so it looks and acts as one that earned it. */
    private static void openTier(String args) {
        String[] parts = args.split("\\s+");
        Tower tower = engine.cells().at(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).tower().orElseThrow();
        int tier = Integer.parseInt(parts[2]);
        int missing = tower.upgradeTree().tiers().get(tier).xp() - tower.experience().xp();
        if (missing > 0) {
            tower.earnXp(missing);
        }
        System.out.println("OK tier " + tower.upgradeTree().highestOpenTier(tower, engine.getGameWorld()));
    }

    /** {@code nodes <x> <y>}: the tower's nodes to buy, a line each: tier, name, its cluster or -, what it needs first or -. */
    private static void listNodes(String args) {
        String[] parts = args.split("\\s+");
        UpgradeTree tree = engine.cells().at(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).tower().orElseThrow()
                .upgradeTree();
        for (UpgradeNode node : tree.nodes()) {
            List<String> before = tree.pathTo(node).stream().filter(n -> !n.equals(node)).map(UpgradeNode::displayName).toList();
            System.out.println("NODE|" + node.tier() + "|" + node.displayName() + "|"
                    + tree.clusterOf(node).map(UpgradeCluster::name).orElse("-") + "|"
                    + (before.isEmpty() ? "-" : String.join(",", before)));
        }
        System.out.println("OK nodes " + tree.nodes().size());
    }

    // Starts placing a tower and points at a cell, so the render shows the placement highlight.
    private static void hoverPlace(String args) {
        String[] parts = args.split("\s+");
        int scale = engine.getGameWorld().getBoard().scale();
        engine.startPlacing(td.tower.TowerFactory.Type.valueOf(parts[0].toUpperCase(Locale.ROOT)), parts.length > 3 ? Float.parseFloat(parts[3]) : 0f);
        engine.highlightCell(Integer.parseInt(parts[1]) * scale + scale / 2, Integer.parseInt(parts[2]) * scale + scale / 2);
        System.out.println("OK hoverplace " + args);
    }

    /**
     * {@code aim <source> <x> <y> [<x2> <y2>]} or {@code aim off}: the spell of {@code source} (by its word,
     * {@code MORTAR} or {@code level.breach}) in the player's hand, aimed at that spot in cells, or drawn from the first
     * spot to the second.
     */
    private static void aim(String args) {
        String[] parts = args.split("\\s+");
        if (parts[0].equals("off")) {
            aiming = Optional.empty();
            System.out.println("OK aim off");
            return;
        }
        SpellSource source = SpellSource.ofWord(parts[0])
                .orElseThrow(() -> new IllegalArgumentException("no spell source " + parts[0]));
        int scale = engine.getGameWorld().getBoard().scale();
        Vec2 at = new Vec2(Double.parseDouble(parts[1]) * scale, Double.parseDouble(parts[2]) * scale);
        AimInput input = parts.length > 4
                ? new AimInput.Drawn(at, new Vec2(Double.parseDouble(parts[3]) * scale, Double.parseDouble(parts[4]) * scale))
                : new AimInput.AtPoint(at);
        aiming = Optional.of(new CastRequest(source, 0, input));
        System.out.println("OK aim " + args);
    }

    /** {@code select <x> <y>}: selects the tower at a cell, as a click on it does. */
    private static void selectTower(String args) {
        String[] parts = args.split("\\s+");
        int scale = engine.getGameWorld().getBoard().scale();
        engine.mouseClicked(Integer.parseInt(parts[0]) * scale + scale / 2, Integer.parseInt(parts[1]) * scale + scale / 2);
        System.out.println("OK select " + args);
    }

    /** {@code sell <x> <y>}: sells the tower at a cell; the next frame painted is the first of its leaving. */
    private static void sellTower(String args) {
        String[] parts = args.split("\\s+");
        engine.getGameWorld().towers().sell(engine.cells().at(Integer.parseInt(parts[0]), Integer.parseInt(parts[1])).tower()
                .orElseThrow());
        System.out.println("OK sell " + args);
    }

    /** {@code crit}: hits every enemy with a crit that takes next to nothing. */
    private static void critEnemies() {
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            mob.doDamage(new Damage(1, Damage.physical(1).type(), true));
        }
        System.out.println("OK crit");
    }

    /** {@code hurt <percent>}: hits every enemy, shields included, until no more than that share of its health is left. */
    private static void hurtEnemies(float share) {
        int held = 0;
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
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

    /** {@code jump <n>}: clears the board and makes round {@code n} (1-based) the next to send, as the dev panel's jump does. */
    private static void jumpToWave(int number) {
        int next = engine.requestJumpToWave(number);
        tick(1);
        System.out.println("OK jump (next wave " + next + ")");
    }

    /** {@code kill [id]}: kills every enemy, or every one of that id. */
    private static void killEnemies(String id) {
        for (EnemyMob mob : engine.getGameWorld().enemies().getEnemies()) {
            if (id.isEmpty() || mob.accept(body -> body.definition().id()).equals(id)) {
                mob.doDamage(Damage.physical(Integer.MAX_VALUE / 2));
            }
        }
        System.out.println("OK kill" + (id.isEmpty() ? "" : " " + id));
    }

    private static void render(String path) throws Exception {
        BoardRenderer boardRenderer = renderer();
        // alpha 1.0: this is always a snapshot exactly at gameTime (the last doTick that ran),
        // never mid-interpolation into a tick that hasn't happened.
        BufferedImage image = paint(boardRenderer, gameTime, 1.0);
        Film.png(new File(path), image);
        System.out.println("OK wrote " + path + " (" + image.getWidth() + "x" + image.getHeight() + ")");
    }

    /**
     * {@code record <path.gif> <ticks> [frames per tick] [frames=<dir>]}: plays that many ticks and paints every frame
     * between them, as the live board would at 1x, into a looping GIF and a strip of evenly picked frames beside it; with
     * {@code frames=}, every frame also as {@code <dir>/000.png, 001.png, ...}, the film {@code films.py} lays out.
     */
    private static void record(String args) throws Exception {
        String[] parts = args.split("\\s+");
        String path = parts[0];
        int ticks = Integer.parseInt(parts[1]);
        int perTick = parts.length > 2 && !parts[2].startsWith("frames=") ? Integer.parseInt(parts[2]) : 2;
        String frameDir = java.util.Arrays.stream(parts).filter(p -> p.startsWith("frames="))
                .map(p -> p.substring("frames=".length())).findFirst().orElse(null);
        BoardRenderer boardRenderer = renderer();
        List<BufferedImage> frames = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        filming = true;
        wallClock = Math.max(wallClock, gameTime / (double) TickRate.TICKS_PER_SECOND);
        // The board's dark sweeps in only over a board already seen without it.
        paint(boardRenderer, gameTime, 1.0);
        for (int t = 0; t < ticks; t++) {
            gameTime++;
            engine.doTick(gameTime);
            Standstill standstill = new Standstill(engine.getGameWorld().phaseTurn(), TurnLengths::seconds);
            // A turn runs on the wall clock, at the pace the GIF plays the ticks at.
            double step = 1.0 / (TickRate.TICKS_PER_SECOND * perTick);
            for (double now = 0; standstill.isOn(); now += step) {
                standstill.advance(now);
                frames.add(film(boardRenderer, gameTime, 1.0, step));
                labels.add(String.format(Locale.ROOT, "turn +%.2fs", now));
            }
            for (int f = 1; f <= perTick; f++) {
                double alpha = f / (double) perTick;
                frames.add(film(boardRenderer, gameTime, alpha, 1 / (TickRate.TICKS_PER_SECOND * pace * perTick)));
                labels.add(String.format(Locale.ROOT, "t%d %+.2fs", gameTime, (gameTime - 1 + alpha) / TickRate.TICKS_PER_SECOND));
            }
        }
        filming = false;
        int delayMillis = Math.round(1000 / (TickRate.TICKS_PER_SECOND * perTick));
        Film.gif(new File(path), frames, delayMillis);
        if (frameDir != null) {
            for (int i = 0; i < frames.size(); i++) {
                Film.png(new File(frameDir, String.format(Locale.ROOT, "%03d.png", i)), frames.get(i));
            }
        }
        String strip = path.replaceFirst("\\.gif$", "") + "-strip.png";
        Film.png(new File(strip), Film.strip(frames, labels, 18));
        System.out.println("OK recorded " + frames.size() + " frames to " + path + " and " + strip
                + " (gameTime=" + gameTime + ")");
    }

    /**
     * {@code ground [floor=RRGGBB] [motif=RRGGBB] [haze=0.4] [air=RRGGBB] [key=RRGGBB] [shadow=RRGGBB]}: reloads the
     * current level with its ground and light changed as given, to try a level's look before writing it down. Clears
     * the board, so give it before placing anything.
     */
    private static void tryGround(String args) {
        LevelDefinition level = new BuiltInLevelCatalog().levels().get(levelIndex);
        td.board.BoardGround ground = level.ground();
        td.board.BoardLight light = ground.light();
        int floor = ground.floorRgb();
        int motif = ground.motifRgb();
        float haze = ground.haze();
        int air = light.hazeRgb();
        int key = light.keyRgb();
        int shadow = light.shadowRgb();
        for (String pair : args.split("\\s+")) {
            String[] kv = pair.split("=");
            switch (kv[0]) {
                case "floor" -> floor = Integer.parseInt(kv[1], 16);
                case "motif" -> motif = Integer.parseInt(kv[1], 16);
                case "haze" -> haze = Float.parseFloat(kv[1]);
                case "air" -> air = Integer.parseInt(kv[1], 16);
                case "key" -> key = Integer.parseInt(kv[1], 16);
                case "shadow" -> shadow = Integer.parseInt(kv[1], 16);
                default -> throw new IllegalArgumentException("unknown ground key " + kv[0]);
            }
        }
        engine.loadLevel(level.withGround(td.board.BoardGround.of(floor, ground.motif(), motif)
                .withLight(td.board.BoardLight.of(key, shadow, air)).withHaze(haze)));
        painter = new Java2DFrameRenderer(PaintClock.none());
        gameTime = 0;
        System.out.println("OK ground " + args);
    }

    private static void setCrop(String args) {
        if (args.equals("off")) {
            crop = null;
            System.out.println("OK crop off");
            return;
        }
        String[] parts = args.split("\\s+");
        crop = new int[] {Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                Integer.parseInt(parts[3])};
        System.out.println("OK crop " + args + " (board pixels)");
    }

    /**
     * {@code numbers <off|auto|all> [word=value ...]}: damage numbers in that mode with those knobs. On, one renderer keeps
     * them from then on, and every tick builds a frame on it at a wall clock {@code pace} sets.
     */
    private static void numbers(String args) {
        String[] parts = args.split("\\s+", 2);
        td.ui.number.DamageNumberMode mode = td.ui.number.DamageNumberMode.named(parts[0])
                .orElseThrow(() -> new IllegalArgumentException("numbers off, auto or all"));
        if (mode == td.ui.number.DamageNumberMode.OFF) {
            if (numbersRenderer != null) {
                numbersRenderer.damageNumbers().setMode(mode);
                numbersRenderer.buildFrame(gameTime, 1.0, wallClock);
                numbersRenderer = null;
            }
            System.out.println("OK numbers off");
            return;
        }
        if (numbersRenderer == null) {
            numbersRenderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, () -> aiming, List::of, engine::getCurrentWaveIndex);
            wallClock = Math.max(wallClock, gameTime / (double) TickRate.TICKS_PER_SECOND);
        }
        td.ui.number.DamageNumberTuning tuning = td.ui.number.DamageNumberTuning.defaults();
        if (parts.length > 1) {
            switch (tuning.reading(parts[1])) {
                case td.ui.number.TuningReading.Read read -> tuning = read.tuning();
                case td.ui.number.TuningReading.Refused refused -> throw new IllegalArgumentException(refused.problem());
            }
        }
        numbersRenderer.damageNumbers().setMode(mode);
        numbersRenderer.damageNumbers().setTuning(tuning);
        numbersRenderer.buildFrame(gameTime, 1.0, wallClock);
        System.out.println("OK numbers " + mode.word() + " " + tuning.text());
    }

    /** {@code still <seconds>}: frames a sixtieth of a second apart with no tick, as a pause shows them. */
    private static void still(double seconds) {
        for (int frame = 0; frame < Math.round(seconds * 60); frame++) {
            wallClock += 1 / 60.0;
            if (numbersRenderer != null) {
                numbersRenderer.buildFrame(gameTime, 1.0, wallClock);
            }
        }
        System.out.println("OK still " + seconds + "s" + numbersShown());
    }

    private static String numbersShown() {
        return numbersRenderer == null ? "" : " numbers on screen " + numbersRenderer.damageNumbers().onScreen();
    }

    private static BoardRenderer renderer() {
        if (numbersRenderer != null) {
            numbersRenderer.setCellGridShown(cellGrid);
            return numbersRenderer;
        }
        BoardRenderer boardRenderer = new BoardRenderer(engine.getGameWorld(), engine::cellHighlight, () -> aiming, List::of, engine::getCurrentWaveIndex);
        boardRenderer.setCellGridShown(cellGrid);
        return boardRenderer;
    }

    /** The frame at {@code tick} and {@code alpha}, at the preview's zoom and crop, squinted if asked. */
    /** The frame {@code seconds} on, with as many paints before it as the live board has in that time: some pictures are laid over several. */
    private static BufferedImage film(BoardRenderer boardRenderer, int tick, double alpha, double seconds) {
        int paints = Math.max(1, (int) Math.round(seconds * PAINTS_PER_SECOND));
        for (int i = 1; i < paints; i++) {
            wallClock += seconds / paints;
            paint(boardRenderer, tick, alpha);
        }
        wallClock += seconds / paints;
        return paint(boardRenderer, tick, alpha);
    }

    private static BufferedImage paint(BoardRenderer boardRenderer, int tick, double alpha) {
        double animationSeconds = filming || numbersRenderer != null ? wallClock : (tick - 1 + alpha) / TickRate.TICKS_PER_SECOND;
        engine.getGameWorld().towers().noteDepartures(animationSeconds);
        RenderFrame frame = boardRenderer.buildFrame(tick, alpha, animationSeconds);
        double x = crop == null ? 0 : crop[0];
        double y = crop == null ? 0 : crop[1];
        int w = crop == null ? frame.maxX() : crop[2];
        int h = crop == null ? frame.maxY() : crop[3];
        if (crop == null) {
            y = -Headroom.pixels(frame.scale());
            h += Headroom.pixels(frame.scale());
        }
        if (followed != null) {
            w = followSize[0];
            h = followSize[1];
            double[] at = followed.accept(mob -> new double[] {
                    mob.appearance().prevX() + (mob.getX() - mob.appearance().prevX()) * alpha,
                    mob.appearance().prevY() + (mob.getY() - mob.appearance().prevY()) * alpha});
            x = at[0] - w / 2.0;
            y = at[1] - h / 2.0;
        }
        BufferedImage image = new BufferedImage((int) Math.ceil(w * zoom), (int) Math.ceil(h * zoom),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.scale(zoom, zoom);
        g2.translate(-x, -y);
        if (filming) {
            painter.paintBoard(g2, frame);
        } else {
            painter.paint(g2, frame);
        }
        g2.dispose();
        return squint ? Film.squint(image, zoom) : image;
    }

    private static void state() {
        GameWorld world = engine.getGameWorld();
        System.out.println("gameTime=" + gameTime
                + " wave=" + engine.getCurrentWaveIndex() + "/" + engine.getWaveCount()
                + " waveReady=" + engine.isWaveReady()
                + " credits=" + world.economy().getCredits()
                + " lives=" + world.economy().getLives()
                + " score=" + world.economy().getScore()
                + " enemiesAlive=" + world.enemies().aliveCount()
                + " towers=" + world.towers().all().size()
                + " projectiles=" + world.projectiles().getProjectiles().size());
    }
}
