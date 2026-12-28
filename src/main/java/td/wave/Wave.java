package td.wave;

import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyDefinition;
import td.enemy.EnemyMob;
import td.enemy.KillPay;
import td.enemy.LinePlace;
import td.enemy.Rank;
import td.enemy.SpawnParameters;
import td.path.PathCoverage;
import td.path.Vec2;
import td.util.RandomSource;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One path's wave: its parsed {@link WaveContent}, turned into live enemies by {@link #spawn()}.
 * Each slot's delay comes from the slots before it, and every {@link EnemySlot} already carries its
 * resolved definition and rank.
 * <p>
 * <strong>Spawning waits for {@link #spawn()}</strong>, because a mob binds to the installed path
 * when built; this is what lets a level install in one write. Its counts and enemies come from the
 * content, with no spawn. Carries its path index and its path's speed multiplier.
 * <p>
 * Spawning is the one place {@code td.wave} takes the world: each mob it builds holds the whole
 * {@link GameWorld}, so a wave holds it too, not a few of its collaborators.
 */
public class Wave {

    // The footprint a shaped slot's formation fills is the path's own corridor width, pulled in
    // by this fraction so a member's body doesn't itself hang over the edge.
    private static final double PATH_WIDTH_MARGIN_FRACTION = 0.7;

    private final GameWorld gameWorld;
    private final WaveContent content;
    private final long scatterSeed;
    private final int pathIndex;
    private final float speedMultiplier;
    private final int clearBonus;
    private final Optional<PayShares> shares;

    /** On path 0 at normal speed, with no clear bonus, every kill paying its price. */
    public Wave(GameWorld gameWorld, WaveContent content, long scatterSeed) {
        this(gameWorld, content, scatterSeed, 0, 1f, 0, Optional.empty());
    }

    private Wave(GameWorld gameWorld, WaveContent content, long scatterSeed, int pathIndex, float speedMultiplier,
                 int clearBonus, Optional<PayShares> shares) {
        this.gameWorld = gameWorld;
        this.content = content;
        this.scatterSeed = scatterSeed;
        this.pathIndex = pathIndex;
        this.speedMultiplier = speedMultiplier;
        this.clearBonus = clearBonus;
        this.shares = shares;
    }

    /** This wave on path {@code pathIndex}, its enemies' speed times {@code speedMultiplier}. */
    public Wave withPath(int pathIndex, float speedMultiplier) {
        return new Wave(this.gameWorld, this.content, this.scatterSeed, pathIndex, speedMultiplier, this.clearBonus,
                this.shares);
    }

    /** This wave paying {@code bonus} credits when its round clears with no enemy leaked. */
    public Wave withClearBonus(int bonus) {
        return new Wave(this.gameWorld, this.content, this.scatterSeed, this.pathIndex, this.speedMultiplier, bonus,
                this.shares);
    }

    /**
     * This wave's enemies taking their shares of what their round pays, from {@code from} on; what they bring in play
     * then pays nothing.
     */
    public Wave sharing(PayShares from) {
        return new Wave(this.gameWorld, this.content, this.scatterSeed, this.pathIndex, this.speedMultiplier,
                this.clearBonus, Optional.of(from));
    }

    /**
     * Each slot enters once the enemy before it has walked one slot of spacing, so the script's order is the order
     * they enter in, and any two neighbours enter the same distance apart whatever their speeds. A spacer is one
     * more slot that enemy walks. One that follows the enemy before it walks no faster than that one does.
     */
    private List<EnemyMob> spawnEnemies() {
        List<EnemyMob> enemies = new ArrayList<>();
        float delayTicksPerSlot = this.content.delayTicksPerSlot();
        double startTicks = 0;
        float previousSpeed = 1f;
        List<DefinedEnemyMob> previous = List.of();
        int slotIndex = 0;
        Optional<PayShares> from = this.shares;
        for (WaveSlot slot : this.content.spawnSequence()) {
            previousSpeed = switch (slot) {
                case EnemySlot enemySlot -> {
                    List<DefinedEnemyMob> follows = enemySlot.definition().follows() ? previous : List.of();
                    float own = walkingSpeed(enemySlot, this.speedMultiplier);
                    float speed = follows.isEmpty() ? own : Math.min(own, previousSpeed);
                    LinePlace place = LinePlace.at(slotIndex * (double) delayTicksPerSlot).following(follows);
                    List<DefinedEnemyMob> members = this.spawnShaped(enemySlot, slotIndex, startTicks, delayTicksPerSlot / speed,
                            place, from);
                    previous = members;
                    enemies.addAll(members);
                    int worth = members.stream().mapToInt(EnemyMob::getBounty).sum();
                    from = from.map(shares -> shares.after(worth));
                    yield speed;
                }
                case EmptySlot _ -> previousSpeed;
            };
            startTicks += delayTicksPerSlot / previousSpeed;
            slotIndex++;
        }
        return List.copyOf(enemies);
    }

    /** A still enemy holds the one after it back by one slot, as an enemy of speed 1 would. */
    private static float walkingSpeed(EnemySlot slot, float speedMultiplier) {
        float speed = slot.definition().baseSpeed() * slot.shape().speedMultiplier() * speedMultiplier;
        return speed > 0 ? speed : 1f;
    }

    /**
     * Builds every member of one shaped slot: health and bounty scaled and split here, size (the
     * shape's and the affixes') and speed passed on to the mob. Members are spaced by
     * {@link SpawnShape#delaySpacingSlots()}, each slot of it {@code ticksPerSlot} at their speed.
     * <p>
     * Formation offsets draw from a random source seeded by the wave and slot, not the world's,
     * which tower targeting also uses - otherwise a formation would depend on firing order.
     *
     * @param place the first member's place in the wave's line
     * @param from the shares of its round's pay its members take, the first of them next; empty where a kill pays its price
     */
    private List<DefinedEnemyMob> spawnShaped(EnemySlot enemySlot, int slotIndex, double startTicks, double ticksPerSlot,
                                              LinePlace place, Optional<PayShares> from) {
        EnemyDefinition definition = enemySlot.definition();
        Rank rank = enemySlot.rank();
        SpawnShape shape = enemySlot.shape();
        int health = Math.max(1, Math.round(definition.baseHealth() * shape.healthMultiplier()));
        int[] prices = shape.bountyShares(definition.bounty());
        double maxRadius = this.gameWorld.getBoard().scale() * PathCoverage.PATH_WIDTH_CELLS / 2.0 * PATH_WIDTH_MARGIN_FRACTION;
        RandomSource scatter = RandomSource.seeded(this.scatterSeed * 31 + slotIndex);
        List<DefinedEnemyMob> members = new ArrayList<>(shape.members());
        Optional<PayShares> next = from;
        for (int i = 0; i < shape.members(); i++) {
            int price = prices[i];
            double delayTicks = startTicks + i * shape.delaySpacingSlots() * ticksPerSlot;
            double behind = place.behind() + i * shape.delaySpacingSlots() * this.content.delayTicksPerSlot();
            Vec2 localOffset = shape.spread().offsetFor(i, shape.members(), maxRadius, scatter);
            SpawnParameters spawnParameters = SpawnParameters.afterTicks(delayTicks, health, price,
                    shape.sizeMultiplier() * definition.sizeMultiplier(), shape.speedMultiplier() * this.speedMultiplier,
                    localOffset, this.pathIndex)
                    .withPay(next.map(shares -> KillPay.of(shares.share(price))).orElseGet(KillPay::price))
                    .withLine(LinePlace.at(behind).following(place.follows()));
            members.add(new DefinedEnemyMob(definition, this.gameWorld, spawnParameters, rank));
            next = next.map(shares -> shares.after(price));
        }
        return List.copyOf(members);
    }

    public Set<EnemyDefinition> enemySet() {
        return this.content.enemySet();
    }

    public int enemyCount(EnemyDefinition definition) {
        return this.content.enemyCount(definition);
    }

    public int enemyCount() {
        return this.content.enemyCount();
    }

    /** The resolved rank of the slot spawning {@code definition}. */
    public Rank rankFor(EnemyDefinition definition) {
        return this.content.rankFor(definition);
    }

    public Rank highestRank() {
        return this.content.highestRank();
    }

    /** The prices of every enemy of this wave's script together, whatever its round is set to pay. */
    public int worth() {
        return this.content.bounty();
    }

    /** The credits every enemy of this wave's script pays when killed, before anything they spawn in play. */
    public int bounty() {
        return this.shares.map(from -> from.share(this.worth())).orElseGet(this::worth);
    }

    /**
     * Builds this wave's enemies against the currently installed path. Call once, when the wave
     * starts: each call makes a fresh set.
     */
    public EnemyMob[] spawn() {
        return this.spawnEnemies().toArray(new EnemyMob[0]);
    }

    public int getPathIndex() {
        return this.pathIndex;
    }

    /** Credits this wave adds when its round clears with no enemy leaked. */
    public int clearBonus() {
        return this.clearBonus;
    }

}
