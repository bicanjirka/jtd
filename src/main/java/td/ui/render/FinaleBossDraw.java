package td.ui.render;

/** What the fight of a level's own boss shows round it, beside what every boss shows. */
public sealed interface FinaleBossDraw extends BossDraw
        permits KeeperBossDraw, MinotaurBossDraw, MonolithBossDraw, TalosBossDraw, StormTwinsBossDraw, WardenBossDraw, ColossusBossDraw {
}
