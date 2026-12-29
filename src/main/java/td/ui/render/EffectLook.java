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
    /** A Beacon's beam on the tower its Watchman keeps watch over. */
    WATCH_BEAM,
    /** A Beacon's light, and its brightest part. */
    LIGHT,
    LIGHT_HIGH,
    /** The one mark on a tower that has an upgrade it can buy now. */
    UPGRADE_READY,
    /** A Hexer's blast: bright, and darkening as it grows. */
    HEXER_DETONATION,
    HEXER_DETONATION_DARK,
    /** The Stormcaller's arcs, and a charged stone. */
    ARC,
    /** A Burst's stone. */
    STONE,
    /** A Hexer's cast, from the tower to each enemy it curses. */
    CAST,
    /** An Obelisk's sundial shadow. */
    SUNDIAL,
    /** The Sundial's light, and its days' notches, while Yesterday turns the sun back. */
    YESTERDAY,
    /** A Heavy, a Napalm and a frost, as the panel and what they leave on an enemy show them. */
    HEAVY,
    NAPALM,
    FROST,
    /** A frost's ice where it turns from the light. */
    FROST_DEEP,
    /** A flare, in its ground's colour. */
    FLARE,
    /** The veil a lobbed shot casts on the ground: lighter than the floors, so it shows on the darkest of them. */
    LOB_SHADOW,
    /** Missiles by kind. */
    MISSILE,
    RUBY,
    SHADE,
    PEARL,
    /** A missile's stone: its dark facets, its own tone and its brightest; a Ruby's, a Shade's and the Moonstone's gold. */
    RUBY_DARK,
    RUBY_STONE,
    RUBY_LIT,
    SHADE_DARK,
    SHADE_STONE,
    SHADE_LIT,
    PEARL_DARK,
    PEARL_LIT,
    PEARL_GOLD,
    /** The veil a Shade missile trails, and its lit edge. */
    SHADE_VEIL,
    SHADE_RIM,
    /** Iron a plain shell and a Heavy are cast in, the band round each, and the embers a plain one trails, cooling. */
    SHELL_IRON,
    SHELL_SHADE,
    SHELL_SHINE,
    HEAVY_IRON,
    SHELL_BAND,
    HEAVY_BAND,
    SHELL_EMBER,
    SHELL_EMBER_COLD,
    /** A Nuke's casing, its band, the heavy plume behind it and the light in that. */
    NUKE_CASE,
    NUKE_CASE_DARK,
    NUKE_CASE_LIT,
    NUKE_BAND,
    NUKE_PLUME,
    NUKE_PLUME_DARK,
    NUKE_GLOW,
    /** A Napalm's can, a tar cask's staves, and a Flare's burning gold. */
    NAPALM_CASE,
    TAR_CASK,
    TAR_HOOP,
    FLARE_CASE,
    FLARE_GOLD,
    FLARE_GOLD_DEEP,
    /** The smoke rolled out round a Mortar's mouth, and its dark side. */
    MUZZLE_SMOKE,
    MUZZLE_SMOKE_DARK,
    /**
     * The fire of every Mortar blast and of the ground it leaves, from its deep red to its white-hot core, the dull red it
     * cools to, and the dark it ends in.
     */
    BLAST_FIRE_DEEP,
    BLAST_FIRE,
    BLAST_FIRE_HOT,
    BLAST_FIRE_CORE,
    BLAST_COOLED,
    BLAST_SPENT,
    /** The ground a shell's blast hits, under its fire, and where its fire has burnt it. */
    BLAST_REACH,
    BLAST_SCORCH,
    /** Iron a shrapnel shell throws wide: its lit side and its dark one. */
    SHRAPNEL_IRON,
    SHRAPNEL_IRON_DARK,
    /**
     * A concussion's wave: its crest, its body, its shadowed back, the ground it has pressed down, that under the full blow,
     * and the cracks in it.
     */
    CONCUSSION_CREST,
    CONCUSSION_DUST,
    CONCUSSION_BACK,
    CONCUSSION_GROUND,
    CONCUSSION_PIT,
    CONCUSSION_CRACK,
    /** A tar shell's pool and the ground it leaves, the thick of it and its lit side, its shadow, and the gloss on it. */
    TAR_FIELD,
    TAR_THICK,
    TAR_LIT,
    TAR_DEEP,
    TAR_GLOSS,
    /** The dark pool of tar an enemy drags along, and the light on its rim. */
    TAR_POOL,
    TAR_RING,
    /** A cryo shell's ice, from the sheet at its edge to its brightest faces, and its shadowed ones. */
    CRYO_FIELD,
    CRYO_EDGE,
    CRYO_SHEET,
    CRYO_ICE,
    CRYO_BRIGHT,
    CRYO_SHADE,
    /** The Stormcaller's lightning and its white heart, and the ground it strikes: to the edge, and the core. */
    STORM_BLAST,
    STORM_LIT,
    STORM_FIELD,
    STORM_CORE,
    /** The Hexer's smoke and the light on it, the shade of its orb, and the ground it lies on: to the edge, and the core. */
    HEX_SMOKE,
    HEX_LIT,
    HEX_SHADE,
    HEX_FIELD,
    HEX_CORE,
    /** A shocked body gone dark, its lit rim and its bones. */
    SHOCK_DARK,
    SHOCK_RIM,
    SHOCK_BONE,
    /** An execution's blade: its glow and its edge. */
    EXECUTION_GLOW,
    EXECUTION_EDGE,
    /** What marks a zone: fallout's hazard tape. */
    FALLOUT_TAPE,
    /** What stands on the grounds enemies leave, each lit, plain and shaded: healing ground's leaves... */
    LEAF_LIT,
    LEAF,
    LEAF_SHADE,
    /** ...hardening ground's columns, whose tops hold magic off... */
    COLUMN_TOP,
    COLUMN,
    COLUMN_SHADE,
    /** ...rain and its rings, haste ground's wind... */
    RAIN_LIT,
    RAIN_DROP,
    HASTE_WIND,
    HASTE_WIND_SHADE,
    /** ...a ward mine's shell and the plate it lies in... */
    WARD_SHELL_LIT,
    WARD_SHELL,
    WARD_SHELL_SHADE,
    WARD_PLATE,
    WARD_PLATE_SHADE,
    /** ...a parcel's box and its ribbon... */
    PARCEL_LIT,
    PARCEL_BOX,
    PARCEL_SHADE,
    PARCEL_RIBBON,
    PARCEL_RIBBON_LIT,
    /** ...a blinding field's shards of mirror, and a jamming field's sting. */
    CRIT_LIT,
    CRIT,
    MIRROR_LIT,
    MIRROR,
    MIRROR_SHADE,
    STING_LIT,
    STING,
    STING_SHADE,
    /** A stream by what it burns, layer by layer: the cone's shade, its body, its light, its gold, its blue, its core. */
    OIL_STREAM,
    DRAGON_STREAM,
    SOUL_STREAM,
    COLD_STREAM,
    /** What two streams' colours meet in: the hue between them, or the steam of a flame on frost. */
    OIL_MEETS_DRAGON,
    OIL_MEETS_SOUL,
    OIL_MEETS_COLD,
    DRAGON_MEETS_SOUL,
    DRAGON_MEETS_COLD,
    SOUL_MEETS_COLD,
    /** A fire by kind, from its outer flames to its middle: the Scorcher's, Dragon's Breath and Soulfire. */
    FIRE,
    DRAGON_FIRE,
    SOUL_FIRE,
    /** A cold breath, from its outside to its middle, and its core. */
    COLD_BREATH,
    COLD_BREATH_CORE,
    /** The core of a fire, and Soulfire's. */
    FIRE_CORE,
    SOUL_FIRE_CORE,
    /** The rim of a body burning, as hot as the fire in it, and the char it darkens by. */
    HEAT,
    SOUL_HEAT,
    CHAR,
    /** Embers shed off a fire, hot to spent. */
    EMBER,
    SOUL_EMBER,
    /** Where the Sundial's shadow strikes an enemy. */
    SHADOW_STRIKE,
    /** An Obelisk's knell ringing out over its field, in its lit rune's light. */
    KNELL,
    /** A dodged shot slipping past its enemy, and its dark edge. */
    MISS,
    MISS_EDGE,
    /** The coin on a tower or a node that still sells back in full. */
    REFUND_COIN,
    /** The bolt a caster's strike at the towers sends to each tower it blinds. */
    HEX_BOLT,
    /** The dull red a Nuke's crown cools to. */
    NUKE_COOLED_CROWN,
    /** The shadowed underside of a Nuke's puffs, the disc that rings it, and the dark lobes before its mound. */
    NUKE_UNDERSIDE,
    NUKE_DISC,
    NUKE_MOUND_MID_COOLED,
    NUKE_MOUND_FRONT,
    /** The scorch a Nuke leaves. */
    NUKE_SCORCH,
    /** A Nuke's light over the board, and the shadows it throws. */
    NUKE_LIGHT,
    NUKE_THROWN_SHADOW,
    /** A rifle's spent brass casing. */
    CASING_BRASS,
    /** Steam let off by a tower, white as it leaves and greying as it thins. */
    STEAM,
    /** The dust a tower's feet kick up. */
    TOWER_DUST,
    /**
     * The hive's amber, cast on a lane and stuck to whoever took it: the light on it, light coming through it, its
     * body, its shade, what is dark in it.
     */
    AMBER_GLOSS,
    AMBER_LIT,
    AMBER_BODY,
    AMBER_SHADE,
    AMBER_DARK,
    /**
     * Honey let down the comb: the light on it, thin honey with light through it, its body, where it is thick, its
     * shadow.
     */
    HONEY_GLOSS,
    HONEY_LIT,
    HONEY_BODY,
    HONEY_DEEP,
    HONEY_DARK,
    /**
     * A pond's water thrown up: its lit crest, its thin sheets, its body, its depth, the ground it wets, the bank it
     * bares.
     */
    POND_CREST,
    POND_LIT,
    POND_WATER,
    POND_DEEP,
    POND_WET,
    POND_BED,
    POND_BED_DARK,
    /** The one drop that tells a small body is wet. */
    WET_DROP,
    /** The village's bowmen: hood, jerkin and face, their platform's wood, bow and string, straw, pennant. */
    BOWMAN_HOOD,
    BOWMAN_HOOD_SHADE,
    BOWMAN_JERKIN,
    BOWMAN_JERKIN_SHADE,
    BOWMAN_FACE,
    BOWMAN_EYE,
    LOFT_WOOD_LIT,
    LOFT_WOOD,
    LOFT_WOOD_SHADE,
    LOFT_STRAW,
    LOFT_STRAW_SHADE,
    BOW_WOOD,
    BOW_STRING,
    PENNANT,
    PENNANT_SHADE,
    /** An arrow of theirs: shaft, head, feathers. */
    ARROW_SHAFT,
    ARROW_HEAD,
    ARROW_FEATHER
}
