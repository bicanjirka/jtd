package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.CastEnd;
import td.enemy.CastOutcome;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobPurges.Purge;
import td.enemy.PurgeRule;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.ImmaculateLotusDraw;
import td.ui.render.ImmaculateLotusDraw.Petal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The lotus the Immaculate stands in, in one frame: a ring of petals for each phase its fight has come to. It closes as
 * the purge is cast, all but the petals that debuffs stain, so one that closes whole heals it; a petal whose debuff is
 * washed off falls.
 *
 * @param closed how far what is not stained has closed, 0 to 1
 * @param shine  how far it shines with the heal to come, 0 to 1
 */
record ImmaculateLotus(BossFight fight, EnemyStatusSpot at, ImmaculateStains stains, float closed, float shine) {

    static final int RING = 12;
    /** By ring, the innermost first: how long a petal is in cells, and how far it stands up when open, in radians. */
    private static final float[] REACH = {0.98f, 1.18f, 1.4f};
    private static final float[] OPEN = {0.66f, 0.36f, 0.14f};
    private static final int RINGS = REACH.length;
    private static final float SHUT = 1.62f;
    private static final float TURN_RATE = 0.07f;
    private static final float BREATH = 0.07f;
    private static final float BREATH_RATE = 1.5f;
    private static final int OPENS_TICKS = MomentLength.SHORT.ticks();
    /** How long after it fell a petal starts to grow back, and how long it takes. */
    private static final int GROWS_FROM = MomentLength.BEAT.ticks() / 2;
    private static final int GROWS_TICKS = MomentLength.SHORT.ticks() + MomentLength.FLICKER.ticks();
    /** Petals are mended this far round from one another. */
    private static final int MENDED_APART = 5;

    static ImmaculateLotus of(BossFight fight, EnemyStatusSpot at) {
        DefinedEnemyMob mob = fight.mob();
        float gathered = BossFight.gathered(mob);
        if (gathered < 1f) {
            return new ImmaculateLotus(fight, at, ImmaculateStains.none(), (float) Easing.inOut(gathered * 1.3f), gathered);
        }
        ImmaculateStains stains = ImmaculateStains.of(fight);
        Optional<PurgeRule> purge = mob.definition().fight().mechanic(PurgeRule.class);
        int most = purge.isPresent() ? purge.get().liftsIn(mob.appearance().phase().shown()) : 1;
        float missing = Math.clamp(1f - stains.sum() / most, 0f, 1f);
        float closed = closed(fight);
        return new ImmaculateLotus(fight, at, stains, closed, closed * missing);
    }

    /** How far the cast has closed it, or its end has opened it again. */
    private static float closed(BossFight fight) {
        Optional<CastWindUp> now = fight.mob().moments().casting().windUp();
        if (now.isPresent()) {
            return (float) Easing.inOut(now.get().fill());
        }
        Optional<CastEnd> ended = fight.mob().moments().casting().endedWithin(fight.gameTime(), OPENS_TICKS);
        if (ended.isEmpty()) {
            return 0f;
        }
        CastEnd end = ended.get();
        float from = end.outcome() == CastOutcome.RELEASED ? 1f : (float) Easing.inOut(end.windUp().fill());
        return from * (1f - (float) Easing.out((fight.gameTime() - end.tick() + fight.into()) / OPENS_TICKS));
    }

    /** The petal {@code kind} stains while there are {@code rings} rings: the outer ones' first, where they show most. */
    static int petalOf(EffectKind kind, int rings) {
        int place = ImmaculateStains.placeOf(kind) % (rings * RING);
        return (rings - 1 - place / RING) * RING + place % RING;
    }

    /** The half behind it, the one before it drawn from the same petals. */
    ImmaculateLotusDraw back(float footY) {
        DefinedEnemyMob mob = this.fight.mob();
        int phase = mob.appearance().phase().shown();
        int rings = Math.min(RINGS, phase + 1);
        float newest = phase == 0 || BossFight.gathered(mob) < 1f ? 1f : (float) Easing.out(this.fight.broken() * 1.6f);
        ImmaculateStains.Dye[] dyes = this.stains.over(rings);
        List<Integer> fallen = new ArrayList<>();
        float regrown = 1f;
        for (Purge purge : this.stains.lastPurge()) {
            for (EffectKind kind : purge.lifted()) {
                fallen.add(petalOf(kind, rings));
            }
            regrown = (float) Easing.out((this.fight.gameTime() - purge.tick() + this.fight.into() - GROWS_FROM) / GROWS_TICKS);
        }
        List<Petal> petals = new ArrayList<>(rings * RING);
        for (int ring = rings - 1; ring >= 0; ring--) {
            float unfolded = ring == rings - 1 ? newest : 1f;
            for (int i = 0; i < RING; i++) {
                int number = ring * RING + i;
                ImmaculateStains.Dye dye = dyes[number];
                float shut = Math.max(1f - unfolded, this.closed * (1f - dye.depth()));
                petals.add(new Petal(this.angle(ring, i), REACH[ring] * unfolded * (fallen.contains(number) ? regrown : 1f),
                        OPEN[ring] + (SHUT - OPEN[ring]) * shut + this.breath(number) * (1f - shut), dye.look(), dye.depth(),
                        this.shine * (1f - dye.depth()),
                        ring == 0 && i * MENDED_APART % RING < BossFight.tenthsLost(mob)));
            }
        }
        return new ImmaculateLotusDraw(this.at.x(), footY, petals, this.at.signAlpha(), true);
    }

    private float angle(int ring, int i) {
        double angle = (i + ring * 0.5) * Math.TAU / RING + this.at.seconds() * TURN_RATE;
        return (float) (angle % Math.TAU);
    }

    private float breath(int number) {
        return BREATH * (float) Math.sin(this.at.seconds() * BREATH_RATE + number * 1.7);
    }
}
