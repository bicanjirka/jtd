package td.ui.enemy;

import td.damage.DamageMix;
import td.damage.DamageType;
import td.damage.DamageUnits;
import td.effect.EffectKind;
import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments;
import td.enemy.MobMoments.Moment;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.render.BossDraw;
import td.ui.render.GrandmasterBannerDraw;
import td.ui.render.GrandmasterBoardDraw;
import td.ui.render.GrandmasterBoardDraw.Front;
import td.ui.render.GrandmasterFieldDraw;
import td.ui.render.GrandmasterFieldDraw.Foot;
import td.ui.render.GrandmasterPieceDraw;
import td.ui.render.GrandmasterPieceDraw.Piece;
import td.ui.render.GrandmasterPlatesDraw;
import td.ui.render.GrandmasterPlatesDraw.Against;
import td.ui.render.Ledger;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * Describes the game the Knight's boss plays, the board its chessboard: the squares that come up round its feet and
 * round its knights', and take the colour of what hurts those; its banner, which flies further out the sooner it
 * leaves and which the hindmost of its knights carries while it is gone; the squares that close round it as its shield
 * when it is back; the whole board in squares for its last phase; and the king that topples where it falls.
 */
final class GrandmasterFrameBuilder implements BossBody {

    /** How far out its squares reach, in cells, and how far more as it is about to leave and in its last phase. */
    private static final float FIELD_CELLS = 1.6f;
    private static final float FIELD_LEAVING_CELLS = 0.6f;
    private static final float FIELD_LAST_CELLS = 0.5f;
    private static final float KNIGHT_FIELD_CELLS = 1.05f;
    private static final float COMES_CELLS = 1.5f;
    private static final float BANNER_CELLS = 2.5f;
    private static final float CARRIED_CELLS = 1.9f;
    /** How far aside of its bearer a banner's pole stands. */
    private static final float POLE_CELLS = 0.5f;
    private static final float FURLED = 0.3f;
    private static final float PLATES_RING_CELLS = 0.85f;
    private static final float PLATES_CELLS = 1.25f;
    /** When in its interval the knights to be sent come up round it, and how far out. */
    private static final float KNIGHTS_RISE = 0.82f;
    private static final float KNIGHTS_RING_CELLS = 1.25f;
    private static final float KNIGHT_CELLS = 0.85f;
    private static final int FIRST_KNIGHTS = 3;
    private static final int LAST_KNIGHTS = 5;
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
    private static final int RISE_TICKS = MomentLength.LONG.ticks();
    private static final int FLASH_TICKS = MomentLength.BLINK.ticks();
    private static final int FALL_TICKS = MomentLength.LINGER.ticks() + MomentLength.SLOW.ticks();
    /** When in its fall the king has toppled, and when the squares begin to go out. */
    private static final float LANDS = 0.2f;
    private static final float GOES_OUT = 0.28f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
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
        float cells = FIELD_CELLS + FIELD_LEAVING_CELLS * leaving(mob) + (fight.isLast() ? FIELD_LAST_CELLS : 0f);
        float comes = (float) Easing.out(Math.min(1f, mob.appearance().walked(fight.into()) / (COMES_CELLS * mob.cellSize())));
        float gathered = BossFight.gathered(mob) < 1f ? 1f - BossFight.gathered(mob) : 1f;
        draws.add(new GrandmasterFieldDraw(mob.appearance().board(),
                List.of(new Foot(at.x(), footY, cells * mob.cellSize() * comes * gathered, flare(fight, mob))), shownLedger(fight), at.signAlpha()));
        this.addPlates(draws, fight, at, footY, true);
        return draws;
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        if (mob.appearance().errand().isAway()) {
            return this.away(fight, at.seconds());
        }
        float cell = mob.cellSize();
        List<BossDraw> draws = new ArrayList<>();
        this.addKnights(draws, fight, at.x(), footY);
        this.addPlates(draws, fight, at, footY, false);
        draws.add(banner(mob, at.x(), footY, BANNER_CELLS * cell, FURLED + (1f - FURLED) * leaving(mob), 1f - mob.appearance().phase().left(),
                shownLedger(fight), at.seconds(), at.signAlpha()));
        addCut(draws, fight.since(Moment.CAME_BACK, CUT_TICKS), at.x(), footY, cell);
        this.addTaken(draws, fight);
        draws.addAll(fight.shed(at.x(), footY));
        return draws;
    }

    /** What of its game goes on where its knights are. */
    private List<BossDraw> away(BossFight fight, float seconds) {
        DefinedEnemyMob mob = fight.mob();
        float x = (float) mob.getX();
        float y = (float) mob.getY();
        List<BossDraw> draws = new ArrayList<>();
        this.addBoard(draws, fight, x, y);
        List<Foot> feet = new ArrayList<>();
        DefinedEnemyMob bearer = null;
        for (DefinedEnemyMob knight : mob.appearance().errand().sent()) {
            if (!knight.isDead()) {
                float risen = Math.min(1f, sinceSent(fight, knight) / CUT_TICKS);
                feet.add(new Foot(x(fight, knight), y(fight, knight), KNIGHT_FIELD_CELLS * mob.cellSize() * risen, flare(fight, knight)));
                bearer = bearer == null || knight.distanceToExit() > bearer.distanceToExit() ? knight : bearer;
            }
        }
        draws.add(new GrandmasterFieldDraw(mob.appearance().board(), feet, ledger(mob), 1f));
        if (bearer != null) {
            draws.add(banner(bearer, x(fight, bearer), y(fight, bearer), CARRIED_CELLS * mob.cellSize(), 1f, 0f, ledger(mob), seconds, 1f));
            addCut(draws, sinceSent(fight, bearer), x, y, mob.cellSize());
        }
        this.addTaken(draws, fight);
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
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
        List<DefinedEnemyMob> sent = mob.appearance().errand().sent();
        for (int i = 0; i < sent.size(); i++) {
            DefinedEnemyMob knight = sent.get(i);
            addFront(fronts, (float) knight.getX(), (float) knight.getY(), sinceTaken(fight, knight) / TAKEN_TICKS, TAKEN_CELLS * cell);
            if (i == 0) {
                addFront(fronts, (float) mob.getX(), (float) mob.getY(), within(sinceSent(fight, knight), MOVE_TICKS) / MOVE_TICKS, MOVE_CELLS * cell);
            }
        }
        float reach = fight.isLast() ? BOARD_CELLS * cell * fight.turned() : 0f;
        if (reach > 0f || !fronts.isEmpty()) {
            draws.add(new GrandmasterBoardDraw(mob.appearance().board(), x, y, reach, BOARD_SHOWN, 0f, fronts));
        }
    }

    private static void addFront(List<Front> fronts, float x, float y, float progress, float far) {
        if (progress >= 0f && progress < 1f) {
            fronts.add(new Front(x, y, far * (float) Easing.out(progress), (1f - progress) * (1f - progress * 0.5f)));
        }
    }

    /** The knights it is about to send, coming up round it. */
    private void addKnights(List<BossDraw> draws, BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        float share = (leaving(mob) - KNIGHTS_RISE) / (1f - KNIGHTS_RISE);
        if (share <= 0f) {
            return;
        }
        int knights = fight.isLast() ? LAST_KNIGHTS : FIRST_KNIGHTS;
        float ring = KNIGHTS_RING_CELLS * mob.cellSize();
        for (int i = 0; i < knights; i++) {
            double angle = (i + 0.5) * EnemyEffects.TAU / knights;
            float aside = (float) Math.cos(angle);
            draws.add(new GrandmasterPieceDraw(Piece.RISING_KNIGHT, x + aside * ring, footY + (float) Math.sin(angle) * ring * 0.8f + 0.2f * ring,
                    KNIGHT_CELLS * mob.cellSize(), aside < 0f ? -1 : 1, Math.clamp(share * 1.6f - 0.6f * i / knights, 0f, 1f)));
        }
    }

    /** Those of its knights that have just been killed, toppling where they fell. */
    private void addTaken(List<BossDraw> draws, BossFight fight) {
        for (DefinedEnemyMob knight : fight.mob().appearance().errand().sent()) {
            float since = sinceTaken(fight, knight);
            if (since >= 0f) {
                draws.add(new GrandmasterPieceDraw(Piece.TAKEN_KNIGHT, (float) knight.getX(), (float) knight.getY(),
                        KNIGHT_CELLS * fight.mob().cellSize(), knight.id() % 2 == 0 ? -1 : 1, since / TAKEN_TICKS));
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
        float back = fight.since(Moment.CAME_BACK, RISE_TICKS);
        float left = stands ? mob.appearance().shield().remaining() / Math.max(1f, mob.appearance().shield().max()) : 1f;
        float flash = Math.clamp(1f - Math.abs(fight.since(Moment.SHIELD_HIT, FLASH_TICKS)) / FLASH_TICKS, 0f, 1f);
        draws.add(new GrandmasterPlatesDraw(at.x(), footY, PLATES_RING_CELLS * cell, PLATES_CELLS * cell, against(fight), left,
                back < 0f ? 1f : Math.min(1f, back / RISE_TICKS), stands ? 0f : broken, flash, at.seconds(), at.signAlpha(), behind));
    }

    /** What its shield keeps out: one it came back behind, what hurt its knights more; any other, everything. */
    private static Against against(BossFight fight) {
        MobMoments moments = fight.mob().moments();
        OptionalInt back = moments.ticksSince(Moment.CAME_BACK, fight.gameTime());
        OptionalInt shielded = moments.ticksSinceEffectGained(EffectKind.SHIELD, fight.gameTime());
        if (back.isEmpty() || shielded.isPresent() && shielded.getAsInt() < back.getAsInt() - 1) {
            return Against.ALL;
        }
        return fight.mob().appearance().errand().taken().dominant() == DamageType.PHYSICAL ? Against.PHYSICAL : Against.MAGIC;
    }

    private static GrandmasterBannerDraw banner(DefinedEnemyMob bearer, float x, float y, float tall, float flown, float torn,
            Ledger ledger, float seconds, float alpha) {
        double heading = bearer.appearance().headingRadians();
        float side = -(float) Math.cos(heading);
        side = Math.abs(side) < 0.7f ? Math.copySign(0.7f, side == 0f ? 1f : side) : side;
        return new GrandmasterBannerDraw(x + Math.signum(side) * POLE_CELLS * bearer.cellSize(), y, tall, flown, side,
                torn, ledger, seconds, alpha);
    }

    private static void addCut(List<BossDraw> draws, float since, float x, float y, float cell) {
        if (since >= 0f && since < CUT_TICKS) {
            draws.add(new GrandmasterPieceDraw(Piece.CUT, x, y, CUT_CELLS * cell, 1, since / CUT_TICKS));
        }
    }

    private static float leaving(DefinedEnemyMob mob) {
        return mob.appearance().leaving();
    }

    /** Its ledger while its shield shows what it came to. */
    private static Ledger shownLedger(BossFight fight) {
        return fight.mob().hasEffect(EffectKind.SHIELD) ? ledger(fight.mob()) : Ledger.EMPTY;
    }

    private static Ledger ledger(DefinedEnemyMob mob) {
        long health = 0;
        for (DefinedEnemyMob knight : mob.appearance().errand().sent()) {
            health += (long) knight.getMaxHealthPoints() * DamageUnits.PER_POINT;
        }
        DamageMix taken = mob.appearance().errand().taken();
        return taken.total() == 0 || health == 0 ? Ledger.EMPTY
                : new Ledger(Math.min(1f, (float) taken.total() / health), (float) taken.physical() / taken.total());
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
