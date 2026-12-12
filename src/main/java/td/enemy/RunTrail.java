package td.enemy;

import td.util.ThreadConfined;
import td.world.GameWorld;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * The line a mob that runs its lane in laps leaves where nothing slowed or stopped it, in short steps: a
 * step it was held on at all is a gap. Each lap draws the line anew as far as it has come, over that of the lap before.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class RunTrail implements MobMechanic {

    /** How finely it tells where it was held. */
    public static final double STEP_CELLS = 0.25;

    /** The line as it lies now, by step. */
    private final BitSet line = new BitSet();
    /** As it lay when this lap began. */
    private BitSet lapBefore = new BitSet();
    private int lap;
    private int step = -1;
    private boolean onIt;
    private List<Stretch> stretches = List.of();
    private boolean stale;

    RunTrail() {
    }

    /** Part of a lane the line lies along, in cells from where the lane begins. */
    public record Stretch(double from, double to) {
    }

    @Override
    public void follow(DefinedEnemyMob mob, GameWorld world, int gameTime) {
        this.follow(mob.motion().piece(), mob.motion().walkedInPiece() / mob.cellSize(), mob.stats().live().hinderTheWalk());
        mob.stats().spurred(this.onIt ? 1 : 0);
    }

    /** It is {@code cells} into lap {@code now}, {@code held} or not. */
    private void follow(int now, double cells, boolean held) {
        if (now != this.lap) {
            this.lap = now;
            this.lapBefore = (BitSet) this.line.clone();
            this.step = -1;
        }
        int stands = (int) (cells / STEP_CELLS);
        for (int entered = this.step + 1; entered <= stands; entered++) {
            this.mark(entered, !held);
        }
        if (held) {
            this.mark(stands, false);
        }
        this.step = stands;
        this.onIt = this.lapBefore.get(stands);
    }

    private void mark(int at, boolean lit) {
        this.stale |= this.line.get(at) != lit;
        this.line.set(at, lit);
    }

    /** Where the line lies: this lap's as far as it has come, the last one's ahead of that. */
    public List<Stretch> stretches() {
        if (this.stale) {
            this.stale = false;
            List<Stretch> lit = new ArrayList<>();
            for (int from = this.line.nextSetBit(0); from >= 0; from = this.line.nextSetBit(this.line.nextClearBit(from))) {
                lit.add(new Stretch(from * STEP_CELLS, this.line.nextClearBit(from) * STEP_CELLS));
            }
            this.stretches = List.copyOf(lit);
        }
        return this.stretches;
    }
}
