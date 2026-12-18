package td.zone;

import td.damage.Damage;
import td.effect.Cleanse;
import td.effect.Effect;
import td.effect.EffectKind;
import td.enemy.EnemyMob;
import td.util.TickRate;

/**
 * What one pulse of a zone puts on an enemy standing in it, so something that is not a zone (a piece
 * of shrapnel) can hand the same effect to an enemy it hits directly.
 */
public final class ZoneEffects {

    /** The ticks a pulse lasts before the next one: twice a second. */
    static final int PULSE_TICKS = ZoneRoster.PULSE_TICKS;

    /** A flare reveals an enemy this long after its last pulse. */
    private static final int FLARE_REVEAL_TICKS = Math.round(3 * TickRate.TICKS_PER_SECOND);
    /** Sickened stacks fallout adds each pulse: more than spirit wears off in half a second. */
    private static final int FALLOUT_SICKENED_STACKS = 4;
    /** The Spellproof hardening ground holds on what stands on it, gone soon after it steps off. */
    private static final int HARDENING_SPELLPROOF_STACKS = 30;
    /** Healing and haste hold this long after a pulse, so the next one lands before they lapse. */
    private static final int BOON_TICKS = 2 * PULSE_TICKS;

    private ZoneEffects() {
    }

    /**
     * One {@code pulse} of {@code kind} on {@code enemy}, credited to {@code owner}: its strength as the kind takes it
     * (a pool's fuel, a direct hit of magic, a heal), more on a frozen enemy, the slow it holds, and its count toward
     * a freeze. The mark a ground holds is a matter of standing on it, so it is the zone's own to add.
     */
    public static void touch(ZoneKind kind, ZonePulse pulse, ZoneOwner owner, EnemyMob enemy) {
        boolean frozen = enemy.hasEffect(EffectKind.FREEZE);
        int strength = frozen ? pulse.strengthOnFrozen() : pulse.strength();
        if (strength > 0) {
            Damage magic = Damage.magic(strength);
            kind.pool().ifPresent(pool -> owner.applyEffect(enemy, sink -> pool.fedWith(magic, sink)));
            if (kind.hitsDirectly()) {
                owner.dealPeriodicDamage(enemy, magic);
            }
        }
        ZonePulse.Slow slow = pulse.slow();
        if (slow.slows()) {
            kind.slow().ifPresent(by -> owner.applyEffect(enemy, sink -> by.heldAt(slow, sink)));
        }
        switch (kind) {
            case BURNING_GROUND, TAR, FROST_GROUND -> {
            }
            case HEALING_GROUND -> owner.applyEffect(enemy, sink -> Effect.heal(strength, BOON_TICKS, sink));
            case HARDENING_GROUND -> {
                owner.applyEffect(enemy, sink -> Effect.heal(strength, BOON_TICKS, sink));
                owner.applyEffect(enemy, sink -> Effect.spellproofHeld(HARDENING_SPELLPROOF_STACKS, BOON_TICKS, sink));
            }
            case RAIN -> {
                owner.applyEffect(enemy, sink -> Effect.heal(strength, BOON_TICKS, sink));
                enemy.lift(Cleanse.burns());
            }
            case HASTE_GROUND -> owner.applyEffect(enemy, sink -> Effect.hastened(BOON_TICKS, sink));
            case WARD_MINE, PARCEL, BLINDING_FIELD, JAMMING_FIELD -> {
            }
            case FALLOUT -> owner.applyEffect(enemy, _ -> Effect.sickened(FALLOUT_SICKENED_STACKS));
            case FLARE -> owner.applyEffect(enemy, sink -> Effect.revealed(FLARE_REVEAL_TICKS, sink));
        }
        if (!frozen) {
            countTowardFreeze(pulse.freeze(), owner, enemy);
        }
    }

    /** A pulse that can freeze counts on the enemy, whatever ground it comes from; the one that completes it freezes. */
    private static void countTowardFreeze(ZonePulse.Freeze freeze, ZoneOwner owner, EnemyMob enemy) {
        if (freeze.freezes() && enemy.raiseTally(EffectKind.FREEZE, 1) % freeze.pulses() == 0) {
            owner.applyEffect(enemy, sink -> Effect.freeze(freeze.ticks(), sink));
        }
    }
}
