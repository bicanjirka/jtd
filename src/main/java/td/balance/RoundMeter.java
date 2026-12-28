package td.balance;

import td.damage.DamageMix;
import td.enemy.Rank;
import td.level.LevelDefinition;
import td.util.TickRate;
import td.wave.RoundPay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleFunction;

/**
 * Weighs a round of a level as an enemy is weighed, under a {@link ProbeRig} on the level's own board, so its lanes'
 * length and what its enemies do to each other count: its strength in Walkers of the lowest rank lane by lane, which
 * parts of a defence it leans on, and what it pays.
 */
final class RoundMeter {

    /** How many times their first size a defence's hits have grown by a level's last round. */
    private static final float LAST_HIT_SCALE = 1.5f;
    private static final String REVEAL = "reveal";
    private static final String HOLD = "hold";
    /** How far above what just holds a round the rig stands when the round's pay is counted. */
    private static final double PAY_HEADROOM = 1.5;
    private static final long PAY_SEED = 1L;

    private RoundMeter() {
    }

    /**
     * The test lane's group of Walkers, which every round is counted in.
     *
     * @param mix          the balanced mix at scale one, with nothing holding the enemies back
     * @param mixScale     the scale of {@code mix} that holds the group
     * @param pure         what holds the group of each probe alone, in damage a second
     * @param workAWalker  the damage a second, times the seconds it has, that one Walker of the group takes
     * @param leans        how much the group leans on each part of a defence, as {@link #leansOf} counts it
     */
    record Bench(ProbeRig.Loadout mix, double mixScale, Map<PowerProbe, Double> pure, double workAWalker,
                 Map<String, Double> leans) {

        static Bench measured() {
            EnemyMeter.Baseline walker = EnemyMeter.Baseline.of(Rank.GRUNT);
            ProbeRig.Loadout mix = walker.mixAt().apply(1.0).holding(ProbeRig.Hold.NONE);
            LevelDefinition lane = PowerBench.lane(EnemyMeter.NO_CONTENT,
                    EnemyMeter.group(EnemyMeter.BASELINE, Rank.GRUNT));
            double scale = PowerBench.threshold(lane, mix::scaledBy, 1, DamageMix.none());
            double work = walker.pure().get(PowerProbe.SHOT) * seconds(PowerBench.passage(lane));
            return new Bench(mix, scale, walker.pure(), work / EnemyMeter.groupAt(Rank.GRUNT),
                    leansOf(lane, mix::scaledBy, scale));
        }

        /**
         * How much the first round of {@code level} leans on each part of a defence: how many times the mix it
         * takes once one kind of damage is taken out of it, and how many times less once every enemy is kept in
         * sight or held back.
         *
         * @param whole the scale of the mix that holds the round
         */
        static Map<String, Double> leansOf(LevelDefinition level, DoubleFunction<ProbeRig.Loadout> mixAt, double whole) {
            Map<String, Double> leans = new LinkedHashMap<>();
            for (PowerProbe probe : PowerProbe.values()) {
                double without = PowerBench.threshold(level, scale -> mixAt.apply(scale).with(probe, 0), whole,
                        DamageMix.none());
                leans.put(probe.name().toLowerCase(Locale.ROOT), without / whole);
            }
            leans.put(REVEAL, whole / PowerBench.threshold(level, scale -> mixAt.apply(scale).revealing(), whole,
                    DamageMix.none()));
            leans.put(HOLD, whole / PowerBench.threshold(level,
                    scale -> mixAt.apply(scale).holding(ProbeRig.Hold.CHILL), whole, DamageMix.none()));
            return leans;
        }

        /** The single shots a second that hold what a scale of the mix holds. */
        double shotsFor(double scale) {
            return scale / this.mixScale * this.pure.get(PowerProbe.SHOT);
        }
    }

    private static double seconds(PowerBench.Passage passage) {
        return (passage.walkTicks() + passage.streamTicks()) / (double) TickRate.TICKS_PER_SECOND;
    }

    /**
     * What one lane's wave of a round takes.
     *
     * @param script  the wave as written
     * @param walkers its strength
     * @param bounty  what its kills are worth, whatever the round is set to pay, and so what a tower that reaches all of
     *                the lane earns of it
     */
    record LanePower(String script, double walkers, int bounty) {
    }

    /**
     * One round of a level.
     *
     * @param round   counted from one
     * @param walkers its strength, every lane's added up
     * @param answers how many times as much as Walkers it leans on each part of a defence; empty when nothing
     *                holds it
     * @param bounty  what its kills pay
     * @param bonus   what clearing it with no leak pays
     * @param need    what the yardstick's defence costs
     */
    record RoundPower(int round, List<LanePower> lanes, double walkers, Map<String, Double> answers, int bounty,
                      int bonus, double need) {

        /** @param said what the round says it pays */
        static RoundPower of(LevelDefinition level, int round, RoundPay said, Bench bench, DefencePricer.Ground ground) {
            int last = level.rounds().size() - 1;
            float hits = 1f + (LAST_HIT_SCALE - 1f) * round / Math.max(1, last);
            DoubleFunction<ProbeRig.Loadout> mixAt = scale -> bench.mix().scaledBy(scale).hitting(hits);
            List<LanePower> lanes = new ArrayList<>();
            for (int lane = 0; lane < level.rounds().get(round).lanes().size(); lane++) {
                LevelDefinition alone = PowerBench.oneLane(level, round, lane);
                PowerBench.Passage passage = PowerBench.passage(alone);
                double scale = passage.empty() ? 0 : PowerBench.threshold(alone, mixAt, 1, DamageMix.none());
                double work = passage.empty() ? 0 : bench.shotsFor(scale) * seconds(passage);
                int pays = passage.empty() || Double.isInfinite(scale) ? 0
                        : PowerBench.run(alone, mixAt.apply(scale * PAY_HEADROOM), DamageMix.none(), PAY_SEED).credits();
                lanes.add(new LanePower(level.rounds().get(round).lane(lane),
                        work / bench.workAWalker(), pays));
            }
            double walkers = lanes.stream().mapToDouble(LanePower::walkers).sum();

            LevelDefinition whole = PowerBench.oneRound(level, round);
            double mix = PowerBench.threshold(whole, mixAt, 1, DamageMix.none());
            Map<String, Double> answers = new LinkedHashMap<>();
            if (!Double.isInfinite(mix)) {
                Bench.leansOf(whole, mixAt, mix)
                        .forEach((part, lean) -> answers.put(part, lean / bench.leans().get(part)));
            }
            // Only a round that is not set what to pay is paid for what its fight brings, which only a run can tell.
            int bounty = level.rounds().get(round).pays().map(_ -> said.bounty()).orElseGet(() -> Double.isInfinite(mix) ? 0
                    : PowerBench.run(whole, mixAt.apply(mix * PAY_HEADROOM), DamageMix.none(), PAY_SEED).credits());
            return new RoundPower(round + 1, lanes, walkers, answers, bounty, said.clearBonus(), ground.cost(lanes));
        }
    }
}
