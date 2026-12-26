package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.result.BossRow;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The fight a mob is a body of. Most are a fight of their own. One that breaks apart fights on in the bodies born of it,
 * all of them one fight, which pays and scores what the first of them is worth, once, as the last of them is killed, by
 * how far any of them came.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobFight {

    private final EnemyRoster roster;
    private final long id;
    private final Optional<Origin> origin;
    private final boolean splits;
    private final KillPay pay;
    private final int credits;
    private final Optional<BossScore> score;
    private final Course course;

    private boolean goesOn;

    /** What all bodies of one fight share of how it goes. */
    private static final class Course {
        /** The enemy it began with. */
        private final String enemy;
        /** How far along its path any body of it had come as that ended. */
        private float furthest;
        /** The tick its first body was first live. */
        private OptionalInt beganAt = OptionalInt.empty();
        /** Whether the log was told how it ended. */
        private boolean told;

        private Course(String enemy) {
            this.enemy = enemy;
        }

        private BossRow row(BossRow.End end, int score, int gameTime) {
            return new BossRow(this.enemy, end, gameTime - this.beganAt.orElse(gameTime), score);
        }
    }

    /** The body it broke off, and where that stood. */
    private record Origin(long parent, Vec2 at) {
    }

    private MobFight(EnemyRoster roster, long id, Optional<Origin> origin, boolean splits, KillPay pay, int credits,
                     Optional<BossScore> score, Course course) {
        this.roster = roster;
        this.id = id;
        this.origin = origin;
        this.splits = splits;
        this.pay = pay;
        this.credits = credits;
        this.score = score;
        this.course = course;
    }

    /** The fight of the mob {@code id}, whose kill alone would pay what {@code spawn} says. */
    static MobFight of(long id, EnemyDefinition definition, SpawnParameters spawn, EnemyRoster roster) {
        boolean splits = definition.abilities().stream().anyMatch(ability -> ability.action().breaksApart());
        return spawn.split().map(birth -> birth.parent().life().fight().goingOnIn(birth.parent(), splits))
                .orElseGet(() -> new MobFight(roster, id, Optional.empty(), splits, spawn.pay(), spawn.pay().credits(spawn.price()),
                        definition.fight().score(), new Course(definition.id())));
    }

    private MobFight goingOnIn(DefinedEnemyMob parent, boolean piecesSplit) {
        return new MobFight(this.roster, this.id, Optional.of(new Origin(parent.id(), parent.position())), piecesSplit, this.pay,
                this.credits, this.score, this.course);
    }

    /** The same for every body of one fight. */
    long id() {
        return this.id;
    }

    /** Every body of it still listed, dead ones too, in the order they came. */
    public List<DefinedEnemyMob> bodies() {
        return this.roster.bodiesOf(this);
    }

    /** Whether the two broke off the same body. */
    public boolean isTwinOf(MobFight other) {
        return this.origin.isPresent() && other.origin.isPresent()
                && this.origin.get().parent() == other.origin.get().parent();
    }

    /** Whether it broke off {@code body}. */
    public boolean brokeOff(DefinedEnemyMob body) {
        return this.origin.isPresent() && this.origin.get().parent() == body.id();
    }

    /** Where the body it broke off stood; empty for the one the fight began with. */
    public Optional<Vec2> brokeOffAt() {
        return this.origin.map(Origin::at);
    }

    /** Whether it is a Boss's own fight, which every body the boss goes on in shares and none it calls. */
    public boolean isABoss() {
        return this.score.isPresent();
    }

    /** Whether it breaks apart as it dies. */
    public boolean splits() {
        return this.splits;
    }

    /** Whether it was killed and its fight goes on without it. */
    public boolean goesOn() {
        return this.goesOn;
    }

    /** What killing it pays; what it paid once it is dead. */
    int credits() {
        return this.goesOn ? 0 : this.credits;
    }

    /** How a kill that ends it is paid, by which what its bodies bring and what one turns into are paid. */
    KillPay pay() {
        return this.pay;
    }

    /** A Boss's own score for its fight, the last of it at {@code share} of its path; empty for any other. */
    Optional<Integer> scoreAt(float share) {
        return this.score.map(boss -> boss.at(Math.max(share, this.course.furthest)));
    }

    /** A body of it ended at {@code share} of its path. */
    void reached(float share) {
        this.course.furthest = Math.max(share, this.course.furthest);
    }

    /** A body of it is live at {@code gameTime}; the first such tick is the one it began on. */
    void fightsOn(int gameTime) {
        if (this.course.beganAt.isEmpty()) {
            this.course.beganAt = OptionalInt.of(gameTime);
        }
    }

    /** A body of it reached the end of its path at {@code gameTime}: tells {@code log} that the fight got through. */
    void gotThrough(int gameTime, BossLog log) {
        this.tell(log, BossRow.End.GOT_THROUGH, 0, gameTime);
    }

    /** {@code self}, a body of it, was killed at {@code gameTime}: tells {@code log} of the fight if that ended it. */
    void fell(DefinedEnemyMob self, int gameTime, BossLog log) {
        if (!this.goesOn) {
            this.tell(log, BossRow.End.KILLED, self.score(), gameTime);
        }
    }

    /** Once a fight, and only of a Boss's. */
    private void tell(BossLog log, BossRow.End end, int scored, int gameTime) {
        if (this.isABoss() && !this.course.told) {
            this.course.told = true;
            log.note(this.course.row(end, scored, gameTime));
        }
    }

    /** Its row while it goes on at {@code gameTime}; empty once the log was told how it ended. */
    Optional<BossRow> standingAt(int gameTime) {
        return this.course.told ? Optional.empty() : Optional.of(this.course.row(BossRow.End.STANDING, 0, gameTime));
    }

    /** {@code self} was killed: whether the fight is over with it. */
    void killed(DefinedEnemyMob self) {
        this.reached(self.pathShare());
        this.goesOn = this.splits || this.origin.isPresent()
                && this.bodies().stream().anyMatch(body -> body != self && livesOnIn(body));
    }

    /** Whether {@code body} lives, or died and has yet to break apart. */
    private static boolean livesOnIn(DefinedEnemyMob body) {
        return !body.isDead()
                || body.life().fight().splits && body.wasKilled() && !body.moments().hasHappened(Moment.DEATH);
    }
}
