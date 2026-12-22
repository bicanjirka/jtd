package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.path.ArcLengthPath;
import td.path.PathPose;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithDraw.Piece;
import td.ui.render.MonolithMassDraw;
import td.ui.render.MonolithSeamDraw;
import td.ui.render.MonolithStonesDraw;
import td.ui.render.MonolithStonesDraw.Half;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes what the Monolith brings with it: the standing stones that circle it, more in each phase, which burn
 * down one by one with its health or with the shield they rise round it for, and in its last phase stand up as a gate; the rift that opens under it and
 * where it is going; the seam it tears along its way, lit cell by cell behind it and wider in each phase; and how the rift
 * takes it back as it falls, the seam going out behind it and its stones dragged on into the mouth, where they stay,
 * past its round too.
 */
final class MonolithFrameBuilder implements BossBody, BossRemains {

    static final MonolithFrameBuilder STONES = new MonolithFrameBuilder();

    private static final int FALL_TICKS = MomentLength.LINGER.ticks();
    private static final float STONES_TURN_RATE = 0.28f;
    /** By phase, in cells: how far out its stones are and how tall each is. */
    private static final float[] RADII = {1f, 1.25f, 1.5f};
    private static final float[] SIZES = {0.8f, 0.95f, 0.98f};
    /** How much farther out it draws them in from as it winds up its shield, and a break flings them. */
    private static final float GATHERED_FROM = 0.4f;
    private static final float FLUNG = 0.55f;
    private static final float GATE_LIFT_CELLS = 0.35f;
    private static final float VOID_CELLS = 0.85f;
    private static final float MAW_CELLS = 0.95f;
    private static final float MAW_OPENS_CELLS = 9f;
    private static final float TAKEN_CELLS = 3f;
    /** By phase, in cells: how wide the lit part of its seam is torn. */
    private static final float[] SEAM_WIDTHS = {0.08f, 0.16f, 0.26f};
    /** After it is taken: how long its seam takes to go out, and when, as the rift shuts, its stones are dragged on. */
    private static final int UNBURN_TICKS = MomentLength.SLOW.ticks();
    private static final int DRAGGED_AFTER_TICKS = FALL_TICKS * 9 / 10;
    private static final int DRAG_TICKS = MomentLength.LINGER.ticks();
    private static final int DRAG_STAGGER_TICKS = MomentLength.SHORT.ticks();
    /**
     * The masses its stones fall into, the nearest first, wedged in the mouth: across the lane and along it, in cells, and
     * how long each is.
     */
    private static final float[][] WEDGE = {{-0.36f, 0.1f, 0.86f}, {0.34f, 0f, 0.78f}, {0f, -0.3f, 0.7f}};
    /** How wide the mouth stays round them, in cells. */
    private static final float SEALED_CELLS = 0.8f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        float cell = mob.cellSize();
        int phase = mob.appearance().phase().shown();
        addSeam(draws, fight, 0f, 1f, at.signAlpha());
        draws.add(piece(Piece.MAW, fight, at, mob.appearance().stoodBack(-mob.distanceToExit()), MAW_CELLS * cell, opened(mob)));
        draws.add(piece(Piece.VOID, fight, at, new Vec2(at.x(), footY), VOID_CELLS * cell * (0.75f + 0.4f * phase),
                phase == 0 ? 0.5f : fight.turned()));
        draws.add(stones(fight, at, footY, Half.BEHIND));
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        draws.add(stones(fight, at, footY, Half.BEFORE));
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    /**
     * Its fall: the rift takes it where it stood as its seam goes out from where it began down to it; as the rift shuts,
     * its stones come out of it as a few masses, dragged on down its course into the mouth, which closes on them.
     */
    @Override
    public int collapseTicks() {
        return FALL_TICKS;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float since = fight.since(Moment.DEATH, BossFight.ANY_TIME);
        DefinedEnemyMob mob = fight.mob();
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (since < 0f || course.isEmpty()) {
            return List.of();
        }
        ArcLengthPath path = course.get();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>();
        float dragged = dragged(since, WEDGE.length - 1);
        addSeam(draws, fight, Math.min(1f, since / UNBURN_TICKS), 1f - dragged, 1f);
        PathPose mouth = path.poseAt(path.totalLength());
        float open = MAW_CELLS * cell * (0.25f + 0.75f * opened(mob));
        float sealed = SEALED_CELLS * cell;
        draws.add(new MonolithDraw(Piece.WEDGED, (float) mouth.position().x(), (float) mouth.position().y(),
                open + (sealed - open) * (float) Easing.inOut(dragged), dragged, 0f, true, 1f));
        addMasses(draws, path, path.totalLength() - mob.distanceToExit(), since, cell);
        if (since < FALL_TICKS) {
            draws.add(new MonolithDraw(Piece.TAKEN, x, footY, TAKEN_CELLS * cell, since / FALL_TICKS, 0f, true, 1f));
        }
        return draws;
    }

