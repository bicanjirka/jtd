package td.spell;

import td.board.BoardGeometry;
import td.effect.DamageSink;
import td.effect.Effect;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.Rank;
import td.path.Vec2;
import td.tower.Tower;
import td.tower.TowerModifiers;
import td.tower.TowerRoster;
import td.tower.TowerStatus;
import td.tower.TowerTerm;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.AimRefusal;
import td.tower.spell.AimShape;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Morale: it breaks one enemy's, hidden or not, so it stops, cannot hide and every tower that picks one target picks
 * it; or it lifts that of one tower that attacks, which attacks faster for a while. Its casts are
 * the level's {@link CastStock}. Whom it holds is fight state.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MoraleSpell implements LevelSpellCaster {

    public static final int HOLD_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);
    public static final int HASTE_TICKS = Math.round(9 * TickRate.TICKS_PER_SECOND);
    private static final float HASTE_ATTACK_SPEED = 0.30f;

    private final EnemyRegistry enemies;
    private final TowerRoster towers;
    private final Supplier<BoardGeometry> board;
    private final IntSupplier now;
    private final CastStock stock;
    private final List<MoraleMark> held = new ArrayList<>();
    // What the frame reads: the holds as the last tick left them, replaced whole.
    private volatile List<MoraleMark> marks = List.of();

    /**
     * Morale over {@code enemies} and {@code towers} on {@code board}, on the tick {@code now} tells,
     * cast from {@code stock}.
     */
    MoraleSpell(EnemyRegistry enemies, TowerRoster towers, Supplier<BoardGeometry> board, IntSupplier now,
                CastStock stock) {
        this.enemies = enemies;
        this.towers = towers;
        this.board = board;
        this.now = now;
        this.stock = stock;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.MORALE, AimShape.UNIT, this.ready());
    }

    @Override
    public boolean ready() {
        return this.stock.ready();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        boolean ready = this.ready();
        Optional<EnemyMob> enemy = aim.enemy();
        if (enemy.isPresent()) {
            return AimPreview.atUnit(ready, enemy.get().validTarget() ? Optional.empty() : Optional.of(AimRefusal.UNSEEN),
                    List.of(new AimMark.Unit(enemy.get())));
        }
        return this.towerAt(aim.at()).map(tower -> AimPreview.atUnit(ready,
                        tower.attacks() ? Optional.empty() : Optional.of(AimRefusal.IDLE), List.<AimMark>of(new AimMark.Ally(new Vec2(tower.getX(), tower.getY()), tower.displayName()))))
                .orElse(AimPreview.invalid(List.of()));
    }

    @Override
    public boolean cast(SpellAim aim) {
        if (!this.preview(aim).valid()) {
            return false;
        }
        int gameTime = this.now.getAsInt();
        Optional<EnemyMob> enemy = aim.enemy();
        if (enemy.isPresent()) {
            EnemyMob held = enemy.get();
            held.applyEffect(Effect.dazed(HOLD_TICKS, DamageSink.none()));
            held.impose(Effect.priority(HOLD_TICKS, DamageSink.none()));
            held.impose(Effect.revealed(HOLD_TICKS, DamageSink.none()));
            this.hold(MoraleMark.onEnemy(held, gameTime, gameTime + HOLD_TICKS));
        } else {
            Tower tower = this.towerAt(aim.at()).orElseThrow();
            tower.receiveStatus(TowerStatus.timed(TowerTerm.HASTE, TowerModifiers.attackSpeed(HASTE_ATTACK_SPEED), HASTE_TICKS));
            this.hold(MoraleMark.onTower(tower, gameTime, tower.timedStatusEnd(TowerTerm.HASTE).orElseThrow()));
        }
        this.stock.spend();
        this.marks = List.copyOf(this.held);
        return true;
    }

    /** Keeps {@code mark} in place of the one on the same enemy or tower, if there is one. */
    private void hold(MoraleMark mark) {
        this.held.removeIf(mark::isOnTheSameAs);
        this.held.add(mark);
    }

    /**
     * Where the house caster casts it: once the stock is full, on the Champion or Boss furthest along, so a stock never
     * goes to waste while the hardest enemies walk.
     */
    @Override
    public Optional<SpellAim> ownAim() {
        if (!this.stock.isFull()) {
            return Optional.empty();
        }
        return Arrays.stream(this.enemies.getEnemies())
                .filter(enemy -> enemy.validTarget() && enemy.getRank().compareTo(Rank.CHAMPION) >= 0)
                .min(Comparator.comparingDouble(EnemyMob::distanceToExit)).map(SpellAim::on);
    }

    /** A hold that ran its time, or whose enemy or tower is gone, is let go. */
    @Override
    public void settle(int gameTime, boolean enemiesOut) {
        if (!this.held.isEmpty() && this.held.removeIf(mark -> !mark.holds(gameTime)
                || mark.tower().filter(tower -> !this.towers.all().contains(tower)).isPresent())) {
            this.marks = List.copyOf(this.held);
        }
    }

    /** What it holds now, for the board. */
    @Override
    public List<MoraleMark> marks() {
        return this.marks;
    }

    @Override
    public void letGo() {
        this.held.clear();
        this.marks = List.of();
    }

    /** The tower standing on the cell of {@code at}, if one does. */
    private Optional<Tower> towerAt(Vec2 at) {
        BoardGeometry on = this.board.get();
        int cellX = on.cellX((int) Math.floor(at.x()));
        int cellY = on.cellY((int) Math.floor(at.y()));
        for (Tower tower : this.towers.all()) {
            if (on.cellX(tower.getX()) == cellX && on.cellY(tower.getY()) == cellY) {
                return Optional.of(tower);
            }
        }
        return Optional.empty();
    }
}
