package td;

import td.board.BoardGeometry;
import td.cell.Cell;
import td.cell.CellGrid;
import td.economy.EconomyDelta;
import td.path.Point;
import td.save.BreachSave;
import td.save.GameSave;
import td.save.MagazineLoad;
import td.save.RoundHistory;
import td.save.SpellsSave;
import td.save.TowerSave;
import td.spell.LevelSpellSet;
import td.spell.SpellSource;
import td.tower.BuiltTowers;
import td.tower.Tower;
import td.tower.TowerRecord;
import td.tower.mortar.Magazine;
import td.tower.mortar.MortarTower;
import td.tower.upgrade.UpgradeNode;
import td.world.GameWorld;
import td.world.LoadedLevel;
import td.world.PlaytestRules;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Takes the game on the board into a {@link GameSave} and puts one back: the two directions of one format, kept
 * together so that what is saved is what is restored. The round and the luck are the engine's; this owns the board,
 * the towers and the economy.
 */
final class GameRestorer {

    /** Enough for a saved game's towers and upgrades, whatever they cost; the saved credits replace it after. */
    private static final int REBUILD_CREDITS = 1_000_000_000;

    private final GameWorld gameWorld;
    private final TowerPlacement placement;

    GameRestorer(GameWorld gameWorld, TowerPlacement placement) {
        this.gameWorld = gameWorld;
        this.placement = placement;
    }

    /** The board's game as {@code round} and {@code seed} stand, on level {@code levelName}. */
    GameSave save(String levelName, RoundState round, long seed) {
        BoardGeometry board = this.gameWorld.getBoard();
        BuiltTowers everBuilt = this.gameWorld.towers().built();
        List<Tower> built = everBuilt.standing();
        List<TowerSave> towers = built.stream()
                .map(tower -> saveOf(board, tower))
                .toList();
        List<MagazineLoad> magazines = built.stream()
                .flatMap(mortar -> MortarTower.magazineOf(mortar).stream()
                        .map(magazine -> new MagazineLoad(cellOf(board, mortar), magazine.shells(), magazine.lastFired())))
                .toList();
        return GameSave.of(levelName, round.wave() + 1, this.gameWorld.economy().state(), towers)
                .withSeed(seed)
                .withHistory(new RoundHistory(round.leaked(), round.bonusesPaid()))
                .withDamage(this.gameWorld.damageTally().count())
                .withSold(everBuilt.sold())
                .withBosses(this.gameWorld.enemies().bossLog().rows())
                .withSpells(new SpellsSave(this.gameWorld.spells().stock(), this.gameWorld.spells().slots().stream().map(SpellSource::word).toList()))
                .withMagazines(magazines)
                .withBreaches(breachesOf(this.gameWorld.level()));
    }

    private static List<BreachSave> breachesOf(LoadedLevel level) {
        return IntStream.range(0, level.pathCount()).boxed()
                .flatMap(lane -> level.laneAt(lane).breaches().stream().map(breach -> new BreachSave(lane, breach)))
                .toList();
    }

    private static TowerSave saveOf(BoardGeometry board, Tower tower) {
        TowerRecord record = tower.record();
        return TowerSave.of(tower.getType(), cellOf(board, tower),
                tower.upgrades().owned().stream().map(UpgradeNode::id).toList(), record.tally())
                .withPaid(record.paid()).withUse(record.use());
    }

    private static Point cellOf(BoardGeometry board, Tower tower) {
        return new Point(board.cellX(tower.getX()), board.cellY(tower.getY()));
    }

    /**
     * Puts the spell bar's slots back in their order, with {@code roundsDone} rounds over; a word that names no spell,
     * or a spell of a level's own the level doesn't give, is a problem.
     */
    private List<RestoreProblem> restoreSpells(SpellsSave saved, int roundsDone) {
        List<SpellSource> slots = new ArrayList<>();
        List<RestoreProblem> missing = new ArrayList<>();
        LevelSpellSet offered = this.gameWorld.level().spells();
        saved.slots().forEach(word -> SpellSource.ofWord(word).ifPresentOrElse(source -> {
            if (source.offeredBy(offered)) {
                slots.add(source);
            } else {
                missing.add(new RestoreProblem.NoSuchLevelSpell(word));
            }
        }, () -> missing.add(new RestoreProblem.NoSuchSpell(word))));
        this.gameWorld.spells().restore(slots, saved.stock(), roundsDone);
        return missing;
    }

