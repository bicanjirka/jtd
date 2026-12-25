package td.tower.sniper;

import td.enemy.CastClaim;
import td.enemy.CastWatch;
import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.AbilityBars;
import td.tower.SpellCooldowns;
import td.tower.TowerSite;
import td.tower.TowerTerm;
import td.tower.TurnClock;
import td.tower.ability.SpellCooldown;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/**
 * The Sniper's spells at work: a Snap Shot fired at once, and a Long Shot's aim, taken where the player casts it, which
 * holds the rifle silent until it fires or breaks. The aim is fight state: a freeze and a wave's end break it, and a
 * broken aim fires nothing, so the spell stays ready.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class SniperSpells implements SniperCasts {

    private static final UnaryOperator<SniperShot> SNAP = shot -> shot
            .withAttack(attack -> attack.withGuaranteedCrit().interrupting()).castAs(TowerTerm.SNAP_SHOT);

    private final TowerSite site;
    private final AbilityBars bars;
    private final SpellCooldowns cooldowns;
    private final TurnClock clock;
    private final CastWatch casts;
    private final SniperSights sights;
    private final SniperRifle rifle;
    private Optional<LongShotAim> aim = Optional.empty();
    private int aimedTicks;

    SniperSpells(TowerSite site, AbilityBars bars, SpellCooldowns cooldowns, TurnClock clock, CastWatch casts,
                 SniperSights sights, SniperRifle rifle) {
        this.site = site;
        this.bars = bars;
        this.cooldowns = cooldowns;
        this.clock = clock;
        this.casts = casts;
        this.sights = sights;
        this.rifle = rifle;
    }

    /**
     * Casts every spell in {@code owned} whose cost is in that the tower casts itself, in the order bought; only a shot
     * that fired pays.
     */
    void castReady(List<? extends SniperSpellMechanic> owned) {
        this.bars.castReady(owned, mechanic -> mechanic.cast(this));
    }

    @Override
    public boolean snapShot() {
        if (this.aim.isPresent()) {
            return false;
        }
        Optional<EnemyMob> caster = this.casts.unclaimedOn(this.clock.now()).flatMap(this.sights::pickAmong);
        Optional<CastClaim> claim = caster.flatMap(EnemyMob::claimCast);
        claim.ifPresent(held -> caster.ifPresent(target -> this.rifle.cast(target, SNAP, held)));
        return claim.isPresent();
    }

    /** Takes aim with {@code shot} at {@code target}; {@code cooldown} starts over once it fires. */
    void aimLongShot(EnemyMob target, LongShot shot, SpellCooldown cooldown) {
        this.aim = Optional.of(new LongShotAim(target, shot, cooldown));
        this.aimedTicks = 0;
    }

    /**
     * Goes on with a Long Shot's aim, if one is taken, and fires once the aim is long enough, which starts its
     * cooldown over. An aim at an enemy it no longer sees breaks: nothing fires, and the spell stays ready.
     */
    void continueAim() {
        if (this.aim.isEmpty()) {
            return;
        }
        LongShotAim held = this.aim.get();
        if (!this.sights.sees(held.target())) {
            this.aim = Optional.empty();
            return;
        }
        this.aimedTicks++;
        if (this.aimedTicks < held.shot().aimTicks()) {
            return;
        }
        this.aim = Optional.empty();
        this.rifle.cast(held.target(), fired -> fired.scaledBy(held.shot().damageFactor()).castAs(TowerTerm.LONG_SHOT),
                CastClaim.none());
        this.cooldowns.startOver(held.cooldown(), new Vec2(this.site.centerX(), this.site.centerY()));
    }

    /** Whether a Long Shot aims now, which holds the rifle silent. */
    boolean aiming() {
        return this.aim.isPresent();
    }

    /** The enemy a Long Shot aims at now, which holds the rifle silent; empty while none does. */
    Optional<EnemyMob> aimedAt() {
        return this.aim.map(LongShotAim::target);
    }

    /** The aim, if any, breaks: nothing fires and the spell stays ready. */
    void breakAim() {
        this.aim = Optional.empty();
    }

    /** A Long Shot's aim: at whom, with which shot, and the cooldown that starts over once it fires. */
    private record LongShotAim(EnemyMob target, LongShot shot, SpellCooldown cooldown) {
    }
}
