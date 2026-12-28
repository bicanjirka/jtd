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
import td.tower.spell.SpellCaster;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Morale: it breaks one enemy's, hidden or not, so it stops, cannot hide and every tower that picks one target picks
 * it; or it lifts that of one tower that attacks, which attacks faster for a while. Its casts are a stock: some as the
 * level starts, one more for each round won, up to a cap, kept in the save. Whom it holds is fight state.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MoraleSpell implements SpellCaster {

    public static final int STOCK_AT_START = 1;
    public static final int MOST_STOCK = 2;
    public static final int HOLD_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);
    public static final int HASTE_TICKS = Math.round(9 * TickRate.TICKS_PER_SECOND);
    private static final float HASTE_ATTACK_SPEED = 0.30f;

    private final EnemyRegistry enemies;
    private final TowerRoster towers;
    private final Supplier<BoardGeometry> board;
    private final IntSupplier now;
    private final BooleanSupplier endless;
    // A save between rounds reads it off the game loop.
    private volatile int stock = STOCK_AT_START;
    private final List<MoraleMark> held = new ArrayList<>();
    // What the frame reads: the holds as the last tick left them, replaced whole.
    private volatile List<MoraleMark> marks = List.of();

    /**
     * Morale over {@code enemies} and {@code towers} on {@code board}, on the tick {@code now} tells. While
     * {@code endless} says so, it is always ready and its casts leave the stock as it is.
     */
    MoraleSpell(EnemyRegistry enemies, TowerRoster towers, Supplier<BoardGeometry> board, IntSupplier now,
                BooleanSupplier endless) {
        this.enemies = enemies;
        this.towers = towers;
        this.board = board;
        this.now = now;
        this.endless = endless;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.MORALE, AimShape.UNIT, this.ready());
    }

    @Override
    public boolean ready() {
        return this.stock > 0 || this.endless.getAsBoolean();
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
        if (!this.endless.getAsBoolean()) {
            // The rule may be switched off from another thread between the check and here.
            this.stock = Math.max(0, this.stock - 1);
        }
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
        if (this.stock < MOST_STOCK && !this.endless.getAsBoolean()) {
            return Optional.empty();
        }
        return Arrays.stream(this.enemies.getEnemies())
                .filter(enemy -> enemy.validTarget() && enemy.getRank().compareTo(Rank.CHAMPION) >= 0)
                .min(Comparator.comparingDouble(EnemyMob::distanceToExit)).map(SpellAim::on);
    }

    /** Each tick: a hold that ran its time, or whose enemy or tower is gone, is let go. */
    void settle(int gameTime) {
        if (!this.held.isEmpty() && this.held.removeIf(mark -> !mark.holds(gameTime)
                || mark.tower().filter(tower -> !this.towers.all().contains(tower)).isPresent())) {
            this.marks = List.copyOf(this.held);
        }
    }

    /** What it holds now, for the board. */
    public List<MoraleMark> marks() {
        return this.marks;
    }

    /** A round won: one more cast in stock, up to the cap; every hold is let go. */
    void roundWon() {
        this.stock = Math.min(MOST_STOCK, this.stock + 1);
        this.letGo();
    }

    /** Every hold is let go. */
    void letGo() {
        this.held.clear();
        this.marks = List.of();
    }

    /** Any thread: the casts in stock. */
    int stock() {
        return this.stock;
    }

    /** Puts back {@code saved} casts in stock, at most the cap; nothing is held. */
    void restore(int saved) {
        this.stock = Math.max(0, Math.min(MOST_STOCK, saved));
        this.letGo();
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
