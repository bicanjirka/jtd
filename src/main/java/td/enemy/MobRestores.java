package td.enemy;

import td.world.GameWorld;

/** Carries out the {@link RestoringAction}s of {@code caster} on one tick. */
record MobRestores(DefinedEnemyMob caster, GameWorld world, int gameTime) {

    /** Restores whom {@code restoring} targets, those within {@code reach} pixels where that counts. */
    void restore(RestoringAction restoring, float reach) {
        switch (restoring.target()) {
            case SelfTarget _ -> this.restoreOn(this.caster, restoring);
            case BoundTarget bound ->
                    bound.boundTo(this.caster, this.world.enemies()).forEach(other -> this.restoreOther(other, restoring));
            case RadiusTarget _ -> this.restoreOthersWithin(restoring, reach);
        }
        switch (restoring) {
            case TurnBackTimeAction turning -> this.raiseTheFallen(turning);
            case RewindAction _, CleanseAction _ -> {
            }
        }
    }

    private void restoreOn(DefinedEnemyMob target, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction rewind -> target.rewind(rewind.windowTicks());
            case TurnBackTimeAction turning -> {
                target.rewind(turning.windowTicks());
                if (target != this.caster) {
                    target.motion().turnBack(turning.windowTicks());
                }
                target.moments().record(MobMoments.Moment.TURNED_BACK, this.gameTime);
            }
            case CleanseAction cleanse -> target.lift(cleanse.lifts());
        }
    }

    /** As {@link #restoreOn}, but a Boss turns back nothing except the caster's own health. */
    private void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction _, TurnBackTimeAction _ when other.getRank() == Rank.BOSS && other != this.caster -> {
            }
            case RewindAction _, TurnBackTimeAction _, CleanseAction _ -> this.restoreOn(other, restoring);
        }
    }

    /**
     * Everything killed within the window that is no Boss and has not stood again before stands again, unless the caster
     * stands in daylight; then the game stands still, the first time in the caster's fight.
     */
    private void raiseTheFallen(TurnBackTimeAction turning) {
        if (this.caster.inDaylight()) {
            return;
        }
        for (EnemyMob listed : this.world.enemies().getEnemies()) {
            DefinedEnemyMob fallen = listed.accept(EnemyMobVisitor.AS_DEFINED);
            // A death not yet stamped happened on this tick or the one before.
            int deadFor = fallen.moments().ticksSince(MobMoments.Moment.DEATH, this.gameTime).orElse(0);
            if (fallen.isDead() && fallen.getRank() != Rank.BOSS && deadFor < turning.windowTicks() && fallen.life().rises()) {
                MobBirths.raise(this.caster, fallen, turning.windowTicks() - deadFor, this.world, this.gameTime);
            }
        }
        this.caster.life().phase().turnedTime(this.world.phaseTurn(), this.gameTime);
    }

    private void restoreOthersWithin(RestoringAction restoring, float radius) {
        float radius2 = radius * radius;
        for (EnemyMob other : this.world.enemies().getEnemies()) {
            if (other == this.caster || !other.validTarget()) {
                continue;
            }
            double dx = other.getX() - this.caster.getX();
            double dy = other.getY() - this.caster.getY();
            if (dx * dx + dy * dy <= radius2) {
                this.restoreOther(other.accept(EnemyMobVisitor.AS_DEFINED), restoring);
            }
        }
    }
}
