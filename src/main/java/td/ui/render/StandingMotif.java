package td.ui.render;

/**
 * A small painted motif, kept as a stamp: what stands on a zone, and the puffs, flames, sparks and shards of a moment.
 * A puff is soft masses, a paler one on top; a tongue of flame; a flash; a bead of
 * light; a chip of stone; a thin sliver; a faceted shard. Each motif's size is the one measure that names it: a puff's,
 * a flash's, a bead's or a chip's radius, a tongue's or a shard's height, a sliver's length.
 */
public enum StandingMotif implements StandingPiece {
    PUFF,
    TONGUE,
    FLASH,
    BEAD,
    CHIP,
    SLIVER,
    SHARD
}
