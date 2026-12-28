package td.enemy;

import td.effect.FuelHeir;
import td.enemy.MobMoments.Moment;
import td.world.GameWorld;

/**
 * The tick of one mob, whose parts answer each other within it: the order they run in is what each may read of the rest.
 */
record MobTick(DefinedEnemyMob mob, GameWorld world) {

    /**
     * Counts down the spawn delay; for a live mob that is not away resolves effects, moves and evaluates abilities;
     * on the tick its death is captured, fires the abilities that answer it. A damage-over-time kill
     * skips movement.
     */
    static void run(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        new MobTick(mob, world).run(gameTime);
    }

    private void run(int gameTime) {
        // doDamage() has no game time, and a hit can land in another phase of the same tick.
        this.mob.moments().capturePending(gameTime);
        if (this.mob.life().isWaiting()) {
            // A body of the round's script is born no sooner than the tick after time turned.
            if (!this.world.enemies().isTimeTurning(gameTime) && this.mob.life().countDown()) {
                this.run(gameTime);
            }
        } else if (this.mob.isDead()) {
            this.runDead(gameTime);
        } else if (!this.mob.life().keepsAway(this.mob, gameTime)) {
            this.runLive(gameTime);
        }
    }

    private void runDead(int gameTime) {
        // Gated on the death capture, not on death: a tower can kill this mob after its own
        // tick already ran.
        boolean now = this.mob.moments().isNow(Moment.DEATH, gameTime);
        this.mob.life().followEnd(now, this.world.phaseTurn());
        if (now) {
            if (this.mob.wasKilled()) {
                this.mob.life().fight().fell(this.mob, gameTime, this.world.enemies().bossLog());
                double x = this.mob.getX();
                double y = this.mob.getY();
                this.mob.effects().live().effects().forEach(effect -> FuelHeir.passOn(effect, x, y));
            }
            this.mob.abilities().evaluateDeath(this.mob, this.world, gameTime);
            this.mob.trace().end(this.mob.fate() == EnemyInspection.Fate.LEAKED ? "leaked" : "killed");
        } else if (this.mob.lanePlayed()) {
            this.mob.abilities().releaseHeldBack(this.mob, this.world, gameTime);
            this.mob.mechanics().lies(this.mob, this.world, gameTime);
        }
    }

    private void runLive(int gameTime) {
        this.mob.life().fight().fightsOn(gameTime);
        this.mob.lead().pace(this.mob);
        // Read before its effects tick: one in its last tick must still slow this tick's movement. A stone's cap
        // comes first too, so what goes by the ground walked goes by the step it may take.
        LaneBlocks blocks = this.world.enemies().laneBlocks();
        float own = this.mob.stats().speed();
        float speed = blocks.isEmpty() ? own : (float) blocks.allowed(this.mob, own);
        this.tickEffects(speed, gameTime);
        if (this.mob.isDead()) {
            return;
        }
        if (this.mob.life().followPhase(gameTime, this.mob.motion().piece())) {
            this.mob.stats().invalidate();
        }
        PathMotion.Step step = this.mob.motion().advance(speed);
        this.mob.moments().past().addWalk(this.mob.motion().walked(1));
        if (step == PathMotion.Step.ENDED) {
            this.mob.life().fight().reached(this.mob.pathShare());
            this.mob.life().leaked(this.mob);
            this.mob.life().fight().gotThrough(gameTime, this.world.enemies().bossLog());
            return;
        }
        if (step == PathMotion.Step.LANDED) {
            this.mob.stats().lifted(1f);
        }
        if (this.mob.life().liveTick(this.mob.motion().isOnBoard())) {
            this.mob.motion().record();
        }
        this.record(step, gameTime);
        this.mob.stats().gather(this.mob, this.world.enemies(), gameTime);
        this.mob.mechanics().follow(this.mob, this.world, gameTime);
        this.mob.abilities().tick(this.mob, this.world, gameTime);
        this.mob.life().fightOn(this.mob, this.world.phaseTurn(), gameTime);
        if (step == PathMotion.Step.CROSSED) {
            this.mob.life().stepsOff(this.mob.definition().fight().way().goneTicks());
        }
    }

    private void tickEffects(float speed, int gameTime) {
        MobEffects effects = this.mob.effects();
        MobObserver observer = this.mob.trace().observer();
        effects.tickFreezeMeter();
        boolean healthChanged = this.mob.recovery().regenerate(observer);
        if (healthChanged || !this.mob.stats().live().isEmpty()) {
            effects.tick(speed, this.world.getBoard().scale(), observer);
        }
        // After they ticked, so an expiry is seen the tick it happens; whether or not one killed it, so a lethal
        // damage-over-time tick still records the loss.
        this.mob.moments().observeEffects(this.mob.stats().live(), gameTime);
        this.mob.moments().observeHiding(this.mob.isHidden(), gameTime);
    }

    /** Where its walk has come to this tick, for what answers that. */
    private void record(PathMotion.Step step, int gameTime) {
        boolean backPastHalf = this.mob.moments().isNow(Moment.CAME_BACK, gameTime) && this.mob.motion().isPastHalfOfPiece();
        if (step == PathMotion.Step.HALF_WAY || backPastHalf) {
            this.mob.moments().record(Moment.HALF_WAY, gameTime);
        }
        if (step == PathMotion.Step.CROSSED) {
            this.mob.moments().record(Moment.CROSSED, gameTime);
        }
    }
}
