package td.ui.enemy;

import td.damage.DamageMix;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.enemy.AbilityTerm;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobEscort;
import td.enemy.MobMoments;
import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.GrandmasterBoardDraw;
import td.ui.render.GrandmasterBoardDraw.Front;
import td.ui.render.GrandmasterFieldDraw;
import td.ui.render.GrandmasterFieldDraw.Foot;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPieceDraw.Piece;
import td.ui.render.GrandmasterPlatesDraw;
import td.ui.render.GrandmasterPlatesDraw.Against;
import td.ui.render.GrandmasterShieldDraw;
import td.ui.render.Ledger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes the game the Knight's boss plays, the board its chessboard: the great shield it walks in with falling apart
 * once the last of its formation is gone; the squares that come up round its feet and round its knights', and take the
 * colour of what hurts those; the ring of them that lights up round it like a clock's until it leaves; the squares that
 * run in from there and fold up round it as its shield when it is back; the whole board in squares for its last phase;
 * and the king that topples where it falls.
 */
final class GrandmasterFrameBuilder implements BossBody {

    /** How far out its squares reach, in cells, how much farther in its last phase, and how much as it is about to leave. */
    private static final float FIELD_CELLS = 1.65f;
    private static final float FIELD_LAST_CELLS = 0.85f;
    private static final float FIELD_LEAVING_CELLS = 0.4f;
    /** What is left of them as it has drawn itself together for a phase. */
    private static final float FIELD_GATHERED = 0.35f;
    /** How far out the squares of its knights reach, how far more hurt, and how far where one was killed. */
    private static final float KNIGHT_FIELD_CELLS = 1.5f;
    private static final float KNIGHT_FIELD_HURT_CELLS = 0.85f;
    private static final float KNIGHT_FIELD_TAKEN = 0.6f;
    private static final float KNIGHT_FIELD_RISING_CELLS = 0.9f;
    private static final float FIELD_BACK_CELLS = 0.8f;
    /** The first hits on its knights show more than the last. */
    private static final double LEDGER_EASE = 0.6;
    private static final float COMES_CELLS = 1.5f;
    private static final float PLATES_RING_CELLS = 0.85f;
    private static final float PLATES_CELLS = 1.25f;
    /** When in its interval the knights to be sent come up round it, and how far out, the farther the more they are. */
    private static final float KNIGHTS_RISE = 0.82f;
    private static final float KNIGHTS_RING_CELLS = 0.8f;
    private static final float KNIGHTS_RING_EACH_CELLS = 0.15f;
    private static final float KNIGHT_CELLS = 0.95f;
    private static final float KING_CELLS = 2.6f;
    private static final float CUT_CELLS = 3f;
    /** How strongly the whole board shows in squares in its last phase, and as it falls. */
    private static final float BOARD_SHOWN = 0.16f;
    private static final float FALL_SHOWN = 0.5f;
    private static final float BOARD_CELLS = 26f;
    private static final float MOVE_CELLS = 6f;
    private static final float TAKEN_CELLS = 2.2f;
    private static final float TURN_CELLS = 20f;
    private static final int MOVE_TICKS = MomentLength.SLOW.ticks();
    private static final int TAKEN_TICKS = MomentLength.SLOW.ticks();
    private static final int CUT_TICKS = MomentLength.QUICK.ticks();
    private static final int SHUTS_TICKS = MomentLength.SHORT.ticks();
    private static final int RISE_TICKS = MomentLength.SLOW.ticks();
    private static final int SHIELD_TICKS = MomentLength.SLOW.ticks() + MomentLength.LONG.ticks();
    private static final int FLASH_TICKS = MomentLength.BLINK.ticks();
    private static final int FALL_TICKS = MomentLength.LINGER.ticks() + MomentLength.SLOW.ticks();
    /** When in its fall the king has toppled, and when the squares begin to go out. */
    private static final float LANDS = 0.2f;
    private static final float GOES_OUT = 0.28f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return GrandmasterPoses.of(mob).number();
    }

    @Override
    public boolean showsShield(DefinedEnemyMob mob) {
        return true;
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        this.addBoard(draws, fight, at.x(), footY);
        float cells = fieldCells(fight) + FIELD_LEAVING_CELLS * leaving(mob);
        float comes = (float) Easing.out(Math.min(1f, mob.appearance().walked(fight.into()) / (COMES_CELLS * mob.cellSize())));
        float back = back(fight);
        cells += FIELD_BACK_CELLS * (1f - (float) Easing.inOut(back));
        List<Foot> feet = new ArrayList<>();
        feet.add(new Foot(at.x(), footY, cells * mob.cellSize() * comes * drawnTogether(fight), flare(fight, mob)));
        this.addRisingFeet(feet, fight, at.x(), footY);
        this.addKnights(draws, fight, at.x(), footY, true);
        if (back < 1f) {
            for (DefinedEnemyMob knight : mob.appearance().errand().sent()) {
                feet.add(new Foot((float) knight.getX(), (float) knight.getY(), knightReach(mob, KNIGHT_FIELD_TAKEN) * (1f - back), 0f));
            }
        }
        draws.add(new GrandmasterFieldDraw(feet, shownLedger(fight, back), mob.hasEffect(EffectKind.SHIELD) ? back : 0f, greatness(fight),
                fight.isLast() ? fight.turned() : 0f, comes < 1f ? 0f : leaving(mob), at.signAlpha()));
        this.addPlates(draws, fight, at, footY, true);
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        if (mob.appearance().errand().isAway()) {
            return this.away(fight);
        }
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>();
        this.addKnights(draws, fight, at.x(), footY, false);
        this.addPlates(draws, fight, at, footY, false);
        addCut(draws, fight.since(Moment.CAME_BACK, CUT_TICKS), at.x(), footY, cell);
        this.addTaken(draws, fight, mob.appearance().errand().sent());
        this.addTaken(draws, fight, guards(mob));
        // What it sheds as its formation is gone is its shield.
        if (!addShield(draws, fight)) {
            draws.addAll(fight.shed(at.x(), footY));
        }
        return draws;
    }

    /** What of its game goes on where its knights are. */
    private List<BossDraw> away(BossFight fight) {
        DefinedEnemyMob mob = fight.mob();
        float x = (float) mob.getX();
        float y = (float) mob.getY();
        List<BossDraw> draws = new ArrayList<>();
        this.addBoard(draws, fight, x, y);
        List<Foot> feet = new ArrayList<>();
        List<DefinedEnemyMob> sent = mob.appearance().errand().sent();
        float shuts = sent.isEmpty() ? 1f : (float) Easing.inOut(Math.min(1f, sinceSent(fight, sent.getFirst()) / SHUTS_TICKS));
        // The first foot is the one its clock runs round: its own, as its squares run in to where it stepped off.
        feet.add(new Foot(x, y, (fieldCells(fight) + FIELD_LEAVING_CELLS) * mob.cellSize() * (1f - shuts), 0f));
        for (DefinedEnemyMob knight : sent) {
            if (knight.isDead()) {
                feet.add(new Foot((float) knight.getX(), (float) knight.getY(), knightReach(mob, KNIGHT_FIELD_TAKEN), 0f));
            } else {
                float risen = Math.min(1f, sinceSent(fight, knight) / CUT_TICKS);
                feet.add(new Foot(x(fight, knight), y(fight, knight), knightReach(mob, risen), flare(fight, knight)));
            }
        }
        draws.add(new GrandmasterFieldDraw(feet, ledger(mob), 0f, greatness(fight) * (1f - shuts), fight.isLast() ? 1f - shuts : 0f, shuts < 1f ? 1f : 0f, 1f));
        if (!sent.isEmpty()) {
            float gone = sinceSent(fight, sent.getFirst()) / CUT_TICKS;
            for (int i = 0; i < sent.size() && gone < 1f; i++) {
                draws.add(rising(mob, standOf(mob, i, sent.size(), x, y), x, 1f - gone));
            }
            addCut(draws, sinceSent(fight, sent.getFirst()), x, y, mob.cellSize());
        }
        this.addTaken(draws, fight, sent);
        return draws;
    }

    @Override
    public int collapseTicks() {
        return Math.round(LANDS * FALL_TICKS) + MOVE_TICKS;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float gone = fight.fallen(FALL_TICKS);
        if (gone < 0f) {
            return List.of();
        }
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        List<Front> fronts = new ArrayList<>();
        addFront(fronts, x, footY, (gone - LANDS) * FALL_TICKS / MOVE_TICKS, TURN_CELLS * cell);
        float out = (float) Easing.out(gone * 4f);
        return List.of(
                new GrandmasterBoardDraw(mob.appearance().board(), x, footY, BOARD_CELLS * cell * out, FALL_SHOWN,
                        Math.max(0f, (gone - GOES_OUT) / (1f - GOES_OUT)), fronts),
                new GrandmasterPieceDraw(Piece.KING, x, footY, KING_CELLS * cell, Math.cos(mob.appearance().headingRadians()) < 0 ? -1 : 1, gone / LANDS));
    }

    /** Its squares over the whole board, if its last phase runs, and whatever of its moves runs out over it. */
    private void addBoard(List<BossDraw> draws, BossFight fight, float x, float y) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        List<Front> fronts = new ArrayList<>();
        addFront(fronts, x, y, fight.since(Moment.CAME_BACK, MOVE_TICKS) / MOVE_TICKS, MOVE_CELLS * cell);
        if (mob.appearance().phase().shown() == 0 && mob.appearance().phase().turnShare() >= 1f) {
            addFront(fronts, x, y, fight.since(Moment.PHASE_BEGAN, MOVE_TICKS) / MOVE_TICKS, MOVE_CELLS * cell);
        }
        if (fight.turned() < 1f) {
            addFront(fronts, x, y, fight.turned(), TURN_CELLS * cell);
        }
        this.addFrontsOf(fronts, fight, mob.appearance().errand().sent());
        this.addFrontsOf(fronts, fight, guards(mob));
        float reach = fight.isLast() ? BOARD_CELLS * cell * fight.turned() : 0f;
        if (reach > 0f || !fronts.isEmpty()) {
            draws.add(new GrandmasterBoardDraw(mob.appearance().board(), x, y, reach, BOARD_SHOWN, 0f, fronts));
        }
    }

    /** A move out from it as {@code knights} came, all at once, and one from each where it was killed. */
    private void addFrontsOf(List<Front> fronts, BossFight fight, List<DefinedEnemyMob> knights) {
        DefinedEnemyMob mob = fight.mob();
        float cell = mob.cellSize();
        for (int i = 0; i < knights.size(); i++) {
            DefinedEnemyMob knight = knights.get(i);
            addFront(fronts, (float) knight.getX(), (float) knight.getY(), sinceTaken(fight, knight) / TAKEN_TICKS, TAKEN_CELLS * cell);
            if (i == 0) {
                addFront(fronts, (float) mob.getX(), (float) mob.getY(), within(sinceSent(fight, knight), MOVE_TICKS) / MOVE_TICKS, MOVE_CELLS * cell);
            }
        }
    }

    /** The knights of the formation it walked in with, if they have come. */
    private static List<DefinedEnemyMob> guards(DefinedEnemyMob mob) {
        Optional<MobEscort> escort = mob.appearance().mechanic(MobEscort.class);
        return escort.isPresent() ? escort.get().guards() : List.of();
    }

    /** Its great shield in pieces, where it let go of it, if it just did. */
    private static boolean addShield(List<BossDraw> draws, BossFight fight) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobEscort> escort = mob.appearance().mechanic(MobEscort.class);
        if (escort.isEmpty() || escort.get().broken().isEmpty()) {
            return false;
        }
        MobEscort.Broken broken = escort.get().broken().get();
        float since = within(fight.gameTime() - broken.tick() + fight.into(), SHIELD_TICKS);
        if (since >= 0f) {
            draws.add(new GrandmasterShieldDraw((float) broken.at().x(), (float) broken.at().y(), mob.getBodyScale(), broken.heading(),
                    since / SHIELD_TICKS));
        }
        return since >= 0f;
    }

    private static void addFront(List<Front> fronts, float x, float y, float progress, float far) {
        if (progress >= 0f && progress < 1f) {
            fronts.add(new Front(x, y, far * (float) Easing.out(progress), (1f - progress) * (1f - progress * 0.5f)));
        }
    }

    private static float fieldCells(BossFight fight) {
        return FIELD_CELLS + FIELD_LAST_CELLS * greatness(fight);
    }

    /** How far its squares have grown with its phases, 0 in the first to 1 in the last: most as its formation is gone. */
    private static float greatness(BossFight fight) {
        return (float) Easing.out(fight.stageBefore() + (fight.stage() - fight.stageBefore()) * Easing.inOut(fight.turned()));
    }

    /** How much of its reach its field has as it draws itself together for a phase and breaks into it. */
    private static float drawnTogether(BossFight fight) {
        float gathered = BossFight.gathered(fight.mob());
        if (gathered < 1f) {
            return 1f - (1f - FIELD_GATHERED) * (float) Easing.inOut(gathered);
        }
        return fight.mob().appearance().phase().brokeInPlay() ? 1f
                : FIELD_GATHERED + (1f - FIELD_GATHERED) * (float) Easing.out(Math.min(1f, fight.broken() * 2f));
    }

    /** The knights it is about to send, coming up round it: those {@code behind} it, or before it. */
    private void addKnights(List<BossDraw> draws, BossFight fight, float x, float footY, boolean behind) {
        DefinedEnemyMob mob = fight.mob();
        int knights = mob.definition().sentInPlaceIn(mob.appearance().phase().shown());
        for (int i = 0; i < knights; i++) {
            float risen = risen(mob, i, knights);
            if (risen > 0f) {
                Vec2 stands = standOf(mob, i, knights, x, footY);
                if (stands.y() < footY == behind) {
                    draws.add(rising(mob, stands, x, risen));
                }
            }
        }
    }

    /** A knight {@code risen} out of the ground where it {@code stands}, turned away from what stands at {@code x}. */
    private static GrandmasterPieceDraw rising(DefinedEnemyMob mob, Vec2 stands, float x, float risen) {
        return new GrandmasterPieceDraw(Piece.RISING_KNIGHT, (float) stands.x(), (float) stands.y(), KNIGHT_CELLS * mob.cellSize(),
                stands.x() < x ? -1 : 1, risen);
    }

    /** The squares that come up under each of those. */
    private void addRisingFeet(List<Foot> feet, BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        int knights = mob.definition().sentInPlaceIn(mob.appearance().phase().shown());
        for (int i = 0; i < knights; i++) {
            float risen = risen(mob, i, knights);
            if (risen > 0f) {
                Vec2 stands = standOf(mob, i, knights, x, footY);
                feet.add(new Foot((float) stands.x(), (float) stands.y(), KNIGHT_FIELD_RISING_CELLS * mob.cellSize() * risen, risen));
            }
        }
    }

    /** How far up the {@code i}th of {@code knights} it is about to send is, 0 to 1. */
    private static float risen(DefinedEnemyMob mob, int i, int knights) {
        float share = (leaving(mob) - KNIGHTS_RISE) / (1f - KNIGHTS_RISE);
        return share <= 0f ? 0f : Math.clamp(share * 1.6f - 0.6f * i / knights, 0f, 1f);
    }

    private static Vec2 standOf(DefinedEnemyMob mob, int i, int knights, float x, float footY) {
        double angle = (i + 0.5) * Math.TAU / knights;
        double ring = (KNIGHTS_RING_CELLS + KNIGHTS_RING_EACH_CELLS * knights) * mob.cellSize();
        return new Vec2(x + Math.cos(angle) * ring, footY + Math.sin(angle) * ring * 0.8 + 0.2 * ring);
    }

    /** How far out the squares of a knight reach that is {@code share} there. */
    private static float knightReach(DefinedEnemyMob mob, float share) {
        return (KNIGHT_FIELD_CELLS + KNIGHT_FIELD_HURT_CELLS * ledger(mob).filled()) * share * mob.cellSize();
    }

    /** Those of its knights that have just been killed, toppling where they fell. */
    private void addTaken(List<BossDraw> draws, BossFight fight, List<DefinedEnemyMob> knights) {
        for (DefinedEnemyMob knight : knights) {
            float since = sinceTaken(fight, knight);
            if (since >= 0f) {
                draws.add(new GrandmasterPieceDraw(Piece.TAKEN_KNIGHT, (float) knight.getX(), (float) knight.getY(),
                        KNIGHT_CELLS * fight.mob().cellSize(), Math.cos(knight.appearance().headingRadians()) < 0 ? -1 : 1, since / TAKEN_TICKS));
            }
        }
    }

    /** The squares closed round it as its shield, or flying apart as hits break them or it throws them off for its last phase. */
    private void addPlates(List<BossDraw> draws, BossFight fight, EnemyStatusSpot at, float footY, boolean behind) {
        DefinedEnemyMob mob = fight.mob();
        float broken = fight.shieldBroken();
        float cell = mob.cellSize();
        boolean stands = mob.hasEffect(EffectKind.SHIELD);
        if (!stands && (broken < 0f || broken >= 1f)) {
            return;
        }
        float left = stands ? mob.appearance().shield().remaining() / Math.max(1f, mob.appearance().shield().max()) : 1f;
        float flash = fight.flash(Moment.SHIELD_HIT, FLASH_TICKS);
        draws.add(new GrandmasterPlatesDraw(at.x(), footY, PLATES_RING_CELLS * cell, PLATES_CELLS * cell, against(fight), left,
                back(fight), stands ? 0f : broken, flash, at.seconds(), at.signAlpha(), behind));
    }

    /**
     * What its shield keeps out, as the shield on it says: one it came back behind keeps out one type alone. Once
     * broken it is no longer on the mob, so what flies apart is told by when it went up.
     */
    private static Against against(BossFight fight) {
        if (fight.mob().hasEffect(EffectKind.SHIELD)) {
            Optional<DamageType> only = fight.mob().appearance().shield().only();
            if (only.isEmpty()) {
                return Against.ALL;
            }
            return only.get() == DamageType.PHYSICAL ? Against.PHYSICAL : Against.MAGIC;
        }
        MobMoments moments = fight.mob().moments();
        OptionalInt back = moments.ticksSince(Moment.CAME_BACK, fight.gameTime());
        OptionalInt shielded = moments.ticksSinceEffectGained(EffectKind.SHIELD, fight.gameTime());
        if (back.isEmpty() || shielded.isPresent() && shielded.getAsInt() < back.getAsInt() - 1) {
            return Against.ALL;
        }
        return fight.mob().appearance().errand().taken().dominant() == DamageType.PHYSICAL ? Against.PHYSICAL : Against.MAGIC;
    }

    private static void addCut(List<BossDraw> draws, float since, float x, float y, float cell) {
        if (since >= 0f && since < CUT_TICKS) {
            draws.add(new GrandmasterPieceDraw(Piece.CUT, x, y, CUT_CELLS * cell, 1, since / CUT_TICKS));
        }
    }

    private static float leaving(DefinedEnemyMob mob) {
        return mob.appearance().waited(AbilityTerm.THE_ORDER);
    }

    /** How far the squares have run in and up round it since it came back, 0 to 1. */
    private static float back(BossFight fight) {
        float since = fight.since(Moment.CAME_BACK, RISE_TICKS);
        return since < 0f ? 1f : Math.min(1f, since / RISE_TICKS);
    }

    /** Its ledger while its shield shows what it came to, and as it runs out of the squares if there is no shield. */
    private static Ledger shownLedger(BossFight fight, float back) {
        Ledger ledger = ledger(fight.mob());
        return fight.mob().hasEffect(EffectKind.SHIELD) ? ledger : new Ledger(ledger.filled() * (1f - back), ledger.physical());
    }

    private static Ledger ledger(DefinedEnemyMob mob) {
        long health = 0;
        for (DefinedEnemyMob knight : mob.appearance().errand().sent()) {
            health += (long) knight.getMaxHealthPoints() * DamageUnits.PER_POINT;
        }
        DamageMix taken = mob.appearance().errand().taken();
        return taken.total() == 0 || health == 0 ? Ledger.EMPTY
                : new Ledger((float) Math.pow(Math.min(1.0, (double) taken.total() / health), LEDGER_EASE), (float) taken.physical() / taken.total());
    }

    private static float flare(BossFight fight, DefinedEnemyMob mob) {
        OptionalInt hit = mob.moments().ticksSince(Moment.DAMAGE_TAKEN, fight.gameTime());
        return hit.isPresent() ? Math.clamp(1f - (hit.getAsInt() + fight.into()) / FLASH_TICKS, 0f, 1f) : 0f;
    }

    private static float sinceSent(BossFight fight, DefinedEnemyMob knight) {
        return knight.moments().ticksSince(Moment.ABILITY_SPAWN, fight.gameTime()).orElse(0) + fight.into();
    }

    /** The ticks since {@code knight} was killed, or a negative number once that no longer shows. */
    private static float sinceTaken(BossFight fight, DefinedEnemyMob knight) {
        OptionalInt died = knight.moments().ticksSince(Moment.DEATH, fight.gameTime());
        return died.isPresent() ? within(died.getAsInt() + fight.into(), TAKEN_TICKS) : -1f;
    }

    private static float within(float since, int ticks) {
        return since < ticks ? since : -1f;
    }

    private static float x(BossFight fight, DefinedEnemyMob mob) {
        double was = mob.appearance().prevX();
        return (float) (was + (mob.getX() - was) * fight.into());
    }

    private static float y(BossFight fight, DefinedEnemyMob mob) {
        double was = mob.appearance().prevY();
        return (float) (was + (mob.getY() - was) * fight.into());
    }
}
