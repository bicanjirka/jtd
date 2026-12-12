package td.enemy;

import td.path.Shortcut;
import td.util.ThreadConfined;

import java.util.Optional;

/** The wall one mob's {@link NearestWallBreakRule} brought down, once it has. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
public final class MobWallBreak implements MobMechanic {

    private Optional<Shortcut> broke = Optional.empty();

    /** The wall it brought down; empty until it has. */
    public Optional<Shortcut> broke() {
        return this.broke;
    }

    void broke(Shortcut wall) {
        this.broke = Optional.of(wall);
    }
}
