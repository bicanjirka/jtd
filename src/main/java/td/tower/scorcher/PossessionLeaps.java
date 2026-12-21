package td.tower.scorcher;

import td.enemy.EnemyMob;
import td.path.Vec2;
import td.tower.MomentMemory;
import td.tower.TurnClock;
import td.util.ThreadConfined;

import java.util.ArrayList;
import java.util.List;

/** The pools a Scorcher's Possession passed on lately, for the leaps the board draws. Fight state. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class PossessionLeaps {

    private final TurnClock clock;
    private List<PossessionLeap> leaps = new ArrayList<>();

    PossessionLeaps(TurnClock clock) {
        this.clock = clock;
    }

    /** A pool passed on from a carrier that fell at {@code (x, y)} to {@code heir}. */
    void leapt(double x, double y, EnemyMob heir) {
        int now = this.clock.now();
        this.leaps.removeIf(leap -> MomentMemory.forgets(leap.startedAtTick(), now));
        this.leaps.add(new PossessionLeap(new Vec2(x, y), heir, now));
    }

    /** The leaps made lately. */
    List<PossessionLeap> marks() {
        if (this.leaps.isEmpty()) {
            return List.of();
        }
        int now = this.clock.now();
        this.leaps.removeIf(leap -> MomentMemory.forgets(leap.startedAtTick(), now));
        return List.copyOf(this.leaps);
    }

    /** A wave's end: no leap is left to draw. */
    void endFight() {
        this.leaps = new ArrayList<>();
    }
}
