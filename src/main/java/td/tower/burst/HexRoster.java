package td.tower.burst;

import java.util.List;

/** Every hex a Hexer can cast, each the one instance its mechanics hold. */
final class HexRoster {

    static final Hex DOOM = new DoomHex();
    static final Hex BLIGHT = new BlightHex();
    static final Hex BACKLASH = new BacklashHex();
    static final List<Hex> ALL = List.of(DOOM, BLIGHT, BACKLASH);

    private HexRoster() {
    }
}
