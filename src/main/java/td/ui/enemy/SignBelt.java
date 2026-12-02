package td.ui.enemy;

import td.effect.EffectKind;
import td.ui.paint.MomentLength;
import td.ui.paint.Symbols;
import td.ui.render.BeltSign;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * The belt of signs before an enemy's feet: its marks and weaknesses in one fixed order, the selected tower's own
 * first, as many as the belt has room for in a row and the rest piled.
 *
 * @param signs every sign, in the order shown; the last {@code piled} of them lie in the pile
 * @param piled how many signs lie in the pile, past the row's room
 */
record SignBelt(List<BeltSign> signs, int piled) {

    /** What a row holds before the rest are piled, unless the selected tower's own signs need more. */
    static final int ROOM = 3;
    /** The share of its clock left at which a sign starts fading out. */
    private static final float FADING_SHARE = 0.25f;
    /** A sign with nothing to count is drawn full, as a stacking sign is at no step of its own. */
    private static final int UNCOUNTED = 0;

    /** Fixed, so each sign is found in the same place on every enemy. */
    private static final List<EffectKind> ORDER = List.of(EffectKind.TOLL, EffectKind.EXPOSED, EffectKind.VULNERABLE,
            EffectKind.PRIORITY, EffectKind.SUNDERED, EffectKind.CRACKED, EffectKind.UNRAVELED, EffectKind.SINGED,
            EffectKind.SCORCHED, EffectKind.SICKENED, EffectKind.WITHERED, EffectKind.DEAD_ZONE, EffectKind.REVEALED);

    static {
        Set<EffectKind> belted = EnumSet.noneOf(EffectKind.class);
        for (EffectKind kind : EffectKind.values()) {
            if (SignPlace.of(kind) == SignPlace.BELT) {
                belted.add(kind);
            }
        }
        if (!belted.equals(EnumSet.copyOf(ORDER)) || ORDER.size() != belted.size()) {
            throw new IllegalStateException("The belt's order must hold every kind placed on it once: " + belted);
        }
    }

    SignBelt {
        signs = List.copyOf(signs);
    }

    /**
     * One status an enemy wears, as the belt reads it.
     *
     * @param sinceGained   ticks since it was gained, if it ever was
     * @param timeLeftShare the share of its clock it has left, 1 for one that runs down on none
     */
    record Worn(EffectKind kind, int stacks, OptionalInt sinceGained, float timeLeftShare) {
    }

    /**
     * The belt of what {@code worn} holds for it; {@code focus} is what the selected tower applies, which comes first
     * and is never piled while the rest of the belt dims. {@code uncapped} shows every sign in the row.
     */
    static SignBelt of(Collection<Worn> worn, Set<EffectKind> focus, boolean uncapped) {
        List<Worn> belted = worn.stream().filter(w -> SignPlace.of(w.kind()) == SignPlace.BELT)
                .sorted(Comparator.comparing((Worn w) -> !focus.contains(w.kind()))
                        .thenComparingInt(w -> ORDER.indexOf(w.kind())))
                .toList();
        List<BeltSign> signs = new ArrayList<>(belted.size());
        int forward = 0;
        for (Worn w : belted) {
            boolean focused = focus.contains(w.kind());
            if (focused) {
                forward++;
            }
            signs.add(new BeltSign(EnemyFrameBuilder.markerLookFor(w.kind()), strengthOf(w.stacks(), w.kind().maxStacks()),
                    focused, !focus.isEmpty() && !focused, pop(w.sinceGained()), fade(w)));
        }
        int room = uncapped ? signs.size() : Math.max(ROOM, forward);
        return new SignBelt(signs, Math.max(0, signs.size() - room));
    }

    boolean isEmpty() {
        return this.signs.isEmpty();
    }

    /**
     * How full a sign of {@code stacks} of at most {@code most} shows: a step from light up to heavy in proportion, the
     * last step only at the cap; for a kind that does not stack, the full sign.
     */
    static int strengthOf(int stacks, int most) {
        if (most <= 0) {
            return UNCOUNTED;
        }
        if (stacks >= most) {
            return Symbols.CAPPED;
        }
        int below = Symbols.CAPPED - 1;
        return Math.min(below, 1 + below * Math.max(0, stacks - 1) / Math.max(1, most - 1));
    }

    /** How far a sign's landing has run: it pops for a moment as the status lands, then settles at 1. */
    private static float pop(OptionalInt sinceGained) {
        float quick = MomentLength.QUICK.ticks();
        return sinceGained.isPresent() ? Math.clamp(sinceGained.getAsInt() / quick, 0f, 1f) : 1f;
    }

    /** How far its going has run: a sign about to end fades out; a stack about to drop off a count that goes on does not. */
    private static float fade(Worn worn) {
        if (worn.kind().maxStacks() > 0 && worn.stacks() > 1) {
            return 0f;
        }
        return worn.timeLeftShare() >= FADING_SHARE ? 0f : 1f - Math.max(0f, worn.timeLeftShare()) / FADING_SHARE;
    }
}
