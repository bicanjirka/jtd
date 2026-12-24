package td.tower.aerie;

import td.enemy.ExitWatch;
import td.tower.FireClock;
import td.tower.TowerStat;
import td.tower.TowerStatPublisher;
import td.util.ThreadConfined;

import java.util.List;

/**
 * The missiles the Aerie makes and holds ready over a fight, and the freezes it counts toward its next Release, which
 * waits once they are all in until it is taken. What it holds is fight state, which {@link #endFight} replaces whole and fills, as waiting with nothing in reach would.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class AerieBrood {

    private static final int LAUNCH_GAP_TICKS = 4;

    private final TowerStatPublisher published;
    private final int coolDownMax;
    private final ExitWatch exitWatch;
    private Brood brood;

    /**
     * The brood of an Aerie whose loads wait {@code coolDownMax} ticks at its base rate, and whose Alarm sounds while
     * {@code exitWatch} sees an enemy at its lane's end.
     */
    AerieBrood(TowerStatPublisher published, int coolDownMax, ExitWatch exitWatch) {
        this.published = published;
        this.coolDownMax = coolDownMax;
        this.exitWatch = exitWatch;
        this.brood = new Brood(coolDownMax);
    }

    /** How many missiles its nest holds. */
    int capacity() {
        return Math.round(this.published.stats().value(TowerStat.NEST_CAPACITY));
    }

    /** Lets go every missile of a kind {@code spec} no longer draws, and those a nest made smaller has no place for. */
    void keepOnly(AerieSpec spec) {
        this.brood.nest.keepOnly(spec.brood()::owns, this.capacity());
    }

    /** Whether a Release is due; taking it starts the count toward the next at none. */
    boolean takeReleaseDue() {
        boolean due = this.releaseDue();
        if (due) {
            this.brood.freezes = 0;
        }
        return due;
    }

    private boolean releaseDue() {
        return this.brood.freezes >= ReleaseMechanic.EVERY;
    }

    /** This tick's load, as it falls due, and one tick closer to the next launch. */
    void load(AerieSpec spec) {
        Brood now = this.brood;
        if (now.clock.isReady() && now.nest.hasRoom(this.capacity())) {
            now.nest.load(this.next(spec));
            now.clock.spend();
        }
        now.nest.tick();
    }

    /** The ring turns one step, as it does each tick an enemy is in reach; where it has turned to, in radians. */
    double turnRing() {
        this.brood.ringRadians += AerieTower.RING_RADIANS_PER_TICK;
        return this.brood.ringRadians;
    }

    boolean readyToLaunch() {
        return this.brood.nest.readyToLaunch();
    }

    /** Takes the front missile out to launch, and starts the wait before the next. */
    MissileKind launch() {
        return this.brood.nest.launch(LAUNCH_GAP_TICKS);
    }

    /**
     * One tick closer to its next load, at the pace it loads at now: its attack rate, and faster while {@code spec}'s
     * Alarm sounds on game tick {@code gameTime}.
     */
    void advance(AerieSpec spec, int gameTime) {
        this.brood.alarm = spec.alarm() > 0f && this.exitWatch.anyAtLanesEnd(gameTime) ? spec.alarm() : 0f;
        this.brood.frozen = false;
        this.brood.clock.advance(this.pace());
    }

    /** The tower stands down this turn: its nest loads nothing, so its sheet shows no Alarm until it acts again. */
    void standDown() {
        this.brood.frozen = true;
    }

    /** The pace it loads at: its attack rate, with the Alarm's on top while it sounded on the tower's last turn. */
    private double pace() {
        return this.published.stats().attackRate() + this.brood.alarm;
    }

    /** Whether the Alarm sounded on the tower's last turn of this fight. */
    boolean alarmSounds() {
        return this.brood.alarm > 0f;
    }

    /** How much faster the nest loaded for the Alarm on the tower's last turn; 0 while it was silent. */
    float alarmFaster() {
        return this.brood.alarm;
    }

    /** Whether the sheet shows the Alarm: it sounded on the tower's last turn, and the tower was not frozen since. */
    boolean alarmShows() {
        return this.alarmSounds() && !this.brood.frozen;
    }

    /** The kind of the next missile it makes, in the order {@code spec}'s brood makes them. */
    MissileKind next(AerieSpec spec) {
        return spec.brood().kindOf(++this.brood.made);
    }

    /** The kind {@link #next} will make, without making it. */
    MissileKind coming(AerieSpec spec) {
        return spec.brood().kindOf(this.brood.made + 1);
    }

    /**
     * A freeze it landed: one more toward the next Release, none while a Release waits, and with Feeding a load that
     * comes sooner.
     */
    void countFreeze(AerieSpec spec) {
        if (spec.releases() && !this.releaseDue()) {
            this.brood.freezes++;
        }
        if (spec.feeds()) {
            this.brood.clock.hasten(FeedingMechanic.feedFor(this.pace()));
        }
    }

    /** Whether {@code spec}'s Release waits for an enemy in reach, or the next freeze it lands sets it off. */
    boolean releaseReady(AerieSpec spec) {
        return spec.releases() && this.brood.freezes >= ReleaseMechanic.EVERY - 1;
    }

    /** Freezes toward the next Release, all it needs while one waits. */
    int freezes() {
        return this.brood.freezes;
    }

    /** The missiles it holds ready, the next to leave first, each of its kind. */
    List<MissileKind> missiles() {
        return this.brood.nest.missiles();
    }

    /** How far the next missile it loads is toward its place, 0 to 1; 0 while the nest has no room. */
    float loadShare() {
        return this.brood.nest.hasRoom(this.capacity()) ? 1f - this.brood.clock.remaining() : 0f;
    }

    /** Where the ring its nest sits on has turned to, in radians. */
    double ringRadians() {
        return this.brood.ringRadians;
    }

    /** A missile of {@code kind} came home: the nest takes it back if it has room. */
    void arriveHome(MissileKind kind) {
        if (this.brood.nest.hasRoom(this.capacity())) {
            this.brood.nest.load(kind);
        }
    }

    /** A wave's end: a fresh brood, its nest full of what {@code spec} draws and the count at none. */
    void endFight(AerieSpec spec) {
        this.brood = new Brood(this.coolDownMax);
        while (this.brood.nest.hasRoom(this.capacity())) {
            this.brood.nest.load(this.next(spec));
        }
    }

    /** What a fight changes; a wave's end replaces it whole. */
    @ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
    private static final class Brood {
        private final AerieNest nest = new AerieNest();
        private final FireClock clock;
        /** The missiles it made this wave, which sets the kind of the next. */
        private int made;
        /** Freezes toward the next Release, all it needs while one waits. */
        private int freezes;
        private double ringRadians;
        /** Whether the Alarm sounded on the tower's last turn. */
        private float alarm;
        /** Whether the tower stood frozen on its last turn. */
        private boolean frozen;

        Brood(int coolDownMax) {
            this.clock = new FireClock(coolDownMax);
        }
    }
}