    /**
     * Puts {@code save}'s walls, towers, economy and what was counted so far on a board emptied for it. The towers are
     * rebuilt in the order they were built, own their upgrades whatever the gates, and record what the save says they were
     * bought for.
     *
     * @return what could not be rebuilt, in the save's order; empty once all of it is back
     */
    List<RestoreProblem> restore(GameSave save) {
        this.gameWorld.damageTally().restore(save.damage());
        this.gameWorld.towers().restoreSold(save.sold());
        this.gameWorld.enemies().bossLog().restore(save.bosses());
        PlaytestRules rules = this.gameWorld.playtestRules();
        boolean gatesIgnored = rules.upgradeGatesIgnored();
        rules.setUpgradeGatesIgnored(true);
        this.gameWorld.economy().startEconomy(REBUILD_CREDITS, save.economy().lives());
        List<RestoreProblem> missing = this.breach(save.breaches());
        try {
            missing.addAll(save.towers().stream().flatMap(saved -> this.rebuild(saved).stream()).toList());
        } finally {
            rules.setUpgradeGatesIgnored(gatesIgnored);
        }
        save.magazines().forEach(magazine -> this.reload(magazine).ifPresent(missing::add));
        missing.addAll(this.restoreSpells(save.spells(), save.nextWave() - 1));
        this.gameWorld.economy().startEconomy(save.economy().credits(), save.economy().lives());
        this.gameWorld.economy().apply(EconomyDelta.score(save.economy().score()));
        return List.copyOf(missing);
    }

    /**
     * Puts every wall of the level up but those of {@code breaches}, every lane running forward, as no save holds a lane
     * turned over; returns what of them the level hasn't got.
     */
    private List<RestoreProblem> breach(List<BreachSave> breaches) {
        List<RestoreProblem> missing = new ArrayList<>();
        LoadedLevel level = this.gameWorld.level().withEveryLane(lane -> lane.whole().forward());
        for (BreachSave saved : breaches) {
            int wall = saved.breach().wall();
            if (saved.lane() < level.pathCount() && wall < level.laneAt(saved.lane()).shortcuts().size()) {
                level = level.withLane(saved.lane(), level.laneAt(saved.lane()).opened(saved.breach()));
            } else {
                missing.add(new RestoreProblem.NoSuchWall(saved.lane(), wall));
            }
        }
        this.gameWorld.installLevel(level);
        return missing;
    }

    /** Loads a rebuilt Mortar's magazine as it was saved; names the magazine if it could not be. */
    private Optional<RestoreProblem> reload(MagazineLoad saved) {
        boolean loaded = towerOn(this.gameWorld.cells(), saved.mortar())
                .filter(tower -> MortarTower.loadMagazine(tower, new Magazine(saved.shells(), saved.lastFired())))
                .isPresent();
        return loaded ? Optional.empty() : Optional.of(new RestoreProblem.MagazineNotLoaded(saved.mortar()));
    }

    private static Optional<Tower> towerOn(CellGrid grid, Point cell) {
        return grid.contains(cell.x(), cell.y()) ? grid.at(cell.x(), cell.y()).tower() : Optional.empty();
    }

    /** Builds {@code saved} again with its upgrades; returns what of it could not be. */
    private List<RestoreProblem> rebuild(TowerSave saved) {
        int scale = this.gameWorld.getBoard().scale();
        Point at = saved.cell();
        if (!this.gameWorld.cells().contains(at.x(), at.y())) {
            return List.of(new RestoreProblem.OffTheBoard(saved.type(), at));
        }
        Cell cell = this.gameWorld.cells().at(at.x(), at.y());
        if (cell.hasTower()) {
            return List.of(new RestoreProblem.CellTaken(saved.type(), at));
        }
        this.placement.startRebuilding(saved.type(), saved.paid());
        this.placement.mouseClicked(at.x() * scale + scale / 2, at.y() * scale + scale / 2);
        return cell.tower()
                .map(tower -> this.upgradeAndRecord(tower, saved))
                .orElseGet(() -> List.of(new RestoreProblem.CellUnbuildable(saved.type(), at)));
    }

    /** Buys {@code saved}'s upgrades on its rebuilt {@code tower} and gives it the saved record. */
    private List<RestoreProblem> upgradeAndRecord(Tower tower, TowerSave saved) {
        List<RestoreProblem> missing = new ArrayList<>();
        for (String id : saved.nodes()) {
            tower.upgradeTree().node(id).ifPresentOrElse(node -> {
                if (!tower.buyUpgrade(node)) {
                    missing.add(new RestoreProblem.UpgradeNotOnOffer(saved.type(), saved.cell(), id));
                }
            }, () -> missing.add(new RestoreProblem.NoSuchUpgrade(saved.type(), saved.cell(), id)));
        }
        tower.restore(saved.tally(), saved.use());
        return missing;
    }
}
