package td.ui.enemy;

import td.enemy.BodyArchetype;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.HauntedStretch;
import td.enemy.MobAppearance;
import td.enemy.MobHaunt;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.HauntingDraw;
import td.ui.render.HauntingDraw.Piece;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingMistDraw.Bank;
import td.ui.render.HauntingSeamsDraw;
import td.ui.render.HauntingSeamsDraw.Seam;
import td.ui.render.HauntingTrackDraw;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the lanes the Haunting haunts: a seam at each end of every stretch it has yet to walk, the stretch it walks
 * filling as it is hurt there, the mist on those it crossed unhurt and where it comes back next; what is left of it
 * while its mist is up and fights; and the seams going out from where it falls.
 */
final class HauntingFrameBuilder implements BossBody {

    private static final float STEP_CELLS = 0.25f;
    private static final float SEAM_CELLS = 0.42f;
    private static final float SEAM_LIGHT = 0.45f;
    private static final float NEXT_CELLS = 0.55f;
    private static final int GATHERS_TICKS = MomentLength.SLOW.ticks();
    private static final int STANDS_TICKS = MomentLength.SLOW.ticks();
    private static final int WHOLE_TICKS = MomentLength.LONG.ticks();
    private static final int CLOSES_TICKS = MomentLength.BEAT.ticks();
    /** How long it takes the last of those that rise to come up. */
    private static final int RISES_TICKS = MomentLength.BEAT.ticks();
    private static final int RETURNS_TICKS = 3 * MomentLength.BEAT.ticks();
    private static final int FLASH_TICKS = MomentLength.BEAT.ticks();
    private static final float FLASH_CELLS = 2f;
    private static final float HOOD_CELLS = 1f;
    /** The phase its mist is up in. */
    private static final int RISING = 2;
    private static final int FALL_TICKS = 2 * MomentLength.LINGER.ticks();
    /** How far the seams go out from where it falls, in cells, by what share of the fall, and over how much of the way. */
    private static final float WAVE_CELLS = 30f;
    private static final float WAVE_SHARE = 0.55f;
    private static final float FRONT_CELLS = 3f;
    private static final float LIFT_CELLS = 9f;

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        this.addGround(draws, fight, at.seconds());
        int leaked = 0;
        for (DefinedEnemyMob sent : mob.appearance().errand().sent()) {
            leaked += sent.fate() == Fate.LEAKED ? 1 : 0;
        }
        if (fight.isLast() && leaked > 0) {
            double heading = mob.appearance().headingRadians();
            draws.add(new HauntingDraw(Piece.TRAIL, at.x(), footY, mob.cellSize(), at.x() - (float) Math.cos(heading),
                    footY - (float) Math.sin(heading), at.signAlpha(), leaked, at.seconds()));
        }
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        MobAppearance seen = fight.mob().appearance();
        List<BossDraw> draws = new ArrayList<>(fight.shed(at.x(), footY));
        if (seen.errand().isAway()) {
            this.addGround(draws, fight, at.seconds());
            if (seen.phase().shown() == RISING) {
                draws.add(piece(Piece.HOOD, fight, at.x(), footY, HOOD_CELLS, 0f, at.seconds()));
            }
        }
        float back = fight.since(Moment.CAME_BACK, FLASH_TICKS) / FLASH_TICKS;
        if (back >= 0f && back < 1f && seen.phase().shown() > 0) {
            draws.add(piece(Piece.FLASH, fight, at.x(), footY, FLASH_CELLS, back, at.seconds()));
        }
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        float seconds = gone * FALL_TICKS / TickRate.TICKS_PER_SECOND;
        float cell = fight.mob().cellSize();
        float out = gone / WAVE_SHARE * WAVE_CELLS * cell;
        List<Seam> seams = new ArrayList<>();
        List<BossDraw> draws = new ArrayList<>();
        Optional<MobHaunt> haunt = fight.mob().appearance().mechanic(MobHaunt.class);
        if (haunt.isPresent()) {
            for (HauntedStretch stretch : haunt.get().stretches()) {
                addSeam(seams, stretch, 0, passes(stretch.start(), x, footY, out, cell));
                addSeam(seams, stretch, stretch.length(), passes(stretch.end(), x, footY, out, cell));
            }
            draws.add(new HauntingSeamsDraw(seams, SEAM_CELLS * cell));
            this.addLifting(draws, fight, haunt.get(), new Vec2(x, footY), out, seconds);
        }
        draws.add(piece(Piece.SHROUD, fight, x, footY, HOOD_CELLS, gone, seconds));
        draws.add(piece(Piece.HOOD, fight, x, footY, HOOD_CELLS, gone, seconds));
        return draws;
    }

    /** Whether {@code mob} is one that rises out of the mist, and those before it come up first. */
    static boolean hasYetToRise(DefinedEnemyMob mob, int gameTime) {
        if (mob.definition().archetype() != BodyArchetype.SHADE) {
            return false;
        }
        int since = mob.moments().ticksSince(Moment.ABILITY_SPAWN, gameTime).orElse(RISES_TICKS);
        if (since >= RISES_TICKS) {
            return false;
        }
        Optional<DefinedEnemyMob> caller = mob.callerMob();
        if (caller.isEmpty()) {
            return false;
        }
        List<DefinedEnemyMob> sent = caller.get().appearance().errand().sent();
        return since < sent.indexOf(mob) * RISES_TICKS / sent.size();
    }

    /** How brightly a seam at {@code at} burns as what goes out from its fall is {@code out} on: full until then, then not at all. */
    private static float passes(Vec2 at, float x, float y, float out, float cell) {
        float left = (float) Math.hypot(at.x() - x, at.y() - y) - out;
        return Math.clamp(1f + left / (FRONT_CELLS * cell), 0f, 1f);
    }

    private void addGround(List<BossDraw> draws, BossFight fight, float seconds) {
        MobAppearance seen = fight.mob().appearance();
        Optional<MobHaunt> kept = seen.mechanic(MobHaunt.class);
        if (kept.isEmpty() || kept.get().stretches().isEmpty()) {
            return;
        }
        MobHaunt haunt = kept.get();
        boolean away = seen.errand().isAway();
        draws.add(new HauntingSeamsDraw(seams(haunt, seen.piece(), away), SEAM_CELLS * fight.mob().cellSize()));
        this.addMist(draws, fight, haunt, false, seconds);
        this.addMist(draws, fight, haunt, true, seconds);
        if (!away) {
            draws.add(this.track(fight, haunt, seen.piece(), haunt.covered(fight.mob()), 0f));
        }
        this.addClosing(draws, fight, haunt, seen.piece() - 1);
        this.addNext(draws, fight, haunt.stretches(), seconds);
    }

    private static boolean goesOnInto(HauntedStretch stretch, List<HauntedStretch> ahead) {
        for (HauntedStretch other : ahead) {
            if (goesOn(stretch, other)) {
                return true;
            }
        }
        return false;
    }

    /** Those of every stretch ahead, but the one it walks, which is marked otherwise. */
    private static List<Seam> seams(MobHaunt haunt, int here, boolean away) {
        List<HauntedStretch> ahead = haunt.stretches().subList(away ? here : here + 1, haunt.stretches().size());
        List<Seam> seams = new ArrayList<>();
        for (HauntedStretch stretch : ahead) {
            addSeam(seams, stretch, 0, SEAM_LIGHT);
            if (!goesOnInto(stretch, ahead)) {
                addSeam(seams, stretch, stretch.length(), SEAM_LIGHT);
            }
        }
        return seams;
    }

    private static boolean goesOn(HauntedStretch stretch, HauntedStretch other) {
        return other.lane() == stretch.lane() && Math.abs(other.ground().from() - stretch.ground().to()) < 1;
    }

    private static void addSeam(List<Seam> seams, HauntedStretch stretch, double along, float light) {
        if (light > 0f) {
            Vec2 at = stretch.at(along);
            Vec2 from = stretch.at(Math.max(0, along - 1));
            Vec2 to = stretch.at(Math.min(stretch.length(), along + 1));
            double far = Math.max(1e-6, Math.hypot(to.x() - from.x(), to.y() - from.y()));
            seams.add(new Seam((float) at.x(), (float) at.y(), (float) (-(to.y() - from.y()) / far), (float) ((to.x() - from.x()) / far), light));
        }
    }

    /** The banks that lie on their lanes, or those that stand up off them. */
    private void addMist(List<BossDraw> draws, BossFight fight, MobHaunt haunt, boolean standing, float seconds) {
        int ticks = standing ? STANDS_TICKS : GATHERS_TICKS;
        List<Bank> banks = new ArrayList<>();
        for (int i = 0; i < haunt.stretches().size(); i++) {
            float share = (fight.gameTime() - haunt.markedAt(i) + fight.into()) / ticks;
            if (haunt.mark(i) == (standing ? MobHaunt.Mark.RISEN : MobHaunt.Mark.MISTY) && (!standing || share < 1f)) {
                banks.add(new Bank(course(haunt.stretches().get(i), fight.mob().cellSize()), Math.min(1f, share), i));
            }
        }
        if (!banks.isEmpty()) {
            draws.add(new HauntingMistDraw(banks, standing, seconds));
        }
    }

    /** The banks still lying as it fell at {@code from}, each going up as what goes out from there, {@code out} on, is by. */
    private void addLifting(List<BossDraw> draws, BossFight fight, MobHaunt haunt, Vec2 from, float out, float seconds) {
        float cell = fight.mob().cellSize();
        List<Bank> lie = new ArrayList<>();
        List<Bank> lift = new ArrayList<>();
        for (int i = 0; i < haunt.stretches().size(); i++) {
            if (haunt.mark(i) == MobHaunt.Mark.MISTY) {
                Vec2 at = haunt.stretches().get(i).at(haunt.stretches().get(i).length() / 2);
                float by = (out - (float) Math.hypot(at.x() - from.x(), at.y() - from.y())) / (LIFT_CELLS * cell);
                List<Vec2> course = course(haunt.stretches().get(i), cell);
                if (by < 0f) {
                    lie.add(new Bank(course, 1f, i));
                } else if (by < 1f) {
                    lift.add(new Bank(course, by, i));
                }
            }
        }
        draws.add(new HauntingMistDraw(lie, false, seconds));
        draws.add(new HauntingMistDraw(lift, true, seconds));
    }

    private HauntingTrackDraw track(BossFight fight, MobHaunt haunt, int number, float covered, float closed) {
        MobAppearance seen = fight.mob().appearance();
        float whole = closed > 0f ? 1f : haunt.coveredAt().isEmpty() ? -1f
                : Math.min(1f, (fight.gameTime() - haunt.coveredAt().getAsInt() + fight.into()) / WHOLE_TICKS);
        float cell = fight.mob().cellSize();
        return new HauntingTrackDraw(course(haunt.stretches().get(number), cell), covered, whole, closed, seen.isPastHalfOfPiece());
    }

    /** The one it was hurt on just now. */
    private void addClosing(List<BossDraw> draws, BossFight fight, MobHaunt haunt, int number) {
        if (number >= 0 && haunt.mark(number) == MobHaunt.Mark.CLEAR) {
            float closed = (fight.gameTime() - haunt.markedAt(number) + fight.into()) / CLOSES_TICKS;
            if (closed > 0f && closed < 1f) {
                draws.add(this.track(fight, haunt, number, 1f, closed));
            }
        }
    }

    /** Where it comes back next, once half of where it is lies behind it, and what goes there ahead of it. */
    private void addNext(List<BossDraw> draws, BossFight fight, List<HauntedStretch> stretches, float seconds) {
        MobAppearance seen = fight.mob().appearance();
        int here = seen.piece();
        boolean away = seen.errand().isAway();
        float crossed = fight.since(Moment.CROSSED, RETURNS_TICKS) / RETURNS_TICKS;
        if (away && here > 0 && crossed >= 0f && crossed < 1f) {
            Vec2 left = stretches.get(here - 1).end();
            Vec2 to = stretches.get(here).start();
            float cell = fight.mob().cellSize();
            draws.add(piece(Piece.RETURNS, fight, (float) to.x(), (float) to.y(), NEXT_CELLS, crossed, seconds));
            draws.add(new HauntingDraw(Piece.WISP, (float) left.x(), (float) left.y(), cell, (float) to.x(), (float) to.y(), crossed, 1, seconds));
        } else if (!away && seen.isPastHalfOfPiece() && here + 1 < stretches.size()) {
            Vec2 to = stretches.get(here + 1).start();
            draws.add(piece(Piece.NEXT, fight, (float) to.x(), (float) to.y(), NEXT_CELLS, 0f, seconds));
        }
    }

    /** The lane along {@code stretch}. */
    private static List<Vec2> course(HauntedStretch stretch, float cell) {
        int steps = Math.max(1, (int) Math.round(stretch.length() / (STEP_CELLS * cell)));
        List<Vec2> course = new ArrayList<>(steps + 1);
        for (int i = 0; i <= steps; i++) {
            course.add(stretch.at(stretch.length() * i / steps));
        }
        return course;
    }

    private static HauntingDraw piece(Piece piece, BossFight fight, float x, float y, float cells, float share, float seconds) {
        return new HauntingDraw(piece, x, y, cells * fight.mob().cellSize(), x, y, share, 1, seconds);
    }
}
