package td.tower.obelisk;

import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.enemy.EnemyRegistry;
import td.enemy.LaneBlock;
import td.enemy.LaneBlocks;
import td.path.ArcLengthPath;
import td.path.Lane;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.MomentMemory;
import td.tower.TowerHits;
import td.tower.TowerParts;
import td.tower.TowerSite;
import td.tower.TurnClock;
import td.tower.ability.AbilityCharge;
import td.tower.spell.AimMark;
import td.tower.spell.SpellCaster;
import td.tower.targeting.InRangeTargetQuery;
import td.tower.upgrade.OwnedMechanics;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * An Obelisk's Menhir: the bar the Toll in its field fills, and the stones it dropped. A stone falls a
 * moment before it lands; from then on it blocks the lanes through
 * {@link LaneBlocks}; it holds the Toll of the crowd waiting behind it as the field holds it, wears by their ranks, and
 * ends by its time or its wear with a burst of Toll on everyone near. A sold Obelisk's stones fall with no burst, and a
 * wave's end takes them all.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class Menhir {

    /** How far off a lane a press still finds it, and how finely a free spot along it is looked for, in cells. */
    private static final double SNAP_CELLS = 2;
    private static final double SEARCH_CELLS = 1 / 16.0;

    private final OwnedMechanics<ObeliskMechanic> mechanics;
    private final AbilityBars bars;
    private final TurnClock clock;
    private final TowerSite site;
    private final TowerHits hits;
    private final EnemyRegistry enemies;
    private final LaneBlocks blocks;
    private final Supplier<List<Lane>> paths;
    private final StoneSky sky;
    private final ObeliskSpellCaster caster;
    // Asked for every tick: one kept, so asking builds nothing.
    private final Optional<SpellCaster> offered;
    /** The stones falling and standing, and the ended ones a frame still shows, in the order they were dropped. */
    private List<Stone> stones = new ArrayList<>();
    /**
     * Whom its stones reach this tick: those waiting behind them, and those a stone's burst reached this tick or the
     * one before, since the look that sees a burst may come a tick later; refilled every tick.
     */
    private final List<EnemyMob> reached = new ArrayList<>();
    /** Whom a stone's burst reached this tick, for the next tick's reach. */
    private List<EnemyMob> burst = new ArrayList<>();
    private List<EnemyMob> burstBefore = new ArrayList<>();
    /** The field as its Obelisk last settled it: bare, reaching nobody, before its first tick. */
    private ObeliskSpec field;

    Menhir(OwnedMechanics<ObeliskMechanic> mechanics, TowerParts parts, EnemyRegistry enemies, LaneBlocks blocks,
           Supplier<List<Lane>> paths, StoneSky sky) {
        this.mechanics = mechanics;
        this.bars = parts.abilityBars();
        this.clock = parts.clock();
        this.site = parts.site();
        this.hits = parts.hits();
        this.enemies = enemies;
        this.blocks = blocks;
        this.paths = paths;
        this.sky = sky;
        this.field = ObeliskSpec.from(this.site.viewpoint(0f));
        this.caster = new ObeliskSpellCaster(this, this.site, enemies);
        this.offered = Optional.of(this.caster);
    }

    /** The player's way to drop its stones, while it owns the Menhir. */
    Optional<SpellCaster> caster() {
        return this.owned() ? this.offered : Optional.empty();
    }

    /** The charge of the Menhir it owns, if it owns one. */
    Optional<AbilityCharge> charge() {
        List<ObeliskMechanic> all = this.mechanics.all();
        for (int i = 0; i < all.size(); i++) {
            Optional<AbilityCharge> charge = all.get(i).ability().filter(held -> held.ability().byPlayer());
            if (charge.isPresent()) {
                return charge;
            }
        }
        return Optional.empty();
    }

    boolean owned() {
        return this.charge().isPresent();
    }

    /** Whether a charge is in: a stone standing never stops a second. */
    boolean ready() {
        return this.charge().filter(AbilityCharge::isReady).isPresent();
    }

    private float cell() {
        return this.site.cellPixels();
    }

    private float spread() {
        return MenhirMechanic.SPREAD_CELLS * this.cell();
    }

    private List<ArcLengthPath> lanes() {
        return this.paths.get().stream().flatMap(lane -> lane.course().stream()).toList();
    }

    /**
     * Where a stone pressed at {@code at} would stand: the free spot on a lane nearest it, if one is within reach. No
     * spot is free that touches another stone, or where a lane it would block starts so near that its crowd would have
     * no ground to wait on.
     */
    Optional<Vec2> placeFor(Vec2 at) {
        return this.lanes().stream().flatMap(lane -> this.freeOn(lane, at).stream())
                .min(Comparator.comparingDouble(free -> distance(free, at)));
    }

    /** The free spot on {@code lane} nearest {@code at}, looked for both ways from the point nearest it. */
    private Optional<Vec2> freeOn(ArcLengthPath lane, Vec2 at) {
        double reach = SNAP_CELLS * this.cell();
        ArcLengthPath.Nearest near = lane.nearest(at.x(), at.y());
        double step = SEARCH_CELLS * this.cell();
        for (double off = 0; near.distance() <= reach && off <= 2 * reach; off += step) {
            Optional<Vec2> free = Stream.of(near.along() - off, near.along() + off)
                    .filter(along -> along >= 0 && along <= lane.totalLength())
                    .map(along -> lane.poseAt(along).position())
                    .filter(spot -> distance(spot, at) <= reach && this.isFree(spot))
                    .min(Comparator.comparingDouble(spot -> distance(spot, at)));
            if (free.isPresent()) {
                return free;
            }
        }
        return Optional.empty();
    }

    /** Whether a stone may stand at {@code spot}: clear of every other, its crowd's ground on every lane it blocks. */
    private boolean isFree(Vec2 spot) {
        double radius = LaneBlock.RADIUS_CELLS * this.cell();
        return !this.blocks.holdsWithin(spot, 2 * radius) && this.lanes().stream()
                .flatMap(lane -> lane.spansWithin(spot.x(), spot.y(), radius).stream())
                .allMatch(span -> span.from() >= this.spread());
    }

    private static double distance(Vec2 one, Vec2 other) {
        return Math.hypot(one.x() - other.x(), one.y() - other.y());
    }

    /**
     * Where the crowd of a stone that stood at {@code place} would wait: on each lane through its circle, the spread
     * before where that lane enters it, by lane index and distance along it.
     */
    List<AimMark> crowdAt(Vec2 place) {
        List<Lane> paths = this.paths.get();
        double radius = LaneBlock.RADIUS_CELLS * this.cell();
        List<AimMark> stretches = new ArrayList<>();
        for (int index = 0; index < paths.size(); index++) {
            int lane = index;
            paths.get(index).course().ifPresent(path -> {
                for (ArcLengthPath.Span span : path.spansWithin(place.x(), place.y(), radius)) {
                    stretches.add(new AimMark.Stretch(lane, Math.max(0, span.from() - this.spread()), span.from(),
                            AimMark.StretchRole.CROWD));
                }
            });
        }
        return stretches;
    }

    private Stream<Stone> standing() {
        return this.stones.stream().filter(stone -> stone.standing);
    }

    /**
     * Drops a stone pressed at {@code at} and spends the charge, if one is ready and it may stand there. Whether it is
     * on its way.
     */
    boolean drop(Vec2 at) {
        return this.charge().filter(AbilityCharge::isReady)
                .flatMap(charge -> this.placeFor(at).map(place -> {
                    this.dropAt(place);
                    this.bars.payForPlayerCast(charge, place);
                    return true;
                })).orElse(false);
    }

    private void dropAt(Vec2 place) {
        LaneBlock block = new LaneBlock(place, LaneBlock.RADIUS_CELLS * this.cell(), this.spread(),
                () -> !this.hits.zoneOwner().isGone());
        this.blocks.claim(block);
        int landsAt = this.clock.now() + MenhirMechanic.FALL_TICKS;
        this.stones.add(new Stone(block, landsAt, landsAt + MenhirMechanic.TICKS));
    }

    /** {@code stone} is down: whom it falls on is shoved behind it and Dazed. */
    private void land(Stone stone) {
        stone.landed = true;
        for (EnemyMob shoved : this.blocks.stand(stone.block, this.enemies)) {
            this.hits.apply(shoved, sink -> Effect.dazed(MenhirMechanic.DAZE_TICKS, sink));
        }
    }

    /**
     * Whom its stones reached this tick, a stone's after the one before: those waiting behind one, whose Toll it held.
     * A rune strikes them as it strikes those in the field.
     */
    List<EnemyMob> reached() {
        return this.reached;
    }

    /**
     * Earns by the Toll {@code inside}, the enemies in its field, gained since the tick before, as the sky read it; one
     * waiting at its own stone earns nothing, or a stone would fill the bar for the next.
     */
    void earn(List<EnemyMob> inside) {
        int rise = 0;
        for (EnemyMob enemy : inside) {
            if (!this.reached.contains(enemy)) {
                rise += this.sky.riseOf(enemy);
            }
        }
        if (rise > 0) {
            this.bars.earn(MenhirMechanic.unitsFor(rise));
        }
    }

    /**
     * Its stones' time, frozen or not: one whose fall is over lands; each that stands holds the Toll of the crowd waiting at it as {@code spec}'s field does, at
     * {@code pace}, and wears by their ranks; one whose time is over or whose wear reached its strength ends, with its
     * burst. A frame forgets a fallen one after a moment.
     */
    void settle(int gameTime, ObeliskSpec spec, int pace) {
        this.field = spec;
        this.reached.clear();
        List<EnemyMob> before = this.burstBefore;
        this.burstBefore = this.burst;
        this.burst = before;
        this.burst.clear();
        for (int i = 0; i < this.burstBefore.size(); i++) {
            this.reach(this.burstBefore.get(i));
        }
        if (this.stones.isEmpty()) {
            return;
        }
        for (Stone stone : List.copyOf(this.stones)) {
            if (!stone.standing) {
                if (MomentMemory.forgets(stone.endsAt, gameTime)) {
                    this.stones.remove(stone);
                }
                continue;
            }
            if (gameTime < stone.landsAt) {
                continue;
            }
            if (!stone.landed) {
                this.land(stone);
            }
            int from = this.reached.size();
            stone.block.addWaiting(this.reached);
            for (int i = from; i < this.reached.size(); i++) {
                EnemyMob enemy = this.reached.get(i);
                if (spec.tollCap() > 0) {
                    int tally = enemy.tally(EffectKind.TOLL);
                    enemy.holdStacks(EffectKind.TOLL, pace, spec.tollCap(), spec.fadeTicks());
                    this.sky.unearned(enemy, enemy.tally(EffectKind.TOLL) - tally);
                }
                stone.wear += MenhirMechanic.wearOf(enemy.getRank()) / TickRate.TICKS_PER_SECOND;
            }
            if (gameTime >= stone.endsAt || stone.wear >= MenhirMechanic.STRENGTH) {
                this.end(stone, gameTime);
            }
        }
    }

    /** {@code stone} ends: everyone near it, hidden or not, takes the burst, which counts past full Toll too. */
    private void end(Stone stone, int gameTime) {
        for (EnemyMob enemy : InRangeTargetQuery.everyone(stone.block.centre(), this.spread()).matching(this.enemies)) {
            int tally = enemy.tally(EffectKind.TOLL);
            this.hits.apply(enemy, _ -> Effect.toll(MenhirMechanic.BURST_STACKS));
            this.sky.unearned(enemy, enemy.tally(EffectKind.TOLL) - tally);
            this.burst.add(enemy);
            this.reach(enemy);
        }
        this.fall(stone, gameTime);
    }

    private void fall(Stone stone, int gameTime) {
        this.blocks.fall(stone.block);
        stone.standing = false;
        stone.endsAt = gameTime;
    }

    /** Its stones as a frame draws them, falling, standing or just ended. */
    public List<MenhirMark> marks() {
        if (this.stones.isEmpty()) {
            return List.of();
        }
        return this.stones.stream().map(stone -> new MenhirMark(stone.block.centre(),
                Math.min(1f, stone.wear / MenhirMechanic.STRENGTH), stone.landsAt,
                stone.standing ? OptionalInt.empty() : OptionalInt.of(stone.endsAt))).toList();
    }

    private void reach(EnemyMob enemy) {
        if (!this.reached.contains(enemy)) {
            this.reached.add(enemy);
        }
    }

    /** The field as its Obelisk last settled it. */
    ObeliskSpec field() {
        return this.field;
    }

    /** A wave's end: every stone is gone, with no burst. */
    void endFight() {
        this.standing().forEach(stone -> this.blocks.fall(stone.block));
        this.stones = new ArrayList<>();
        this.reached.clear();
        this.burst.clear();
        this.burstBefore.clear();
    }

    /** One stone as its Obelisk runs it. */
    @ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
    private static final class Stone {
        private final LaneBlock block;
        private final int landsAt;
        private int endsAt;
        private float wear;
        private boolean landed;
        /** Not ended yet, though it may still be falling. */
        private boolean standing = true;

        Stone(LaneBlock block, int landsAt, int endsAt) {
            this.block = block;
            this.landsAt = landsAt;
            this.endsAt = endsAt;
        }
    }
}
