package td.ui.render;

/** What the Keeper's fight shows of its own. */
public sealed interface KeeperBossDraw extends FinaleBossDraw permits TimeTailDraw, SandRiseDraw, GlassTurnDraw, TurnAboutDraw,
        SandBurstDraw, SandHumpsDraw, SandPoolDraw, StandScorchDraw, TurnedBodyDraw, StasisPaneDraw, WindDialDraw {
}