    /** How wide its mouth is open, 0 to 1: wider the nearer it comes. */
    private static float opened(DefinedEnemyMob mob) {
        return 0.3f + 0.7f * (1f - (float) Math.min(1, mob.distanceToExit() / (MAW_OPENS_CELLS * mob.cellSize())));
    }

    /** Its stones as they lie wedged in the shut mouth where its lane ends, once its body is gone from the board. */
    @Override
    public List<BossDraw> remains(Left left, float cell) {
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new MonolithDraw(Piece.WEDGED, (float) left.at().x(), (float) left.at().y(), SEALED_CELLS * cell, 1f, 0f, true, 1f));
        for (int i = WEDGE.length - 1; i >= 0; i--) {
            draws.add(mass(i, left.at(), left.facingRadians(), 1f, cell));
        }
        return draws;
    }

    /** How far the mass numbered {@code mass} has been dragged {@code since} ticks after it fell, 0 to 1. */
    private static float dragged(float since, int mass) {
        return Math.clamp((since - DRAGGED_AFTER_TICKS - mass * DRAG_STAGGER_TICKS) / DRAG_TICKS, 0f, 1f);
    }

    /** The masses {@code since} ticks after it fell {@code fell} along {@code course}: rising from the rift, dragged, wedged. */
    private static void addMasses(List<BossDraw> draws, ArcLengthPath course, double fell, float since, float cell) {
        PathPose mouth = course.poseAt(course.totalLength());
        for (int i = WEDGE.length - 1; i >= 0; i--) {
            float t = dragged(since, i);
            if (t <= 0f) {
                continue;
            }
            float drawn = (float) Easing.inOut(t);
            Vec2 on = course.poseAt(fell + (course.totalLength() - fell) * drawn).position();
            MonolithMassDraw mass = mass(i, on, mouth.facingRadians(), drawn, cell);
            float risen = Math.min(1f, t * 6f);
            draws.add(new MonolithMassDraw(mass.x(), mass.y(), mass.size() * risen, mass.turn(), i, risen));
        }
    }

    /** The mass numbered {@code i} at {@code on}, {@code drawn} of the way into the mouth, which faces {@code facing}. */
    private static MonolithMassDraw mass(int i, Vec2 on, double facing, float drawn, float cell) {
        // They take their places in the mouth only as they reach it.
        float across = WEDGE[i][0] * cell * drawn * drawn;
        float along = WEDGE[i][1] * cell * drawn * drawn;
        double cos = Math.cos(facing);
        double sin = Math.sin(facing);
        return new MonolithMassDraw((float) (on.x() - sin * across + cos * along), (float) (on.y() + cos * across + sin * along),
                WEDGE[i][2] * cell, (float) facing + (1.4f + i) * drawn + i * 2.1f, i, 1f);
    }

    /**
     * Its seam along its course: lit from {@code out} of the way it has come down to the end of the cell it stands on,
     * a hairline {@code hair} plain beyond; none for one that walks no course.
     */
    private static void addSeam(List<BossDraw> draws, BossFight fight, float out, float hair, float alpha) {
        DefinedEnemyMob mob = fight.mob();
        MobAppearance seen = mob.appearance();
        Optional<ArcLengthPath> course = seen.course();
        if (course.isEmpty() || (out >= 1f && hair <= 0f)) {
            return;
        }
        float cell = mob.cellSize();
        double total = course.get().totalLength();
        double walked = Math.max(0, total - mob.distanceToExit()) / cell;
        int cells = (int) Math.floor(walked) + 1;
        float litTo = (float) Math.min(total, cells * cell);
        float litFrom = Math.min(litTo, (float) Math.floor(out * cells) * cell);
        int phase = Math.min(seen.phase().shown(), SEAM_WIDTHS.length - 1);
        float turned = mob.isDead() ? 1f : (float) Easing.out(fight.turned());
        float was = SEAM_WIDTHS[Math.max(0, phase - 1)];
        float width = (was + (SEAM_WIDTHS[phase] - was) * turned) * cell;
        // The cell it has just stepped onto flares as it lights, and dims as it walks through it.
        float head = mob.isDead() ? 0f : (float) Math.pow(1 - (walked - Math.floor(walked)), 3);
        float flare = phase == 0 ? 0f : 1f - turned;
        draws.add(new MonolithSeamDraw(course.get(), cell, litFrom, litTo, width, head, flare, hair, fight.isLast(), alpha));
    }

    private static MonolithDraw piece(Piece piece, BossFight fight, EnemyStatusSpot at, Vec2 where, float reach, float share) {
        return new MonolithDraw(piece, (float) where.x(), (float) where.y(), reach, share, at.seconds(), fight.isLast(),
                at.signAlpha());
    }

    private static MonolithStonesDraw stones(BossFight fight, EnemyStatusSpot at, float footY, Half half) {
        DefinedEnemyMob mob = fight.mob();
        int phase = Math.min(mob.appearance().phase().shown(), RADII.length - 1);
        float turned = (float) Easing.out(fight.turned());
        float gate = phase + 1 == RADII.length ? (float) Easing.inOut(fight.turned()) : 0f;
        int count = MonolithStonesDraw.JOINING * (phase + 1);
        Wall wall = Wall.of(fight, count);
        float y = footY + (at.middle() - footY) * Math.max(gate, wall.up()) - gate * GATE_LIFT_CELLS * mob.cellSize();
        float was = RADII[Math.max(0, phase - 1)];
        float radius = (was + (RADII[phase] - was) * turned) * mob.cellSize() * wall.reach();
        return new MonolithStonesDraw(at.x(), y, radius, SIZES[phase] * mob.cellSize(), at.seconds() * STONES_TURN_RATE, count,
                phase == 0 ? 1f : turned, wall.lit(), gate, fight.isLast(), at.signAlpha(), half);
    }

    /**
     * What its shield makes of its stones.
     *
     * @param up    how far they have risen round its body, 0 to 1
     * @param reach how far out they are, as a share of where they circle
     * @param lit   how many burn
     */
    private record Wall(float up, float reach, int lit) {

        static Wall of(BossFight fight, int count) {
            DefinedEnemyMob mob = fight.mob();
            ShieldGauge shield = mob.appearance().shield();
            float gathered = BossFight.gathered(mob);
            if (gathered < 1f) {
                return new Wall(0.6f * gathered, 1f - 0.25f * gathered * gathered, Math.round(count * gathered));
            }
            if (mob.hasEffect(EffectKind.SHIELD) && shield.max() > 0f) {
                return new Wall(1f, 1f, Math.clamp((int) Math.ceil(shield.remaining() / shield.max() * count), 1, count));
            }
            Optional<CastWindUp> cast = mob.moments().casting().windUp();
            if (cast.isPresent() && cast.get().gives().equals(Optional.of(EffectKind.SHIELD))) {
                float fill = (float) Easing.inOut(cast.get().fill());
                return new Wall(fill, 1f + GATHERED_FROM * (float) Math.sin(Math.PI * fill), Math.round(count * fill));
            }
            float broken = fight.shieldBroken();
            float flung = broken >= 0f && broken < 1f ? 1f - broken : 0f;
            // With no shield they burn down with its health.
            int lit = Math.max(1, (int) Math.ceil(mob.appearance().phase().left() * count));
            return new Wall(flung * flung, 1f + FLUNG * (float) Math.sin(Math.PI * flung), lit);
        }
    }
}
