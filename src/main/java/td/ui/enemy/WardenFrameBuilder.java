package td.ui.enemy;

import td.enemy.DefinedEnemyMob;
import td.enemy.MobMoments.Moment;
import td.enemy.MobSeal;
import td.path.Vec2;
import td.ui.paint.MomentLength;
import td.ui.render.BossDebrisDraw;
import td.ui.render.BossDraw;
import td.ui.render.EnemyLook;
import td.ui.render.WardenAmberDraw;
import td.ui.render.WardenCombDraw;
import td.ui.render.WardenDropDraw;
import td.ui.render.WardenThreadDraw;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Describes what the Warden brings with her: round each seal a ring of comb that fills with amber as its clock, a gold
 * thread from each feeder and red cells for its feed, cracks over the shell and its shards as it breaks; husks where she
 * lay once she is out; drops of amber behind her frenzy; and, as she is killed, amber closing over her for good.
 */
final class WardenFrameBuilder implements BossBody {

    /** Red cells a feed turns. */
    private static final int CELLS_A_FEED = 3;
    private static final int THREAD_TICKS = MomentLength.BEAT.ticks();
    private static final int BURST_TICKS = MomentLength.LONG.ticks();
    private static final int DRAIN_TICKS = MomentLength.SLOW.ticks();
    private static final int CLOSE_TICKS = MomentLength.SLOW.ticks();
    /** A burst's shards land in this share of it, and lie till its end. */
    private static final float LANDS = 0.4f;
    private static final float BURST_CELLS = 2f;
    private static final float COMB_CELLS = 0.36f;
    private static final float BLOCK_CELLS = 1.2f;
    /** How a husk ring shows once drained, beside a live one. */
    private static final float HUSK_ALPHA = 0.7f;
    private static final int CRACK_STEPS = 4;
    private static final int DROPS = 9;
    private static final float DROP_EVERY_CELLS = 0.6f;
    private static final float DROP_CELLS = 0.22f;
    private static final int FRENZY = 4;

    @Override
    public int wears(DefinedEnemyMob mob) {
        return WardenPoses.of(mob).number();
    }

    @Override
    public List<BossDraw> under(BossFight fight, EnemyStatusSpot at, float footY) {
        DefinedEnemyMob mob = fight.mob();
        Optional<MobSeal> seal = mob.appearance().mechanic(MobSeal.class);
        if (seal.isEmpty()) {
            return List.of();
        }
        List<BossDraw> draws = new ArrayList<>();
        for (MobSeal.Egg egg : seal.get().eggs()) {
            this.addEgg(draws, fight, seal.get(), egg, at.signAlpha(), 0f);
        }
        if (mob.appearance().phase().shown() >= FRENZY && !seal.get().eggs().isEmpty()) {
            addDrops(draws, fight, seal.get().eggs().getLast().at(), at.x(), footY);
        }
        return draws;
    }

    /**
     * The ring round one seal, the threads of its fresh feeds and the shards of its shell as it broke; drained at least
     * {@code drained} of the way to husks.
     */
    private void addEgg(List<BossDraw> draws, BossFight fight, MobSeal seal, MobSeal.Egg egg, float alpha, float drained) {
        float now = fight.gameTime() + fight.into();
        float cell = fight.mob().cellSize();
        float x = (float) egg.at().x();
        float y = (float) egg.at().y();
        int fed = CELLS_A_FEED * egg.feeds().size();
        float until = egg.brokenAt().isPresent() ? egg.brokenAt().getAsInt() : now;
        float filled = Math.clamp((until - egg.sealedAt()) / seal.term(), 0f, 1f);
        float husk = Math.max(drained, egg.hatchedAt().isPresent() ? Math.min(1f, (now - egg.hatchedAt().getAsInt()) / DRAIN_TICKS) : 0f);
        draws.add(new WardenCombDraw(x, y, COMB_CELLS * cell, filled, fed, egg.brokenAt().isPresent(), husk,
                alpha * (1f - (1f - HUSK_ALPHA) * husk)));
        for (MobSeal.Feed feed : egg.feeds()) {
            float since = now - feed.tick();
            if (since < THREAD_TICKS) {
                draws.add(new WardenThreadDraw((float) feed.from().x(), (float) feed.from().y(), x, y, 1f - since / THREAD_TICKS));
            }
        }
        egg.brokenAt().ifPresent(broke -> {
            float share = (now - broke) / BURST_TICKS;
            if (share < 1f) {
                draws.add(new BossDebrisDraw(EnemyLook.WARDEN, x, y, BURST_CELLS * cell, Math.min(1f, share / LANDS), 1f - share * share));
            }
        });
    }

    /**
     * The drops she sheds every so far along the lane behind her, the newest brightest, none further back than where she
     * came out of {@code hatched}: as far as that lies from her in a straight line.
     */
    private static void addDrops(List<BossDraw> draws, BossFight fight, Vec2 hatched, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        double every = DROP_EVERY_CELLS * mob.cellSize();
        double walked = mob.appearance().walked(fight.into());
        double since = Math.hypot(x - hatched.x(), footY - hatched.y());
        double last = Math.floor(walked / every) * every;
        for (int i = 0; i < DROPS; i++) {
            double back = walked - (last - i * every);
            if (back > since) {
                return;
            }
            Vec2 drop = mob.appearance().stoodBack(back);
            draws.add(new WardenDropDraw((float) drop.x(), (float) drop.y(), DROP_CELLS * mob.cellSize(), 1f - (float) i / DROPS));
        }
    }

    @Override
    public List<BossDraw> before(BossFight fight, EnemyStatusSpot at, float footY) {
        List<BossDraw> draws = new ArrayList<>(fight.shed(at.x(), footY));
        fight.mob().appearance().mechanic(MobSeal.class).filter(seal -> seal.isSealed() && seal.shellLeft() > 0f).ifPresent(seal -> {
            int cracked = Math.min(CRACK_STEPS - 1, (int) ((1f - seal.shellLeft()) * CRACK_STEPS));
            if (cracked > 0) {
                draws.add(new WardenAmberDraw(WardenAmberDraw.Piece.CRACKS, at.x(), at.middle(), at.hull(), (float) cracked / (CRACK_STEPS - 1),
                        at.signAlpha()));
            }
        });
        return draws;
    }

    @Override
    public List<BossDraw> fallen(BossFight fight, float x, float footY) {
        DefinedEnemyMob mob = fight.mob();
        List<BossDraw> draws = new ArrayList<>();
        OptionalInt since = mob.moments().ticksSince(Moment.DEATH, fight.gameTime());
        float closed = since.isPresent() ? Math.min(1f, (since.getAsInt() + fight.into()) / CLOSE_TICKS) : 0f;
        mob.appearance().mechanic(MobSeal.class).ifPresent(seal -> seal.eggs()
                .forEach(egg -> this.addEgg(draws, fight, seal, egg, 1f, closed)));
        if (since.isPresent()) {
            draws.add(new WardenAmberDraw(WardenAmberDraw.Piece.BLOCK, x, footY, BLOCK_CELLS * mob.cellSize(), closed, 1f));
        }
        return draws;
    }
}
