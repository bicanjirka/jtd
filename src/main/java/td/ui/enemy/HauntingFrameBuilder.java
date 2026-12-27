package td.ui.enemy;

import td.board.BoardGeometry;
import td.enemy.AbilityCast;
import td.enemy.DefinedEnemyMob;
import td.enemy.EnemyInspection.Fate;
import td.enemy.HauntedStretch;
import td.enemy.MobAppearance;
import td.enemy.MobHaunt;
import td.enemy.MobHaunt.Edge;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.BoardProjection;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.HauntingClothDraw;
import td.ui.render.HauntingDraw;
import td.ui.render.HauntingDraw.Piece;
import td.ui.render.HauntingLeavesDraw;
import td.ui.render.HauntingMistDraw;
import td.ui.render.HauntingMistDraw.Bank;
import td.ui.render.HauntingScrapsDraw;
import td.ui.render.HauntingSeamsDraw;
import td.ui.render.HauntingSeamsDraw.Seam;
import td.ui.render.HauntingTrackDraw;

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
    /** How far the ground where it comes back next is torn open once it leaves for there, 0 to 1. */
    static final float WAITS_OPEN = 0.6f;
    /** How far it is open as it first cracks. */
    static final float CRACKS_OPEN = 0.12f;
    private static final int GATHERS_TICKS = MomentLength.SLOW.ticks();
    private static final int STANDS_TICKS = MomentLength.SLOW.ticks();
    private static final int WHOLE_TICKS = MomentLength.LONG.ticks();
    private static final int CLOSES_TICKS = MomentLength.BEAT.ticks();
    /** How long it takes the last of those that rise to come up. */
    private static final int RISES_TICKS = MomentLength.BEAT.ticks();
    private static final int RETURNS_TICKS = 3 * MomentLength.BEAT.ticks();
    /** How long at most it stands open before what comes back is there. */
    private static final int HELD_TICKS = 5;
    private static final int SHUTS_TICKS = MomentLength.SHORT.ticks();
    private static final int FLASH_TICKS = MomentLength.BEAT.ticks();
    /** Its lamp goes out as it is killed, before anything else gives way, and then its cloth comes down. */
    static final int LAMP_TICKS = MomentLength.SHORT.ticks();
    private static final float LAMP_FLARES = 0.35f;
    private static final float FLARES = 0.7f;
    private static final int DROPS_TICKS = MomentLength.BEAT.ticks();
    /** How much of its height the cloth it left standing keeps, and how much more of it each light it is fed, up to a few. */
    private static final float STANDS_TALL = 0.42f;
    private static final float FED_TALL = 0.05f;
    private static final float MOST_FED = 5f;
    /** How large the flame in it is for the first light it is fed, and how much larger for each more. */
    private static final float FED_FLAME = 1f;
    private static final float FED_MORE = 0.14f;
    private static final float FALLEN_TALL = 0.1f;
    private static final int LEAVES_TICKS = MomentLength.SHORT.ticks();
    private static final int RAG_TICKS = MomentLength.SLOW.ticks();
    private static final int FEEDS_TICKS = MomentLength.LONG.ticks();
    private static final int FED_TICKS = MomentLength.SHORT.ticks();
    /** How long before a light is all the way home the flame it feeds begins to grow, so that it is never dark between them. */
    private static final int CATCHES_TICKS = 3;
    /** How far inside the board's edge a stretch counts as on it, how much further on the ground tears, and by what share of its veiled half at most, in cells. */
    private static final float EDGE_CELLS = 0.45f;
    private static final float TEARS_CELLS = 0.6f;
    private static final double LEADS_MOST = 0.85;
    /** How far aside of a hood under the board's edge its badge goes. */
    private static final float ASIDE = 1.9f;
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
        addScraps(draws, fight, at.x(), footY);
        int leaked = 0;
        for (DefinedEnemyMob sent : mob.appearance().errand().sent()) {
            leaked += sent.fate() == Fate.LEAKED ? 1 : 0;
        }
        Optional<AbilityCast> wail = mob.moments().strikeWithin(fight.gameTime(), FLASH_TICKS - 1);
        // In a turn into a phase it is seen itself first.
        if (wail.isPresent() && SplitBodies.turnShare(mob) >= 1f) {
            MobAppearance seen = mob.appearance();
            int since = fight.gameTime() - wail.get().tick();
            Vec2 from = seen.stoodBack(seen.walked(1) - seen.walkedBefore(since));
            draws.add(new HauntingDraw(Piece.FLASH, (float) from.x(), (float) from.y(), wail.get().radius(), (float) from.x(), (float) from.y(),
                    (since + fight.into()) / FLASH_TICKS, 1, at.seconds()));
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
        List<BossDraw> draws = new ArrayList<>();
        if (seen.errand().isAway()) {
            addScraps(draws, fight, at.x(), footY);
            this.addGround(draws, fight, at.seconds());
            addLeaving(draws, fight);
            if (seen.errand().waitsForSent()) {
                this.addLeft(draws, fight, at.x(), footY, at.seconds());
            }
        }
        return draws;
    }

    /** Its cloth drawn after it into the ground, where it left a moment ago. */
    private static void addLeaving(List<BossDraw> draws, BossFight fight) {
        DefinedEnemyMob mob = fight.mob();
        float gone = fight.since(Moment.CROSSED, LEAVES_TICKS) / LEAVES_TICKS;
        Optional<MobHaunt> haunt = mob.appearance().mechanic(MobHaunt.class);
        int left = mob.appearance().piece() - 1;
        if (gone >= 0f && gone < 1f && haunt.isPresent() && left >= 0) {
            Edge end = haunt.get().end(left);
            double heading = Math.atan2(-end.across().x(), end.across().y());
            draws.add(new HauntingLeavesDraw(EnemyBodyFrameBuilder.drawn(fight.look(), mob, (float) end.at().x(), (float) end.at().y(), heading,
                    mob.getBodyScale(), 0f, 1.0), gone));
        }
    }

    private static void addScraps(List<BossDraw> draws, BossFight fight, float x, float footY) {
        BossDebrisDraw scraps = fight.pieces(x, footY);
        if (scraps != null) {
            draws.add(new HauntingScrapsDraw(scraps));
        }
    }

    /** Its cloth left standing where it went, and what comes home to it: a scrap of each killed, the light of each that got through. */
    private void addLeft(List<BossDraw> draws, BossFight fight, float x, float footY, float seconds) {
        float cell = fight.mob().cellSize();
        List<DefinedEnemyMob> sent = fight.mob().appearance().errand().sent();
        EnemyBodyDraw stood = stood(fight, x, footY);
        List<BossDraw> behind = new ArrayList<>();
        List<BossDraw> homing = new ArrayList<>();
        Vec2 lamp = HauntingPoses.lamp(stood, STANDS_TALL, HauntingPoses.TO_THE_EYE);
        float fed = 0f;
        for (int i = 0; i < sent.size(); i++) {
            DefinedEnemyMob shade = sent.get(i);
            float since = fight.since(shade, Moment.DEATH, BossFight.ANY_TIME);
            if (since < 0f) {
                continue;
            }
            float fromX = (float) shade.getX();
            float fromY = (float) shade.getY();
            if (shade.fate() == Fate.LEAKED) {
                fed += (float) Easing.out(Math.clamp((since - FEEDS_TICKS + CATCHES_TICKS) / FED_TICKS, 0f, 1f));
                if (since < FEEDS_TICKS) {
                    boolean atItsBack = (fromX - lamp.x()) * Math.cos(HauntingPoses.TO_THE_EYE) + (fromY - lamp.y()) * Math.sin(HauntingPoses.TO_THE_EYE) < 0;
                    (atItsBack ? behind : homing).add(new HauntingDraw(Piece.FEEDS, fromX, fromY, cell, (float) lamp.x(), (float) lamp.y(),
                            since / FEEDS_TICKS, i, seconds));
                }
            } else {
                // They lie round the cloth, no two on one spot.
                double angle = 2.4 * i;
                float home = Math.min(1f, since / RAG_TICKS);
                // One that comes to lie behind the hood goes there over its top.
                (Math.sin(angle) < 0 && home > 0.5f ? behind : homing).add(new HauntingDraw(Piece.RAG, fromX, fromY, cell, x + (float) Math.cos(angle) * cell * (0.8f + 0.04f * (i % 12)),
                        footY + (0.12f + (float) Math.sin(angle) * 0.36f) * cell, home, i, seconds));
            }
        }
        float began = fight.since(Moment.PHASE_BEGAN, BossFight.ANY_TIME);
        HauntingClothDraw cloth = new HauntingClothDraw(stood, false, false, began < 0f ? 1f : Math.min(1f, began / DROPS_TICKS),
                STANDS_TALL + FED_TALL * Math.min(MOST_FED, fed), false,
                Math.min(1f, fed) * FED_FLAME + FED_MORE * Math.clamp(fed - 1f, 0f, MOST_FED), 1f, seconds);
        draws.add(cloth.lying());
        draws.addAll(behind);
        draws.add(cloth);
        draws.addAll(homing);
    }

    private static EnemyBodyDraw stood(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        return EnemyBodyFrameBuilder.drawn(fight.look(), mob, x, footY, mob.appearance().headingRadians(), mob.getBodyScale(), 0f, 1.0);
    }

    /** Over its hood, or beside that where the board ends too close over it: never over its lamp. */
    @Override
    public Vec2 badgeRow(EnemyBodyDraw body, float above, float cell) {
        float row = EnemyBadgeFrameBuilder.rowHeight(cell);
        float bottom = body.y() - Math.max(above, (float) (BoardProjection.LIFT * HauntingPoses.peak(body.body())) * body.scale());
        float missing = Math.max(0f, row - bottom);
        float side = Math.cos(body.headingRadians()) > -0.01 ? -1f : 1f;
        return new Vec2(body.x() + side * ASIDE * body.scale() * Math.min(1f, missing / row), bottom + missing);
    }

    /**
     * How far aside of where it stands it is drawn: one that comes back on a stretch that begins off the board comes out
     * where the ground tears on it, and walks slower than it goes until it is where it stands, all of it while it is veiled.
     */
    static Optional<Vec2> flight(DefinedEnemyMob mob, float x, float y, float into) {
        MobAppearance seen = mob.appearance();
        Optional<MobHaunt> haunt = seen.mechanic(MobHaunt.class);
        if (haunt.isEmpty() || !mob.isHidden() || seen.errand().isAway() || seen.isPastHalfOfPiece() || seen.piece() >= haunt.get().stretches().size()) {
            return Optional.empty();
        }
        HauntedStretch stretch = haunt.get().stretches().get(seen.piece());
        double lead = lead(mob, stretch);
        if (lead <= 0) {
            return Optional.empty();
        }
        double walked = Math.max(0, seen.walkedInPiece() - seen.walked(1) + seen.walked(into));
        Vec2 at = stretch.at(walked + lead * Math.max(0, 1 - 2 * walked / stretch.length()));
        return Optional.of(new Vec2(at.x() - x, at.y() - y));
    }

    /** How far along {@code stretch} the ground tears: where it begins, or for one that begins off the board, far enough on it to be seen whole. */
    private static double lead(DefinedEnemyMob mob, HauntedStretch stretch) {
        BoardGeometry board = mob.appearance().board();
        double cell = mob.cellSize();
        double most = LEADS_MOST * stretch.length() / 2;
        for (double along = 0; along < most; along += STEP_CELLS * cell) {
            Vec2 at = stretch.at(along);
            double inside = Math.min(Math.min(at.x(), board.pixelWidth() - at.x()), Math.min(at.y(), board.pixelHeight() - at.y()));
            if (inside >= EDGE_CELLS * cell) {
                return along == 0 ? 0 : Math.min(most, along + TEARS_CELLS * cell);
            }
        }
        return 0;
    }

    /** Where the ground tears for it to come back on stretch {@code number}. */
    private static Edge comesOut(BossFight fight, MobHaunt haunt, int number) {
        HauntedStretch stretch = haunt.stretches().get(number);
        double lead = lead(fight.mob(), stretch);
        return lead <= 0 ? haunt.start(number) : new Edge(stretch.at(lead), haunt.start(number).across());
    }

    @Override
    public int collapseTicks() {
        return LAMP_TICKS + Math.round(WAVE_SHARE * FALL_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        float cell = fight.mob().cellSize();
        float since = gone * FALL_TICKS;
        float out = Math.max(0f, since - LAMP_TICKS) / FALL_TICKS / WAVE_SHARE * WAVE_CELLS * cell;
        List<Seam> seams = new ArrayList<>();
        List<BossDraw> draws = new ArrayList<>();
        Optional<MobHaunt> haunt = fight.mob().appearance().mechanic(MobHaunt.class);
        if (haunt.isPresent()) {
            for (int i = 0; i < haunt.get().stretches().size(); i++) {
                Edge start = haunt.get().start(i);
                Edge end = haunt.get().end(i);
                addSeam(seams, start, passes(start.at(), x, footY, out, cell));
                addSeam(seams, end, passes(end.at(), x, footY, out, cell));
            }
            draws.add(new HauntingSeamsDraw(seams, SEAM_CELLS * cell));
            this.addLifting(draws, fight, haunt.get(), new Vec2(x, footY), out, seconds);
        }
        float lamp = since / LAMP_TICKS;
        HauntingClothDraw cloth = new HauntingClothDraw(stood(fight, x, footY), false, lamp < LAMP_FLARES,
                Math.clamp((since - LAMP_TICKS) / DROPS_TICKS, 0f, 1f), FALLEN_TALL, true, lampLeft(lamp),
                1f - (float) Easing.inOut(0.85, 1, gone), seconds);
        draws.add(cloth.lying());
        draws.add(cloth);
        return draws;
    }

    /** How large its lamp burns {@code lamp} of the way through going out: it flares, then shrinks to nothing. */
    private static float lampLeft(float lamp) {
        return lamp < LAMP_FLARES ? 1f + FLARES * (float) Easing.out(lamp / LAMP_FLARES) : (1f + FLARES) * (1f - (float) Easing.inOut(LAMP_FLARES, 1, lamp));
    }

    /** Whether {@code mob}, which rises out of the mist, waits for those before it to come up. */
    static boolean hasYetToRise(DefinedEnemyMob mob, int gameTime) {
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
        this.addNext(draws, fight, haunt, seconds);
    }

    private static boolean goesOnIntoOneFrom(int first, List<HauntedStretch> stretches, HauntedStretch stretch) {
        for (int i = first; i < stretches.size(); i++) {
            if (goesOn(stretch, stretches.get(i))) {
                return true;
            }
        }
        return false;
    }

    /** Those of every stretch ahead, but the one it walks, which is marked otherwise. */
    private static List<Seam> seams(MobHaunt haunt, int here, boolean away) {
        int first = away ? here : here + 1;
        List<Seam> seams = new ArrayList<>();
        for (int i = first; i < haunt.stretches().size(); i++) {
            addSeam(seams, haunt.start(i), SEAM_LIGHT);
            if (!goesOnIntoOneFrom(first, haunt.stretches(), haunt.stretches().get(i))) {
                addSeam(seams, haunt.end(i), SEAM_LIGHT);
            }
        }
        return seams;
    }

    private static boolean goesOn(HauntedStretch stretch, HauntedStretch other) {
        return other.lane() == stretch.lane() && Math.abs(other.ground().from() - stretch.ground().to()) < 1;
    }

    private static void addSeam(List<Seam> seams, Edge edge, float light) {
        if (light > 0f) {
            seams.add(new Seam((float) edge.at().x(), (float) edge.at().y(), (float) edge.across().x(), (float) edge.across().y(), light));
        }
    }

    /** The banks that lie on their lanes, or those that stand up off them. */
    private void addMist(List<BossDraw> draws, BossFight fight, MobHaunt haunt, boolean standing, float seconds) {
        int ticks = standing ? STANDS_TICKS : GATHERS_TICKS;
        List<Bank> banks = new ArrayList<>();
        for (int i = 0; i < haunt.stretches().size(); i++) {
            float share = (fight.gameTime() - haunt.markedAt(i) + fight.into()) / ticks;
            if (haunt.mark(i) == (standing ? MobHaunt.Mark.RISEN : MobHaunt.Mark.MISTY) && (!standing || share < 1f)) {
                banks.add(new Bank(haunt.course(i, STEP_CELLS * fight.mob().cellSize()), Math.min(1f, share), i));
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
                List<Vec2> course = haunt.course(i, STEP_CELLS * cell);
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
        return new HauntingTrackDraw(haunt.course(number, STEP_CELLS * fight.mob().cellSize()), covered, whole, closed, seen.isPastHalfOfPiece());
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

    /**
     * Where it comes back next, the ground there tearing open once half of where it is lies behind it, what goes there
     * ahead of it, and the ground closing again behind it.
     */
    private void addNext(List<BossDraw> draws, BossFight fight, MobHaunt haunt, float seconds) {
        MobAppearance seen = fight.mob().appearance();
        int here = seen.piece();
        boolean away = seen.errand().isAway();
        float since = fight.since(Moment.CROSSED, RETURNS_TICKS + HELD_TICKS) / RETURNS_TICKS;
        if (away && here > 0 && since >= 0f) {
            float crossed = Math.min(1f, since);
            Vec2 left = haunt.end(here - 1).at();
            Vec2 to = comesOut(fight, haunt, here).at();
            draws.add(tear(Piece.RETURNS, fight, comesOut(fight, haunt, here), crossed, seconds));
            draws.add(new HauntingDraw(Piece.WISP, (float) left.x(), (float) left.y(), fight.mob().cellSize(), (float) to.x(), (float) to.y(),
                    crossed, 1, seconds));
        } else if (!away && seen.isPastHalfOfPiece() && here + 1 < haunt.stretches().size()) {
            float walked = (float) (seen.walkedInPiece() / haunt.stretches().get(here).length());
            draws.add(tear(Piece.NEXT, fight, comesOut(fight, haunt, here + 1), CRACKS_OPEN + (WAITS_OPEN - CRACKS_OPEN) * Math.clamp(2 * walked - 1, 0f, 1f), seconds));
        }
        float back = fight.since(Moment.CAME_BACK, SHUTS_TICKS) / SHUTS_TICKS;
        if (!away && back >= 0f && back < 1f) {
            draws.add(tear(Piece.SHUTS, fight, comesOut(fight, haunt, here), 1f - (float) Easing.inOut(back), seconds));
        }
    }

    /** The ground torn across its lane at {@code at}. */
    private static HauntingDraw tear(Piece piece, BossFight fight, Edge at, float share, float seconds) {
        return new HauntingDraw(piece, (float) at.at().x(), (float) at.at().y(), NEXT_CELLS * fight.mob().cellSize(), (float) at.across().x(),
                (float) at.across().y(), share, 1, seconds);
    }
}
