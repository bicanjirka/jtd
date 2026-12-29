package td.fixtures;

import td.damage.AttackProfile;
import td.damage.Damage;
import td.effect.ActiveEffects;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.CastClaim;
import td.enemy.EnemyInspection;
import td.enemy.EnemyMob;
import td.enemy.EnemyMobVisitor;
import td.enemy.HitResult;
import td.enemy.Rank;
import td.path.Vec2;
import td.zone.ZoneKind;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * An {@link EnemyMob} placed at a chosen point, which a real mob's path cannot do. It records
 * every hit and effect and absorbs nothing, so a recorded hit is exactly what was dealt (unless told to take only a
 * share of each); its
 * health never drops, so it dies only through {@link #invalidate()}. What it applies goes into a real
 * {@link ActiveEffects}, which answers every effect query, so stacking and caps are the game's; time never
 * runs on it, so an effect ends only through {@link #expire}, a dispel or lost stacks.
 */
public final class FakeEnemyMob implements EnemyMob {

    /** How far a fake has left to walk unless a test says otherwise. */
    private static final double DISTANCE_TO_EXIT = 1000.0;

    private final int progression;
    private final int health;
    private final List<Damage> hits = new ArrayList<>();
    private final List<Effect> appliedEffects = new ArrayList<>();
    private final ActiveEffects live = new ActiveEffects();
    private final List<AttackProfile> attackers = new ArrayList<>();
    private final List<Integer> setBacks = new ArrayList<>();
    private boolean hitsLandCritical;
    private boolean diesOnHit;
    private boolean shielded;
    private float takenShare = 1f;
    private boolean regenerates;
    private boolean taunting;
    private float speed;
    private double distanceToExit = DISTANCE_TO_EXIT;
    private float pathShare;
    private float armorAndPlating;
    private int lifts;
    private double x;
    private double y;
    private double velocityX;
    private double velocityY;
    private boolean valid = true;
    private boolean hidden;
    private final Set<EffectKind> immunities = EnumSet.noneOf(EffectKind.class);
    private Rank rank = Rank.GRUNT;
    private float healthFraction = 1f;
    private int maxHealthPoints = 100;
    private boolean carried;

    private FakeEnemyMob(double x, double y, int progression, int health, boolean hidden) {
        this.x = x;
        this.y = y;
        this.progression = progression;
        this.health = health;
        this.hidden = hidden;
    }

    public static FakeEnemyMob at(double x, double y) {
        return new FakeEnemyMob(x, y, 0, Integer.MAX_VALUE, false);
    }

    /** Excluded from primary-target scans but not from splash. */
    public static FakeEnemyMob ghostAt(double x, double y) {
        return at(x, y).hidden();
    }

    public FakeEnemyMob withProgression(int progression) {
        return new FakeEnemyMob(this.x, this.y, progression, this.health, this.hidden).likeThis(this);
    }

    public FakeEnemyMob withHealth(int health) {
        return new FakeEnemyMob(this.x, this.y, this.progression, health, this.hidden).likeThis(this);
    }

    /** This fake itself, with the rank, health fraction and abilities of {@code other}. */
    private FakeEnemyMob likeThis(FakeEnemyMob other) {
        this.rank = other.rank;
        this.healthFraction = other.healthFraction;
        this.maxHealthPoints = other.maxHealthPoints;
        this.regenerates = other.regenerates;
        this.taunting = other.taunting;
        this.speed = other.speed;
        this.distanceToExit = other.distanceToExit;
        this.pathShare = other.pathShare;
        return this;
    }

    /** This fake itself, now {@code pixels} from the exit of its path. */
    public FakeEnemyMob withDistanceToExit(double pixels) {
        this.distanceToExit = pixels;
        return this;
    }

    @Override
    public double distanceToExit() {
        return this.distanceToExit;
    }

    /** This fake itself, now moving at {@code speed} pixels a tick. */
    public FakeEnemyMob movingAt(float speed) {
        this.speed = speed;
        return this;
    }

    /** This fake itself, now walking {@code dx}, {@code dy} pixels a tick, as {@link #positionAfter} sees it. */
    public FakeEnemyMob walkingBy(double dx, double dy) {
        this.velocityX = dx;
        this.velocityY = dy;
        return this;
    }

    @Override
    public Vec2 positionAfter(int ticks) {
        return new Vec2(this.x + this.velocityX * ticks, this.y + this.velocityY * ticks);
    }

    /** It heals, shields and vanishes never. */
    @Override
    public boolean appliesEffects() {
        return false;
    }

    /** This fake itself, now an enemy with regeneration and no ability behind it. */
    public FakeEnemyMob thatRegenerates() {
        this.regenerates = true;
        return this;
    }

    @Override
    public boolean regenerates() {
        return this.regenerates;
    }

    /** This fake itself, now of {@code rank}. */
    public FakeEnemyMob ranked(Rank rank) {
        this.rank = rank;
        return this;
    }

    /** This fake itself, now at {@code healthFraction} of its health. */
    public FakeEnemyMob atHealthFraction(float healthFraction) {
        this.healthFraction = healthFraction;
        return this;
    }

    /** This fake itself, now {@code points} of health when whole. */
    public FakeEnemyMob withMaxHealthPoints(int points) {
        this.maxHealthPoints = points;
        return this;
    }

    @Override
    public int getMaxHealthPoints() {
        return this.maxHealthPoints;
    }

    @Override
    public Rank getRank() {
        return this.rank;
    }

    @Override
    public float getHealthFraction() {
        return this.healthFraction;
    }

    /** A copy that stealth keeps towers from targeting. */
    public FakeEnemyMob hidden() {
        return new FakeEnemyMob(this.x, this.y, this.progression, this.health, true).likeThis(this);
    }

    public void moveTo(double x, double y) {
        this.x = x;
        this.y = y;
    }

    /** Makes it hidden where it stands, as stealth that comes over it. */
    public void hide() {
        this.hidden = true;
    }

    /** Makes it dead and no longer targetable. */
    public void invalidate() {
        this.valid = false;
    }

    public List<Damage> hits() {
        return List.copyOf(this.hits);
    }

    public int onlyHitAmount() {
        if (this.hits.size() != 1) {
            throw new IllegalStateException("expected exactly one hit, got " + this.hits.size());
        }
        return this.hits.getFirst().amount();
    }

    /** The attack profile each recorded hit carried, in hit order. */
    public List<AttackProfile> attackers() {
        return List.copyOf(this.attackers);
    }

    /** From now on any hit kills it. */
    public void dieOnAnyHit() {
        this.diesOnHit = true;
    }

    /** From now on a Shield takes every hit whole, but one that goes through shields. */
    public FakeEnemyMob shieldingEveryHit() {
        this.shielded = true;
        return this;
    }

    /** From now on every hit lands at {@code share} of what was dealt, as armor would leave it; it records it whole. */
    public FakeEnemyMob takingShareOfEveryHit(float share) {
        this.takenShare = share;
        return this;
    }

    /** From now on every hit comes back critical, as if every crit roll succeeded. */
    public void landEveryHitCritical() {
        this.hitsLandCritical = true;
    }

    /** Every effect applied to it that took hold, in order, whether or not it still runs. */
    public List<Effect> appliedEffects() {
        return List.copyOf(this.appliedEffects);
    }

    @Override
    public HitResult takeHit(Damage damage, AttackProfile attacker) {
        this.hits.add(damage);
        this.attackers.add(attacker);
        if (this.diesOnHit) {
            this.valid = false;
        }
        if (this.shielded && !attacker.piercesShields()) {
            return new HitResult(new Damage(0, damage.type(), false), damage.amount());
        }
        Damage taken = new Damage(Math.round(damage.amount() * this.takenShare), damage.type(),
                this.hitsLandCritical || damage.critical());
        return new HitResult(taken, 0);
    }

    @Override
    public boolean standsOn(ZoneKind kind) {
        return true;
    }

    @Override
    public boolean heldBy(ZoneKind kind) {
        return true;
    }

    @Override
    public void holdStacks(EffectKind kind, int ticksPerStack, int cap, int fadeTicks) {
        this.live.hold(kind, ticksPerStack, cap, fadeTicks);
    }

    @Override
    public void lift(Cleanse cleanse) {
        this.live.lift(cleanse);
        this.lifts++;
    }

    /** How many times a cleanse reached it. */
    public int lifts() {
        return this.lifts;
    }

    /** Reports {@code points} as its armor and plating together. */
    public void reportArmorAndPlating(float points) {
        this.armorAndPlating = points;
    }

    @Override
    public float burningShare(EffectKind pool, AttackProfile attacker) {
        return 1f;
    }

    @Override
    public float armorAndPlating() {
        return this.armorAndPlating;
    }

    @Override
    public float trueDamageShare() {
        return 1f;
    }

    @Override
    public void breakShield(float fraction) {
        this.live.weakenShield(fraction);
    }

    @Override
    public boolean hasEffect(EffectKind kind) {
        return this.live.has(kind);
    }

    @Override
    public List<Effect> activeEffects() {
        return this.live.effects();
    }

    /** Every hit it recorded, added up. */
    @Override
    public long damageTaken() {
        return this.hits.stream().mapToLong(Damage::amount).sum();
    }

    /** Ends every effect of {@code kind} on it, as if it had run out. */
    public void expire(EffectKind kind) {
        this.live.consume(kind);
    }

    @Override
    public int effectStacks(EffectKind kind) {
        return this.live.stacks(kind);
    }

    @Override
    public void impose(Effect effect) {
        this.appliedEffects.add(effect);
        this.live.apply(effect);
    }

    @Override
    public void release(EffectKind kind) {
        this.live.consume(kind);
    }

    /** It never sends any in its place. */
    @Override
    public boolean waitsForSent() {
        return false;
    }

    @Override
    public void applyEffect(Effect effect) {
        if (!effect.isKeptOffBy(this.immunities)) {
            this.appliedEffects.add(effect);
            this.live.apply(effect);
        }
    }

    /** From now on {@code kind} doesn't take hold on it. */
    public FakeEnemyMob immuneTo(EffectKind kind) {
        this.immunities.add(kind);
        return this;
    }

    @Override
    public int tally(EffectKind kind) {
        return this.live.tallies().count(kind);
    }

    @Override
    public int raiseTally(EffectKind kind, int by) {
        return this.live.tallies().raise(kind, by);
    }

    /** A carry is only noted: it stays where it stands, carried from then on. */
    @Override
    public void carryBack(int afterTicks, double pixels, double pixelsPerTick) {
        this.carried = true;
    }

    /** A carry is only noted, so holding it up changes nothing. */
    @Override
    public void holdUp() {
        // Nothing moves a fake.
    }

    @Override
    public boolean isCarried() {
        return this.carried;
    }

    /** Carried from the first carry on, so the same. */
    @Override
    public boolean wasCarried() {
        return this.carried;
    }

    @Override
    public void setBack(int ticks) {
        this.setBacks.add(ticks);
    }

    /** How far back it was put each time, in live ticks, in order. */
    public List<Integer> setBacks() {
        return List.copyOf(this.setBacks);
    }

    @Override
    public Set<EffectKind> activeEffectKinds() {
        return this.live.activeKinds();
    }

    @Override
    public double getX() {
        return this.x;
    }

    @Override
    public double getY() {
        return this.y;
    }

    @Override
    public int getProgression() {
        return this.progression;
    }

    /** This fake itself, now {@code share} of the way along its path. */
    public FakeEnemyMob atPathShare(float share) {
        this.pathShare = share;
        return this;
    }

    @Override
    public float pathShare() {
        return this.pathShare;
    }

    @Override
    public boolean validTarget() {
        return this.valid;
    }

    @Override
    public boolean isHidden() {
        return this.hidden;
    }

    /** A hidden fake hides; a reveal it is given leaves that as it is. */
    @Override
    public boolean hides() {
        return this.hidden;
    }

    /** A fake casts nothing. */
    @Override
    public boolean castsUnclaimed() {
        return false;
    }

    @Override
    public Optional<CastClaim> claimCast() {
        return Optional.empty();
    }

    /** This fake itself, now an enemy that single-target towers must aim at. */
    public FakeEnemyMob taunting() {
        this.taunting = true;
        return this;
    }

    @Override
    public boolean taunts() {
        return this.taunting;
    }

    @Override
    public boolean isDead() {
        return !this.valid;
    }

    @Override
    public EnemyInspection.Fate fate() {
        return this.valid ? EnemyInspection.Fate.ALIVE : EnemyInspection.Fate.KILLED;
    }

    @Override
    public int livesOnLeak() {
        return 1;
    }

    @Override
    public boolean isInactive() {
        return false;
    }

    @Override
    public float getBodyScale() {
        return 1f;
    }

    @Override
    public EnemyInspection inspect() {
        throw new UnsupportedOperationException("FakeEnemyMob has no definition to inspect");
    }

    @Override
    public int getHealth() {
        return this.health;
    }

    @Override
    public int getBounty() {
        return 0;
    }

    @Override
    public int credits() {
        return 0;
    }

    @Override
    public int score() {
        return 0;
    }

    /** Entered after every tower, so only its position decides whether a tower reached it. */
    @Override
    public long entryOrdinal() {
        return Long.MAX_VALUE;
    }

    /** It walks nowhere: only where it stands counts. */
    @Override
    public boolean walkedWithin(double pointX, double pointY, double radius) {
        return Math.hypot(this.x - pointX, this.y - pointY) <= radius;
    }

    @Override
    public float getSpeed() {
        return this.speed;
    }

    @Override
    public void doTick(int gameTime) {
    }

    /** One tick of its effects alone, which its own tick leaves as they are: what holds build, what wears off. */
    public void tickEffects() {
        this.live.tick();
    }

    @Override
    public <R> R accept(EnemyMobVisitor<R> visitor) {
        throw new UnsupportedOperationException("FakeEnemyMob is not a real enemy kind");
    }
}
