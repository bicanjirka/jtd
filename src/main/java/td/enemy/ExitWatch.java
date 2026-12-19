package td.enemy;

import td.path.FinishLine;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * Who stands at the end of a lane, hidden enemies too, as {@link FinishLine} draws it: what everything that listens at
 * the lanes' ends asks, so the enemies are read once a tick, by the first question, however many ask. Every answer
 * checks the few it found again, so one that died or was put back since does not count; a mob taken in since makes
 * the next question read them all again.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class ExitWatch {

    private final EnemyRoster roster;
    private final IntSupplier cellPixels;
    /** Who stood at a lane's end when the enemies were last read, in the roster's order. */
    private final List<EnemyMob> found = new ArrayList<>();
    private OptionalInt readOn = OptionalInt.empty();
    private long readAtIntake;

    /** A watch over {@code roster}'s mobs, on a board of {@code cellPixels} to a cell as that is now. */
    public ExitWatch(EnemyRoster roster, IntSupplier cellPixels) {
        this.roster = roster;
        this.cellPixels = cellPixels;
    }

    /** Whether any enemy, hidden or not, stands at its lane's end on game tick {@code gameTime}. */
    public boolean anyAtLanesEnd(int gameTime) {
        this.read(gameTime);
        double cell = this.cellPixels.getAsInt();
        for (EnemyMob enemy : this.found) {
            if (isAtLanesEnd(enemy, cell)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Of the enemies at their lane's end on game tick {@code gameTime} that {@code which} lets through, the one
     * nearest its exit.
     */
    public Optional<EnemyMob> nearestItsExit(int gameTime, Predicate<? super EnemyMob> which) {
        this.read(gameTime);
        double cell = this.cellPixels.getAsInt();
        // A loop, not a stream: a spell with a full bar asks this every tick until someone is there.
        int nearest = -1;
        double nearestDistance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < this.found.size(); i++) {
            EnemyMob enemy = this.found.get(i);
            if (isAtLanesEnd(enemy, cell) && which.test(enemy) && enemy.distanceToExit() < nearestDistance) {
                nearest = i;
                nearestDistance = enemy.distanceToExit();
            }
        }
        return nearest < 0 ? Optional.empty() : Optional.of(this.found.get(nearest));
    }

    /**
     * Whether lane {@code lane} holds an enemy at its end, of those the last question found there and still there: what
     * the board shows, which reads no enemy anew and so changes nothing the game decides.
     */
    public boolean lastHeld(int lane) {
        double cell = this.cellPixels.getAsInt();
        for (EnemyMob enemy : this.found) {
            if (isAtLanesEnd(enemy, cell) && enemy.accept(EnemyMobVisitor.AS_DEFINED).pathIndex() == lane) {
                return true;
            }
        }
        return false;
    }

    /** Reads every enemy, unless they were read on {@code gameTime} and the roster has taken nobody in since. */
    private void read(int gameTime) {
        long intake = this.roster.intakes();
        if (this.readOn.isPresent() && this.readOn.getAsInt() == gameTime && this.readAtIntake == intake) {
            return;
        }
        this.found.clear();
        double cell = this.cellPixels.getAsInt();
        for (EnemyMob enemy : this.roster.getEnemies()) {
            if (isAtLanesEnd(enemy, cell)) {
                this.found.add(enemy);
            }
        }
        this.readOn = OptionalInt.of(gameTime);
        this.readAtIntake = intake;
    }

    private static boolean isAtLanesEnd(EnemyMob enemy, double cellPixels) {
        return enemy.validTarget() && FinishLine.isAtLanesEnd(enemy.pathShare(), enemy.distanceToExit(), cellPixels);
    }
}
