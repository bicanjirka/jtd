package td.ui.enemy;

import td.effect.EffectKind;
import td.effect.ShieldGauge;
import td.enemy.CastWindUp;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.path.ArcLengthPath;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.RiftFall;
import td.ui.render.BossDraw;
import td.ui.render.MonolithDraw;
import td.ui.render.MonolithDraw.Piece;
import td.ui.render.MonolithRiftDraw;
import td.ui.render.MonolithRiftDraw.Stone;
import td.ui.render.MonolithSeamDraw;
import td.ui.render.MonolithStonesDraw;
import td.ui.render.MonolithStonesDraw.Half;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Describes what the Monolith brings with it: the stones that float round it, more in each phase, which burn
 * down one by one with its health or with the shield they rise round it for, and in its last phase stand up as a gate; the rift that opens under it and
 * where it is going; the seam it tears along its way, lit cell by cell behind it and wider in each phase; and how the rift
 * takes it back as it falls, the seam going out behind it and the last of its stones dragged down into the mouth.
 */
final class MonolithFrameBuilder implements BossBody {

    private static final float STONES_TURN_RATE = 0.28f;
    /** By phase, in cells: how far out its stones are and how tall each is. */
    private static final float[] RADII = {1f, 1.25f, 1.5f};
    private static final float[] SIZES = {0.8f, 0.95f, 0.98f};
    /** How much farther out it draws them in from as it winds up its shield, and a break flings them. */
    private static final float GATHERED_FROM = 0.4f;
    private static final float FLUNG = 0.55f;
    private static final float GATE_LIFT_CELLS = 0.35f;
    /** Shares of what is left of the turn once it broke: the gate stands up between them. */
    private static final double GATE_STANDS_FROM = 0.2;
    private static final double GATE_STANDS_BY = 0.95;
    private static final float VOID_CELLS = 0.85f;
    private static final float MAW_CELLS = 0.95f;
    private static final float MAW_OPENS_CELLS = 9f;
    private static final float TAKEN_CELLS = 3f;
    /** By phase, in cells: how wide the lit part of its seam is torn. */
    private static final float[] SEAM_WIDTHS = {0.08f, 0.16f, 0.26f};
    /** After it is killed, in seconds: how long its seam takes to go out. */
    private static final double UNBURNS = MomentLength.SLOW.seconds();
    /** How far out the crust breaks round the mouth, in cells. */
    private static final float BREAKS_CELLS = 2.5f;
    /** The stones the rift leaves, the first to be swallowed first: where each hangs round where it stood, in cells, and how tall it is. */
    private static final float[][] LEFT = {{0.2f, 1.25f, 1.25f}, {-1.35f, 0.1f, 1.15f}, {1.3f, -0.25f, 1.2f}};
    /** How high they float, in cells, and how far of the way down the hole takes them in. */
    private static final float LEFT_FLOATS = 0.95f;
    private static final double GOES_DOWN_FROM = 0.8;
    /** How far the rift tugs at them as it draws the others in. */
    private static final double TUGGED = 0.2;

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
     * Its fall, all of it while the game stands still: the rift takes it where it stood as its seam goes out from where it
     * began down to it, and leaves a few of its stones; as it falls shut the crust breaks round the mouth its course ends in,
     * which drags them down one after another.
     */
    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        OptionalDouble taken = TakenBoss.seconds(mob);
        Optional<ArcLengthPath> course = mob.appearance().course();
        if (taken.isEmpty() || course.isEmpty()) {
            return List.of();
        }
        double since = taken.getAsDouble();
        ArcLengthPath path = course.get();
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>();
        addSeam(draws, fight, (float) Math.min(1, since / UNBURNS), 1f - (float) RiftFall.dragged(RiftFall.STONES - 1, since), 1f);
        Vec2 mouth = path.poseAt(path.totalLength()).position();
        List<Stone> stones = new ArrayList<>(RiftFall.STONES);
        // The last to go lies under those before it.
        for (int i = RiftFall.STONES - 1; i >= 0; i--) {
            if (RiftFall.dragged(i, since) < 1) {
                stones.add(stone(i, path, new Vec2(x, footY), path.totalLength() - mob.distanceToExit(), since, cell));
            }
        }
        draws.add(new MonolithRiftDraw((float) mouth.x(), (float) mouth.y(), BREAKS_CELLS * cell, cell, (float) since,
                MAW_CELLS * cell * (0.25f + 0.75f * opened(mob)), stones));
        if (RiftFall.taken(since) < 1) {
            draws.add(new MonolithDraw(Piece.TAKEN, x, footY, TAKEN_CELLS * cell, (float) RiftFall.taken(since), 0f, true, 1f));
        }
        return draws;
    }

    /**
     * Stone {@code i} of those the rift leaves of what fell at {@code fell}, {@code walked} along {@code course}: thrown out,
     * hanging there, then drawn down the course faster and faster until it goes down where that ends.
     */
    private static Stone stone(int i, ArcLengthPath course, Vec2 fell, double walked, double since, float cell) {
        double dragged = RiftFall.dragged(i, since);
        double way = Math.pow(dragged, 2.1);
        double down = Easing.inOut(GOES_DOWN_FROM, 1, dragged);
        double out = RiftFall.flownOut(since);
        double pull = Math.sin(Math.PI * RiftFall.taken(since)) * TUGGED;
        double from = out * (1 - pull) * (1 - way) * (1 - way) * cell;
        Vec2 on = dragged > 0 ? course.poseAt(walked + (course.totalLength() - walked) * way).position() : fell;
        double hop = Math.sin(Math.PI * out) * 0.9;
        double bob = 0.14 * Math.sin(since * (1.9 + 0.3 * i) + i * 2.1) * (1 - way);
        double lift = (LEFT_FLOATS * out + hop + bob) * (1 - 0.6 * way) * (1 - down) - 0.25 * down;
        double turn = (0.2 + 0.1 * i) * Math.sin(since * (1.1 + 0.2 * i) + i) + (i % 2 == 0 ? 1 : -1) * (4 * (1 - out) + 2.2 * way + 3.5 * down * down);
        return new Stone(i, (float) (on.x() + LEFT[i][0] * from), (float) (on.y() + LEFT[i][1] * from), (float) (lift * cell),
                (float) (LEFT[i][2] * cell * (0.7 + 0.3 * out) * (1 - 0.8 * down)), (float) turn, (float) down);
    }

    /** How wide its mouth is open, 0 to 1: wider the nearer it comes. */
    private static float opened(DefinedEnemyMob mob) {
        return 0.3f + 0.7f * (1f - (float) Math.min(1, mob.distanceToExit() / (MAW_OPENS_CELLS * mob.cellSize())));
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
        float flare = Math.max(phase == 0 ? 0f : 1f - turned, 0.8f * flare(mob));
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
        float gate = phase + 1 == RADII.length ? (float) Easing.inOut(GATE_STANDS_FROM, GATE_STANDS_BY, fight.turned()) : 0f;
        int count = MonolithStonesDraw.JOINING * (phase + 1);
        Wall wall = Wall.of(fight, count);
        float y = footY + (at.middle() - footY) * Math.max(gate, wall.up()) - gate * GATE_LIFT_CELLS * mob.cellSize();
        float was = RADII[Math.max(0, phase - 1)];
        float radius = (was + (RADII[phase] - was) * turned) * mob.cellSize() * wall.reach();
        return new MonolithStonesDraw(at.x(), y, radius, SIZES[phase] * mob.cellSize(), at.seconds() * STONES_TURN_RATE + swirl(mob), count,
                phase == 0 ? 1f : MonolithBeats.joined(fight.turned()), wall.lit(), flare(mob), at.seconds(), gate, fight.isLast(), at.signAlpha(), half);
    }

    /** How far a turn has swept its stones round on top of their own way: once round, so that they go on from where they were. */
    private static float swirl(DefinedEnemyMob mob) {
        return (float) (EnemyEffects.TAU * Easing.inOut(mob.appearance().phase().turnShare()));
    }

    /** How bright what burns of it flares with the melody of its turn. */
    private static float flare(DefinedEnemyMob mob) {
        float share = mob.appearance().phase().turnShare();
        return mob.isDead() || share >= 1f ? 0f : MonolithBeats.flare(share);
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
            if (BossFight.gathered(mob) < 1f) {
                float gathered = MonolithBeats.gathered(BossFight.gathered(mob));
                return new Wall(0.6f * gathered, 1f - 0.25f * gathered * gathered, Math.round(count * gathered));
            }
            float broken = fight.shieldBroken();
            float flung = broken >= 0f && broken < 1f ? 1f - broken : 0f;
            // Stones a broken shield flung come back in their own time, also into one that stands already.
            float out = 1f + FLUNG * (float) Math.sin(Math.PI * flung);
            if (mob.hasEffect(EffectKind.SHIELD) && shield.max() > 0f) {
                return new Wall(1f, out, Math.clamp((int) Math.ceil(shield.remaining() / shield.max() * count), 1, count));
            }
            Optional<CastWindUp> cast = mob.moments().casting().windUp();
            if (cast.isPresent() && cast.get().gives().equals(Optional.of(EffectKind.SHIELD))) {
                float fill = (float) Easing.inOut(cast.get().fill());
                return new Wall(fill, out + GATHERED_FROM * (float) Math.sin(Math.PI * fill), Math.round(count * fill));
            }
            // With no shield they burn down with its health.
            int lit = Math.max(1, (int) Math.ceil(mob.appearance().phase().left() * count));
            return new Wall(flung * flung, out, lit);
        }
    }
}
