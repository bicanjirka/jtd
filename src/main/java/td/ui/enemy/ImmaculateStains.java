package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.MobMoments;
import td.enemy.MobPurges.Purge;
import td.term.Side;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.MarkerLook;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * How deep each debuff on the Immaculate has stained it. A stain soaks in and dries out, from wherever it stood, so a
 * debuff that comes and goes several times a second holds steady; one its purge washes off is gone at once.
 */
record ImmaculateStains(Map<EffectKind, Float> depths, List<Purge> lastPurge) {

    private static final float SOAKS_TICKS = MomentLength.BLINK.ticks();
    private static final float HOLDS_TICKS = MomentLength.BLINK.ticks() + MomentLength.FLICKER.ticks();
    private static final float DRY_TICKS = 3 * MomentLength.QUICK.ticks();
    /** After a purge, when what it washed off may stain again, and when that shows in full. */
    private static final float CLEAN_TICKS = MomentLength.BEAT.ticks() + MomentLength.FLICKER.ticks();
    private static final float SOAKED_AGAIN_TICKS = 2 * MomentLength.BEAT.ticks();
    /** The kinds in the order they take their petals; those a ring apart may share one, so they seldom meet. */
    private static final List<EffectKind> PLACES = places();

    /** What dyes one petal. */
    record Dye(Optional<MarkerLook> look, float depth) {

        private static final Dye NONE = new Dye(Optional.empty(), 0f);
    }

    static ImmaculateStains none() {
        return new ImmaculateStains(Map.of(), List.of());
    }

    static ImmaculateStains of(BossFight fight) {
        List<Purge> all = ImmaculateFrameBuilder.purges(fight.mob());
        List<Purge> last = all.isEmpty() ? all : all.subList(all.size() - 1, all.size());
        Map<EffectKind, Float> depths = new EnumMap<>(EffectKind.class);
        for (EffectKind kind : PLACES) {
            float depth = depth(fight, kind, last);
            if (depth > 0f) {
                depths.put(kind, depth);
            }
        }
        return new ImmaculateStains(depths, last);
    }

    private static float depth(BossFight fight, EffectKind kind, List<Purge> last) {
        MobMoments moments = fight.mob().moments();
        OptionalInt gained = moments.ticksSinceEffectGained(kind, fight.gameTime());
        if (gained.isEmpty()) {
            return 0f;
        }
        OptionalInt lost = moments.effectLostWithin(kind, fight.gameTime(), BossFight.ANY_TIME);
        float on = gained.getAsInt() + fight.into();
        float off = lost.isPresent() ? lost.getAsInt() + fight.into() : -1f;
        boolean cameBack = off > on;
        boolean isOn = off < 0f || cameBack;
        float depth = cameBack ? Math.max(dried(off - on), soaked(on)) : isOn ? soaked(on) : soaked(on - off) * dried(off);
        for (Purge purge : last) {
            if (purge.lifted().contains(kind)) {
                float since = fight.gameTime() - purge.tick() + fight.into();
                boolean stayedOff = !isOn && off <= since;
                depth *= stayedOff ? 0f : (float) Easing.inOut(CLEAN_TICKS, SOAKED_AGAIN_TICKS, since);
            }
        }
        return depth;
    }

    private static float soaked(float ticks) {
        return Math.clamp(ticks / SOAKS_TICKS, 0f, 1f);
    }

    private static float dried(float ticks) {
        return 1f - (float) Easing.inOut(HOLDS_TICKS, DRY_TICKS, ticks);
    }

    /** How much of it is stained, a whole stain counting 1. */
    float sum() {
        float sum = 0f;
        for (float depth : this.depths.values()) {
            sum += depth;
        }
        return sum;
    }

    /** What dyes each petal of {@code rings} rings; of two kinds that share one, the deeper. */
    Dye[] over(int rings) {
        Dye[] dyes = new Dye[rings * ImmaculateLotus.RING];
        Arrays.fill(dyes, Dye.NONE);
        for (Map.Entry<EffectKind, Float> stain : this.depths.entrySet()) {
            int petal = ImmaculateLotus.petalOf(stain.getKey(), rings);
            if (stain.getValue() > dyes[petal].depth()) {
                dyes[petal] = new Dye(Optional.of(EnemyFrameBuilder.markerLookFor(stain.getKey())), stain.getValue());
            }
        }
        return dyes;
    }

    /** Where {@code kind}, a debuff, stands in the order they take their petals. */
    static int placeOf(EffectKind kind) {
        int place = PLACES.indexOf(kind);
        if (place < 0) {
            throw new IllegalArgumentException("No petal takes " + kind);
        }
        return place;
    }

    private static List<EffectKind> places() {
        List<EffectKind> first = List.of(
                EffectKind.BURN, EffectKind.CHILL, EffectKind.UNRAVELED, EffectKind.DAZED, EffectKind.POISON, EffectKind.SUNDERED,
                EffectKind.TARRED, EffectKind.SOULFIRE, EffectKind.EXPOSED, EffectKind.SCORCHED, EffectKind.DOOM, EffectKind.VULNERABLE,
                EffectKind.BLEEDING, EffectKind.TOLL, EffectKind.WITHERED, EffectKind.FREEZE, EffectKind.CRACKED, EffectKind.DEAD_ZONE,
                EffectKind.DRAGGED, EffectKind.PRIORITY, EffectKind.SICKENED, EffectKind.SINGED, EffectKind.BLIGHT, EffectKind.ANCHORED,
                EffectKind.IRRADIATED, EffectKind.BACKLASH);
        List<EffectKind> places = new ArrayList<>();
        for (EffectKind kind : first) {
            if (takesAPetal(kind)) {
                places.add(kind);
            }
        }
        for (EffectKind kind : EffectKind.values()) {
            if (takesAPetal(kind) && !first.contains(kind)) {
                places.add(kind);
            }
        }
        return List.copyOf(places);
    }

    private static boolean takesAPetal(EffectKind kind) {
        return kind.side() == Side.DEBUFF && kind != EffectKind.REVEALED;
    }
}
