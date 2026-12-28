package td.spell;

import td.board.BoardGeometry;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.FloorErrands;
import td.path.FinishLine;
import td.path.Vec2;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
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
 * The Breach: the floor opens in a circle and every enemy inside that walks on its feet, a Boss never, is
 * away for a while and then walks in again from the start of its lane. Locked until the level's advanced spell opens,
 * then once a round. Whether it was cast this round is fight state: a round sent again renews it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class BreachSpell implements SpellCaster {

    public static final float RADIUS_CELLS = 2f;
    public static final int AWAY_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    /** How long a breach stays on the board's record after its enemies are back. */
    private static final int LINGER_TICKS = Math.round(TickRate.TICKS_PER_SECOND / 2);

    private final EnemyRegistry enemies;
    private final Supplier<BoardGeometry> board;
    private final IntSupplier now;
    private final BooleanSupplier endless;
    // Read by the render pulse's bar too: each is an independent scalar.
    private volatile boolean open;
    private volatile boolean castThisRound;
    private final List<BreachMark> opened = new ArrayList<>();
    // What the frame reads: the breaches as the last tick left them, replaced whole.
    private volatile List<BreachMark> marks = List.of();

    /**
     * The Breach over {@code enemies} on {@code board}, on the tick {@code now} tells. While {@code endless} says so, it
     * is open and ready whatever the round, and its casts don't spend the round's.
     */
    BreachSpell(EnemyRegistry enemies, Supplier<BoardGeometry> board, IntSupplier now, BooleanSupplier endless) {
        this.enemies = enemies;
        this.board = board;
        this.now = now;
        this.endless = endless;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.BREACH, AimShape.CIRCLE, this.ready());
    }

    @Override
    public boolean ready() {
        return this.open && !this.castThisRound || this.endless.getAsBoolean();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        float radius = this.radius();
        List<AimMark> marks = new ArrayList<>();
        marks.add(new AimMark.Ring(aim.at(), radius, AimMark.Role.REACH));
        List<EnemyMob> taken = this.takenAt(aim.at(), radius);
        taken.forEach(enemy -> marks.add(new AimMark.Unit(enemy)));
        return AimPreview.of(this.ready() && !taken.isEmpty(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        if (!this.preview(aim).valid()) {
            return false;
        }
        int gameTime = this.now.getAsInt();
        List<BreachMark.Taken> taken = new ArrayList<>();
        for (EnemyMob enemy : this.takenAt(aim.at(), this.radius())) {
            Vec2 stood = enemy.position();
            if (FloorErrands.take(enemy, AWAY_TICKS)) {
                taken.add(new BreachMark.Taken(enemy, stood, FloorErrands.comesBackAt(enemy)));
            }
        }
        this.castThisRound |= !this.endless.getAsBoolean();
        this.opened.add(new BreachMark(aim.at(), this.radius(), taken, gameTime));
        this.marks = List.copyOf(this.opened);
        return true;
    }

    /**
     * Where the house caster opens it: once an enemy it may take is past the finish line, under the one furthest along,
     * so it sends back the enemies about to leak.
     */
    @Override
    public Optional<SpellAim> ownAim() {
        return Arrays.stream(this.enemies.getEnemies())
                .filter(enemy -> FinishLine.isPassedAt(enemy.pathShare()) && FloorErrands.mayTake(enemy))
                .min(Comparator.comparingDouble(EnemyMob::distanceToExit)).map(enemy -> SpellAim.at(enemy.position()));
    }

    /** Each tick: a breach its enemies came back from a while ago is let go. */
    void settle(int gameTime) {
        if (!this.opened.isEmpty() && this.opened.removeIf(mark -> gameTime >= mark.until() + LINGER_TICKS)) {
            this.marks = List.copyOf(this.opened);
        }
    }

    /** The breaches open now, for the board. */
    public List<BreachMark> marks() {
        return this.marks;
    }

    /**
     * Round {@code round}, counted from 0, is sent: it is open once {@code openAfter} rounds have been won before it, and
     * may be cast again.
     */
    void roundSent(int round, int openAfter) {
        this.open = round >= openAfter;
        this.castThisRound = false;
        this.letGo();
    }

    /** Every breach closes. */
    void letGo() {
        this.opened.clear();
        this.marks = List.of();
    }

    /** {@code done} rounds are over, the last of them won: it opens once {@code openAfter} are. */
    void roundsDone(int done, int openAfter) {
        this.open = done >= openAfter;
    }

    /** Any thread: whether the level has not opened it yet. */
    boolean locked() {
        return !this.open && !this.endless.getAsBoolean();
    }

    /** A level unloaded or put back: locked until it learns how many rounds are over, nothing open. */
    void clear() {
        this.open = false;
        this.castThisRound = false;
        this.letGo();
    }

    private float radius() {
        return RADIUS_CELLS * this.board.get().scale();
    }

    /** Every enemy the floor would take, whose centre is within {@code radius} of {@code at}. */
    private List<EnemyMob> takenAt(Vec2 at, float radius) {
        return Arrays.stream(this.enemies.getEnemies())
                .filter(enemy -> Math.hypot(enemy.getX() - at.x(), enemy.getY() - at.y()) <= radius && FloorErrands.mayTake(enemy))
                .toList();
    }
}
