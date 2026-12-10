package td.tower.mortar;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The long-run share of each kind among the shells a magazine fires. A slot's kind is settled once the slot behind it
 * is drawn, since with Fusion that draw can turn a Heavy into a Nuke. The shares are counted over the later half of a
 * long walk of that chain, since Rich Mix with two kinds makes it alternate rather than settle.
 */
final class MagazineOdds {

    /** Steps the chain is walked: far past where its shares stop moving for any weights the tree gives. */
    private static final int STEPS = 400;

    private MagazineOdds() {
    }

    static Map<ShellKind, Float> of(MagazineSpec spec) {
        return walk(spec).chances();
    }

    /** The share of the shells fired that are light and follow a light one; light shells never fuse, so a pair stays. */
    static float chained(MagazineSpec spec) {
        return walk(spec).chained();
    }

    /**
     * The chance of each kind for the next draw behind {@code back}: with Fusion a Heavy drawn behind a Heavy fuses
     * with it into a Nuke. Every kind is listed, at zero when it can't come next.
     */
    static Map<ShellKind, Float> behind(MagazineSpec spec, ShellKind back) {
        Map<ShellKind, Float> next = new EnumMap<>(ShellKind.class);
        for (ShellKind kind : ShellKind.values()) {
            next.put(kind, 0f);
        }
        for (ShellKind kind : ShellKind.values()) {
            boolean fuses = spec.fuses() && back == ShellKind.HEAVY && kind == ShellKind.HEAVY;
            next.merge(fuses ? ShellKind.NUKE : kind, spec.chanceOf(kind, Optional.of(back)), Float::sum);
        }
        return next;
    }

    private record Walk(Map<ShellKind, Float> chances, float chained) {
    }

    private static Walk walk(MagazineSpec spec) {
        ShellKind[] kinds = ShellKind.values();
        float[][] chances = chancesBehind(spec, kinds);
        double[] waiting = new double[kinds.length];
        waiting[ShellKind.NORMAL.ordinal()] = 1.0;
        double[] fired = new double[kinds.length];
        double chained = 0.0;
        for (int step = 0; step < STEPS; step++) {
            double[] next = new double[kinds.length];
            double[] firedNow = new double[kinds.length];
            double chainedNow = 0.0;
            for (ShellKind last : kinds) {
                double share = waiting[last.ordinal()];
                if (share == 0.0) {
                    continue;
                }
                for (ShellKind drawn : kinds) {
                    double chance = share * chances[last.ordinal()][drawn.ordinal()];
                    if (chance == 0.0) {
                        continue;
                    }
                    if (spec.fuses() && last == ShellKind.HEAVY && drawn == ShellKind.HEAVY) {
                        next[ShellKind.NUKE.ordinal()] += chance;
                    } else {
                        firedNow[last.ordinal()] += chance;
                        next[drawn.ordinal()] += chance;
                        if (last.isLight() && drawn.isLight()) {
                            chainedNow += chance;
                        }
                    }
                }
            }
            waiting = next;
            if (step >= STEPS / 2) {
                for (int i = 0; i < fired.length; i++) {
                    fired[i] += firedNow[i];
                }
                chained += chainedNow;
            }
        }
        double total = 0.0;
        for (double share : fired) {
            total += share;
        }
        Map<ShellKind, Float> shares = new EnumMap<>(ShellKind.class);
        for (ShellKind kind : kinds) {
            shares.put(kind, total == 0.0 ? 0f : (float) (fired[kind.ordinal()] / total));
        }
        return new Walk(shares, total == 0.0 ? 0f : (float) (chained / total));
    }

    /**
     * The chance of each kind, by its ordinal, behind each kind, by its ordinal. The Upgrades panel walks the chain for
     * every node every frame, so the walk reads these rather than ask the spec at every step.
     */
    private static float[][] chancesBehind(MagazineSpec spec, ShellKind[] kinds) {
        float[][] chances = new float[kinds.length][kinds.length];
        for (ShellKind last : kinds) {
            for (ShellKind drawn : kinds) {
                chances[last.ordinal()][drawn.ordinal()] = spec.chanceOf(drawn, Optional.of(last));
            }
        }
        return chances;
    }
}
