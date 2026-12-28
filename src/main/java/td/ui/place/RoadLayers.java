package td.ui.place;

/**
 * The ground of several roads, layer by layer, so that where two meet neither is cut off by the other's side: what feet have
 * bared beside them, their beds, the trodden middles, and what lies on them.
 */
record RoadLayers(LaidPieces shoulders, LaidPieces beds, LaidPieces middles, LaidPieces wear) {

    static RoadLayers empty() {
        return new RoadLayers(new LaidPieces(), new LaidPieces(), new LaidPieces(), new LaidPieces());
    }

    void onto(LaidPieces relief) {
        for (LaidPieces layer : new LaidPieces[] {this.shoulders, this.beds, this.middles, this.wear}) {
            relief.lay(layer, 0, 0);
        }
    }
}
