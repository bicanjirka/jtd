package td.enemy;

import td.world.GameWorld;

/** Carries out the {@link RestoringAction}s of {@code caster} on one tick. */
record MobRestores(DefinedEnemyMob caster, GameWorld world) {

    /** Restores whom {@code restoring} targets, those within {@code reach} pixels where that counts. */
    void restore(RestoringAction restoring, float reach) {
        switch (restoring.target()) {
            case SelfTarget _ -> this.restoreOn(this.caster, restoring);
            case BoundTarget bound ->
                    bound.boundTo(this.caster, this.world.enemies()).forEach(other -> this.restoreOther(other, restoring));
            case RadiusTarget _ -> this.restoreOthersWithin(restoring, reach);
        }
    }

    private void restoreOn(DefinedEnemyMob target, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction rewind -> target.rewind(rewind.windowTicks());
            case CleanseAction cleanse -> target.lift(cleanse.lifts());
        }
    }

    /** As {@link #restoreOn}, but a Boss turns back no health except its own. */
    private void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        switch (restoring) {
            case RewindAction _ when other.getRank() == Rank.BOSS -> {
            }
            case RewindAction _, CleanseAction _ -> this.restoreOn(other, restoring);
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
                this.restoreOther(other.accept(EnemyMobVisitor.AS_DEFINED), restoring);
            }
        }
    }
}
