package td.ui.enemy;

import td.board.BoardGeometry;
import td.enemy.DefinedEnemyMob;
import td.ui.paint.Easing;
import td.ui.paint.MomentLength;
import td.ui.paint.Noise;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.WinterBoardDraw;
import td.ui.render.WinterDraw;
import td.ui.render.WinterDraw.Piece;
import td.ui.render.WinterSpikesDraw;
import td.ui.render.WinterSpikesDraw.Spike;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes the winter the Long Winter brings: frost that closes in from the board's edges and a wind of snow over it,
 * stronger in each phase, ice under it and ice that comes up beside its path as it passes. Killed, it freezes over and
 * shatters, the frost draws back, and flowers come up round where it stood.
 */
final class LongWinterFrameBuilder implements BossBody {

    /** By phase: how far winter has got with the board, and how many pairs of spikes stand along its path. */
    private static final float[] WINTER = {0.45f, 0.62f, 0.8f, 1f};
    private static final int[] PAIRS = {4, 5, 6, 8};
    /** How far it walks while the first frost comes in. */
    private static final float COMES_IN_CELLS = 4f;
    private static final float SHEET_CELLS = 1.1f;
    /** The ice along its path: how far apart, how far aside and how tall it is, in cells. */
    private static final float APART_CELLS = 0.62f;
    private static final float ASIDE_CELLS = 0.62f;
    private static final float SPIKE_CELLS = 0.6f;
    /** How far past it the boss is once a spike has come up, in the ways between two. */
    private static final float UP_AFTER = 1.2f;
    private static final float STATUE_CELLS = 2.1f;
    private static final float STATUE_DOWN_CELLS = 0.4f;
    private static final float SHARDS_CELLS = 3.6f;
    private static final float SPRING_CELLS = 2.4f;
    /** How long it stands frozen, and how long the thaw after that takes, its splinters flying, then lying, for a share of it. */
    private static final int FROZEN_TICKS = MomentLength.SLOW.ticks();
    private static final int THAW_TICKS = 2 * MomentLength.LINGER.ticks();
    private static final float FLY = 0.14f;
    private static final float LIE = 0.6f;
    /** By what share of the thaw the frost is off the board. */
    private static final float MELTED = 0.5f;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return BossPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        float grown = grown(fight);
        float reach = SHEET_CELLS * fight.mob().cellSize() * (0.6f + grown);
        return List.of(board(fight, WinterBoardDraw.Piece.FROST, grown, at.seconds()),
                new WinterDraw(Piece.SHEET, at.x(), footY, reach, grown, at.signAlpha()),
                new WinterSpikesDraw(spikes(fight), at.signAlpha()));
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>(fight.shed(at.x(), footY));
        draws.add(board(fight, WinterBoardDraw.Piece.WIND, grown(fight), at.seconds()));
        return draws;
    }

    @Override
    public int collapseTicks() {
        return FROZEN_TICKS + Math.round(MELTED * THAW_TICKS);
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY, float seconds) {
        float cell = fight.mob().cellSize();
        float frozen = fight.fallen(FROZEN_TICKS);
        if (frozen >= 0f) {
            return List.of(board(fight, WinterBoardDraw.Piece.FROST, grown(fight), 0f),
                    new WinterDraw(Piece.STATUE, x, footY + STATUE_DOWN_CELLS * cell, STATUE_CELLS * cell, frozen, 1f));
        }
        int all = FROZEN_TICKS + THAW_TICKS;
        float gone = (fight.fallen(all) * all - FROZEN_TICKS) / THAW_TICKS;
        if (gone < 0f) {
            return List.of();
        }
        float melted = (float) Easing.inOut(0, MELTED, gone);
        return List.of(board(fight, WinterBoardDraw.Piece.FROST, grown(fight) * (1f - melted), 0f),
                new WinterDraw(Piece.SPRING, x, footY, SPRING_CELLS * cell, gone, 1f),
                new BossDebrisDraw(EnemyLook.LONG_WINTER, x, footY, SHARDS_CELLS * cell, Math.min(1f, gone / FLY),
                        1f - (float) Easing.inOut(FLY, LIE, gone), 0f));
    }

    /** How far winter has got: on from what it was as the boss breaks into a phase. */
    private static float grown(BossFight fight) {
        DefinedEnemyMob mob = fight.mob();
        int phase = Math.min(mob.appearance().phase().shown(), WINTER.length - 1);
        if (phase == 0) {
            return WINTER[0] * Math.min(1f, (float) mob.appearance().walked(fight.into()) / (COMES_IN_CELLS * mob.cellSize()));
        }
        return WINTER[phase - 1] + (WINTER[phase] - WINTER[phase - 1]) * (float) Easing.out(fight.turned());
    }

    private static WinterBoardDraw board(BossFight fight, WinterBoardDraw.Piece piece, float grown, float seconds) {
        BoardGeometry board = fight.mob().appearance().board();
        return new WinterBoardDraw(piece, board.pixelWidth(), board.pixelHeight(), grown, seconds);
    }

    /** The ice along the path behind it, the farthest first, each spike where it came up. */
    private static List<Spike> spikes(BossFight fight) {
        int phase = Math.min(fight.mob().appearance().phase().shown(), PAIRS.length - 1);
        double cell = fight.mob().cellSize();
        int steps = PAIRS[phase];
        List<Spike> spikes = new ArrayList<>();
        for (BossWake mark : BossWake.of(fight, steps, APART_CELLS * cell, ASIDE_CELLS * cell)) {
            double size = Easing.out(mark.past() / UP_AFTER) * (1 - Easing.inOut(0.4, 1, mark.gone(steps)))
                    * SPIKE_CELLS * cell * (0.7 + 0.15 * phase);
            spikes.add(new Spike((float) mark.at().x(), (float) mark.at().y(),
                    (float) (size * (0.7 + 0.6 * Noise.of(mark.seed() + 7))), mark.seed()));
        }
        return spikes;
    }
}
