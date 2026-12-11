package td.ui.enemy;

import td.board.BoardGeometry;
import td.effect.EffectKind;
import td.enemy.CandleRule;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobCandles;
import td.enemy.MobCandles.Candle;
import td.enemy.MobMoments.Moment;
import td.ui.paint.BoardProjection;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.VigilCandlesDraw;
import td.ui.render.VigilDraw;
import td.ui.render.VigilDraw.Piece;
import td.ui.render.VigilFlame;
import td.ui.render.VigilNightDraw;
import td.ui.render.VigilPanesDraw;
import td.ui.render.VigilWindowDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the vigil the Templar's boss keeps: the candles in a ring over it, each burning in the colour of what lit
 * it; the window of light they throw on the ground, a petal for each; the light that runs out as it absolves itself;
 * and the tall panes of its Divine Shield. As a martyr it carries one flame through a cross of light laid over the
 * board, and its candles come back only to count out its kneel. Where it falls the night holds, then the window opens.
 */
final class VigilFrameBuilder implements BossBody {

    /** In cells: how far out its candles float, how high over its foot, and how tall each is. */
    private static final float RING_CELLS = 1.15f;
    private static final float UP_CELLS = 0.5f;
    private static final float CANDLE_CELLS = 0.5f;
    /** How far out its window reaches, by phase. */
    private static final float[] WINDOW_CELLS = {1.75f, 2.2f};
    private static final float KNEEL_WINDOW_CELLS = 2.2f;
    private static final float PANE_RING_CELLS = 1.2f;
    private static final float PANE_CELLS = 1.75f;
    private static final float ABSOLVED_CELLS = 9f;
    private static final float PILLAR_CELLS = 2.4f;
    private static final float CROSS_CELLS = 16f;
    private static final float FLAME_CELLS = 0.85f;
    private static final float DAWN_CELLS = 5f;
    private static final float SWORD_CELLS = 1.5f;
    private static final float WRECK_CELLS = 3.2f;
    /** How far it walks while its candles come up round it. */
    private static final float COMES_CELLS = 1.5f;
    /** How fast its ring turns, in radians a second. */
    private static final float TURN_RATE = 0.12f;
    private static final int LIGHTS_TICKS = MomentLength.QUICK.ticks();
    private static final int SMOKE_TICKS = MomentLength.SLOW.ticks();
    private static final int ABSOLVED_TICKS = MomentLength.SLOW.ticks();
    private static final int FLASH_TICKS = MomentLength.BLINK.ticks();
    private static final float STUB = 0.25f;
    private static final float RISE_SHARE = 0.8f;
    /** Its fall: how long it takes, and how much of it the night holds, one that died kneeling longer. */
    private static final int FALL_TICKS = 2 * MomentLength.LINGER.ticks();
    private static final float NIGHT = 0.18f;
    private static final float KNEELING_NIGHT = 0.28f;
    private static final float NIGHT_ALPHA = 0.88f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return VigilPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return mob.appearance().phase().shown() == 1;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        Ring ring = Ring.of(fight, at, footY);
        if (fight.isLast()) {
            draws.add(this.piece(Piece.CROSS, fight, at, footY, CROSS_CELLS, (float) Easing.out(fight.turned())));
        }
        if (ring.stands()) {
            draws.add(ring.window());
            draws.add(ring.candles(true));
        } else if (fight.turned() < 1f) {
            draws.add(ring.flown(fight.turned()));
        }
        this.addAbsolved(draws, fight, at, footY);
        this.addPanes(draws, fight, at, new Half(footY, ring.turn(), true));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        DefinedEnemyMob mob = fight.mob();
        Ring ring = Ring.of(fight, at, footY);
        if (fight.isLast() && !mob.hasEffect(EffectKind.KNEELING)) {
            draws.add(this.piece(Piece.FLAME, fight, at, footY - (float) (VigilPoses.HAND_UP * BoardProjection.LIFT * mob.getBodyScale()),
                    FLAME_CELLS, (float) Easing.out(fight.turned())));
        }
        this.addPanes(draws, fight, at, new Half(footY, ring.turn(), false));
        if (ring.stands()) {
            draws.add(ring.candles(false));
        }
        float absolved = fight.since(Moment.CANDLES_LIT, ABSOLVED_TICKS) / ABSOLVED_TICKS;
        if (absolved >= 0f && absolved < 1f) {
            draws.add(new VigilDraw(Piece.PILLARS, at.x(), ring.y(), PILLAR_CELLS * mob.cellSize(), ring.turn(), absolved,
                    at.seconds(), at.signAlpha(), fight.isLast()));
        }
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        DefinedEnemyMob mob = fight.mob();
        boolean kneeling = mob.hasEffect(EffectKind.KNEELING);
        float cell = mob.cellSize();
        float night = kneeling ? KNEELING_NIGHT : NIGHT;
        float seconds = gone * FALL_TICKS / TickRate.TICKS_PER_SECOND;
        List<BossDraw> draws = new ArrayList<>();
        if (gone < night) {
            BoardGeometry board = mob.appearance().board();
            float dark = 1f - (float) Easing.inOut(0.75, 1, gone / night);
            draws.add(new VigilNightDraw(board.pixelWidth(), board.pixelHeight(), NIGHT_ALPHA * dark));
        }
        float dawn = (gone - night * 0.8f) / (1f - night * 0.8f);
        if (dawn > 0f) {
            draws.add(new VigilDraw(Piece.DAWN, x, footY, DAWN_CELLS * cell, 0, dawn, seconds, 1f, fight.isLast()));
        }
        draws.add(new BossDebrisDraw(EnemyLook.VIGIL, x, footY, WRECK_CELLS * cell, Math.min(1f, gone * 6f),
                1f - (float) Easing.inOut(0.5, 0.9, gone)));
        if (kneeling && gone < night) {
            List<VigilFlame> snuffed = new ArrayList<>();
            int candles = Ring.candles(mob);
            for (int i = 0; i < candles; i++) {
                snuffed.add(VigilFlame.snuffed(gone / night));
            }
            float alpha = 1f - (float) Easing.inOut(0.6, 1, gone / night);
            for (boolean behind : new boolean[] {true, false}) {
                draws.add(new VigilCandlesDraw(x, footY - UP_CELLS * cell, RING_CELLS * cell, CANDLE_CELLS * cell, 1f, 0f,
                        snuffed, seconds, alpha, behind));
            }
        }
        draws.add(new VigilDraw(Piece.SWORD, x, footY, SWORD_CELLS * cell, 0, gone, seconds, 1f, fight.isLast()));
        return draws;
    }

    /** The light of its Absolution, or of its rising from a kneel, running out over the board. */
    private void addAbsolved(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY) {
        float absolved = fight.since(Moment.CANDLES_LIT, ABSOLVED_TICKS) / ABSOLVED_TICKS;
        OptionalInt rose = fight.mob().moments().effectLostWithin(EffectKind.KNEELING, fight.gameTime(), ABSOLVED_TICKS);
        float risen = rose.isPresent() ? (rose.getAsInt() + fight.into()) / ABSOLVED_TICKS : -1f;
        float share = Math.max(absolved, risen);
        if (share >= 0f && share < 1f) {
            draws.add(this.piece(Piece.ABSOLVED, fight, at, footY, ABSOLVED_CELLS, share));
        }
    }

    /** Its Divine Shield, or what it flies apart into as hits break it or it throws it off for its last phase. */
    private void addPanes(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, Half half) {
        DefinedEnemyMob mob = fight.mob();
        float broken = fight.shieldBroken();
        float thrown = fight.isLast() ? fight.turned() : 1f;
        if (thrown < 1f) {
            draws.add(half.panes(fight, at, 0.4f, 1f, thrown, 1f - thrown));
        } else if (this.showsShield(mob) && mob.hasEffect(EffectKind.SHIELD)) {
            float left = mob.appearance().shield().remaining() / Math.max(1f, mob.appearance().shield().max());
            float since = fight.since(Moment.CANDLES_LIT, ABSOLVED_TICKS);
            float risen = since < 0f ? 1f : Math.min(1f, since / (ABSOLVED_TICKS * RISE_SHARE));
            float flash = fight.flash(Moment.SHIELD_HIT, FLASH_TICKS);
            draws.add(half.panes(fight, at, left, risen, 0f, flash));
        } else if (this.showsShield(mob) && broken >= 0f && broken < 1f) {
            draws.add(half.panes(fight, at, 0f, 1f, broken, 1f - broken));
        }
    }

    private VigilDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, float y, float cells, float share) {
        return new VigilDraw(piece, at.x(), y, cells * fight.mob().cellSize(), fight.mob().appearance().headingRadians(),
                share, at.seconds(), at.signAlpha(), fight.isLast());
    }

    /** The half of its panes behind it, or before it, round its foot. */
    private record Half(float footY, float turn, boolean behind) {

        VigilPanesDraw panes(BossFight fight, EnemyStatusSpot at, float left, float risen, float fallen, float flash) {
            float cell = fight.mob().cellSize();
            return new VigilPanesDraw(at.x(), this.footY, PANE_RING_CELLS * cell, PANE_CELLS * cell, this.turn, left, risen,
                    fallen, flash, at.signAlpha(), this.behind, fight.isLast());
        }
    }

    /**
     * Its candles and the window they throw, as one frame has them.
     *
     * @param tall  how much of a candle's wax stands, 0 to 1
     * @param drawn how far in they have been drawn to it, 0 to 1
     */
    private record Ring(BossFight fight, EnemyStatusSpot at, float footY, List<VigilFlame> flames, float tall, float drawn) {

        /** How many candles its rule sets round it; none for a mob with no such rule. */
        static int candles(DefinedEnemyMob mob) {
            Optional<CandleRule> rule = mob.definition().fight().mechanic(CandleRule.class);
            return rule.isPresent() ? rule.get().count() : 0;
        }

        static Ring of(BossFight fight, EnemyStatusSpot at, float footY) {
            DefinedEnemyMob mob = fight.mob();
            double now = fight.gameTime() + fight.into();
            if (mob.hasEffect(EffectKind.KNEELING)) {
                return new Ring(fight, at, footY, counting(1f - mob.appearance().timeLeftShare(EffectKind.KNEELING), candles(mob)),
                        1f, 0f);
            }
            Optional<MobCandles> kept = mob.appearance().mechanic(MobCandles.class);
            if (kept.isEmpty()) {
                return new Ring(fight, at, footY, List.of(), 0f, 0f);
            }
            MobCandles candles = kept.get();
            float comes = Math.min(1f, (float) mob.appearance().walked(fight.into()) / (COMES_CELLS * mob.cellSize()));
            float gathered = candles.isOver() && BossFight.gathered(mob) < 1f ? BossFight.gathered(mob) : 0f;
            float tall = comes * (STUB + (1f - STUB) * candles.recovery(now));
            return new Ring(fight, at, footY, burning(candles, now), tall, gathered * gathered);
        }

        private static List<VigilFlame> burning(MobCandles candles, double now) {
            List<VigilFlame> flames = new ArrayList<>();
            List<Candle> all = candles.all();
            for (int i = 0; i < all.size(); i++) {
                Candle candle = all.get(i);
                float since = (float) (now - candle.since());
                if (candle.isLit()) {
                    flames.add(new VigilFlame(Optional.of(EnemyFrameBuilder.markerLookFor(candle.kind().get())),
                            Math.clamp(since / LIGHTS_TICKS, 0f, 1f), 0f, 1f));
                } else if (candles.waiting().isPresent() && i == candles.nextToLight()) {
                    flames.add(new VigilFlame(Optional.of(EnemyFrameBuilder.markerLookFor(candles.waiting().get())), 0f,
                            candles.readiness(now), 1f));
                } else {
                    flames.add(candle.since() == 0 ? VigilFlame.COLD : VigilFlame.snuffed(Math.clamp(since / SMOKE_TICKS, 0f, 1f)));
                }
            }
            return flames;
        }

        /** The {@code count} candles {@code share} of the way through counting out its kneel. */
        private static List<VigilFlame> counting(float share, int count) {
            List<VigilFlame> flames = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                flames.add(VigilFlame.own(Math.clamp(share * count - i, 0f, 1f)));
            }
            return flames;
        }

        boolean stands() {
            return !this.flames.isEmpty() && (!this.fight.isLast() || this.fight.mob().hasEffect(EffectKind.KNEELING));
        }

        float turn() {
            return this.at.seconds() * TURN_RATE;
        }

        float y() {
            return this.footY - UP_CELLS * this.fight.mob().cellSize();
        }

        VigilWindowDraw window() {
            return this.window(0f);
        }

        /** The window as it flies apart for its last phase. */
        VigilWindowDraw flown(float gone) {
            return this.window(gone);
        }

        private VigilWindowDraw window(float gone) {
            int phase = this.fight.mob().appearance().phase().shown();
            float turned = (float) Easing.out(this.fight.turned());
            float cells = phase == 0 ? WINDOW_CELLS[0] * Math.min(1f, this.tall / STUB)
                    : phase == 1 ? WINDOW_CELLS[0] + (WINDOW_CELLS[1] - WINDOW_CELLS[0]) * turned : KNEEL_WINDOW_CELLS;
            return new VigilWindowDraw(this.at.x(), this.footY, cells * this.fight.mob().cellSize() * (1f - 0.35f * this.drawn),
                    this.turn(), this.flames, gone, this.at.signAlpha());
        }

        VigilCandlesDraw candles(boolean behind) {
            float cell = this.fight.mob().cellSize();
            return new VigilCandlesDraw(this.at.x(), this.y(), RING_CELLS * cell * (1f - 0.6f * this.drawn), CANDLE_CELLS * cell,
                    this.tall, this.turn(), this.flames, this.at.seconds(), this.at.signAlpha(), behind);
        }
    }
}
