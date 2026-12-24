package td.tower;

import td.damage.AttackOrigin;
import td.damage.AttackProfile;
import td.damage.Damage;
import td.damage.Delivery;
import td.economy.EconomyDelta;
import td.economy.EconomyLedger;
import td.effect.DamageSink;
import td.effect.Effect;
import td.effect.StackingDebuff;
import td.enemy.EnemyMob;
import td.enemy.HitResult;
import td.util.RandomSource;
import td.util.ThreadConfined;
import td.zone.ZoneOwner;

import java.util.function.Function;

/**
 * How everything a tower does to an enemy lands: every hit and every effect goes through here, so it carries the
 * tower's {@link AttackOrigin}, is credited to its account and pays its bounty bonus.
 * <p>
 * A hit counts the damage that actually landed, and what a shield absorbed of it, not the damage fired. A hit on a mob
 * already dead is not a second kill, and none counts once the level is over. Nothing lands once the
 * tower is retired, so a burn it left stops crediting it.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class TowerHits {

    private final AttackOrigin origin;
    private final TowerStatPublisher published;
    private final TowerAccounting accounting;
    private final EconomyLedger economy;
    private final RandomSource random;
    private final ZoneOwner zoneOwner = new ZoneOwner() {
        @Override
        public void applyEffect(EnemyMob target, Function<DamageSink, Effect> effect) {
            TowerHits.this.apply(target, effect);
        }

        @Override
        public void dealPeriodicDamage(EnemyMob target, Damage damage) {
            TowerHits.this.dealPeriodic(target, damage);
        }

        @Override
        public boolean isGone() {
            return TowerHits.this.retired;
        }
    };
    // Written on the thread that sells, read by the game loop's hits and zones.
    private volatile boolean retired;

    TowerHits(TowerIdentity owner, TowerStatPublisher published, TowerAccounting accounting, EconomyLedger economy,
              RandomSource random) {
        this.origin = owner.origin();
        this.published = published;
        this.accounting = accounting;
        this.economy = economy;
        this.random = random;
    }

    /** Whose hits these are: the tower's own origin, by which it knows itself among the towers it is handed. */
    public AttackOrigin origin() {
        return this.origin;
    }

    /**
     * A hit with the tower's current {@link AttackProfile}; the target rolls the crit.
     *
     * @return whether the hit landed as a critical hit
     */
    public boolean deal(EnemyMob enemy, Damage damage) {
        return this.deal(enemy, damage, this.published.stats().attack());
    }

    /** {@link #deal(EnemyMob, Damage)} with a one-off attack profile, for a special shot. */
    public boolean deal(EnemyMob enemy, Damage damage, AttackProfile attacker) {
        return this.land(enemy, damage, attacker).critical();
    }

    /**
     * {@link #deal(EnemyMob, Damage, AttackProfile)} for a tower that needs the whole result: an aimed hit can be
     * dodged, and a dodge is no hit at all, so it withers nothing and credits nothing. Blinding fields over the tower
     * make a hit miss, which reads as a dodge.
     */
    public HitResult land(EnemyMob enemy, Damage damage, AttackProfile attacker) {
        if (this.retired) {
            return HitResult.none();
        }
        if (attacker.delivery() == Delivery.HIT && this.isBlinded()) {
            return HitResult.dodge();
        }
        boolean wasAlive = !enemy.isDead();
        HitResult result = enemy.takeHit(damage, attacker.withOrigin(this.origin));
        if (result.dodged()) {
            return result;
        }
        if (wasAlive && !this.economy.isClosed()) {
            boolean killed = enemy.isDead();
            this.accounting.credit(result.credited(), killed, attacker.delivery());
            if (killed) {
                float bountyBonus = this.published.stats().bountyBonus();
                if (bountyBonus != 0f) {
                    this.economy.apply(EconomyDelta.credits(Math.round(enemy.credits() * bountyBonus)));
                }
            }
        }
        return result;
    }

    /**
     * One blast is through, its every hit landed: it dealt {@code credited} across the {@code caught} enemies it hurt.
     * Nothing it set off on the way is part of it. The hits are credited as they land; this only says they were one.
     */
    public void noteBlast(long credited, int caught) {
        if (!this.economy.isClosed()) {
            this.accounting.noteBlast(credited, caught);
        }
    }

    /**
     * Damage that ticks (a burn or poison pulse, a field's tick), credited like a hit but never a crit: the hit that
     * starts it is the one that can crit.
     *
     * @return {@code false} always; periodic damage is never critical
     */
    public boolean dealPeriodic(EnemyMob enemy, Damage damage) {
        return this.deal(enemy, damage, this.published.stats().attack().asPeriodic());
    }

    /**
     * Puts an effect on {@code target}. Whatever damage it deals is credited to the tower as periodic damage, so it
     * never crits and never spends a mark.
     */
    public void apply(EnemyMob target, Function<DamageSink, Effect> effect) {
        this.apply(target, effect, this.published.stats().attack().asPeriodic());
    }

    /** As {@link #apply(EnemyMob, Function)}, with the effect's damage dealt as {@code attack}. */
    public void apply(EnemyMob target, Function<DamageSink, Effect> effect, AttackProfile attack) {
        if (this.retired) {
            return;
        }
        target.applyEffect(effect.apply(d -> this.deal(target, d, attack)), this.origin);
    }

    /**
     * Adds {@code stacks} to a shared count on {@code target}, held and faded by the count's own rule; the stacks
     * belong to the enemy, not the tower.
     */
    public void applyStacks(EnemyMob target, StackingDebuff debuff, int stacks) {
        this.apply(target, _ -> debuff.effect(stacks));
    }

    /** Makes {@code target} targetable by every tower for {@code durationTicks}, even if invisible. */
    public void reveal(EnemyMob target, int durationTicks) {
        this.apply(target, sink -> Effect.revealed(durationTicks, sink));
    }

    /** The owner of the zones the tower leaves: what they do lands through here, and they fade once it retires. */
    public ZoneOwner zoneOwner() {
        return this.zoneOwner;
    }

    /**
     * The tower is sold or torn down: nothing lands from now on, a shell still in flight included, and the zones it
     * left fade out.
     */
    void retire() {
        this.retired = true;
    }

    /** Whether blinding fields over the tower make this hit miss; the random source is only drawn from when they do. */
    private boolean isBlinded() {
        float chance = this.published.stats().missChance();
        return chance > 0f && this.random.nextDouble() < chance;
    }
}
