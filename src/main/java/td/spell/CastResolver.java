package td.spell;

import td.board.BoardGeometry;
import td.cell.CellHighlight;
import td.enemy.EnemyRegistry;
import td.enemy.EnemySelection;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Who casts a spell the player asked for, and on what: the level's own spell, or the ready tower of its source, the
 * selected one first, then the one ready longest, then the one built first; and the aim the player's input makes on
 * the board now.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class CastResolver {

    private static final Comparator<Ranked> CAST_ORDER = Comparator.comparing(Ranked::selected).reversed()
            .thenComparingInt(ranked -> ranked.ready().offer().readySince()).thenComparingInt(Ranked::built);

    private final TowerRoster towers;
    private final UnitSnap snap;
    private final EnemySelection enemySelection;
    private final Supplier<BoardGeometry> board;
    private final Function<LevelSpell, SpellCaster> levelSpells;

    CastResolver(TowerRoster towers, EnemyRegistry enemies, EnemySelection enemySelection,
                 Supplier<BoardGeometry> board, Function<LevelSpell, SpellCaster> levelSpells) {
        this.towers = towers;
        this.snap = new UnitSnap(enemies, towers, board);
        this.enemySelection = enemySelection;
        this.board = board;
        this.levelSpells = levelSpells;
    }

    /** The ready tower that casts {@code cast}, and its aim, if a ready tower and an aim on the board are there. */
    Optional<Resolved> resolve(CastRequest cast, CellHighlight selection) {
        List<Ready> ready = this.ready(cast.source(), selection);
        if (ready.isEmpty()) {
            return Optional.empty();
        }
        Ready caster = ready.get(Math.floorMod(cast.skip(), ready.size()));
        return this.aimOf(cast.aim(), caster, selection)
                .map(aim -> new Resolved(caster.tower(), caster.caster(), caster.offer(), aim));
    }

    /** The casters of {@code source} that are ready, in the order they cast: the level's, or its towers'. */
    List<Ready> ready(SpellSource source, CellHighlight selection) {
        return switch (source) {
            case SpellSource.OfLevel level -> {
                SpellCaster caster = this.levelSpells.apply(level.spell());
                yield caster.ready() ? List.of(new Ready(Optional.empty(), caster, caster.offer())) : List.of();
            }
            case SpellSource.OfTower _ -> this.readyTowers(source, selection);
        };
    }

    /** The ready towers of {@code source}, in casting order; with none ready, it builds nothing. */
    private List<Ready> readyTowers(SpellSource source, CellHighlight selection) {
        List<Tower> all = this.towers.all();
        int first = 0;
        while (first < all.size() && !(source.castBy(all.get(first)) && all.get(first).spellReady())) {
            first++;
        }
        if (first == all.size()) {
            return List.of();
        }
        int scale = this.board.get().scale();
        List<Ranked> ready = new ArrayList<>();
        for (int built = first; built < all.size(); built++) {
            Tower tower = all.get(built);
            int order = built;
            if (source.castBy(tower) && tower.spellReady()) {
                tower.spellCaster().ifPresent(caster -> ready.add(new Ranked(new Ready(Optional.of(tower), caster,
                        caster.offer()), selection.selects(tower, scale), order)));
            }
        }
        return ready.stream().sorted(CAST_ORDER).map(Ranked::ready).toList();
    }

    /** The level's spell of {@code source}, or its tower that is ready soonest, the first built on a tie. */
    Optional<SpellCaster> anyCaster(SpellSource source) {
        return switch (source) {
            case SpellSource.OfLevel level -> Optional.of(this.levelSpells.apply(level.spell()));
            case SpellSource.OfTower _ -> this.soonestReady(source);
        };
    }

    /** Asked on every pulse while none is ready: each tower's offer is read once. */
    private Optional<SpellCaster> soonestReady(SpellSource source) {
        Optional<SpellCaster> soonest = Optional.empty();
        int fewest = Integer.MAX_VALUE;
        for (Tower tower : this.towers.all()) {
            Optional<SpellCaster> caster = source.castBy(tower) ? tower.spellCaster() : Optional.empty();
            int left = caster.map(held -> held.offer().left().remainingTicks()).orElse(Integer.MAX_VALUE);
            if (left < fewest) {
                soonest = caster;
                fewest = left;
            }
        }
        return soonest;
    }

    /**
     * What is selected now, as a spell aimed as {@code shape} takes it: the enemy selected, alive, or for a spell that
     * takes a tower too, the tower {@code selection} selects.
     */
    Optional<SpellAim> onSelection(AimShape shape, CellHighlight selection) {
        Optional<SpellAim> enemy = this.enemySelection.selectedAlive().map(SpellAim::on);
        if (enemy.isPresent() || shape != AimShape.UNIT) {
            return enemy;
        }
        int scale = this.board.get().scale();
        return this.towers.all().stream().filter(tower -> selection.selects(tower, scale)).findFirst()
                .map(tower -> SpellAim.at(new Vec2(tower.getX(), tower.getY())));
    }

    /** The aim {@code input} makes for the spell {@code caster} casts, if it is on the board. */
    private Optional<SpellAim> aimOf(AimInput input, Ready caster, CellHighlight selection) {
        AimShape shape = caster.offer().shape();
        BoardGeometry on = this.board.get();
        return switch (input) {
            case AimInput.None _ -> shape == AimShape.GLOBAL ? Optional.of(SpellAim.at(new Vec2(0, 0)))
                    : Optional.empty();
            case AimInput.AtSelection _ -> this.onSelection(shape, selection);
            case AimInput.AtPoint point -> on.containsPoint(point.at().x(), point.at().y())
                    ? Optional.of(this.pointed(point.at(), caster)) : Optional.empty();
            case AimInput.Drawn drawn -> on.containsPoint(drawn.from().x(), drawn.from().y())
                    ? Optional.of(shape == AimShape.LINE_FREE ? SpellAim.drawn(drawn.from(), drawn.to())
                    : this.pointed(drawn.to(), caster)) : Optional.empty();
        };
    }

    /** An aim at {@code at}: a spell that takes one unit takes the one near it. */
    private SpellAim pointed(Vec2 at, Ready caster) {
        AimShape shape = caster.offer().shape();
        return shape.takesOneUnit() ? this.snap.at(at, shape, caster.caster()) : SpellAim.at(at);
    }

    /** A cast resolved: the tower that casts it, none for the level's, its spell, what that offered, and the aim. */
    record Resolved(Optional<Tower> tower, SpellCaster caster, SpellOffer offer, SpellAim aim) {
    }

    /**
     * A ready caster, as read once, and what it offered: a tower's, or the level's with no tower.
     */
    record Ready(Optional<Tower> tower, SpellCaster caster, SpellOffer offer) {
    }

    private record Ranked(Ready ready, boolean selected, int built) {
    }
}
