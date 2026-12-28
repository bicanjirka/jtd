package td.ui.place;

import td.board.Landmark;
import td.board.LandmarkKind;
import td.path.Vec2;
import td.ui.paint.Stamps;
import td.ui.render.PlaceStage;
import td.ui.render.SceneryDraw;
import td.ui.render.SceneryPiece;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/**
 * What stands on the hive's place in one of its stages, each piece a kept picture for each look it has: painting a frame
 * places them, and a stage that leaves a piece as it was leaves its picture too.
 */
final class HiveScenery {

    /** Over so many rounds before the last one the amber glows more each round, and one sooner the hive the village keeps begins to stir. */
    private static final int NEARING = 3;
    /** In cells: how wide a column is that darkens alike while the dark sweeps over what stands. */
    private static final double COLUMN = 0.1;

    private final HiveMap map;
    private final Map<Landmark, Standing> standing = new HashMap<>();
    /** In the stage of the last round, what a boss leaves standing as it steps out of what it waited in. */
    private final Map<Landmark, Left> left = new HashMap<>();

    /** One landmark as it stands: what names its look, where its foot is and what it is cut from. */
    private record Standing(Look look, Vec2 foot, StandingPieces pieces) {
    }

    /** What a boss steps out of, {@code bare} of its shape but else as it was, and {@code empty}. */
    private record Left(Standing bare, Standing empty) {
    }

    /** What names a picture: the thing it is of and all that its looks differ by. */
    private record Look(Landmark of, Object state) {
    }

    private record Picture(Look look, SceneryDraw.Part part) {
    }

    /** The picture of the mill's sails, {@code turning} with the wind while people live there. */
    private record Sails(boolean turning) {
    }

    /** The picture of what darkens on one. */
    private record Dark(Look look) {
    }

