package td.tower.sniper;

import td.enemy.CastClaim;
import td.enemy.CastWatch;
import td.enemy.EnemyMob;
import td.tower.AbilityBars;
import td.tower.TowerTerm;
import td.tower.TurnClock;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * The Sniper's spells at work: a Snap Shot fired at once, and a Long Shot's aim, which holds the rifle silent until it
 * fires or breaks. The aim is fight state: a freeze and a wave's end break it, and a broken aim fires nothing, so the
 * spell keeps its cost.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperSpells implements SniperCasts {

    private static final UnaryOperator<SniperShot> SNAP = shot -> shot
            .withAttack(attack -> attack.withGuaranteedCrit().interrupting()).castAs(TowerTerm.SNAP_SHOT);

    private final AbilityBars bars;
    private final TurnClock clock;
    private final CastWatch casts;
    private final SniperSights sights;
    private final SniperRifle rifle;
    private Optional<EnemyMob> aimedAt = Optional.empty();
    private int aimedTicks;

    SniperSpells(AbilityBars bars, TurnClock clock, CastWatch casts, SniperSights sights, SniperRifle rifle) {
        this.bars = bars;
        this.clock = clock;
        this.casts = casts;
        this.sights = sights;
        this.rifle = rifle;
    }

    /** Casts every spell in {@code owned} whose cost is in, in the order bought; only a shot that fired pays. */
    void castReady(List<? extends SniperSpellMechanic> owned) {
        this.bars.castReady(owned, mechanic -> mechanic.cast(this));
    }

    @Override
    public boolean snapShot() {
        if (this.aimedAt.isPresent()) {
            return false;
        }
        Optional<EnemyMob> caster = this.casts.unclaimedOn(this.clock.now()).flatMap(this.sights::pickAmong);
        Optional<CastClaim> claim = caster.flatMap(EnemyMob::claimCast);
        claim.ifPresent(held -> caster.ifPresent(target -> this.rifle.cast(target, SNAP, held)));
        return claim.isPresent();
    }

    @Override
    public boolean longShot(LongShot shot) {
        if (this.aimedAt.isEmpty()) {
            this.aimedAt = this.sights.healthiestInSight();
            this.aimedTicks = 0;
        }
        this.aimedAt = this.aimedAt.filter(this.sights::sees);
        if (this.aimedAt.isEmpty()) {
            return false;
        }
        this.aimedTicks++;
        if (this.aimedTicks < shot.aimTicks()) {
            return false;
        }
        EnemyMob target = this.aimedAt.orElseThrow();
        this.aimedAt = Optional.empty();
        this.rifle.cast(target, fired -> fired.scaledBy(shot.damageFactor()).castAs(TowerTerm.LONG_SHOT),
                CastClaim.none());
        return true;
    }

    /** The enemy a Long Shot aims at now, which holds the rifle silent; empty while none does. */
    Optional<EnemyMob> aimedAt() {
        return this.aimedAt;
    }

    /** The aim, if any, breaks: nothing fires and the spell keeps its cost. */
    void breakAim() {
        this.aimedAt = Optional.empty();
    }
}
