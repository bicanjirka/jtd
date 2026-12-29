package td.spell;

import td.board.BoardGeometry;
import td.board.Landmark;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.WallErrands;
import td.path.FinishLine;
import td.path.Vec2;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
import td.tower.spell.SpellAim;
import td.tower.spell.SpellOffer;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Honey: a wall of it comes down the comb, all of the board west of the wood, and drags every enemy its front meets
 * straight down to the lowest spot of its lane below, a Boss never. Its cast is the level's {@link RoundCast}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HoneySpell implements LevelSpellCaster {

    static final float CELLS_PER_SECOND = 10f;
    /** How long the wall stays on the board's record once its front is at the foot. */
    private static final int LINGER_TICKS = Math.round(2 * TickRate.TICKS_PER_SECOND);
    /** How deep the front is, in the ticks it moves so far: none who walks up through it slips between two ticks. */
    private static final int FRONT_TICKS = 2;

    private final EnemyRegistry enemies;
    private final Supplier<? extends SpellGround> ground;
    private final IntSupplier now;
    private final RoundCast casts;
    private Optional<HoneyMark> wall = Optional.empty();
    // Whether the wall still takes anyone, or is only seen out.
    private boolean takes;

    /** Honey over {@code enemies} on {@code ground}, on the tick {@code now} tells, cast from {@code casts}. */
    HoneySpell(EnemyRegistry enemies, Supplier<? extends SpellGround> ground, IntSupplier now, RoundCast casts) {
        this.enemies = enemies;
        this.ground = ground;
        this.now = now;
        this.casts = casts;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.HONEY, LevelSpell.HONEY.shape(), this.ready());
    }

    @Override
    public boolean ready() {
        return this.casts.ready();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        float edge = this.edge();
        List<AimMark> marks = new ArrayList<>();
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            if (enemy.getX() < edge && WallErrands.dropOf(enemy).isPresent()) {
                marks.add(new AimMark.Unit(enemy));
            }
        }
        return AimPreview.of(this.ready() && !marks.isEmpty(), marks);
    }

    @Override
    public boolean cast(SpellAim aim) {
        if (!this.preview(aim).valid()) {
            return false;
        }
        BoardGeometry board = this.ground.get().board();
        this.casts.spend();
        this.wall = Optional.of(new HoneyMark(this.edge(), board.pixelHeight(), CELLS_PER_SECOND * board.scale() / TickRate.TICKS_PER_SECOND,
                List.of(), this.now.getAsInt()));
        this.takes = true;
        return true;
    }

    /** Where the house caster lets it down: once an enemy it would take is past the finish line. */
    @Override
    public Optional<SpellAim> ownAim() {
        float edge = this.edge();
        return Arrays.stream(this.enemies.getEnemies()).filter(enemy -> enemy.getX() < edge && FinishLine.isPassedAt(enemy.pathShare())
                && WallErrands.dropOf(enemy).isPresent()).findFirst().map(_ -> SpellAim.at(new Vec2(0, 0)));
    }

    @Override
    public void settle(int gameTime, boolean enemiesOut) {
        this.wall = this.wall.filter(mark -> gameTime < mark.until() + LINGER_TICKS)
                .map(mark -> this.takes && enemiesOut ? this.sweptOn(mark, gameTime) : mark);
    }

    /** {@code mark} with everyone its front met on this tick, who are away until it has them down. */
    private HoneyMark sweptOn(HoneyMark mark, int gameTime) {
        double front = mark.frontAt(gameTime);
        List<HoneyMark.Dragged> dragged = new ArrayList<>(mark.dragged());
        for (EnemyMob enemy : this.enemies.getEnemies()) {
            double y = enemy.getY();
            if (enemy.getX() >= mark.edge() || y > front || y <= front - FRONT_TICKS * mark.speed()) {
                continue;
            }
            Optional<WallErrands.Drop> drop = WallErrands.dropOf(enemy);
            if (drop.isPresent()) {
                int ticks = (int) Math.ceil(drop.get().pixels() / mark.speed());
                WallErrands.take(enemy, ticks);
                dragged.add(new HoneyMark.Dragged(enemy, drop.get(), gameTime, gameTime + ticks));
            }
        }
        return dragged.size() == mark.dragged().size() ? mark
                : new HoneyMark(mark.edge(), mark.foot(), mark.speed(), dragged, mark.from());
    }

    /** Where the comb ends and the wood begins, in board pixels: the board's far side where no wood stands. */
    private float edge() {
        BoardGeometry board = this.ground.get().board();
        OptionalInt wood = Landmark.woodWest(this.ground.get().landmarks());
        return wood.isPresent() ? (float) wood.getAsInt() * board.scale() : board.pixelWidth();
    }

    @Override
    public List<HoneyMark> marks() {
        return this.wall.stream().toList();
    }

    @Override
    public void roundOver(int gameTime) {
        this.takes = false;
    }

    @Override
    public void letGo() {
        this.wall = Optional.empty();
        this.takes = false;
    }
}
