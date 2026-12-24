package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.CastFamily;
import td.enemy.Rank;
import td.sound.scene.Cue;

import java.util.Map;
import java.util.Optional;

import static java.util.Map.entry;

/** How each kind of body sounds as it dies, as it casts and as it jams. One without a row dies by its rank and casts as most do. */
final class EnemyVoices {

    private static final Rank BIG_FROM = Rank.ELITE;
    private static final Voice PLAIN = Voice.byRank();

    private final Map<BodyArchetype, Voice> rows;

    private EnemyVoices(Map<BodyArchetype, Voice> rows) {
        this.rows = rows;
    }

    static EnemyVoices builtIn() {
        return new EnemyVoices(Map.ofEntries(
                entry(BodyArchetype.RAINCLOUD, Voice.dyingAs(Cue.EN_RAINCLOUD_BURST).casting(CastVoice.common().silentInDeath())),
                entry(BodyArchetype.RAINDROP, Voice.dyingAs(Cue.EN_RAINDROP_DEATH)),
                entry(BodyArchetype.GALE, Voice.byRank().casting(CastVoice.only(Map.of(CastFamily.SHOVE, Cue.EN_GALE_GUST)))),
                entry(BodyArchetype.THUNDER, Voice.dyingElsewhere().jammingElsewhere()),
                entry(BodyArchetype.LIGHTNING, Voice.dyingElsewhere())));
    }

    /** What is heard as a {@code body} of {@code rank} is killed; empty for one whose death is told with its fight. */
    Optional<Cue> deathOf(BodyArchetype body, Rank rank) {
        Voice voice = this.voiceOf(body);
        return rank.compareTo(BIG_FROM) < 0 ? voice.smallDeath() : voice.bigDeath();
    }

    /** What is heard as a living {@code body} casts something of {@code family}. */
    Optional<Cue> castOf(BodyArchetype body, CastFamily family) {
        return Optional.ofNullable(this.voiceOf(body).casts().inLife().get(family));
    }

    /** What is heard as the death of a {@code body} sets off something of {@code family}. */
    Optional<Cue> castInDeathOf(BodyArchetype body, CastFamily family) {
        return Optional.ofNullable(this.voiceOf(body).casts().inDeath().get(family));
    }

    /** What is heard as a {@code body} begins to wind a cast up; empty for one whose casts are told with its own sounds. */
    Optional<Cue> windUpOf(BodyArchetype body) {
        return this.voiceOf(body).casts().windUp();
    }

    /** Whether a {@code body} that jams towers is heard as any jammer is; not one whose fight has a sound for it. */
    boolean jamsAloud(BodyArchetype body) {
        return this.voiceOf(body).jams();
    }

    private Voice voiceOf(BodyArchetype body) {
        return this.rows.getOrDefault(body, PLAIN);
    }

    private record Voice(Optional<Cue> smallDeath, Optional<Cue> bigDeath, CastVoice casts, boolean jams) {

        /** Dies by its rank and casts as most do. */
        static Voice byRank() {
            return new Voice(Optional.of(Cue.EN_DEATH_SMALL), Optional.of(Cue.EN_DEATH_BIG), CastVoice.common(), true);
        }

        /** Its own death, whatever its rank; casts as most do. */
        static Voice dyingAs(Cue death) {
            return new Voice(Optional.of(death), Optional.of(death), CastVoice.common(), true);
        }

        /** Its death and its casts are told with its fight. */
        static Voice dyingElsewhere() {
            return new Voice(Optional.empty(), Optional.empty(), CastVoice.silent(), true);
        }

        /** This voice casting as {@code casts}. */
        Voice casting(CastVoice casts) {
            return new Voice(this.smallDeath, this.bigDeath, casts, this.jams);
        }

        /** This voice with its jamming told with its fight. */
        Voice jammingElsewhere() {
            return new Voice(this.smallDeath, this.bigDeath, this.casts, false);
        }
    }

    /** What is heard of a body's casts: those it lets go alive, those its death sets off, and any as it winds up. */
    private record CastVoice(Map<CastFamily, Cue> inLife, Map<CastFamily, Cue> inDeath, Optional<Cue> windUp) {

        static CastVoice silent() {
            return only(Map.of());
        }

        static CastVoice common() {
            return new CastVoice(Map.of(CastFamily.SUMMON, Cue.EN_CALL), Map.of(CastFamily.SUMMON, Cue.EN_SPLIT),
                    Optional.of(Cue.EN_CAST));
        }

        /** Nothing but {@code inLife}. */
        static CastVoice only(Map<CastFamily, Cue> inLife) {
            return new CastVoice(inLife, Map.of(), Optional.empty());
        }

        /** The same, for a body whose own death tells what it sets off. */
        CastVoice silentInDeath() {
            return new CastVoice(this.inLife, Map.of(), this.windUp);
        }
    }
}
