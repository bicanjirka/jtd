package td.ui.render;

/** A spell on the board: a spellcasting Burst's, from the orb in flight to what it does where it lands, or an enemy's at the towers. */
public sealed interface SpellDraw extends TowerEffectDraw permits SpellOrbDraw, ArcJumpDraw, CasterBoltDraw, CurseDraw, ShockDraw, ThunderboltDraw, StormCloudDraw,
        SpellBlastDraw, SpellBlastGroundDraw, HexAuraDraw, DoomHeadDraw, EffigyDollDraw {
}
