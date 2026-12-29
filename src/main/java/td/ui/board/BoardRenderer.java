package td.ui.board;

import td.board.BoardGeometry;
import td.cell.CellHighlight;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.projectile.Projectile;
import td.spell.CastRequest;
import td.stat.StatWording;
import td.tower.Tower;
import td.tower.burst.HexHold;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.number.DamageNumbers;
import td.ui.render.BoardDraw;
import td.ui.render.BoardReadouts;
import td.ui.render.CellDraw;
import td.ui.render.InfoSheet;
import td.ui.render.PlacedDraw;
import td.ui.render.RenderFrame;
import td.ui.render.Scenery;
import td.ui.render.TowerGroundDraw;
import td.ui.render.TowerShadowDraw;
import td.ui.render.TowerSheet;
import td.ui.render.TowerSpriteDraw;
import td.ui.render.UpgradeArrowDraw;
import td.ui.render.ZonePatchDraw;
import td.ui.sheet.EnemyStatText;
import td.ui.sheet.TowerSheetCache;
import td.ui.sheet.TowerSheetText;
import td.ui.tower.ProjectileFrameBuilder;
import td.ui.tower.ScorchFrameBuilder;
import td.ui.tower.TowerEffectFrameBuilder;
import td.ui.tower.TowerHoldFrameBuilder;
import td.ui.tower.TowerSelection;
import td.ui.tower.TowerSpriteFrameBuilder;
import td.ui.tower.ZoneFrameBuilder;
import td.world.GameWorld;
import td.world.LoadedLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Describes one frame of the board as an AWT-free {@link RenderFrame}, owning the dispatch to each
 * per-object builder. Drawing pixels is the backend's job.
 * <p>
 * Takes the whole {@link GameWorld}, since it draws everything on the board, but never the engine.
 * Reads {@link GameWorld#level()} once per frame, so a frame cannot mix two levels.
 */
public final class BoardRenderer {

    private final GameWorld world;
    private final Supplier<CellHighlight> highlight;
    private final HeldAim aim;
    private final Supplier<List<HexHold>> towerlessHexes;
    private final IntSupplier roundsSent;
    private final EnemyStatText.LiveCache enemySheetCache = new EnemyStatText.LiveCache();
    private final TowerSheetCache sheetCache = new TowerSheetCache();
    private final BoardLightClock lightClock = new BoardLightClock();
    private final BoardDarkClock darkClock = new BoardDarkClock();
    private final DamageNumbers damageNumbers;

    private final LaneFrameBuilder lanes = new LaneFrameBuilder();
    private volatile boolean cellGridShown;
    private volatile BoardReadouts readouts = BoardReadouts.ON;

    /**
     * {@code aiming} is the cast the spell in the player's hand would ask for, {@code towerlessHexes} the hexes laid with
     * no Hexer behind them, and {@code roundsSent} how many of the level's rounds have been sent, all read on the frame's
     * thread.
     */
    public BoardRenderer(GameWorld world, Supplier<CellHighlight> highlight, Supplier<Optional<CastRequest>> aiming,
            Supplier<List<HexHold>> towerlessHexes, IntSupplier roundsSent) {
        this.world = world;
        this.highlight = highlight;
        this.aim = new HeldAim(world.spells(), aiming);
        this.towerlessHexes = towerlessHexes;
        this.roundsSent = roundsSent;
        this.damageNumbers = new DamageNumbers(world.hitFeed());
    }

    /** The damage numbers over the board: Off until the mode is set, so a renderer that is not the game's never shows them. */
    public DamageNumbers damageNumbers() {
        return this.damageNumbers;
    }

    /** Set from the EDT; the next frame built carries the grid, or drops it. */
    public void setCellGridShown(boolean shown) {
        this.cellGridShown = shown;
    }

    /** Set from the EDT; the next frame built draws the enemies' belts and the towers' gauges as it says. */
    public void setReadouts(BoardReadouts readouts) {
        this.readouts = readouts;
    }

    public RenderFrame buildFrame(int gameTime, double interpolationAlpha, double animationSeconds) {
        return this.buildFrame(gameTime, interpolationAlpha, animationSeconds, Optional.empty());
    }

    /** A frame that also carries {@code inspection}'s text and rings the selected enemy. */
    public RenderFrame buildFrame(int gameTime, double interpolationAlpha, double animationSeconds,
            Optional<EnemyInspection> inspection) {
        LoadedLevel level = this.world.level();
        BoardReadouts shown = this.readouts;
        // Read once, and before the sold ones: a sale lists its departure first, so no frame misses a tower.
        List<Tower> towers = this.world.towers().all();

        List<CellDraw> cells = new ArrayList<>();
        CellHighlight highlight = this.highlight.get();
        TowerSelection selection = TowerSelection.of(highlight, level.board().scale());
        CellDraw highlighted = CellFrameBuilder.build(highlight, level.cells(), this.world.economy());
        List<PlacedDraw> refused = List.of();
        if (highlighted != null) {
            cells.add(highlighted);
            refused = CellFrameBuilder.refusal(highlighted, level.board().scale());
        }

        EnemyMob[] enemies = this.world.enemies().getEnemies();
        Scenery standing = this.lanes.standing(level, enemies, this.world.waves().clock(), this.roundsSent.getAsInt());
        TowerSpriteFrameBuilder spriteFrameBuilder = new TowerSpriteFrameBuilder(this.world, selection, gameTime,
                interpolationAlpha, animationSeconds);
        TowerEffectFrameBuilder effectFrameBuilder = new TowerEffectFrameBuilder(this.world, gameTime,
                interpolationAlpha, animationSeconds, standing.underpasses());
        for (Tower tower : towers) {
            tower.accept(spriteFrameBuilder);
            effectFrameBuilder.add(tower);
            if (shown.shows(selection.isOn(tower))) {
                effectFrameBuilder.addGauge(tower);
            }
        }
        effectFrameBuilder.addTowerlessHexes(this.towerlessHexes.get());

        LaneFrameBuilder.Lanes lanes = this.lanes.build(level, enemies, this.world.waves().clock(), this.roundsSent.getAsInt(),
                effectFrameBuilder.alarmSounds() ? this.world.watches().exits()::lastHeld : LaneFrameBuilder.NO_LANE, gameTime,
                interpolationAlpha, animationSeconds);

        // What burns is known only once every tower is: the enemies are visited after them.
        List<ZonePatchDraw> zones = ZoneFrameBuilder.build(this.world, gameTime, interpolationAlpha, animationSeconds);
        Optional<EnemyMob> selected = inspection.isPresent() ? this.world.enemySelection().selectedAlive() : Optional.empty();
        EnemyFrameBuilder enemyFrameBuilder = new EnemyFrameBuilder(gameTime, interpolationAlpha, selected,
                selection.focusAmong(towers), animationSeconds, effectFrameBuilder.heat(),
                EnemyFrameBuilder.AuraBreaths.of(enemies, selected, gameTime, interpolationAlpha, animationSeconds),
                effectFrameBuilder.hexMarks(), shown, effectFrameBuilder.runeMarks(), this.lanes.bossGround(level, lanes),
                standing.underpasses(), LevelSpellFrameBuilder.drenching(this.world.levelSpells().marks(), level.board(), gameTime, interpolationAlpha));
        for (EnemyMob enemy : enemies) {
            enemy.accept(enemyFrameBuilder);
        }

        ProjectileFrameBuilder projectileFrameBuilder = new ProjectileFrameBuilder(gameTime, interpolationAlpha,
                level.board().scale(), effectFrameBuilder.launches(), effectFrameBuilder.mouths());
        for (Projectile projectile : this.world.projectiles().getProjectiles()) {
            projectileFrameBuilder.add(projectile);
        }

        BoardGeometry board = level.board();
        Optional<InfoSheet> enemySheet = inspection
                .map(found -> this.enemySheetCache.live(found, new StatWording(board.scale())));

        Optional<TowerSheet> towerSheet = selection.among(towers)
                .map(tower -> new TowerSheet(tower.getX(), tower.getY(), TowerSheetText.status(TowerSheetText.liveInspection(tower),
                        this.sheetCache, OptionalLong.of(this.world.damageTally().mix().total()))));

        List<TowerSpriteDraw> sprites = spriteFrameBuilder.build();
        List<PlacedDraw> numbers = this.damageNumbers.placed(board.scale(), interpolationAlpha, animationSeconds);
        List<PlacedDraw> aim = this.aim.build(highlight, level, lanes.plan().isOpened(), interpolationAlpha, animationSeconds);
        aim = withLevelSpells(aim, LevelSpellFrameBuilder.of(this.world.levelSpells().marks(), level, enemies, standing.underpasses(),
                lanes.plan().isOpened(), gameTime, interpolationAlpha));
        aim = withLevelSpells(aim, refused);
        List<PlacedDraw> scorched = new ArrayList<>();
        ScorchFrameBuilder.place(this.world.zones(), sprites, board.scale(), interpolationAlpha, animationSeconds, scorched);
        List<BoardDraw> scene = scene(board.scale(), sprites, enemyFrameBuilder.placed(sprites, board.scale()), zones,
                effectFrameBuilder.build(), spriteFrameBuilder.worn(), lanes.placed(), spriteFrameBuilder.departures(),
                projectileFrameBuilder.placed(), numbers, aim, scorched,
                LevelSpellFrameBuilder.passed(standing, this.world.levelSpells().marks(), board, gameTime, interpolationAlpha));
        return new RenderFrame(board.scale(), board.maxX(), board.maxY(), cells, zones,
                lanes.markers(), scene,
                enemySheet, towerSheet, CellFrameBuilder.grid(level.cells(), this.cellGridShown), level.ground(),
                shadowsOf(sprites), this.lightClock.next(effectFrameBuilder.nukeFlashes(), animationSeconds),
                effectFrameBuilder.thump(),
                this.darkClock.next(enemies, level.ground(), lanes.turned(), gameTime, animationSeconds),
                lanes.plan());
    }

    /** {@code aim} and {@code held}, what the player's spells show, as one list. */
    private static List<PlacedDraw> withLevelSpells(List<PlacedDraw> aim, List<PlacedDraw> held) {
        if (held.isEmpty()) {
            return aim;
        }
        List<PlacedDraw> both = new ArrayList<>(aim);
        both.addAll(held);
        return both;
    }

    /**
     * Everything over the ground in paint order. Within a height and a foot, what is added first is painted first: what
     * stands on the place before all that stands on its row, a tower's ground before an enemy's ring, an enemy before what
     * a tower does to it, a tower before what moves at it.
     */
    private static List<BoardDraw> scene(int scale, List<TowerSpriteDraw> sprites, List<PlacedDraw> enemies,
            List<ZonePatchDraw> zones, List<PlacedDraw> effects, List<PlacedDraw> worn, List<PlacedDraw> signals,
            List<PlacedDraw> departures,
            List<PlacedDraw> projectiles, List<PlacedDraw> numbers, List<PlacedDraw> aim, List<PlacedDraw> scorched,
            List<PlacedDraw> standing) {
        List<PlacedDraw> placed = new ArrayList<>(standing.size() + sprites.size() * 3 + enemies.size() + effects.size()
                + departures.size() + projectiles.size() + numbers.size());
        if (!standing.isEmpty()) {
            placed.addAll(standing);
        }
        for (TowerSpriteDraw sprite : sprites) {
            if (sprite.selected() || !sprite.settled()) {
                placed.add(PlacedDraw.of(new TowerGroundDraw(sprite, !sprite.settled()), sprite.centerY()));
            }
        }
        placed.addAll(enemies);
        // under what is built in its cell while it still leaves
        placed.addAll(departures);
        for (TowerSpriteDraw sprite : sprites) {
            TowerHoldFrameBuilder.add(sprite, placed);
            if (sprite.upgradeReady()) {
                placed.add(PlacedDraw.of(new UpgradeArrowDraw(sprite), sprite.centerY()));
            }
        }
        ZoneFrameBuilder.placeStanding(zones, sprites, scale, placed);
        placed.addAll(scorched);
        placed.addAll(effects);
        placed.addAll(worn);
        placed.addAll(signals);
        placed.addAll(projectiles);
        placed.addAll(numbers);
        placed.addAll(aim);
        return PlacedDraw.inOrder(placed);
    }

    /** The settled towers' shadows, which the painter lays once into its kept picture of the ground. */
    private static List<TowerShadowDraw> shadowsOf(List<TowerSpriteDraw> sprites) {
        return sprites.stream().filter(TowerSpriteDraw::settled).map(TowerShadowDraw::of).toList();
    }
}
