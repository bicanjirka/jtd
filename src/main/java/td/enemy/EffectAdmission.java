package td.enemy;
import td.damage.AttackOrigin;
import td.effect.Effect;
import td.effect.EffectDynamics;
import td.effect.EffectKind;
import td.effect.EffectStacking;
import td.effect.FreezeMeter;
import td.stat.EnemyStat;
import td.stat.StatCurves;
import td.stat.StatView;
import td.term.Side;
import td.zone.ZoneKind;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The rules by which one mob admits an effect: what its traits keep out, what Backlash turns into a hit, and how
 * long what lands lasts. It decides from values and changes nothing; the mob applies its answer.
 * <p>
 * The order is fixed: under Backlash a shield or a heal is struck before anything else, then an immunity keeps out
 * what it names (some only while a shield holds, while a rule of its fight drives it on or while none does, or in some
 * phases of its fight), then what lands is timed. What does not help the enemy
 * ({@link Side#DEBUFF}) lasts what tenacity makes it and a freeze also what the meter leaves; an effect that holds
 * an amount, as a pool its fuel, has that scaled in place of its time.
 */
final class EffectAdmission {

    private final Map<ImmunityScope, Set<EffectKind>> immunities = new LinkedHashMap<>();
    // Only the ground kinds some trait keeps from reaching in full.
    private final Map<ZoneKind, GroundReach> ground;

    EffectAdmission(List<Trait> traits) {
        for (Trait trait : traits) {
            for (EffectKind kind : EffectKind.values()) {
                trait.immunityTo(kind).ifPresent(scope ->
                        this.immunities.computeIfAbsent(scope, _ -> EnumSet.noneOf(EffectKind.class)).add(kind));
            }
        }
        Map<ZoneKind, GroundReach> reach = new EnumMap<>(ZoneKind.class);
        for (ZoneKind kind : ZoneKind.values()) {
            traits.stream().map(trait -> trait.groundReach(kind)).max(Comparator.naturalOrder())
                    .filter(least -> least != GroundReach.FULL).ifPresent(least -> reach.put(kind, least));
        }
        this.ground = reach;
    }

    /** How far a ground zone of {@code kind} reaches it: the least of what its traits allow. */
    GroundReach groundReach(ZoneKind kind) {
        return this.ground.getOrDefault(kind, GroundReach.FULL);
    }

    /** Whether its traits keep {@code effect} out while a shield holds on it. */
    boolean shieldKeepsOut(Effect effect) {
        return effect.isKeptOffBy(this.keptOut(ImmunityScope.WHILE_SHIELDED));
    }

    /** Whether its traits keep {@code effect} out while a rule of its fight drives it on. */
    boolean spurKeepsOut(Effect effect) {
        return effect.isKeptOffBy(this.keptOut(ImmunityScope.WHILE_SPURRED));
    }

    /** What becomes of an effect that arrives. */
    enum Verdict {
        /** It lands, once {@link #factor timed}. */
        TIMED,
        /** Under Backlash a shield strikes for as much of its pool as the hex still turns; only the rest goes on. */
        STRUCK_SHIELD,
        /** Under Backlash a heal strikes for as much of what it has left to give as the hex still turns; only the rest goes on. */
        STRUCK_HEAL,
        /** Under Backlash a heal its traits keep out does nothing at all. */
        NOTHING,
        /** Its traits keep it out. */
        IMMUNE
    }

    /**
     * @param shielded whether a shield holds on it now, which keeps out what its traits keep out while shielded
     * @param spurred  whether a rule of its fight drives it on now, which keeps out or lets in what its traits say
     * @param phase    the phase its fight is in, which keeps out what its traits keep out in that
     */
    Verdict verdict(Effect effect, boolean underBacklash, boolean shielded, boolean spurred, int phase) {
        if (underBacklash && effect.kind() == EffectKind.SHIELD) {
            return Verdict.STRUCK_SHIELD;
        }
        boolean keptOut = this.isKeptOut(effect, shielded, spurred, phase);
        if (underBacklash && effect.kind() == EffectKind.HEAL) {
            return keptOut ? Verdict.NOTHING : Verdict.STRUCK_HEAL;
        }
        return keptOut ? Verdict.IMMUNE : Verdict.TIMED;
    }

    /**
     * The effect as it is kept here. A pool and a kind in shares keep one share per source, so whoever renews it
     * every tick stays one share: one that names no source of its own counts as coming {@code from} its sender.
     */
    static Effect keyed(Effect effect, AttackOrigin from) {
        boolean perSource = effect.kind().isFuelPool() || effect.kind().rule().stacking() == EffectStacking.SHARES;
        boolean keyed = perSource && from != AttackOrigin.none() && effect.origin() == AttackOrigin.none();
        return keyed ? effect.from(from) : effect;
    }

    /** What the time (or the amount it holds) of {@code kind} is multiplied by on this mob; the meter is read only for a freeze. */
    float factor(EffectKind kind, StatView stats, FreezeMeter freezeMeter) {
        float freezeShare = kind == EffectKind.FREEZE ? freezeMeter.nextShare() : 1f;
        return tenacityFactor(kind, stats) * freezeShare;
    }

    /** What tenacity makes of a length of {@code kind}: only what does not help the enemy is scaled. */
    static float tenacityFactor(EffectKind kind, StatView stats) {
        return kind.side() == Side.DEBUFF ? StatCurves.durationFactor(stats.value(EnemyStat.TENACITY)) : 1f;
    }

    /**
     * Whether it still lands at {@code factor}. Scaling never leaves less than a tick, so only a freeze can fall
     * short: one-tick stops with one-tick gaps would hold any rank half the time.
     */
    static boolean lands(Effect effect, float factor) {
        return effect.kind() != EffectKind.FREEZE || effect.authoredDurationTicks() * factor >= 1f;
    }

    /** The effect at {@code factor}: itself when that changes nothing. */
    static Effect retimed(Effect effect, float factor) {
        if (factor == 1f) {
            return effect;
        }
        return effect.retimedBy(factor);
    }

    /** Whether a retiming is one the trace reports: an effect that holds an amount keeps its time. */
    static boolean reportsRetiming(Effect effect, float factor) {
        return factor != 1f && switch (effect.dynamics()) {
            case EffectDynamics.Amount _ -> false;
            case EffectDynamics.OneClock _, EffectDynamics.Shares _ -> true;
        };
    }

    /**
     * The magic a heal turned under Backlash strikes for: all it has left to give, worth what spirit makes it, or,
     * from a source renewing its heal, only what the renewal adds.
     *
     * @param turnedUnits what the heal adds to the heals turned before, in damage units
     * @param worth       what spirit makes recovery worth
     */
    static int healStrike(long turnedUnits, float worth) {
        return Math.round(turnedUnits * worth);
    }

    boolean keepsOut(EffectKind kind) {
        return this.keptOut(ImmunityScope.ALWAYS).contains(kind);
    }

    private Set<EffectKind> keptOut(ImmunityScope scope) {
        return this.immunities.getOrDefault(scope, Set.of());
    }

    private boolean isKeptOut(Effect effect, boolean shielded, boolean spurred, int phase) {
        for (Map.Entry<ImmunityScope, Set<EffectKind>> kept : this.immunities.entrySet()) {
            if (kept.getKey().holds(shielded, spurred, phase) && effect.isKeptOffBy(kept.getValue())) {
                return true;
            }
        }
        return false;
    }
}
