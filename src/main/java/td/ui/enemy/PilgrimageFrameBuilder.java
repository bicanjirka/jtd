package td.ui.enemy;

import td.effect.EffectKind;
import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobAppearance;
import td.enemy.MobMoments.Moment;
import td.enemy.Rank;
import td.path.Vec2;
import td.ui.paint.BoardProjection;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.PilgrimageDraw;
import td.ui.render.PilgrimageDraw.Piece;
import td.ui.render.PilgrimageLanternsDraw;
import td.ui.render.PilgrimageLightsDraw;
import td.ui.render.PilgrimageLightsDraw.Light;
import td.ui.render.PilgrimageRoadDraw;
import td.ui.render.PilgrimageTollDraw;
import td.ui.render.PilgrimageTrainDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the march the Pilgrimage leads: the train of its cloak on the road behind it, a lamp on it for each death
 * that would strip it; the hood at the head of the lane its pilgrims come out of, and the tolls of its bell that run
 * back there for them; the light each of them carries, and the thread that snaps as one is killed.
 */
final class PilgrimageFrameBuilder implements BossBody {

    /** In cells: how long its train is, whole and while it is alone, how wide, and how fine its course is laid. */
    private static final float TRAIN_CELLS = 5f;
    private static final float ALONE_CELLS = 1.6f;
    private static final float WIDE_CELLS = 1f;
    private static final float STEP_CELLS = 0.25f;
    private static final float NECK_CELLS = 0.1f;
    /** A toll: how long it runs, and how much of the road it lights. */
    private static final int TOLL_TICKS = MomentLength.SLOW.ticks();
    private static final float TOLL_CELLS = 2.2f;
    private static final float TOLL_WIDE_CELLS = 1.1f;
    /** How far ahead of it a toll runs on its last mile. */
    private static final float AHEAD_CELLS = 14f;
    private static final int SNAPS_TICKS = MomentLength.SHORT.ticks();
    private static final int LOST_TICKS = MomentLength.LONG.ticks();
    private static final int BARE_TICKS = MomentLength.SLOW.ticks();
    private static final float BARE_CELLS = 7f;
    /** By phase: how big the gate stands, in cells, how far its eyes are open, and how wide the road is, in cells. */
    private static final float[] GATE_CELLS = {0f, 0.9f, 1.15f, 1.4f};
    private static final float[] GATE_OPEN = {0f, 0.3f, 0.6f, 1f};
    private static final float[] ROAD_CELLS = {0f, 0.22f, 0.46f, 0.8f};
    private static final float ROAD_STEP_CELLS = 0.4f;
    private static final float LIGHT_CELLS = 0.3f;
    private static final float STREAK_CELLS = 1.5f;
    /** Its fall: how long it takes, and how far the dark runs that puts the lights out. */
    private static final int FALL_TICKS = 2 * MomentLength.LINGER.ticks();
    private static final float GUTTERS = 0.22f;
    private static final float GUTTER_CELLS = 26f;
    private static final float EMPTY_CELLS = 2f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return PilgrimagePoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        PilgrimagePoses worn = PilgrimagePoses.of(mob);
        if (worn.stage() != PilgrimagePoses.ALONE) {
            int phase = Math.min(mob.appearance().phase().shown(), ROAD_CELLS.length - 1);
            float risen = phase == 1 ? fight.turned() : 1f;
            draws.add(this.road(fight, 0f, ROAD_CELLS[phase] * risen, at.signAlpha()));
            this.addGate(draws, fight, GATE_OPEN[phase] * risen, at.seconds());
        }
        this.addTolls(draws, fight);
        draws.add(this.train(fight, worn, at));
        draws.add(new PilgrimageLightsDraw(this.lights(fight, Float.MAX_VALUE), true));
        float bare = fight.since(Moment.CALLED_FELL, BARE_TICKS) / BARE_TICKS;
        if (worn.bare() && mob.appearance().called().killed() == PilgrimagePoses.faith(mob) && bare >= 0f && bare < 1f) {
            draws.add(this.piece(Piece.BARE, fight, new Vec2(at.x(), footY), BARE_CELLS, bare, at.seconds()));
        }
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>();
        draws.add(new PilgrimageLightsDraw(this.lights(fight, Float.MAX_VALUE), false));
        this.addSnaps(draws, fight, at);
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        float seconds = gone * FALL_TICKS / TickRate.TICKS_PER_SECOND;
        List<BossDraw> draws = new ArrayList<>();
        if (gone < GUTTERS) {
            draws.add(this.road(fight, gone / GUTTERS, ROAD_CELLS[ROAD_CELLS.length - 1], 1f));
        }
        this.addGate(draws, fight, 1f - Math.min(1f, gone / GUTTERS), seconds);
        draws.add(new PilgrimageTrainDraw(this.course(fight, TRAIN_CELLS), WIDE_CELLS * fight.mob().cellSize(), PilgrimagePoses.lampsLit(fight.mob()),
                1f, Math.max(0f, 1f - gone / GUTTERS * 2f), -1f, 0f, seconds, 1f - (float) Easing.inOut(0.8, 1, gone)));
        if (gone < GUTTERS) {
            float out = gone / GUTTERS * GUTTER_CELLS * fight.mob().cellSize();
            draws.add(new PilgrimageLightsDraw(this.lights(fight, out), true));
            draws.add(new PilgrimageLightsDraw(this.lights(fight, out), false));
        }
        draws.add(this.piece(Piece.EMPTIES, fight, new Vec2(x, footY), EMPTY_CELLS, gone, seconds));
        draws.add(new PilgrimageLanternsDraw(roadCourse(fight, 0f), gone));
        return draws;
    }

    private PilgrimageTrainDraw train(BossFight fight, PilgrimagePoses worn, EnemyStatusSpot at) {
        float cell = fight.mob().cellSize();
        float turned = fight.turned();
        boolean unfurls = worn.stage() == PilgrimagePoses.LEADING && fight.mob().appearance().phase().shown() == 1;
        float lit = worn.stage() == PilgrimagePoses.ALONE ? 0f : unfurls ? turned : 1f;
        float length = worn.stage() == PilgrimagePoses.ALONE ? ALONE_CELLS
                : ALONE_CELLS + (TRAIN_CELLS - ALONE_CELLS) * (unfurls ? (float) Easing.out(turned) : 1f);
        float lost = fight.since(Moment.CALLED_FELL, LOST_TICKS) / LOST_TICKS;
        return new PilgrimageTrainDraw(this.course(fight, length), WIDE_CELLS * cell, PilgrimagePoses.lampsLit(fight.mob()), lost < 0f || fight.mob().appearance().called().killed() > PilgrimagePoses.faith(fight.mob()) ? 1f : lost,
                lit, tollAge(fight) < 0f ? -1f : tollAge(fight) * 3f, worn.stage() == PilgrimagePoses.LAST_MILE ? 1f : 0.35f, at.seconds(),
                at.signAlpha());
    }

    /** The road it has walked, from its neck {@code cells} back, or to where the lane begins if that is nearer. */
    private List<Vec2> course(BossFight fight, float cells) {
        MobAppearance seen = fight.mob().appearance();
        float cell = fight.mob().cellSize();
        // The road is asked for from where it stands at the tick's end, which the frame may be short of.
        double behind = fight.mob().isDead() ? 0 : seen.walked(1.0) - seen.walked(fight.into());
        double most = Math.min(cells * cell, seen.walked(fight.into()));
        List<Vec2> course = new ArrayList<>();
        for (double back = NECK_CELLS * cell; back <= most; back += STEP_CELLS * cell) {
            course.add(seen.stoodBack(behind + back));
        }
        return course;
    }

    /** Its road, but for the {@code gone} share of it nearest its foot. */
    private PilgrimageRoadDraw road(BossFight fight, float gone, float cells, float strength) {
        return new PilgrimageRoadDraw(roadCourse(fight, gone), cells * fight.mob().cellSize(), strength);
    }

    private static List<Vec2> roadCourse(BossFight fight, float gone) {
        MobAppearance seen = fight.mob().appearance();
        float cell = fight.mob().cellSize();
        double walked = seen.walked(1.0);
        List<Vec2> course = new ArrayList<>();
        for (double back = walked * gone; back < walked; back += ROAD_STEP_CELLS * cell) {
            course.add(seen.stoodBack(back));
        }
        course.add(seen.stoodBack(walked));
        return course;
    }

    /** How long ago its bell was last tolled for another pilgrim, 0 to 1; a negative number if it was not. */
    private static float tollAge(BossFight fight) {
        Optional<AbilityCast> last = fight.mob().moments().lastAbilityCast();
        int cast = last.isPresent() ? last.get().tick() : -TOLL_TICKS;
        float since = fight.gameTime() - cast + fight.into();
        return since < TOLL_TICKS ? since / TOLL_TICKS : -1f;
    }

    /** The toll that runs back to the head of the lane, and on its last mile the one that runs on ahead. */
    private void addTolls(List<BossDraw> draws, BossFight fight) {
        float age = tollAge(fight);
        if (age < 0f) {
            return;
        }
        double walked = fight.mob().appearance().walked(fight.into());
        draws.add(this.toll(fight, walked * age, 1, 1f - 0.6f * age));
        if (fight.isLast()) {
            draws.add(this.toll(fight, -AHEAD_CELLS * fight.mob().cellSize() * age, -1, 1f - age));
        }
    }

    /** One whose front is {@code back} along the road behind it, running {@code way}: 1 back, -1 on. */
    private PilgrimageTollDraw toll(BossFight fight, double back, int way, float strength) {
        float cell = fight.mob().cellSize();
        List<Vec2> course = new ArrayList<>();
        for (double tail = 0; tail <= Math.min(TOLL_CELLS * cell, Math.abs(back)); tail += STEP_CELLS * cell) {
            course.add(fight.mob().appearance().stoodBack(back - way * tail));
        }
        return new PilgrimageTollDraw(course, TOLL_WIDE_CELLS * cell, strength);
    }

    /** The hood at the head of the lane, {@code open} 0 to 1. */
    private void addGate(List<BossDraw> draws, BossFight fight, float open, float seconds) {
        MobAppearance seen = fight.mob().appearance();
        float cell = fight.mob().cellSize();
        Vec2 head = seen.stoodBack(seen.walked(1.0));
        Vec2 stands = new Vec2(Math.clamp(head.x(), cell, seen.board().maxX() - cell), Math.clamp(head.y(), cell, seen.board().maxY() - cell));
        float age = tollAge(fight);
        draws.add(this.piece(Piece.GATE, fight, stands, GATE_CELLS[Math.clamp(fight.mob().appearance().phase().shown(), 1, GATE_CELLS.length - 1)] * (age < 0f ? 1f : 1f + 0.15f * (1f - age)), open, seconds));
    }

    /** The lights of its pilgrims, but those within {@code dark} pixels of it. */
    private List<Light> lights(BossFight fight, float dark) {
        List<Light> lights = new ArrayList<>();
        for (DefinedEnemyMob pilgrim : fight.mob().appearance().calledBodies()) {
            boolean out = dark != Float.MAX_VALUE && Math.hypot(pilgrim.getX() - fight.mob().getX(), pilgrim.getY() - fight.mob().getY()) < dark;
            if (pilgrim.validTarget() && !out) {
                lights.add(light(pilgrim, fight.into()));
            }
        }
        return lights;
    }

    private static Light light(DefinedEnemyMob pilgrim, float into) {
        MobAppearance seen = pilgrim.appearance();
        float x = (float) (seen.prevX() + (pilgrim.getX() - seen.prevX()) * into);
        float y = (float) (seen.prevY() + (pilgrim.getY() - seen.prevY()) * into);
        float cell = pilgrim.cellSize();
        float size = cell * LIGHT_CELLS * (pilgrim.getRank().ordinal() >= Rank.ELITE.ordinal() ? 1.35f : 1f);
        boolean runs = pilgrim.hasEffect(EffectKind.SPRINTING);
        double heading = seen.headingRadians();
        float streak = runs ? STREAK_CELLS * cell : 0f;
        return new Light(x, y, size, x - (float) Math.cos(heading) * streak, y - (float) Math.sin(heading) * streak);
    }

    /** A thread for each pilgrim just killed, from where it fell to its lamp. */
    private void addSnaps(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at) {
        for (DefinedEnemyMob pilgrim : fight.mob().appearance().calledBodies()) {
            if (pilgrim.wasKilled()) {
                float since = fight.since(pilgrim, Moment.DEATH, SNAPS_TICKS - 1);
                if (since >= 0f) {
                    draws.add(new PilgrimageDraw(Piece.THREAD, (float) pilgrim.getX(), (float) pilgrim.getY(), fight.mob().cellSize(), at.x(),
                            at.middle() - (float) (BoardProjection.LIFT * fight.mob().getBodyScale()), since / SNAPS_TICKS, at.seconds()));
                }
            }
        }
    }

    private PilgrimageDraw piece(Piece piece, BossFight fight, Vec2 at, float cells, float share, float seconds) {
        return new PilgrimageDraw(piece, (float) at.x(), (float) at.y(), cells * fight.mob().cellSize(), (float) at.x(), (float) at.y(), share, seconds);
    }
}
