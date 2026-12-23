package td.ui.enemy;

import td.enemy.BodyArchetype;
import td.ui.render.EnemyLook;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Which look each body is drawn as, which of them are bosses with something of their own round them, and which keep one
 * body through their ranks.
 */
final class EnemyBodyLooks {

    private static final Set<EnemyLook> BOSSES = Collections.unmodifiableSet(EnumSet.of(
            EnemyLook.CALDERA, EnemyLook.LAST_LAP, EnemyLook.HAUNTING, EnemyLook.BLACKOUT, EnemyLook.IMMACULATE,
            EnemyLook.CITADEL, EnemyLook.GRANDMASTER, EnemyLook.LANDSLIDE, EnemyLook.LONG_WINTER, EnemyLook.MINOTAUR,
            EnemyLook.MONOLITH, EnemyLook.TALOS, EnemyLook.PILGRIMAGE, EnemyLook.REGROWTH, EnemyLook.VIGIL,
            EnemyLook.UNTOUCHABLE, EnemyLook.KEEPER, EnemyLook.THUNDER, EnemyLook.LIGHTNING, EnemyLook.WARDEN,
            EnemyLook.COLOSSUS, EnemyLook.MOLTEN_CORE));

    private EnemyBodyLooks() {
    }

    /** The bosses with something of their own round them: each has its body built and its colours painted. */
    static Set<EnemyLook> bosses() {
        return BOSSES;
    }

    /**
     * Whether the ranks of {@code look} grow out of the one body its lowest has, so what is placed by the body stays where
     * it is at every rank. A boss is drawn at a single rank and measured at that one; a look left out besides is cut to
     * another length as it ranks up.
     */
    static boolean growsOnOneBody(EnemyLook look) {
        return !BOSSES.contains(look) && look != EnemyLook.SHADE;
    }

    static EnemyLook lookFor(BodyArchetype archetype) {
        return switch (archetype) {
            case CIRCLE -> EnemyLook.CIRCLE;
            case GHOST -> EnemyLook.GHOST;
            case SQUARE -> EnemyLook.SQUARE;
            case TRIANGLE -> EnemyLook.TRIANGLE;
            case WARDEN -> EnemyLook.WARDEN;
            case MENDER -> EnemyLook.MENDER;
            case JUGGERNAUT -> EnemyLook.JUGGERNAUT;
            case MITE -> EnemyLook.MITE;
            case COURIER -> EnemyLook.COURIER;
            case SKIRMISHER -> EnemyLook.SKIRMISHER;
            case SALAMANDER -> EnemyLook.SALAMANDER;
            case YETI -> EnemyLook.YETI;
            case MAGMA -> EnemyLook.MAGMA;
            case GOLEM -> EnemyLook.GOLEM;
            case RELAY -> EnemyLook.RELAY;
            case TEMPLAR -> EnemyLook.TEMPLAR;
            case REAVER -> EnemyLook.REAVER;
            case COLOSSUS -> EnemyLook.COLOSSUS;
            case MOLTEN_CORE -> EnemyLook.MOLTEN_CORE;
            case EMBER -> EnemyLook.EMBER;
            case MONOLITH -> EnemyLook.MONOLITH;
            case ECLIPSE -> EnemyLook.ECLIPSE;
            case MIRAGE -> EnemyLook.MIRAGE;
            case MIRROR_IMAGE -> EnemyLook.MIRROR_IMAGE;
            case HERALD -> EnemyLook.HERALD;
            case TALOS -> EnemyLook.TALOS;
            case MINOTAUR -> EnemyLook.MINOTAUR;
            case BRONZE_BULL -> EnemyLook.BRONZE_BULL;
            case GLASS_SENTINEL -> EnemyLook.GLASS_SENTINEL;
            case SANDLING -> EnemyLook.SANDLING;
            case TIMEKEEPER -> EnemyLook.TIMEKEEPER;
            case KEEPER -> EnemyLook.KEEPER;
            case GALE -> EnemyLook.GALE;
            case RAINDROP -> EnemyLook.RAINDROP;
            case RAINCLOUD -> EnemyLook.RAINCLOUD;
            case LIGHTNING -> EnemyLook.LIGHTNING;
            case THUNDER -> EnemyLook.THUNDER;
            case HORNET -> EnemyLook.HORNET;
            case COCOON -> EnemyLook.COCOON;
            case LARVA -> EnemyLook.LARVA;
            case NURSE -> EnemyLook.NURSE;
            case HIVE_GUARD -> EnemyLook.HIVE_GUARD;
            case DRONE -> EnemyLook.DRONE;
            case LONG_WINTER -> EnemyLook.LONG_WINTER;
            case CALDERA -> EnemyLook.CALDERA;
            case CITADEL -> EnemyLook.CITADEL;
            case LANDSLIDE -> EnemyLook.LANDSLIDE;
            case UNTOUCHABLE -> EnemyLook.UNTOUCHABLE;
            case VIGIL -> EnemyLook.VIGIL;
            case PILGRIMAGE -> EnemyLook.PILGRIMAGE;
            case GRANDMASTER -> EnemyLook.GRANDMASTER;
            case REGROWTH -> EnemyLook.REGROWTH;
            case REGROWTH_TAIL -> EnemyLook.REGROWTH_TAIL;
            case LAST_LAP -> EnemyLook.LAST_LAP;
            case HAUNTING -> EnemyLook.HAUNTING;
            case SHADE -> EnemyLook.SHADE;
            case BLACKOUT -> EnemyLook.BLACKOUT;
            case IMMACULATE -> EnemyLook.IMMACULATE;
        };
    }
}
