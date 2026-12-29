package td.effect;

import td.term.Side;
import td.term.TermText;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * What a cleanse lifts off an enemy: the kinds it looks for, in the order it looks, and how much it takes. The debuff
 * order is one the player can learn: hexes, then what stops an enemy or keeps it from casting, then damage over time,
 * then slows, then the stat debuffs and marks, each tier in kind order.
 *
 * @param scope  the kinds it lifts
 * @param amount how much it takes of what it finds
 */
public record Cleanse(Scope scope, Amount amount) {

    /** The kinds a cleanse looks for, each list in the debuff order. */
    public enum Scope {
        NOTHING(_ -> false),
        /** Every shield and heal: what helps an enemy hold on. */
        RESTORATIVES(kind -> kind.category() == EffectCategory.RESTORATIVE),
        HEALS(kind -> kind == EffectKind.HEAL),
        /** Every debuff and hex. */
        DEBUFFS(kind -> kind.side() == Side.DEBUFF),
        /** Every debuff and hex but a Reveal, which does nothing to an enemy that can't hide. */
        AFFLICTIONS(kind -> kind.side() == Side.DEBUFF && kind != EffectKind.REVEALED),
        /** Every fire. */
        BURNS(EffectKind::isBurning),
        /** Chill and Freeze. */
        COLD(kind -> kind == EffectKind.CHILL || kind == EffectKind.FREEZE),
        INVISIBILITY(kind -> kind == EffectKind.INVISIBLE),
        /** Whatever stops an enemy where it stands. */
        STOPPING(EffectKind::stopsEnemy),
        SLOWS(EffectKind::slowsEnemy);

        private final List<EffectKind> kinds;

        Scope(Predicate<EffectKind> chosen) {
            this.kinds = Arrays.stream(EffectKind.values()).filter(chosen)
                    .sorted(Comparator.comparing(Cleanse::tier)).toList();
        }
    }

    /** How much of what it finds a cleanse takes. */
    public enum Amount {
        /** One stack of the first kind found, one source's share of it, or its oldest Bleed; the whole kind where it has none of these. */
        ONE_STACK,
        /** The whole of the first kind found. */
        ONE_KIND,
        /** Every kind it looks for. */
        ALL
    }

    /** Lifts nothing. */
    public static Cleanse nothing() {
        return new Cleanse(Scope.NOTHING, Amount.ALL);
    }

    /** Every shield and heal. */
    public static Cleanse restoratives() {
        return new Cleanse(Scope.RESTORATIVES, Amount.ALL);
    }

    /** Every heal, and no shield. */
    public static Cleanse heals() {
        return new Cleanse(Scope.HEALS, Amount.ALL);
    }

    /** One stack of the strongest debuff. */
    public static Cleanse strongestStack() {
        return new Cleanse(Scope.DEBUFFS, Amount.ONE_STACK);
    }

    /** The whole of the strongest debuff. */
    public static Cleanse strongestDebuff() {
        return new Cleanse(Scope.DEBUFFS, Amount.ONE_KIND);
    }

    /** The whole of the strongest debuff, a Reveal aside. */
    public static Cleanse strongestAffliction() {
        return new Cleanse(Scope.AFFLICTIONS, Amount.ONE_KIND);
    }

    /** Every debuff and hex. */
    public static Cleanse everyDebuff() {
        return new Cleanse(Scope.DEBUFFS, Amount.ALL);
    }

    /** Every fire. */
    public static Cleanse burns() {
        return new Cleanse(Scope.BURNS, Amount.ALL);
    }

    /** Chill and Freeze. */
    public static Cleanse cold() {
        return new Cleanse(Scope.COLD, Amount.ALL);
    }

    /** Invisibility, whoever gave it. */
    public static Cleanse invisibility() {
        return new Cleanse(Scope.INVISIBILITY, Amount.ALL);
    }

    /** Whatever stops an enemy where it stands. */
    public static Cleanse stoppers() {
        return new Cleanse(Scope.STOPPING, Amount.ALL);
    }

    /** Every slow. */
    public static Cleanse slows() {
        return new Cleanse(Scope.SLOWS, Amount.ALL);
    }

    public boolean isEmpty() {
        return this.scope == Scope.NOTHING;
    }

    /** What it lifts, for a sentence: "one stack of the strongest debuff", "every Burn and Soulfire". */
    public TermText describe() {
        TermText what = switch (this.scope) {
            case NOTHING -> TermText.of("nothing");
            case DEBUFFS -> TermText.of(this.amount == Amount.ALL ? "debuff and hex" : "debuff");
            case AFFLICTIONS -> TermText.of("debuff but ").plus(EffectKind.REVEALED);
            case SLOWS -> TermText.of("slow");
            case BURNS, COLD, INVISIBILITY, STOPPING, RESTORATIVES, HEALS -> this.scope.kinds.stream().map(TermText::of)
                    .reduce((a, b) -> a.plus(" and ").plus(b)).orElseGet(() -> TermText.of("nothing"));
        };
        if (this.isEmpty()) {
            return what;
        }
        return switch (this.amount) {
            case ONE_STACK -> TermText.of("one stack of the strongest ").plus(what);
            case ONE_KIND -> TermText.of("the strongest ").plus(what);
            case ALL -> TermText.of("every ").plus(what);
        };
    }

    /** Whether {@code kind} is one it looks for. */
    public boolean looksFor(EffectKind kind) {
        return this.scope.kinds.contains(kind);
    }

    /** Those of {@code active} it lifts, in the order it looks. */
    List<EffectKind> liftsOf(Set<EffectKind> active) {
        return this.scope.kinds.stream().filter(active::contains).limit(this.amount == Amount.ALL ? Long.MAX_VALUE : 1).toList();
    }

    /** What it leaves of {@code effect}, which it lifts; empty where that is nothing. */
    Optional<Effect> leavesOf(Effect effect) {
        return this.amount == Amount.ONE_STACK ? lessOneStack(effect) : Optional.empty();
    }

    /** {@code effect} less one stack, one source's share or its oldest Bleed; empty where that leaves nothing of it. */
    private static Optional<Effect> lessOneStack(Effect effect) {
        if (effect.kind().isCount()) {
            return effect.stacks() > 1
                    ? Optional.of(effect.withStacks(effect.stacks() - 1, effect.remainingTicks()))
                    : Optional.empty();
        }
        List<Bleed> bleeds = effect.bleeds();
        if (bleeds.size() > 1) {
            return Optional.of(effect.withDynamics(new EffectDynamics.Bleeds(bleeds.subList(1, bleeds.size()))));
        }
        List<StackShare> shares = effect.stackShares();
        return shares.size() > 1
                ? Optional.of(effect.withDynamics(
                        new EffectDynamics.StackShares(shares.subList(1, shares.size()))))
                : Optional.empty();
    }

    /** Where a kind stands in the debuff order; a sort that keeps kind order within each tier. */
    private static Tier tier(EffectKind kind) {
        if (kind.rule().tags().contains(EffectTag.STOPS_CASTS)) {
            return Tier.STOP;
        }
        if (kind.slowsEnemy()) {
            return Tier.SLOW;
        }
        return switch (kind.category()) {
            case HEX -> Tier.HEX;
            case HARD_CC -> Tier.STOP;
            case DAMAGE_OVER_TIME -> Tier.DAMAGE;
            case SOFT_CC, DEBUFF, SPOTTED, STEALTH, RESTORATIVE, BUFF -> Tier.MARK;
        };
    }

    private enum Tier {
        HEX, STOP, DAMAGE, SLOW, MARK
    }
}
