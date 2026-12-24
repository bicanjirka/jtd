package td.spell;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.EnemySelection;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerRoster;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellCaster;
import td.util.ThreadConfined;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Which unit an aim near it takes: the nearest the spell may be cast on, by how far its edge is, however many it may not
 * stand nearer; with none, the nearest enemy it may not take, so the aim can say why.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class UnitSnap {

    /** How far from a unit's edge an aim still takes it, in cells. */
    static final float REACH_CELLS = 1f;

    private final EnemyRegistry enemies;
    private final TowerRoster towers;
    private final Supplier<BoardGeometry> board;

    UnitSnap(EnemyRegistry enemies, TowerRoster towers, Supplier<BoardGeometry> board) {
        this.enemies = enemies;
        this.towers = towers;
        this.board = board;
    }

    private float reach() {
        return REACH_CELLS * this.board.get().scale();
    }

    /** The aim {@code caster}'s spell, aimed as {@code shape}, takes at {@code at}: at the point itself with no unit near. */
    SpellAim at(Vec2 at, AimShape shape, SpellCaster caster) {
        Optional<EnemyMob> enemy = EnemySelection.nearestWithin(this.enemies.getEnemies(), at, this.reach(),
                near -> caster.preview(SpellAim.on(near)).valid());
        Optional<SpellAim> tower = shape == AimShape.UNIT ? this.tower(at, caster) : Optional.empty();
        if (enemy.isPresent() && tower.isPresent()) {
            boolean nearer = EnemySelection.edgeDistance(enemy.get(), at) <= this.edgeDistance(tower.get().at(), at);
            return nearer ? SpellAim.on(enemy.get()) : tower.get();
        }
        return enemy.map(SpellAim::on).or(() -> tower)
                .or(() -> EnemySelection.nearestWithin(this.enemies.getEnemies(), at, this.reach(), _ -> true).map(SpellAim::on))
                .orElse(SpellAim.at(at));
    }

    /** The nearest tower within reach the spell may be cast on. */
    private Optional<SpellAim> tower(Vec2 at, SpellCaster caster) {
        Optional<SpellAim> nearest = Optional.empty();
        double least = this.reach();
        for (Tower tower : this.towers.all()) {
            SpellAim on = SpellAim.at(new Vec2(tower.getX(), tower.getY()));
            double distance = this.edgeDistance(on.at(), at);
            if (distance < least && caster.preview(on).valid()) {
                nearest = Optional.of(on);
                least = distance;
            }
        }
        return nearest;
    }

    /** How far {@code at} is from the cell of the tower standing at {@code tower}; 0 on it. */
    private double edgeDistance(Vec2 tower, Vec2 at) {
        double half = this.board.get().scale() / 2.0;
        return Math.hypot(Math.max(0, Math.abs(at.x() - tower.x()) - half), Math.max(0, Math.abs(at.y() - tower.y()) - half));
    }
}
