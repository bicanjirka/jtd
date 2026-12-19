package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobPurges;
import td.enemy.MobPurges.Purge;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.Noise;
import td.ui.render.BossDraw;
import td.ui.render.ImmaculateDraw;
import td.ui.render.ImmaculateDraw.Piece;
import td.ui.render.ImmaculateLotusDraw;
import td.ui.render.ImmaculateLotusDraw.Petal;
import td.ui.render.ImmaculatePetalsDraw;
import td.ui.render.ImmaculatePetalsDraw.Loose;
import td.ui.render.MarkerLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes what the Immaculate has round it: its {@link ImmaculateLotus}, the light that closes in on a clean one, and
 * the stained petals it has shed, which strew its whole road. As it is killed they all come back to it, and it bursts
 * into them over the whole board.
 */
final class ImmaculateFrameBuilder implements BossBody {

    private static final float RIPPLE_CELLS = 1.9f;
    private static final float DRAWN_CELLS = 2.4f;
    private static final float SHINE_CELLS = 2.6f;
    private static final float CHIPS_CELLS = 1.7f;
    private static final float CHIPS_UP_CELLS = 0.4f;
    private static final float LOOSE_CELLS = 0.62f;
    /** How far out a petal it sheds comes down, at the least and at the most, and how high it flies. */
    private static final float SHED_FROM = 0.7f;
    private static final float SHED_TO = 1.35f;
    private static final float HOP_CELLS = 1.1f;
    private static final int RIPPLE_TICKS = MomentLength.LONG.ticks();
    private static final int RIPPLES_APART = MomentLength.FLICKER.ticks();
    private static final int CHIPS_TICKS = MomentLength.BEAT.ticks();
    private static final int FLIES_TICKS = MomentLength.LONG.ticks();
    private static final int FLARE_TICKS = MomentLength.BEAT.ticks();
    /** Its fall, in ticks: its petals come back to it, then it bursts and they come down. */
    private static final float HOME_TICKS = 3 * MomentLength.QUICK.ticks();
    private static final float BURST_TICKS = MomentLength.SLOW.ticks() + 2 * MomentLength.BEAT.ticks();
    private static final int BURSTS = 72;
    private static final float FAR_CELLS = 9.5f;
    private static final float LIES_ALPHA = 0.8f;
    /** How long the petals it bursts into lie all over the board, and over how much of that, at its end, they fade. */
    private static final int LIES_TICKS = 4 * MomentLength.LINGER.ticks();
    private static final int FADES_TICKS = MomentLength.LINGER.ticks();
    /** The turn, as a share of a circle, from each petal it bursts into to the next, which spreads them evenly. */
    private static final double SPIRAL = 0.381966;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float cell = fight.mob().cellSize();
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new ImmaculatePetalsDraw(shed(fight, false), false));
        ImmaculateLotus lotus = ImmaculateLotus.of(fight, at);
        for (Purge purge : lotus.stains().lastPurge()) {
            addRelease(draws, fight, at, footY, purge);
        }
        if (lotus.shine() > 0f) {
            draws.add(new ImmaculateDraw(Piece.DRAWN_IN, at.x(), footY, DRAWN_CELLS * cell, lotus.closed(), Optional.empty(),
                    at.signAlpha() * lotus.shine()));
            draws.add(new ImmaculateDraw(Piece.SHINE, at.x(), footY, SHINE_CELLS * cell, lotus.shine(), Optional.empty(), at.signAlpha()));
        }
        ImmaculateLotusDraw petals = lotus.back(footY);
        draws.add(petals);
        draws.add(petals.front());
        return draws;
    }

    /** What {@code purge} has just let go: a ring for each debuff it washed off, or its light. */
    private static void addRelease(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY, Purge purge) {
        float cell = fight.mob().cellSize();
        float since = fight.gameTime() - purge.tick() + fight.into();
        for (int i = 0; i < purge.lifted().size(); i++) {
            float share = (since - i * RIPPLES_APART) / RIPPLE_TICKS;
            if (share > 0f && share < 1f) {
                draws.add(new ImmaculateDraw(Piece.RIPPLE, at.x(), footY, RIPPLE_CELLS * cell, share,
                        Optional.of(EnemyFrameBuilder.markerLookFor(purge.lifted().get(i))), at.signAlpha()));
            }
        }
        if (purge.missed() > 0 && since < FLARE_TICKS) {
            float flare = (1f - since / FLARE_TICKS) * purge.missed() / (purge.missed() + purge.lifted().size());
            draws.add(new ImmaculateDraw(Piece.SHINE, at.x(), footY, SHINE_CELLS * cell, flare, Optional.empty(), at.signAlpha()));
        }
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        float cell = fight.mob().cellSize();
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new ImmaculatePetalsDraw(shed(fight, true), true));
        float chipped = fight.since(Moment.TENTH_LOST, CHIPS_TICKS) / CHIPS_TICKS;
        if (chipped >= 0f && chipped < 1f && fight.mob().appearance().phase().turnShare() >= 1f) {
            draws.add(new ImmaculateDraw(Piece.CHIPS, at.x(), footY - cell * CHIPS_UP_CELLS, CHIPS_CELLS * cell, chipped,
                    Optional.empty(), at.signAlpha()));
        }
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    /** The petals it has shed in this fight: those still flying, or those that lie. */
    private static List<Loose> shed(BossFight fight, boolean inAir) {
        List<Loose> loose = new ArrayList<>();
        for (Purge purge : purges(fight.mob())) {
            float flown = (fight.gameTime() - purge.tick() + fight.into()) / FLIES_TICKS;
            if (flown < 1f == inAir) {
                for (int i = 0; i < purge.lifted().size(); i++) {
                    loose.add(shed(purge, i, Math.min(1f, flown), fight.mob().cellSize()));
                }
            }
        }
        return loose;
    }

    /** The petal of the {@code i}th debuff that {@code purge} washed off, {@code flown} of the way to where it lies. */
    private static Loose shed(Purge purge, int i, float flown, float cell) {
        int seed = purge.tick() * 3 + i;
        double angle = Noise.of(seed) * Math.TAU;
        double out = cell * (SHED_FROM + (SHED_TO - SHED_FROM) * Noise.of(seed + 71) * Easing.out(flown));
        double high = cell * HOP_CELLS * 4 * flown * (1 - flown);
        double turn = Noise.of(seed + 23) * Math.TAU + (1 - flown) * 5;
        return new Loose((float) (purge.at().x() + Math.cos(angle) * out), (float) (purge.at().y() + Math.sin(angle) * out * 0.8),
                (float) high, (float) turn, LOOSE_CELLS, Optional.of(EnemyFrameBuilder.markerLookFor(purge.lifted().get(i))),
                flown < 1f ? 1f : LIES_ALPHA);
    }

    @Override
    public int collapseTicks() {
        return Math.round(HOME_TICKS + BURST_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float since = fight.since(Moment.DEATH, (int) (HOME_TICKS + BURST_TICKS) + LIES_TICKS);
        if (since < 0f) {
            return List.of();
        }
        float cell = fight.mob().cellSize();
        List<Optional<MarkerLook>> colors = washedOff(fight.mob());
        List<BossDraw> draws = new ArrayList<>();
        if (since < HOME_TICKS) {
            float home = since / HOME_TICKS;
            draws.add(new ImmaculateDraw(Piece.SHINE, x, footY, SHINE_CELLS * cell, home, Optional.empty(), 1f));
            ImmaculateLotusDraw lotus = dying(fight, x, footY, home, colors);
            draws.add(lotus);
            draws.add(lotus.front());
            draws.add(new ImmaculatePetalsDraw(comingHome(fight, x, footY, home), true));
            return draws;
        }
        float burst = Math.min(1f, (since - HOME_TICKS) / BURST_TICKS);
        float left = Math.clamp((HOME_TICKS + BURST_TICKS + LIES_TICKS - since) / FADES_TICKS, 0f, 1f);
        if (burst < 1f) {
            draws.add(new ImmaculateDraw(Piece.SHINE, x, footY, SHINE_CELLS * 2 * cell, (1f - burst) * (1f - burst), Optional.empty(), 1f));
        }
        draws.add(new ImmaculatePetalsDraw(strewn(cell, x, footY, burst, left, colors), burst < 1f));
        return draws;
    }

    /** The petals on its road, {@code home} of the way back to where it was killed. */
    private static List<Loose> comingHome(BossFight fight, float x, float footY, float home) {
        float cell = fight.mob().cellSize();
        float way = home * home * home;
        float high = cell * HOP_CELLS * (float) Math.sin(Math.PI * home);
        List<Loose> loose = new ArrayList<>();
        for (Purge purge : purges(fight.mob())) {
            for (int i = 0; i < purge.lifted().size(); i++) {
                Loose lay = shed(purge, i, 1f, cell);
                loose.add(new Loose(lay.x() + (x - lay.x()) * way, lay.y() + (footY - lay.y()) * way, high, lay.turn() + way * 6f,
                        lay.reach(), lay.stain(), 1f));
            }
        }
        return loose;
    }

    /** The half behind it of its lotus closing for the last time, stained all over with what it ever washed off. */
    private static ImmaculateLotusDraw dying(BossFight fight, float x, float footY, float home, List<Optional<MarkerLook>> colors) {
        ImmaculateLotusDraw white = new ImmaculateLotus(fight, EnemyStatusSpot.of(x, footY, 0f, 1f), ImmaculateStains.none(),
                (float) Easing.inOut(home * 1.2f), 0f).back(footY);
        if (colors.isEmpty()) {
            return white;
        }
        float depth = (float) Easing.inOut(0.1, 0.7, home);
        List<Petal> dyed = new ArrayList<>();
        for (int i = 0; i < white.petals().size(); i++) {
            dyed.add(white.petals().get(i).stainedWith(colors.get(i % colors.size()), depth));
        }
        return new ImmaculateLotusDraw(x, footY, dyed, white.alpha(), true);
    }

    /** The petals it bursts into, {@code burst} of the way to where they come down all over the board, {@code left} of them to fade. */
    private static List<Loose> strewn(float cell, float x, float footY, float burst, float left, List<Optional<MarkerLook>> colors) {
        double out = Easing.out(burst * 1.15);
        double up = Math.sin(Math.PI * Math.pow(burst, 0.6));
        List<Loose> loose = new ArrayList<>(BURSTS);
        for (int i = 0; i < BURSTS; i++) {
            double angle = (i + Noise.of(i)) * Math.TAU * SPIRAL;
            double far = cell * FAR_CELLS * Math.sqrt((i + 0.5) / BURSTS) * out;
            double drift = cell * 0.25 * Math.sin(burst * 9 + i) * (1 - burst);
            double high = cell * (1.5 + 3 * Noise.of(i + 13)) * up;
            // One in four is white, as it was.
            Optional<MarkerLook> color = colors.isEmpty() || i % 4 == 3 ? Optional.empty() : colors.get(i % colors.size());
            loose.add(new Loose((float) (x + Math.cos(angle) * far + drift), (float) (footY + Math.sin(angle) * far), (float) high,
                    (float) (Noise.of(i + 41) * Math.TAU + (1 - burst) * 8),
                    LOOSE_CELLS * (0.8f + 0.4f * (float) Noise.of(i + 5)), color, burst < 1f ? 1f : LIES_ALPHA * left));
        }
        return loose;
    }

    /** The colours of all it has washed off itself, in the order it first did. */
    private static List<Optional<MarkerLook>> washedOff(DefinedEnemyMob mob) {
        List<EffectKind> kinds = new ArrayList<>();
        for (Purge purge : purges(mob)) {
            for (EffectKind kind : purge.lifted()) {
                if (!kinds.contains(kind)) {
                    kinds.add(kind);
                }
            }
        }
        List<Optional<MarkerLook>> looks = new ArrayList<>(kinds.size());
        for (EffectKind kind : kinds) {
            looks.add(Optional.of(EnemyFrameBuilder.markerLookFor(kind)));
        }
        return List.copyOf(looks);
    }

    /** What {@code mob} washed off itself, the oldest first. */
    static List<Purge> purges(DefinedEnemyMob mob) {
        Optional<MobPurges> kept = mob.appearance().mechanic(MobPurges.class);
        return kept.isPresent() ? kept.get().all() : List.of();
    }
}
