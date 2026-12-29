package td.sound.listen;

import td.enemy.BodyArchetype;
import td.enemy.CastFamily;
import td.enemy.Rank;
import td.sound.scene.Cue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static java.util.Map.entry;

/**
 * How each kind of body sounds as it dies, as it casts, as it jams, as its shield breaks and as those it called die. One without
 * a row dies by its rank and casts as most do.
 */
final class EnemyVoices {

    private static final Rank BIG_FROM = Rank.ELITE;
    private static final Voice PLAIN = Voice.byRank();

    private final Map<BodyArchetype, Voice> rows;

    private EnemyVoices(Map<BodyArchetype, Voice> rows) {
        this.rows = new EnumMap<>(BodyArchetype.class);
        this.rows.putAll(rows);
    }

    static EnemyVoices builtIn() {
        return new EnemyVoices(Map.ofEntries(
                entry(BodyArchetype.BLACKOUT, Voice.byRank().casting(CastVoice.silent()).breakingElsewhere()),
                entry(BodyArchetype.CITADEL, Voice.byRank().breakingElsewhere()),
                entry(BodyArchetype.COCOON, Voice.byRank().casting(CastVoice.common().calling(Cue.EN_COCOON))),
                entry(BodyArchetype.COLOSSUS, Voice.dyingElsewhere()),
                entry(BodyArchetype.EMBER, Voice.dyingAs(Cue.EN_DEATH_SMALL)),
                entry(BodyArchetype.GALE, Voice.byRank().casting(CastVoice.only(Map.of(CastFamily.SHOVE, Cue.EN_GALE_GUST)))),
                entry(BodyArchetype.GRANDMASTER, Voice.byRank().tellingItsCalled()),
                entry(BodyArchetype.HORNET, Voice.byRank().casting(CastVoice.common().calling(Cue.EN_HATCH))),
                entry(BodyArchetype.IMMACULATE, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.KEEPER, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.LANDSLIDE, Voice.dyingElsewhere().breakingElsewhere()),
                entry(BodyArchetype.LIGHTNING, Voice.dyingElsewhere()),
                entry(BodyArchetype.LONG_WINTER, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.MINOTAUR, Voice.byRank().jammingElsewhere().breakingElsewhere()),
                entry(BodyArchetype.MONOLITH, Voice.byRank().casting(CastVoice.silent().windingUpOnly(CastFamily.HEAL))),
                entry(BodyArchetype.PILGRIMAGE, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.RAINCLOUD, Voice.dyingAs(Cue.EN_RAINCLOUD_BURST).casting(CastVoice.common().silentInDeath())),
                entry(BodyArchetype.RAINDROP, Voice.dyingAs(Cue.EN_RAINDROP_DEATH)),
                entry(BodyArchetype.REGROWTH, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.REGROWTH_TAIL, Voice.dyingElsewhere()),
                entry(BodyArchetype.TALOS, Voice.byRank().casting(CastVoice.silent()).breakingElsewhere()),
                entry(BodyArchetype.THUNDER, Voice.dyingElsewhere().jammingElsewhere()),
                entry(BodyArchetype.UNTOUCHABLE, Voice.byRank().casting(CastVoice.silent())),
                entry(BodyArchetype.VIGIL, Voice.byRank().breakingElsewhere()),
                entry(BodyArchetype.WARDEN, Voice.byRank().casting(CastVoice.silent()))));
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

    /** What is heard as a {@code body} winds up something of {@code family}; empty where its own sounds tell that. */
    Optional<Cue> windUpOf(BodyArchetype body, CastFamily family) {
        return Optional.ofNullable(this.voiceOf(body).casts().windUp().get(family));
    }

    /** Whether a {@code body} that jams towers is heard as any jammer is; not one whose fight has a sound for it. */
    boolean jamsAloud(BodyArchetype body) {
        return this.voiceOf(body).jams();
    }

    /** Whether a shield broken on a {@code body} is heard as any is; not on one whose fight tells it, or leaves it unsaid. */
    boolean breaksShieldsAloud(BodyArchetype body) {
        return this.voiceOf(body).breaks();
    }

    /** Whether those a {@code body} called are heard as they die as any are; not those of one that tells their deaths itself. */
    boolean letsItsCalledDieAloud(BodyArchetype body) {
        return this.voiceOf(body).calledDie();
    }

    private Voice voiceOf(BodyArchetype body) {
        return this.rows.getOrDefault(body, PLAIN);
    }

    private record Voice(Optional<Cue> smallDeath, Optional<Cue> bigDeath, CastVoice casts, boolean jams, boolean breaks,
                         boolean calledDie) {

        /** Dies by its rank and casts as most do. */
        static Voice byRank() {
            return new Voice(Optional.of(Cue.EN_DEATH_SMALL), Optional.of(Cue.EN_DEATH_BIG), CastVoice.common(), true, true, true);
        }

        /** Its own death, whatever its rank; casts as most do. */
        static Voice dyingAs(Cue death) {
            return byRank().dying(Optional.of(death));
        }

        /** Its death and its casts are told with its fight. */
        static Voice dyingElsewhere() {
            return byRank().dying(Optional.empty()).casting(CastVoice.silent());
        }

        private Voice dying(Optional<Cue> death) {
            return new Voice(death, death, this.casts, this.jams, this.breaks, this.calledDie);
        }

        /** This voice casting as {@code casts}. */
        Voice casting(CastVoice casts) {
            return new Voice(this.smallDeath, this.bigDeath, casts, this.jams, this.breaks, this.calledDie);
        }

        /** This voice with its jamming told with its fight. */
        Voice jammingElsewhere() {
            return new Voice(this.smallDeath, this.bigDeath, this.casts, false, this.breaks, this.calledDie);
        }

        /** This voice with the breaking of its shield told with its fight. */
        Voice breakingElsewhere() {
            return new Voice(this.smallDeath, this.bigDeath, this.casts, this.jams, false, this.calledDie);
        }

        /** This voice with the deaths of those it called told with its fight. */
        Voice tellingItsCalled() {
            return new Voice(this.smallDeath, this.bigDeath, this.casts, this.jams, this.breaks, false);
        }
    }

    /** What is heard of a body's casts: those it lets go alive, those its death sets off, and any as it winds up. */
    private record CastVoice(Map<CastFamily, Cue> inLife, Map<CastFamily, Cue> inDeath, Map<CastFamily, Cue> windUp) {

        static CastVoice silent() {
            return only(Map.of());
        }

        static CastVoice common() {
            Map<CastFamily, Cue> windUp = new EnumMap<>(CastFamily.class);
            for (CastFamily family : CastFamily.values()) {
                windUp.put(family, Cue.EN_CAST);
            }
            return new CastVoice(Map.of(CastFamily.SUMMON, Cue.EN_CALL), Map.of(CastFamily.SUMMON, Cue.EN_SPLIT), windUp);
        }

        /** Nothing but {@code inLife}. */
        static CastVoice only(Map<CastFamily, Cue> inLife) {
            return new CastVoice(inLife, Map.of(), Map.of());
        }

        /** The same, but of all that is wound up only {@code family} is heard, as any cast is. */
        CastVoice windingUpOnly(CastFamily family) {
            return new CastVoice(this.inLife, this.inDeath, Map.of(family, Cue.EN_CAST));
        }

        /** The same, for a body that another turned into, which carries that cast on: it is heard as {@code call}. */
        CastVoice calling(Cue call) {
            return new CastVoice(Map.of(CastFamily.SUMMON, call), Map.of(CastFamily.SUMMON, call), this.windUp);
        }

        /** The same, for a body whose own death tells what it sets off. */
        CastVoice silentInDeath() {
            return new CastVoice(this.inLife, Map.of(), this.windUp);
        }
    }
}
