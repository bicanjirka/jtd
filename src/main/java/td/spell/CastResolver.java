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
            .thenComparingInt(ranked -> ranked.ready().offer().readySince()).thenComparingInt(Ranked::built);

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
        List<Ready> ready = this.ready(cast.source(), selection);
        if (ready.isEmpty()) {
            return Optional.empty();
        }
        Ready caster = ready.get(Math.floorMod(cast.skip(), ready.size()));
        return this.aimOf(cast.aim(), caster).map(aim -> new Resolved(caster.tower(), caster.caster(), aim));
    }

    /** The towers of {@code source} with a charge ready and their casters, in the order they cast. */
    List<Ready> ready(SpellSource source, CellHighlight selection) {
        List<Tower> all = this.towers.all();
        int scale = this.board.get().scale();
        List<Ranked> ready = new ArrayList<>();
        for (int built = 0; built < all.size(); built++) {
            Tower tower = all.get(built);
            if (!source.castBy(tower)) {
                continue;
            }
            Optional<SpellCaster> caster = tower.spellCaster();
            if (caster.isEmpty()) {
                continue;
            }
            SpellOffer offer = caster.get().offer();
            if (offer.ready()) {
                ready.add(new Ranked(new Ready(tower, caster.get(), offer), selection.selects(tower, scale), built));
            }
        }
        return ready.stream().sorted(CAST_ORDER).map(Ranked::ready).toList();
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

    /** The aim {@code input} makes for the spell {@code caster} casts, if it is on the board. */
    private Optional<SpellAim> aimOf(AimInput input, Ready caster) {
        AimShape shape = caster.offer().shape();
        BoardGeometry on = this.board.get();
        return switch (input) {
            case AimInput.None _ -> shape == AimShape.GLOBAL ? Optional.of(SpellAim.at(new Vec2(0, 0)))
                    : Optional.empty();
            case AimInput.AtSelection _ -> this.onSelection();
            case AimInput.AtPoint point -> on.containsPoint(point.at().x(), point.at().y())
                    ? Optional.of(this.pointed(point.at(), caster)) : Optional.empty();
            case AimInput.Drawn drawn -> on.containsPoint(drawn.from().x(), drawn.from().y())
                    ? Optional.of(shape == AimShape.LINE_FREE ? SpellAim.drawn(drawn.from(), drawn.to())
                    : this.pointed(drawn.to(), caster)) : Optional.empty();
        };
    }

    /**
     * An aim at {@code at}: a spell that takes one unit takes the enemy a click there would pick among those it may be
     * cast on, if one, so an enemy it may not take nearer the point hides none behind it.
     */
    private SpellAim pointed(Vec2 at, Ready caster) {
        if (!caster.offer().shape().takesOneUnit()) {
            return SpellAim.at(at);
        }
        return EnemySelection.nearest(this.enemies.getEnemies(), (int) Math.round(at.x()), (int) Math.round(at.y()),
                enemy -> caster.caster().preview(SpellAim.on(enemy)).valid()).map(SpellAim::on).orElse(SpellAim.at(at));
    }

    /** A cast resolved: the tower, its spell, and the aim. */
    record Resolved(Tower tower, SpellCaster caster, SpellAim aim) {
    }

    /** A tower with a charge ready, its caster as read once, and what that caster offered. */
    record Ready(Tower tower, SpellCaster caster, SpellOffer offer) {
    }

    private record Ranked(Ready ready, boolean selected, int built) {
    }
}
