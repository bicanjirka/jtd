package td.ui.render;

/** A spellcasting Burst's spell, from the orb in flight to what it does where it lands. */
public sealed interface SpellDraw extends TowerEffectDraw permits SpellOrbDraw, ArcJumpDraw, CurseDraw, ShockDraw, ThunderboltDraw, StormCloudDraw,
        SpellBlastDraw, SpellBlastGroundDraw, HexAuraDraw, DoomHeadDraw, EffigyDollDraw {
}
