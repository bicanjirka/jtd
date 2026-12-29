package td.spell;

import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.Footing;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.tower.spell.AimMark;
import td.tower.spell.AimPreview;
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
 * Amber: a piece of it lies on a lane until the first enemy to touch it, a Boss too, carries it off. When its carrier is
 * killed, or steps off the board and sends others in its place, it falls there for the next one, and so on; it evaporates
 * as the round ends, and is gone with a carrier that leaks. No cleanse takes it off a carrier. Its casts are the level's
 * {@link CastStock}.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class AmberSpell implements LevelSpellCaster {

    /** How far from its middle an enemy's own middle may pass and still touch it. */
    public static final float TOUCH_CELLS = 0.5f;
    /** How long a piece that lies as the round ends is still seen. */
    private static final int GONE_TICKS = Math.round(TickRate.TICKS_PER_SECOND);
    /** How far off a lane it may be cast and still land on it. */
    private static final float SNAP_CELLS = 1f;

    private final EnemyRegistry enemies;
    private final Supplier<? extends SpellGround> ground;
    private final IntSupplier now;
    private final CastStock stock;
    private final List<AmberMark> pieces = new ArrayList<>();

    /** Amber on the lanes of {@code ground} for {@code enemies}, on the tick {@code now} tells, cast from {@code stock}. */
    AmberSpell(EnemyRegistry enemies, Supplier<? extends SpellGround> ground, IntSupplier now, CastStock stock) {
        this.enemies = enemies;
        this.ground = ground;
        this.now = now;
        this.stock = stock;
    }

    @Override
    public SpellOffer offer() {
        return SpellOffer.ofLevel(LevelSpell.AMBER, LevelSpell.AMBER.shape(), this.ready());
    }

    @Override
    public boolean ready() {
        return this.stock.ready();
    }

    @Override
    public AimPreview preview(SpellAim aim) {
        Optional<Vec2> spot = this.spotNear(aim.at());
        List<AimMark> shown = new ArrayList<>();
        spot.ifPresent(at -> {
            shown.add(new AimMark.Ring(at, this.touch(), AimMark.Role.REACH));
            this.firstAt(at).ifPresent(enemy -> shown.add(new AimMark.Unit(enemy)));
        });
        return AimPreview.of(this.ready() && spot.isPresent(), shown);
    }

    @Override
    public boolean cast(SpellAim aim) {
        Optional<Vec2> spot = this.spotNear(aim.at());
        if (!this.ready() || spot.isEmpty()) {
            return false;
        }
        int gameTime = this.now.getAsInt();
        this.stock.spend();
        this.passedOn(AmberMark.cast(spot.get(), gameTime), gameTime).ifPresent(this.pieces::add);
        return true;
    }

    /** Where the house caster lays it: once the stock is full, under the enemy with the most health left. */
    @Override
    public Optional<SpellAim> ownAim() {
        if (!this.stock.isFull()) {
            return Optional.empty();
        }
        return Arrays.stream(this.enemies.getEnemies()).filter(AmberSpell::mayTake)
                .max(Comparator.comparingInt(EnemyMob::getHealth)).map(enemy -> SpellAim.at(enemy.position()));
    }

    /** Each piece passes on: from a carrier that died or stepped off to where it stood, and from there to the first to touch it. */
    @Override
    public void settle(int gameTime, boolean enemiesOut) {
        for (int i = this.pieces.size() - 1; i >= 0; i--) {
            Optional<AmberMark> after = this.passedOn(this.pieces.get(i), gameTime);
            if (after.isPresent()) {
                this.pieces.set(i, after.get());
            } else {
                this.pieces.remove(i);
            }
        }
    }

    /** {@code piece} as this tick leaves it; empty once it is gone. */
    private Optional<AmberMark> passedOn(AmberMark piece, int gameTime) {
        if (piece.carrier().isEmpty()) {
            return this.takenOrLying(piece, gameTime);
        }
        EnemyMob carrier = piece.carrier().get();
        return switch (carrier.fate()) {
            case ALIVE -> {
                if (carrier.waitsForSent()) {
                    carrier.release(EffectKind.AMBERED);
                    yield this.shedBy(carrier, gameTime);
                }
                if (!carrier.hasEffect(EffectKind.AMBERED)) {
                    carrier.impose(Effect.ambered(DamageSink.none()));
                }
                yield Optional.of(piece);
            }
            case KILLED, HATCHED -> this.shedBy(carrier, gameTime);
            case LEAKED -> Optional.empty();
        };
    }

    /** What {@code carrier} carried, where it stands. */
    private Optional<AmberMark> shedBy(EnemyMob carrier, int gameTime) {
        return this.takenOrLying(AmberMark.shed(carrier.position(), gameTime), gameTime);
    }

    /** {@code lying} as this tick leaves it: taken by the first to touch it, else there until it has evaporated. */
    private Optional<AmberMark> takenOrLying(AmberMark lying, int gameTime) {
        Optional<EnemyMob> next = this.firstAt(lying.at());
        next.ifPresent(taker -> taker.impose(Effect.ambered(DamageSink.none())));
        return next.map(taker -> lying.takenBy(taker, gameTime))
                .or(() -> Optional.of(lying).filter(left -> !left.isGone(gameTime)));
    }

    /** The enemy nearest {@code at} that touches amber lying there and carries none. */
    private Optional<EnemyMob> firstAt(Vec2 at) {
        double reach = this.touch();
        return Arrays.stream(this.enemies.getEnemies()).filter(enemy -> distance(enemy.position(), at) <= reach && mayTake(enemy))
                .min(Comparator.comparingDouble(enemy -> distance(enemy.position(), at)));
    }

    /** Whether {@code enemy} could carry a piece off: it is there, hidden or not, carries none, and its feet touch the ground. */
    private static boolean mayTake(EnemyMob enemy) {
        return enemy.validTarget() && !enemy.hasEffect(EffectKind.AMBERED) && Footing.onTheGround(enemy);
    }

    /** The spot of a lane nearest {@code at}, if one is near enough. */
    private Optional<Vec2> spotNear(Vec2 at) {
        double reach = SNAP_CELLS * this.ground.get().board().scale();
        return this.ground.get().lanes().stream().flatMap(lane -> lane.course().stream())
                .map(course -> new Spot(course, course.nearest(at.x(), at.y())))
                .filter(spot -> spot.near().distance() <= reach).min(Comparator.comparingDouble(spot -> spot.near().distance()))
                .map(spot -> spot.course().poseAt(spot.near().along()).position());
    }

    private float touch() {
        return TOUCH_CELLS * this.ground.get().board().scale();
    }

    private static double distance(Vec2 one, Vec2 other) {
        return Math.hypot(one.x() - other.x(), one.y() - other.y());
    }

    @Override
    public List<AmberMark> marks() {
        return List.copyOf(this.pieces);
    }

    /** What the last to die carried falls there, and all of it evaporates. */
    @Override
    public void roundOver(int gameTime) {
        this.settle(gameTime, false);
        this.pieces.replaceAll(piece -> piece.goneBy(gameTime + GONE_TICKS));
    }

    @Override
    public void letGo() {
        this.pieces.clear();
    }

    private record Spot(ArcLengthPath course, ArcLengthPath.Nearest near) {
    }
}
