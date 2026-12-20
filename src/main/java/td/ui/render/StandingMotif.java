package td.ui.render;

/**
 * A small painted motif, kept as a stamp: what stands on a zone, and the puffs, flames, sparks and shards of a moment.
 * A puff is soft masses, a paler one on top; a bead of light; a
 * chip of stone; a faceted shard. Each motif's size is the one measure that names it: a puff's, a bead's or a chip's
 * radius, a shard's height.
 */
public enum StandingMotif implements StandingPiece {
    PUFF,
    BEAD,
    CHIP,
    SHARD
}
