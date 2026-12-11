package td.ui.render;

/** What a boss's fight shows round it: its light on the ground, the waves its moments send out, what it wears. */
public sealed interface BossDraw extends EnemyOverlayDraw permits BossLightDraw, BossWaveDraw, BossDebrisDraw,
        MonolithBossDraw, CalderaBossDraw, CitadelBossDraw, LongWinterBossDraw, LandslideBossDraw, UntouchableBossDraw, VigilBossDraw,
        GrandmasterBossDraw, PilgrimageBossDraw, RegrowthBossDraw, LastLapBossDraw, HauntingBossDraw, BlackoutBossDraw, ImmaculateBossDraw,
        KeeperBossDraw, MinotaurBossDraw, TalosBossDraw, StormTwinsBossDraw {

    /** How high it stands. */
    DrawHeight drawHeight();

    /** Whether it floats before the boss: over its body and all that is laid on that, its burn and its shock included. */
    default boolean floatsBefore() {
        return false;
    }
}
