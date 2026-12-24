package td.ui.render;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What a tower's moving part shows right now, beyond where it aims. {@link #idle()} is a tower at rest and ready;
 * every other pose is a moment that game state causes, built from it with the {@code with} copies.
 *
 * @param cues   what the tower holds, each on its own part
 * @param stacks a count the look shows (a charge in a coil for each it holds)
 * @param beat   which step of a running motion the look shows (a head shaken about), 0 when none runs
 * @param load   the shells this reload loads, the one fired first first, for a look that loads them; empty for none
 * @param stock  every kind of shell the tower can load, in the kinds' order, for a look that shows its stock
 * @param panes  the panes lit round a lantern, in order; empty for plain panes
 * @param recoil how far back the shot has thrown the part: 1 on the tick it fired, easing to 0
 * @param flash  whether the shot's flash still shows: the first moments after it fired
 * @param reload how far the reload has come: 0 just fired, 1 ready
 * @param tally  a count the tower keeps and shows (its kills, the shots left in a magazine), 0 when it keeps none
 * @param ready  the spell its part lights up for, full and waiting for a target; empty for none
 * @param pass   the captive under its part going or coming back, while it does
 */
public record TowerPose(Set<TowerCue> cues, int stacks, int beat, List<LoadedShell> load, List<LoadedShell> stock,
                        List<LanternPane> panes, float recoil, boolean flash, float reload, int tally,
                        Optional<SpellLook> ready, Optional<CaptivePass> pass) {

    /** A shot's flash is gone once this much of the reload has run. */
    private static final float FLASH_SHARE = 0.12f;
    private static final TowerPose IDLE = new TowerPose(Set.of(), 0, 0, List.of(), List.of(), List.of(), 0f, false,
            1f, 0, Optional.empty(), Optional.empty());

    public TowerPose {
        cues = cues.isEmpty() ? Set.of() : Set.copyOf(cues);
        load = List.copyOf(load);
        stock = List.copyOf(stock);
        panes = List.copyOf(panes);
    }

    public static TowerPose idle() {
        return IDLE;
    }

    /** A tower at rest that holds {@code cues}. */
    public static TowerPose holding(Collection<TowerCue> cues) {
        return cues.isEmpty() ? IDLE : new TowerPose(Set.copyOf(cues), 0, 0, List.of(), List.of(), List.of(), 0f, false,
                1f, 0, Optional.empty(), Optional.empty());
    }

    public boolean has(TowerCue cue) {
        return this.cues.contains(cue);
    }

    public TowerPose with(TowerCue cue) {
        if (this.cues.contains(cue)) {
            return this;
        }
        // Set.of over an array, not an EnumSet, which the constructor's Set.copyOf would copy through a hash set: every
        // tower's pose is built afresh in every frame.
        TowerCue[] more = this.cues.toArray(new TowerCue[this.cues.size() + 1]);
        more[this.cues.size()] = cue;
        return new TowerPose(Set.of(more), this.stacks, this.beat, this.load, this.stock, this.panes, this.recoil, this.flash, this.reload, this.tally, this.ready, this.pass);
    }

    /** As {@link #with(TowerCue)} when {@code held}, unchanged otherwise, so a builder chains without branching. */
    public TowerPose with(TowerCue cue, boolean held) {
        return held ? this.with(cue) : this;
    }

    public TowerPose withStacks(int count) {
        if (count == this.stacks) {
            return this;
        }
        return new TowerPose(this.cues, count, this.beat, this.load, this.stock, this.panes, this.recoil, this.flash,
                this.reload, this.tally, this.ready, this.pass);
    }

    public TowerPose withBeat(int step) {
        if (step == this.beat) {
            return this;
        }
        return new TowerPose(this.cues, this.stacks, step, this.load, this.stock, this.panes, this.recoil, this.flash,
                this.reload, this.tally, this.ready, this.pass);
    }

    public TowerPose withLoad(List<LoadedShell> loading) {
        return new TowerPose(this.cues, this.stacks, this.beat, loading, this.stock, this.panes, this.recoil,
                this.flash, this.reload, this.tally, this.ready, this.pass);
    }

    public TowerPose withStock(List<LoadedShell> kinds) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, kinds, this.panes, this.recoil, this.flash,
                this.reload, this.tally, this.ready, this.pass);
    }

    public TowerPose withPanes(List<LanternPane> lit) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, lit, this.recoil, this.flash,
                this.reload, this.tally, this.ready, this.pass);
    }

    public TowerPose withTally(int count) {
        if (count == this.tally) {
            return this;
        }
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, this.recoil,
                this.flash, this.reload, count, this.ready, this.pass);
    }

    /** This pose with its part lit for {@code spell}, full and waiting for a target. */
    public TowerPose withReady(SpellLook spell) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, this.recoil,
                this.flash, this.reload, this.tally, Optional.of(spell), this.pass);
    }

    /** This pose with the captive under its part passing as {@code passing} says. */
    public TowerPose withPass(CaptivePass passing) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, this.recoil,
                this.flash, this.reload, this.tally, this.ready, Optional.of(passing));
    }

    /** This pose thrown back {@code back} of the way: below 0 as the part stands past its height. */
    public TowerPose withRecoil(float back) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, back, this.flash,
                this.reload, this.tally, this.ready, this.pass);
    }

    /** The tick a shot leaves: thrown all the way back, flashing, nothing reloaded. */
    public TowerPose fired() {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, 1f, true, 0f, this.tally, this.ready, this.pass);
    }

    /**
     * {@code reloaded} of the way through a reload after a shot (0 just fired, 1 ready): the part eases forward as the
     * reload runs, and the flash shows over its first moments.
     */
    public TowerPose reloading(float reloaded) {
        float done = Math.clamp(reloaded, 0f, 1f);
        float back = (1f - done) * (1f - done);
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, back, done < FLASH_SHARE,
                done, this.tally, this.ready, this.pass);
    }

    /** {@code reloaded} of the way through a reload with no throw and no flash: a part that waits to be refilled. */
    public TowerPose refilling(float reloaded) {
        return new TowerPose(this.cues, this.stacks, this.beat, this.load, this.stock, this.panes, 0f, false,
                Math.clamp(reloaded, 0f, 1f), this.tally, this.ready, this.pass);
    }
}
