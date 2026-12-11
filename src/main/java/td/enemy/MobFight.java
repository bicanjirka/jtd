package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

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
    private final int credits;
    private final Optional<BossScore> score;
    private final Furthest furthest;

    private boolean goesOn;

    /** How far along its path any body of one fight had come as it ended, which all of them share. */
    private static final class Furthest {
        private float share;
    }

    /** The body it broke off, and where that stood. */
    private record Origin(long parent, Vec2 at) {
    }

    private MobFight(EnemyRoster roster, long id, Optional<Origin> origin, boolean splits, int credits, Optional<BossScore> score,
                     Furthest furthest) {
        this.roster = roster;
        this.id = id;
        this.origin = origin;
        this.splits = splits;
        this.credits = credits;
        this.score = score;
        this.furthest = furthest;
    }

    /** The fight of the mob {@code id}, whose kill alone would pay what {@code spawn} says. */
    static MobFight of(long id, EnemyDefinition definition, SpawnParameters spawn, EnemyRoster roster) {
        boolean splits = definition.abilities().stream().anyMatch(ability -> ability.action().breaksApart());
        return spawn.split().map(birth -> birth.parent().life().fight().goingOnIn(birth.parent(), splits))
                .orElseGet(() -> new MobFight(roster, id, Optional.empty(), splits, Math.round(spawn.price() * spawn.pay()),
                        definition.fight().score(), new Furthest()));
    }

    private MobFight goingOnIn(DefinedEnemyMob parent, boolean piecesSplit) {
        return new MobFight(this.roster, this.id, Optional.of(new Origin(parent.id(), parent.position())), piecesSplit, this.credits,
                this.score, this.furthest);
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

    /** A Boss's own score for its fight, the last of it at {@code share} of its path; empty for any other. */
    Optional<Integer> scoreAt(float share) {
        return this.score.map(boss -> boss.at(Math.max(share, this.furthest.share)));
    }

    /** A body of it ended at {@code share} of its path. */
    void reached(float share) {
        this.furthest.share = Math.max(share, this.furthest.share);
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
