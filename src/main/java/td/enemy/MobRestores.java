package td.enemy;

import td.world.GameWorld;

import java.util.ArrayList;
import java.util.List;

/** Carries out the {@link RestoringAction}s of {@code caster} on one tick. */
record MobRestores(DefinedEnemyMob caster, GameWorld world, int gameTime) {

    /** Restores whom {@code restoring} targets, those within {@code reach} pixels where that counts. */
    void restore(RestoringAction restoring, float reach) {
        switch (restoring.target()) {
            case SelfTarget _ -> this.restoreOn(this.caster, restoring);
            case BoundTarget bound -> {
                for (DefinedEnemyMob other : bound.boundTo(this.caster, this.world.enemies())) {
                    this.restoreOther(other, restoring);
                }
            }
            case RadiusTarget _ -> this.restoreOthersWithin(restoring, reach);
        }
        switch (restoring) {
            case TurnBackTimeAction turning -> {
                this.raiseTheFallen(turning);
                this.world.enemies().timeTurned(this.caster.id(), this.gameTime);
                turning.still().ifPresent(occasion -> this.caster.life().phase().holdsStill(this.world.phaseTurn(), occasion, this.gameTime));
            }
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

    /** As {@link #restoreOn}, for those {@code restoring} reaches. */
    private void restoreOther(DefinedEnemyMob other, RestoringAction restoring) {
        if (reaches(restoring, this.caster, other)) {
            this.restoreOn(other, restoring);
        }
    }

    /**
     * Whether what {@code caster} restores reaches {@code other}: no Boss's health or steps are turned back by another,
     * but the health of one that stands at its stand is by a rewind, which is how its fight is fed while it stands.
     */
    private static boolean reaches(RestoringAction restoring, DefinedEnemyMob caster, DefinedEnemyMob other) {
        return switch (restoring) {
            case RewindAction _ -> other == caster || other.getRank() != Rank.BOSS || standing(other);
            case TurnBackTimeAction _ -> other == caster || other.getRank() != Rank.BOSS;
            case CleanseAction _ -> true;
        };
    }

    private static boolean standing(DefinedEnemyMob boss) {
        return boss.mechanics().find(MobStand.class).filter(MobStand::isStanding).isPresent();
    }

    /** Every enemy but {@code caster} that {@code turning} takes back if {@code caster} casts it now. */
    static List<DefinedEnemyMob> othersTakenBack(TurnBackTimeAction turning, DefinedEnemyMob caster, EnemyRoster roster) {
        List<DefinedEnemyMob> others = new ArrayList<>();
        for (DefinedEnemyMob other : turning.target().boundTo(caster, roster)) {
            if (other != caster && reaches(turning, caster, other)) {
                others.add(other);
            }
        }
        return others;
    }

    /**
     * Everything killed within the window that is no Boss and has not stood again before stands again, unless daylight
     * keeps the turn to the caster.
     */
    private void raiseTheFallen(TurnBackTimeAction turning) {
        if (turning.target().keptTo(this.caster)) {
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
