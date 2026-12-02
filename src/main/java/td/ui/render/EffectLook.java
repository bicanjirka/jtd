package td.ui.render;

/**
 * How what a tower sends or does is coloured (its beams, streaks, blasts' rings and discs, shells, stones, missiles and
 * smoke), keeping the frame model AWT-free; {@code td.ui.paint.EffectLooks} holds each one's colour.
 */
public enum EffectLook implements ColorRole {
    /** A Beacon's ray to an enemy it reveals. */
    REVEAL_RAY,
    /** A Beacon's beam on the enemy it holds. */
    SPOTLIGHT,
    /** A Beacon's light, and its brightest part. */
    LIGHT,
    LIGHT_HIGH,
    /** The one mark on a tower that has an upgrade it can buy now. */
    UPGRADE_READY,
    /** A Burst's blast: its first flash, its ring as it spreads, bright, and darkening as it grows. */
    BURST_FLASH,
    BURST_DETONATION,
    BURST_DETONATION_DARK,
    /** The Stormcaller's blast, in the colour of its body... */
    STORMCALLER_FLASH,
    STORMCALLER_DETONATION,
    STORMCALLER_DETONATION_DARK,
    /** ...and the Hexer's. */
    HEXER_FLASH,
    HEXER_DETONATION,
    HEXER_DETONATION_DARK,
    /** The Stormcaller's arcs, and a charged stone. */
    ARC,
    /** A Burst's stone. */
    STONE,
    /** A Hexer's cast, from the tower to each enemy it curses. */
    CAST,
    /** An Obelisk's sundial shadow, and its shadow in an Umbra field. */
    SUNDIAL,
    SUNDIAL_UMBRA,
    /** The ring round a blast's full-damage core, and fainter round its edge. */
    BLAST_RING,
    /** Mortar shells by what they carry; a Heavy's streak ends in its band. */
    CANNONBALL,
    HEAVY,
    NAPALM,
    TAR,
    FROST,
    NUKE,
    /** A Flare shell, in its ground's colour. */
    FLARE,
    /** The veil a lobbed shot casts on the ground: lighter than the floors, which are near black. */
    SHELL_SHADOW,
    /** Missiles by kind, and their smoke. */
    MISSILE,
    RUBY,
    SHADE,
    SMOKE,
    /** A shell's fireball, hot as it bursts and cooling to smoke as it rises; the clods it throws; its scorch. */
    BLAST_FIRE,
    BLAST_CLOD,
    BLAST_SCORCH,
    /** Iron a shrapnel shell throws wide. */
    SHRAPNEL_IRON,
    /** A concussion's wall of dust, its lumps pale and its band dark. */
    CONCUSSION_DUST,
    /** Napalm's smoke rolling up from deep fire to black, and the hot rings of its reach. */
    NAPALM_SMOKE,
    NAPALM_RING,
    /** A tar shell's pool, the gloss on it and the rings of its reach. */
    TAR_POOL,
    TAR_GLOSS,
    TAR_RING,
    /** A cryo shell's frost on the ground. */
    CRYO_FIELD,
    /** The hairline ring of a stone's reach. */
    STONE_RING,
    /** The Stormcaller's blast. */
    STORM_BLAST,
    /** A shocked body gone dark, its lit rim and its bones. */
    SHOCK_DARK,
    SHOCK_RIM,
    SHOCK_BONE,
    /** An execution's blade: its glow and its edge. */
    EXECUTION_GLOW,
    EXECUTION_EDGE,
    /** A Heavy's shock rings and a cryo shell's rings: white, where a fire shell's rings are warm. */
    BLAST_SHOCK_RING,
    /** A curse in flight and the beads of its tail, in its hex's colour. */
    CURSE_DOOM,
    CURSE_BLIGHT,
    CURSE_BACKLASH,
    /** The puffs a Nuke shell trails. */
    NUKE_TRAIL,
    /** The small storm a Thunderstrike falls from. */
    STORM_CLOUD,
    /** What stands on a zone: fallout's motes, healing ground's threads of light, haste ground's wind... */
    FALLOUT_MOTE,
    HEALING_LIGHT,
    HASTE_WIND,
    /** ...a ward mine's rune stone and its rune... */
    RUNE_STONE,
    WARD_RUNE,
    /** ...a blinding field's glints, and the motes a Gravity field draws in. */
    BLINDING_GLINT,
    GRAVITY_MOTE,
    /** A stream's fire by kind, from its outer tongues to its middle: the Scorcher's, Dragon's Breath and Soulfire. */
    FIRE,
    DRAGON_FIRE,
    SOUL_FIRE,
    /** A stream's core as it heats, from warm to white to blue, and its middle under Blue Flame; Soulfire's apart. */
    FIRE_CORE,
    SOUL_FIRE_CORE,
    FIRE_WHITE,
    SOUL_FIRE_WHITE,
    /** The rim of a body burning, as hot as the fire in it, and the char it darkens by. */
    HEAT,
    SOUL_HEAT,
    CHAR,
    /** Embers shed off a fire, hot to spent, and the smoke off a stream's front. */
    EMBER,
    SOUL_EMBER,
    FIRE_SMOKE,
    SOUL_SMOKE,
    /** A Burst's stone in flight as its stone nodes make it: a dark knapped shard, set with spikes, larger and darker. */
    FLINT_STONE,
    SHARP_STONE,
    HARD_STONE,
    /** Where the Sundial's shadow strikes an enemy, and where a field deepens the strike. */
    SHADOW_STRIKE,
    SHADOW_STRIKE_DEEP,
    /** A dodged shot whipping past, and the dust it raises where it lands. */
    MISS_DUST,
    /** The coin at the foot of a tower that still sells back in full. */
    REFUND_COIN,
    /** The beam of a Spotlight that holds the one about to leak, and of one that holds the leader. */
    SPOTLIGHT_EMBER,
    SPOTLIGHT_GOLD,
    /** The bolt a caster's strike at the towers sends to each tower it blinds. */
    HEX_BOLT,
    /** A Nuke's fire, from its deep red foot to its white-hot core, and the dull reds it cools to, foot and crown. */
    NUKE_FIRE_DEEP,
    NUKE_FIRE,
    NUKE_FIRE_HOT,
    NUKE_FIRE_CORE,
    NUKE_COOLED_FOOT,
    NUKE_COOLED_CROWN,
    /** The shadowed underside of a Nuke's puffs, the disc that rings it, and the dark lobes before its mound. */
    NUKE_UNDERSIDE,
    NUKE_DISC,
    NUKE_MOUND_COOLED,
    NUKE_MOUND_MID_COOLED,
    NUKE_MOUND_FRONT,
    /** What a Nuke throws out, and the scorch it leaves. */
    NUKE_DEBRIS,
    NUKE_SCORCH,
    /** A Nuke's light over the board, and the shadows it throws. */
    NUKE_LIGHT,
    NUKE_THROWN_SHADOW,
    /** A rifle's spent brass casing. */
    CASING_BRASS,
    /** Steam let off by a tower, white as it leaves and greying as it thins. */
    STEAM,
    /** The dust a tower's feet kick up. */
    TOWER_DUST
}
