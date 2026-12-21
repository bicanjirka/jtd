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
import java.util.function.Supplier;

/**
 * Who casts a spell the player asked for, and on what: the ready tower of its source, the selected one first, then the
 * one ready longest, then the one built first; and the aim the player's input makes on the board now.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class CastResolver {

    private static final Comparator<Ranked> CAST_ORDER = Comparator.comparing(Ranked::selected).reversed()
            .thenComparingInt(Ranked::readySince).thenComparingInt(Ranked::built);

    private final TowerRoster towers;
    private final EnemyRegistry enemies;
    private final EnemySelection enemySelection;
    private final Supplier<BoardGeometry> board;

    CastResolver(TowerRoster towers, EnemyRegistry enemies, EnemySelection enemySelection,
                 Supplier<BoardGeometry> board) {
        this.towers = towers;
        this.enemies = enemies;
        this.enemySelection = enemySelection;
        this.board = board;
    }

    /** The ready tower that casts {@code cast}, and its aim, if a ready tower and an aim on the board are there. */
    Optional<Resolved> resolve(CastRequest cast, CellHighlight selection) {
        List<Tower> ready = this.readyTowers(cast.source(), selection);
        if (ready.isEmpty()) {
            return Optional.empty();
        }
        Tower tower = ready.get(Math.floorMod(cast.skip(), ready.size()));
        SpellCaster caster = tower.spellCaster().orElseThrow();
        return this.aimOf(cast.aim(), caster.offer().shape()).map(aim -> new Resolved(tower, caster, aim));
    }

    /** The towers of {@code source} with a charge ready, in the order they cast. */
    List<Tower> readyTowers(SpellSource source, CellHighlight selection) {
        List<Tower> all = this.towers.all();
        int scale = this.board.get().scale();
        List<Ranked> ready = new ArrayList<>();
        for (int built = 0; built < all.size(); built++) {
            Tower tower = all.get(built);
            if (!source.castBy(tower)) {
                continue;
            }
            Optional<SpellOffer> offer = tower.spellCaster().map(SpellCaster::offer).filter(SpellOffer::ready);
            if (offer.isPresent()) {
                ready.add(new Ranked(tower, selection.selects(tower, scale), offer.get().readySince(), built));
            }
        }
        return ready.stream().sorted(CAST_ORDER).map(Ranked::tower).toList();
    }

    /** The first tower of {@code source} that owns its spell, ready or not. */
    Optional<SpellCaster> anyCaster(SpellSource source) {
        return this.towers.all().stream().filter(source::castBy).flatMap(tower -> tower.spellCaster().stream())
                .findFirst();
    }

    /** The enemy selected now, alive. */
    Optional<SpellAim> onSelection() {
        return this.enemySelection.selectedAlive().map(SpellAim::on);
    }

    /** The aim {@code input} makes for a spell of {@code shape}, if it is on the board. */
    private Optional<SpellAim> aimOf(AimInput input, AimShape shape) {
        BoardGeometry on = this.board.get();
        return switch (input) {
            case AimInput.None _ -> shape == AimShape.GLOBAL ? Optional.of(SpellAim.at(new Vec2(0, 0)))
                    : Optional.empty();
            case AimInput.AtSelection _ -> this.onSelection();
            case AimInput.AtPoint point -> on.containsPoint(point.at().x(), point.at().y())
                    ? Optional.of(this.pointed(point.at(), shape)) : Optional.empty();
            case AimInput.Drawn drawn -> on.containsPoint(drawn.from().x(), drawn.from().y())
                    ? Optional.of(shape == AimShape.LINE_FREE ? SpellAim.drawn(drawn.from(), drawn.to())
                    : this.pointed(drawn.to(), shape)) : Optional.empty();
        };
    }

    /** An aim at {@code at}: a spell that takes one unit takes the enemy a click there would pick, if one. */
    private SpellAim pointed(Vec2 at, AimShape shape) {
        if (!shape.takesOneUnit()) {
            return SpellAim.at(at);
        }
        return EnemySelection.nearest(this.enemies.getEnemies(), (int) Math.round(at.x()), (int) Math.round(at.y()))
                .map(SpellAim::on).orElse(SpellAim.at(at));
    }

    /** A cast resolved: the tower, its spell, and the aim. */
    record Resolved(Tower tower, SpellCaster caster, SpellAim aim) {
    }

    private record Ranked(Tower tower, boolean selected, int readySince, int built) {
    }
}
