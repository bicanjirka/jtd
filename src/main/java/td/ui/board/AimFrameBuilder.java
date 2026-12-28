package td.ui.board;

import td.board.BoardGeometry;
import td.path.Lane;
import td.spell.AimSight;
import td.tower.spell.AimMark;
import td.ui.render.AimGroundDraw;
import td.ui.render.AimSignDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.SpellLook;
import td.ui.tower.SpellTermLooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Describes the spell in the player's hand from what the engine sees of it: what it reaches on the ground
 * ({@link AimGroundBuilder}), and over everything what it would take ({@link AimSignBuilder}).
 */
final class AimFrameBuilder {

    private static final double FLOW_CELLS_PER_SECOND = 1.2;

    private AimFrameBuilder() {
    }

    /** The unit {@code sight} aims at alone, if it does. */
    static Optional<AimMark> chosen(AimSight sight) {
        Optional<AimMark> chosen = Optional.empty();
        for (AimMark mark : sight.marks()) {
            if (mark.isUnit()) {
                if (chosen.isPresent()) {
                    return Optional.empty();
                }
                chosen = Optional.of(mark);
            }
        }
        return chosen;
    }

    /**
     * The aim's draws, placed, a stretch on its lane of {@code paths}, the lock on the unit aimed at {@code lockOpen}
     * open, over a ground that is {@code opened} or not; none for a sight that shows nothing.
     */
    static List<PlacedDraw> build(AimSight sight, List<Lane> paths, BoardGeometry board, double interpolationAlpha,
                                  double animationSeconds, float lockOpen, boolean opened) {
        if (sight.spell().isEmpty()) {
            return List.of();
        }
        AimGroundBuilder ground = new AimGroundBuilder(paths, board.scale(), interpolationAlpha);
        AimSignBuilder signs = new AimSignBuilder(sight, board, interpolationAlpha, lockOpen, chosen(sight).isPresent());
        for (AimMark mark : sight.marks()) {
            switch (mark) {
                case AimMark.Ring ring -> ground.addRing(ring);
                case AimMark.Around around -> ground.addAround(around);
                case AimMark.Shot shot -> ground.addShot(shot);
                case AimMark.Lane lane -> ground.addFlight(lane);
                case AimMark.Stretch stretch -> ground.addTrail(stretch);
                case AimMark.Strike strike -> {
                    ground.addStrike(strike);
                    signs.addStrike(strike);
                }
                case AimMark.Stone stone -> {
                    ground.addFooting(stone);
                    signs.addStone(stone);
                }
                case AimMark.Unit unit -> ground.addFootlight(signs.addEnemy(unit), sight.valid());
                case AimMark.Ally ally -> ground.addFootlight(signs.addTower(ally), sight.valid());
                case AimMark.Lit lit -> signs.addLit(lit);
            }
        }
        SpellLook look = lookOver(opened, SpellTermLooks.of(sight.spell().get()));
        List<PlacedDraw> placed = new ArrayList<>(2);
        if (!ground.marks().isEmpty()) {
            placed.add(PlacedDraw.of(new AimGroundDraw(look, sight.valid(), animationSeconds * FLOW_CELLS_PER_SECOND,
                    ground.marks()), 0f));
        }
        if (!signs.signs().isEmpty()) {
            placed.add(PlacedDraw.of(new AimSignDraw(look, signs.signs()), board.maxY()));
        }
        return placed;
    }

    /** How {@code spell} looks aimed over a ground that is {@code opened} or not. */
    private static SpellLook lookOver(boolean opened, SpellLook spell) {
        return opened && spell == SpellLook.BREACH ? SpellLook.BREACH_IN_OPENED_GROUND : spell;
    }
}
