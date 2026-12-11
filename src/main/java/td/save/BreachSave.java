package td.save;

import td.path.Breach;

/** A wall down on one of the level's lanes, the first being 0. */
public record BreachSave(int lane, Breach breach) {
}