    HiveScenery(HiveMap map) {
        this.map = map;
        for (SceneryPiece piece : HiveStanding.of(map.stage().landmarks())) {
            this.standing.put(piece.landmark(), this.standing(piece.landmark()));
        }
        if (map.stage().isBeforeLast()) {
            map.all(LandmarkKind.CHAMBER).forEach(at -> this.left.put(at, new Left(of(at, amber(1).withoutHer(), HiveAmber::of), of(at, HiveAmber.State.SPENT, HiveAmber::of))));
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

    /**
     * Paints {@code piece} at this {@code moment}, {@code shown} of the way to its full strength: on ground as dark as that is,
     * and emptied as far as a boss has left it.
     */
    void paint(Graphics2D g, SceneryDraw piece, SceneryPlace.Moment moment, double shown) {
        Landmark at = piece.piece().landmark();
        double stays = 1;
        if (this.left.containsKey(at)) {
            double full = 1 - this.map.left(moment.place());
            stays = full * (1 - this.map.faded(moment.place()));
            if (stays < 1) {
                // Whole, and under what goes: laid over that instead, it would show nothing in its opening until it is whole.
                paint(g, this.left.get(at).empty(), piece, moment.cover(), shown);
                paint(g, this.left.get(at).bare(), piece, moment.cover(), shown * (full - stays) / (1 - stays));
            }
        }
        paint(g, this.standing.get(at), piece, moment.cover(), shown * stays);
        if (at.kind() == LandmarkKind.MILL) {
            this.paintSails(g, HiveMap.foot(at), HiveMill.heading(moment.place()), shown);
        }
    }

    /** Paints the sails before the mill whose foot is {@code foot}: one picture, whatever their heading. */
    private void paintSails(Graphics2D g, Vec2 foot, double heading, double shown) {
        boolean lives = !this.map.swarms();
        LaidPieces sails = HiveMill.sails(lives);
        Rectangle2D box = sails.bounds();
        faded(g, shown, () -> Stamps.paintTurned(g, new Sails(lives), (float) (foot.x() + HiveMill.HUB.x()), (float) (foot.y() + HiveMill.HUB.y()),
                heading, box.getMinX(), box.getMinY(), box.getMaxX(), box.getMaxY(), sails::paint));
    }

    private static void paint(Graphics2D g, Standing one, SceneryDraw piece, ToDoubleFunction<Vec2> cover, double shown) {
        boolean isBack = piece.part() == SceneryDraw.Part.BACK;
        paint(g, one, new Picture(one.look(), piece.part()), isBack ? one.pieces().back() : one.pieces().front(), shown);
        if (!isBack && !one.pieces().dark().isEmpty()) {
            darken(g, one, cover, shown);
        }
    }

    /** Lays the dark on what of {@code one} is ground, as far as it lies beside it: in columns, while it sweeps over them. */
    private static void darken(Graphics2D g, Standing one, ToDoubleFunction<Vec2> cover, double shown) {
        LaidPieces pieces = one.pieces().dark();
        Rectangle2D box = pieces.bounds();
        double left = one.foot().x() + box.getMinX();
        double middle = one.foot().y() + box.getCenterY();
        boolean isEven = cover.applyAsDouble(new Vec2(left, middle)) == cover.applyAsDouble(new Vec2(left + box.getWidth(), middle));
        int columns = isEven ? 1 : (int) Math.ceil(box.getWidth() / COLUMN);
        double wide = box.getWidth() / columns;
        Shape all = g.getClip();
        for (int i = 0; i < columns; i++) {
            double dark = cover.applyAsDouble(new Vec2(left + (i + 0.5) * wide, middle));
            if (!isEven) {
                g.setClip(all);
                g.clip(new Rectangle2D.Double(left + i * wide, one.foot().y() + box.getMinY(), wide, box.getHeight()));
            }
            paint(g, one, new Dark(one.look()), pieces, dark * shown);
        }
        g.setClip(all);
    }

    private static void paint(Graphics2D g, Standing one, Object picture, LaidPieces pieces, double shown) {
        if (!pieces.isEmpty()) {
            faded(g, shown, () -> Stamps.paint(g, picture, (float) one.foot().x(), (float) one.foot().y(), pieces::bounds, pieces::paint));
        }
    }

    /** Runs {@code painting} at {@code shown} of its strength. */
    private static void faded(Graphics2D g, double shown, Runnable painting) {
        if (shown <= 0) {
            return;
        }
        Composite before = g.getComposite();
        if (shown < 1) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) shown));
        }
        painting.run();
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
            case MILL -> of(at, !swarms, HiveMill::of);
            case CITY -> of(at, new HiveCity.State(besieged), HiveCity::of);
            case CHAMBER -> of(at, besieged ? HiveAmber.State.SEALED : amber(left), HiveAmber::of);
            case VILLAGE_HIVE -> of(at, this.brood(at, swarms && left <= NEARING + 1), KeptHive::of);
            case PEAK -> of(at, isFar, isFar ? HiveWilds.farPeaks(at.wide(), at.x()) : HiveWilds.peak(at.x() % 5 == 0));
            case TREE -> of(at, isFar, isFar ? HiveWilds.farTrees(at.wide()) : HiveWilds.tree(seed, this.isBeforeFreeGround(at)));
            case BRIDGE -> of(at, at.kind(), HiveBridge.bridge());
            case BARRICADE, HURDLE, CART, RUBBLE -> of(at, this.map.roads().isClosedAt(at),
                    isClosed -> isClosed ? RoadBars.of(at.kind(), at.tall()) : new StandingPieces());
            case POND, RIVER, WAX -> throw new IllegalArgumentException(at.kind() + " lies on the ground");
        };
    }

    /** The open amber with {@code left} rounds to come. */
    private static HiveAmber.State amber(int left) {
        return left == 0 ? HiveAmber.State.SPENT : HiveAmber.State.glowing(Math.max(0f, NEARING + 1f - left) / NEARING);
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
