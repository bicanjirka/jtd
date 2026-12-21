package td.tower.scorcher;

import td.effect.EffectKind;
import td.stat.EnemyStat;
import td.term.Term;
import td.term.TermNumbers;
import td.term.TermText;
import td.tower.TowerTerm;
import td.util.TickRate;
import td.zone.ZonePulse;

import java.util.Set;

/**
 * What a captive's follow-up adds to the stream: a pool that holds enough Dazes, armor and plating that feed the pool,
 * and cold pulses that count toward a Freeze; or nothing, before one is owned.
 *
 * @param hotPoolPoints the fuel, in points, a pool holds from which its enemy is Dazed each second of the stream; 0 for
 *                      no Daze
 * @param meltPer       what each point of an enemy's armor and plating adds to the fuel it takes, 0 for nothing
 * @param meltMost      the most its armor and plating may add together
 * @param snap          the Freeze its cold pulses count toward, none for no freeze
 */
public record CaptiveFollowUp(float hotPoolPoints, float meltPer, float meltMost, ZonePulse.Freeze snap) {

    public static final float HOT_DAZE_SECONDS = 0.35f;
    public static final int HOT_DAZE_TICKS = Math.round(HOT_DAZE_SECONDS * TickRate.TICKS_PER_SECOND);

    private static final float HOT_POOL_POINTS = 80f;
    private static final float MELT_PER_POINT = 0.006f;
    private static final float MELT_MOST = 2f;
    private static final int SNAP_EVERY = 4;
    private static final float SNAP_FREEZE_SECONDS = 1f;

    private static final CaptiveFollowUp NONE = new CaptiveFollowUp(0f, 0f, 0f, ZonePulse.Freeze.none());

    /** No follow-up. */
    public static CaptiveFollowUp none() {
        return NONE;
    }

    /** Torment: a pool that holds enough Dazes. */
    public static CaptiveFollowUp torment() {
        return new CaptiveFollowUp(HOT_POOL_POINTS, 0f, 0f, ZonePulse.Freeze.none());
    }

    /** Terror: a pool that holds enough Dazes, and armor and plating feed it. */
    public static CaptiveFollowUp terror() {
        return new CaptiveFollowUp(HOT_POOL_POINTS, MELT_PER_POINT, MELT_MOST, ZonePulse.Freeze.none());
    }

    /** Cold Snap: every so many counted cold pulses freeze. */
    public static CaptiveFollowUp coldSnap() {
        return new CaptiveFollowUp(0f, 0f, 0f,
                new ZonePulse.Freeze(SNAP_EVERY, Math.round(SNAP_FREEZE_SECONDS * TickRate.TICKS_PER_SECOND)));
    }

    /** Whether it Dazes an enemy whose pool holds enough. */
    public boolean dazes() {
        return this.hotPoolPoints > 0f;
    }

    /** How many times the fuel it pours into an enemy with {@code armorAndPlating}. */
    public float meltAt(float armorAndPlating) {
        return 1f + Math.min(this.meltMost, this.meltPer * armorAndPlating);
    }

    /** What it puts on an enemy. */
    Set<Term> applies() {
        if (this.dazes()) {
            return Set.of(EffectKind.DAZED);
        }
        return this.snap.freezes() ? Set.of(EffectKind.FREEZE) : Set.of();
    }

    /** What the node that brings it says, the pool it Dazes on being {@code pool}. */
    TermText describe(Term pool) {
        TermText text = TermText.empty();
        if (this.dazes()) {
            text = TermText.of("each second of the stream, an enemy in the cone whose ").plus(pool)
                    .plus(" holds " + TermNumbers.whole(this.hotPoolPoints) + " fuel or more gets ").plus(EffectKind.DAZED)
                    .plus(" for " + TermNumbers.seconds(HOT_DAZE_SECONDS));
        }
        if (this.meltPer != 0f) {
            text = text.plus("; each point of an enemy's ").plus(EnemyStat.ARMOR).plus(" and ").plus(EnemyStat.PLATING)
                    .plus(" adds " + TermNumbers.percent(this.meltPer) + " to the fuel poured into its ")
                    .plus(pool).plus(", up to " + TermNumbers.percent(this.meltMost) + " more");
        }
        if (this.snap.freezes()) {
            text = text.plus("every " + TermNumbers.ordinal(this.snap.pulses())
                    + " pulse of frost an enemy takes, the stream's cold pulses and any other source's alike but a ")
                    .plus(TowerTerm.WHITEOUT).plus("'s, while it has no ").plus(EffectKind.FREEZE)
                    .plus(" gives it ").plus(EffectKind.FREEZE)
                    .plus(" for " + TermNumbers.seconds(this.snap.ticks() / TickRate.TICKS_PER_SECOND));
        }
        return text;
    }
}
