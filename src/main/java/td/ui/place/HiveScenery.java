package td.ui.place;

import td.board.Landmark;
import td.path.Vec2;
import td.ui.paint.Stamps;
import td.ui.render.PlaceStage;
import td.ui.render.SceneryDraw;
import td.ui.render.SceneryPiece;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * What stands on the hive's place in one of its stages, each piece a kept picture for each look it has: painting a frame
 * places them, and a stage that leaves a piece as it was leaves its picture too.
 */
final class HiveScenery {

    /** Over so many rounds before the last one the amber glows more each round, and one sooner the hive the village keeps begins to stir. */
    private static final int NEARING = 3;

    private final HiveMap map;
    private final Map<Landmark, Standing> standing = new HashMap<>();

    /** One landmark as it stands: what names its look, where its foot is and what it is cut from. */
    private record Standing(Look look, Vec2 foot, StandingPieces pieces) {
    }

    /** What names a picture: the thing it is of and all that its looks differ by. */
    private record Look(Landmark of, Object state) {
    }

    private record Picture(Look look, SceneryDraw.Part part) {
    }

    /** The picture of what darkens on one. */
    private record Dark(Look look) {
    }

    HiveScenery(HiveMap map) {
        this.map = map;
        for (SceneryPiece piece : HiveStanding.of(map.stage().landmarks())) {
            this.standing.put(piece.landmark(), this.standing(piece.landmark()));
        }
    }

    /** Lays the shadows of all of it on the ground. */
    void cast(LaidPieces relief) {
        this.map.stage().landmarks().forEach(at -> {
            Standing one = this.standing.get(at);
            if (one != null) {
                relief.lay(one.pieces().cast(), one.foot().x(), one.foot().y());
            }
        });
    }

    /** Paints {@code piece} on a board whose ground the dark covers as far as {@code dark}, {@code shown} of the way to its full strength. */
    void paint(Graphics2D g, SceneryDraw piece, float dark, double shown) {
        Standing one = this.standing.get(piece.piece().landmark());
        boolean isBack = piece.part() == SceneryDraw.Part.BACK;
        paint(g, one, new Picture(one.look(), piece.part()), isBack ? one.pieces().back() : one.pieces().front(), shown);
        if (dark > 0 && !isBack && !one.pieces().dark().isEmpty()) {
            paint(g, one, new Dark(one.look()), one.pieces().dark(), dark * shown);
        }
    }

    private static void paint(Graphics2D g, Standing one, Object picture, LaidPieces pieces, double shown) {
        if (pieces.isEmpty() || shown <= 0) {
            return;
        }
        Composite before = g.getComposite();
        if (shown < 1) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) shown));
        }
        Stamps.paint(g, picture, (float) one.foot().x(), (float) one.foot().y(), pieces::bounds, pieces::paint);
        g.setComposite(before);
    }

    private Standing standing(Landmark at) {
        PlaceStage stage = this.map.stage();
        boolean swarms = this.map.swarms();
        boolean besieged = stage.act() == 0;
        int left = stage.rounds() - stage.past();
        int seed = at.x() * 5 + at.y();
        boolean isFar = at.y() + at.tall() <= 0;
        return switch (at.kind()) {
            case HOUSE -> of(at, swarms, HiveHouses.ofVillage(seed, !swarms));
            case CITY -> of(at, new HiveCity.State(besieged), HiveCity::of);
            case CHAMBER -> of(at, new HiveAmber.State(besieged, Math.clamp((NEARING + 1f - left) / (NEARING - 1), 0f, 1f), left <= 1), HiveAmber::of);
            case VILLAGE_HIVE -> of(at, this.brood(at, swarms && left <= NEARING + 1), KeptHive::of);
            case PEAK -> of(at, isFar, isFar ? HiveWilds.farPeaks(at.wide(), at.x()) : HiveWilds.peak(at.x() % 5 == 0));
            case TREE -> of(at, isFar, isFar ? HiveWilds.farTrees(at.wide()) : HiveWilds.tree(seed, this.isBeforeFreeGround(at)));
            case BRIDGE -> of(at, at.kind(), HiveBridge.bridge());
            case BARRICADE, HURDLE, CART, RUBBLE -> of(at, this.map.roads().isClosedAt(at),
                    isClosed -> isClosed ? RoadBars.of(at.kind(), at.tall()) : new StandingPieces());
            case POND, WAX -> throw new IllegalArgumentException(at.kind() + " lies on the ground");
        };
    }

    private KeptHive.State brood(Landmark hive, boolean isNear) {
        if (!this.map.roads().isClosedAt(hive)) {
            return KeptHive.State.OPEN;
        }
        return isNear ? KeptHive.State.STIRRING : KeptHive.State.STILL;
    }

    /** {@code at} cut as its {@code state} has it, which is all that its looks differ by. */
    private static <S> Standing of(Landmark at, S state, Function<S, StandingPieces> cut) {
        return of(at, state, cut.apply(state));
    }

    private static Standing of(Landmark at, Object state, StandingPieces pieces) {
        return new Standing(new Look(at, state), HiveMap.foot(at), pieces);
    }

    /** Whether a tower may stand right behind {@code at}. */
    private boolean isBeforeFreeGround(Landmark at) {
        int behind = at.y() - 1;
        return behind >= 0 && this.map.gap(at.x() + 0.5, behind + 0.5) > 0.5
                && this.map.stage().landmarks().stream().noneMatch(other -> other.takes(at.x(), behind));
    }
}
