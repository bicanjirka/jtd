package td.ui.render;

/** What a tower does for a moment round its own body: a casing thrown, steam, a carried shell, a muzzle's blast, dust. */
public sealed interface TowerMomentDraw extends TowerEffectDraw permits CasingDraw, SteamDraw, ShellCarryDraw,
        MuzzleBlastDraw, MuzzleFlameDraw, FootDustDraw, PumpSteamDraw {
}
