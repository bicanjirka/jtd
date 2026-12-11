package td.enemy;

import td.damage.AttackOrigin;
import td.world.GameWorld;

/** Carries out the {@link RestoringAction}s of {@code caster} on one tick; what they give comes from {@code source}. */
record MobRestores(DefinedEnemyMob caster, GameWorld world, AttackOrigin source, int gameTime) {

    private static final EnemyMobVisitor<DefinedEnemyMob> AS_DEFINED = mob -> mob;

    /**
     * Restores whom {@code restoring} targets, those within {@code reach} pixels where that counts.
     *
     * @return whether it came to anything
     */
    boolean restore(RestoringAction restoring, float reach) {
        if (this.comesToNothing(restoring)) {
            return false;
        }
        switch (restoring.target()) {
            case SelfTarget _ -> this.restoreOn(this.caster, restoring);
            case BoundTarget bound ->
                    bound.boundTo(this.caster, this.world.enemies()).forEach(other -> this.restoreOther(other, restoring));
            case RadiusTarget _ -> this.restoreOthersWithin(restoring, reach);
        }
        return true;
    }

    private boolean comesToNothing(RestoringAction restoring) {
        return switch (restoring) {
            case MistAction _ -> !this.caster.abilities().haunt().leave(this.caster, this.gameTime);
            case RewindAction _, CleanseAction _, PurgeAction _, AbsorbShadowAction _ -> false;
        };
    }

    private void restoreOn(DefinedEnemyMob target, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction rewind -> target.rewind(rewind.windowTicks());
            case CleanseAction cleanse -> target.lift(cleanse.lifts());
            case PurgeAction purge -> target.abilities().purges().purge(target, purge, this.source, this.gameTime);
            case AbsorbShadowAction absorbs ->
                    target.mend(absorbs.most() * target.abilities().shadow().leftWhenCaught(), "shadow");
            case MistAction _ -> target.mend(1f / target.abilities().haunt().stretches().size(), "mist");
        }
    }

    /** As {@link #restoreOn}, but a Boss turns back no health except its own. */
    private void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction _ when other.getRank() == Rank.BOSS -> {
            }
            case RewindAction _, CleanseAction _, PurgeAction _, AbsorbShadowAction _, MistAction _ ->
                    this.restoreOn(other, restoring);
        }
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
                this.restoreOther(other.accept(AS_DEFINED), restoring);
            }
        }
    }
}
