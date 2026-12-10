package td.enemy;

import td.enemy.MobMoments.Moment;
import td.path.Vec2;
import td.util.ThreadConfined;

import java.util.List;
import java.util.Optional;

/**
 * The fight a mob is a body of. Most are a fight of their own. One that breaks apart fights on in the bodies born of it,
 * all of them one fight, which pays and scores what the first of them is worth, once, as the last of them is killed.
 */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobFight {

    private final EnemyRoster roster;
    private final long id;
    private final Optional<Origin> origin;
    private final boolean splits;
    private final int credits;
    private final Optional<BossScore> score;

    private boolean goesOn;

    /** The body it broke off, and where that stood. */
    private record Origin(long parent, Vec2 at) {
    }

    private MobFight(EnemyRoster roster, long id, Optional<Origin> origin, boolean splits, int credits, Optional<BossScore> score) {
        this.roster = roster;
        this.id = id;
        this.origin = origin;
        this.splits = splits;
        this.credits = credits;
        this.score = score;
    }

    /** The fight of the mob {@code id}, whose kill alone would pay what {@code spawn} says. */
    static MobFight of(long id, EnemyDefinition definition, SpawnParameters spawn, EnemyRoster roster) {
        boolean splits = definition.abilities().stream().anyMatch(ability -> ability.action().breaksApart());
        return spawn.split().map(birth -> birth.parent().appearance().fight().goingOnIn(birth.parent(), splits))
                .orElseGet(() -> new MobFight(roster, id, Optional.empty(), splits, Math.round(spawn.price() * spawn.pay()),
                        definition.bossScore()));
    }

    private MobFight goingOnIn(DefinedEnemyMob parent, boolean piecesSplit) {
        return new MobFight(this.roster, this.id, Optional.of(new Origin(parent.id(), parent.position())), piecesSplit, this.credits,
                this.score);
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

    /** A Boss's own score for its fight. */
    Optional<BossScore> score() {
        return this.score;
    }

    /** {@code self} was killed: whether the fight is over with it. */
    void killed(DefinedEnemyMob self) {
        this.goesOn = this.splits || this.origin.isPresent()
                && this.bodies().stream().anyMatch(body -> body != self && livesOnIn(body));
    }

    /** Whether {@code body} lives, or died and has yet to break apart. */
    private static boolean livesOnIn(DefinedEnemyMob body) {
        return !body.isDead()
                || body.appearance().fight().splits && body.wasKilled() && body.moments().ticksSince(Moment.DEATH, 0).isEmpty();
    }
}
