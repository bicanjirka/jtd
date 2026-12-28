package td.ui.board;

import td.cell.CellHighlight;
import td.path.Lane;
import td.spell.AimSight;
import td.spell.CastRequest;
import td.spell.PlayerSpells;
import td.ui.render.PlacedDraw;
import td.util.ThreadConfined;
import td.world.LoadedLevel;
import td.world.PathRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The spell in the player's hand as each frame shows it, and how far its lock has closed since it took its unit. */
@ThreadConfined(value = ThreadConfined.Owner.GAME_LOOP)
final class HeldAim {

    private final PlayerSpells spells;
    private final Supplier<Optional<CastRequest>> aiming;
    private final AimLockClock lock = new AimLockClock();

    HeldAim(PlayerSpells spells, Supplier<Optional<CastRequest>> aiming) {
        this.spells = spells;
        this.aiming = aiming;
    }

    /** Its draws over {@code level}, whose ground is {@code opened} or not, {@code highlight} on the board; none while no spell is in hand. */
    List<PlacedDraw> build(CellHighlight highlight, LoadedLevel level, boolean opened, double interpolationAlpha, double animationSeconds) {
        Optional<CastRequest> request = this.aiming.get();
        AimSight sight = request.isPresent() ? this.spells.sight(request.get(), highlight) : AimSight.none();
        float open = this.lock.next(AimFrameBuilder.chosen(sight), animationSeconds);
        if (sight.spell().isEmpty()) {
            return List.of();
        }
        List<Lane> lanes = new ArrayList<>(level.paths().size());
        for (PathRuntime path : level.paths()) {
            lanes.add(path.lane());
        }
        return AimFrameBuilder.build(sight, lanes, level.board(), interpolationAlpha, animationSeconds, open, opened);
    }
}
