import td.ui.tower.TowerArtGame;
import td.ui.render.LoadedShell;
import td.ui.render.SpellLook;
import td.ui.render.TowerCue;
import td.ui.render.TowerLook;
import td.ui.render.TowerPose;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The art sheets' pen (docs/art). Every tower is drawn by the game itself, through
 * td.ui.tower.TowerArtGame: a sheet names a tower, a tier and a State, and the game's own tables build and paint it.
 * Nothing here is game code; TowerArtSheets renders the sheets.
 */
final class TowerArt {

    /** How far up the screen a height of one cell lifts a point: the board is seen from the south. */
    static final double LIFT = -0.42;

    static final int SNIPER = rgb(TowerLook.SNIPER);
    static final int BURST = rgb(TowerLook.BURST);
    static final int STORM = rgb(TowerLook.STORMCALLER);
    static final int HEXER = rgb(TowerLook.HEXER);
    static final int MORTAR = rgb(TowerLook.MORTAR);
    static final int SCORCHER = rgb(TowerLook.SCORCHER);
    static final int AERIE = rgb(TowerLook.AERIE);
    static final int OBELISK = rgb(TowerLook.OBELISK);
    static final int BEACON = rgb(TowerLook.BEACON);
    static final int RUBY = rgb(TowerLook.RUBY);
    static final int SHADE = rgb(TowerLook.SHADE);

    /** Tier colours for the Upgrades panel and the unlock ring: every tier from 0 up, a row per look. */
    static final TowerLook[] TIER_LOOKS = {TowerLook.SNIPER, TowerLook.BURST, TowerLook.STORMCALLER, TowerLook.HEXER,
        TowerLook.MORTAR, TowerLook.SCORCHER, TowerLook.AERIE, TowerLook.OBELISK, TowerLook.BEACON};
    static final int[][] TIERS = tiers();

    private TowerArt() {
    }

    private static int rgb(TowerLook look) {
        return TowerArtGame.color(look).getRGB() & 0xffffff;
    }

    private static int[][] tiers() {
        int[][] tiers = new int[TIER_LOOKS.length][TowerArtGame.TIERS];
        for (int i = 0; i < TIER_LOOKS.length; i++) {
            for (int t = 0; t < TowerArtGame.TIERS; t++) {
                tiers[i][t] = TowerArtGame.tierColor(TIER_LOOKS[i], t).getRGB() & 0xffffff;
            }
        }
        return tiers;
    }

    // ---- colour ----------------------------------------------------------------------------------------------

    static Color col(int rgb) {
        return new Color(rgb);
    }

    // ---- towers: the game's own -----------------------------------------------------------------------------

    /** A sheet's name for a look, with the Obelisk's rune picked by {@code State.look}. */
    static TowerLook look(String id, State s) {
        return switch (id) {
            case "sniper" -> TowerLook.SNIPER;
            case "burst" -> TowerLook.BURST;
            case "stormcaller" -> TowerLook.STORMCALLER;
            case "hexer" -> TowerLook.HEXER;
            case "mortar" -> TowerLook.MORTAR;
            case "scorcher" -> TowerLook.SCORCHER;
            case "soulfire" -> TowerLook.SOULFIRE;
            case "aerie" -> TowerLook.AERIE;
            case "ruby" -> TowerLook.RUBY;
            case "shade" -> TowerLook.SHADE;
            case "white" -> TowerLook.MOONSTONE;
            case "bloodstone" -> TowerLook.BLOODSTONE;
            case "ages" -> TowerLook.RUNE_OF_AGES;
            case "stillness" -> TowerLook.RUNE_OF_STILLNESS;
            case "shadow" -> TowerLook.RUNE_OF_SHADOW;
            case "beacon" -> TowerLook.BEACON;
            case "obelisk" -> switch (s.look) {
                case "ages" -> TowerLook.RUNE_OF_AGES;
                case "stillness" -> TowerLook.RUNE_OF_STILLNESS;
                case "shadow" -> TowerLook.RUNE_OF_SHADOW;
                default -> TowerLook.OBELISK;
            };
            default -> throw new IllegalArgumentException(id);
        };
    }

    /** A tower the game builds: which look, tier and pose, and where its head aims. */
    record Build(TowerLook look, int tier, TowerPose pose, double aim, double top, double footprint) {

        /** How many parts the game builds it from. */
        int count() {
            return TowerArtGame.partCount(this.look, this.tier, this.pose);
        }
    }

    static Build build(String tower, int tier, State s) {
        TowerLook look = look(tower, s);
        return new Build(look, tier, s.pose(), s.aim, TowerArtGame.top(look, tier),
                TowerArtGame.footprint(tier));
    }

    /** Paints a tower centred on {@code cx, cy}, a cell {@code px} pixels wide. */
    static void paint(Graphics2D g, Build b, double cx, double cy, double px) {
        AffineTransform save = g.getTransform();
        g.translate(cx, cy);
        g.scale(px, px);
        paintCell(g, b, px);
        g.setTransform(save);
    }

    /** Paints a tower at 0,0 of a pen already in cell units. */
    static void paintCell(Graphics2D g, Build b, double px) {
        TowerArtGame.paint(g, b.look(), b.tier(), b.pose(), b.aim());
    }

    /** What the moving part shows. */
    static final class State {
        double aim = -35;
        /** 1 on the tick it fired, easing to 0. */
        double fire;
        /** 0 just fired, 1 ready. */
        double reload = 1;
        /** Whether the reload follows a throw, the part easing forward again, and is no refill. */
        boolean thrown;
        /** The spell its part is lit for, full and waiting. */
        Optional<SpellLook> ready = Optional.empty();
        int stacks;
        /** The step of a running motion: Frenzy's shake, the Mortar's moment. */
        int beat;
        String look = "";
        String shell = "normal";
        final Set<String> cues = new HashSet<>();
        final List<Integer> panes = new ArrayList<>();

        static State idle() {
            return new State();
        }

        State aim(double deg) {
            this.aim = deg;
            return this;
        }

        State fire(double f) {
            this.fire = f;
            this.reload = 0;
            return this;
        }

        State reload(double r) {
            this.reload = r;
            return this;
        }

        /** {@code r} of the way through the reload after a throw. */
        State thrown(double r) {
            this.thrown = true;
            return this.reload(r);
        }

        State ready(SpellLook spell) {
            this.ready = Optional.of(spell);
            return this;
        }

        State cue(String... names) {
            this.cues.addAll(List.of(names));
            return this;
        }

        State look(String name) {
            this.look = name;
            return this;
        }

        State shell(String kind) {
            this.shell = kind;
            return this;
        }

        State beat(int step) {
            this.beat = step;
            return this;
        }

        State stacks(int n) {
            this.stacks = n;
            return this;
        }

        State panes(Integer... colours) {
            this.panes.addAll(List.of(colours));
            return this;
        }

        boolean has(String cue) {
            return this.cues.contains(cue);
        }

        /** This state as the game's pose. A cue the game has no part for (the nest's count) is the sheet's own. */
        TowerPose pose() {
            TowerPose pose = TowerPose.idle();
            if (this.fire > 0.5) {
                pose = pose.fired();
            } else if (this.reload < 1) {
                pose = this.thrown ? pose.reloading((float) this.reload) : pose.refilling((float) this.reload);
            }
            pose = pose.withStacks(this.stacks).withBeat(this.beat).withLoad(java.util.List.of(LoadedShell.valueOf(this.shell.toUpperCase())));
            if (this.ready.isPresent()) {
                pose = pose.withReady(this.ready.get());
            }
            for (String cue : this.cues) {
                switch (cue) {
                    case "heavy" -> pose = pose.with(TowerCue.HEAVY_BARREL);
                    case "magazine" -> pose = pose.with(TowerCue.MAGAZINE);
                    case "ribbon" -> pose = pose.with(TowerCue.RIBBON);
                    case "frenzy" -> pose = pose.with(TowerCue.FRENZY);
                    case "singles out" -> pose = pose.with(TowerCue.SINGLES_OUT);
                    case "grudge" -> pose = pose.with(TowerCue.GRUDGE_BANDS);
                    case "volley" -> pose = pose.with(TowerCue.BOUND_BARRELS);
                    case "stream" -> pose = pose.with(TowerCue.STREAMING);
                    case "dragon" -> pose = pose.with(TowerCue.DRAGONS_BREATH);
                    case "release" -> pose = pose.with(TowerCue.RELEASE_READY);
                    case "daylight" -> pose = pose.with(TowerCue.DAYLIGHT);
                    default -> { }
                }
            }
            if (!this.panes.isEmpty()) {
                List<td.ui.render.LanternPane> lit = new ArrayList<>();
                for (int rgb : this.panes) {
                    for (TowerLook look : TowerLook.values()) {
                        if ((TowerArtGame.color(look).getRGB() & 0xffffff) == rgb) {
                            lit.add(new td.ui.render.LanternPane.Kind(look));
                            break;
                        }
                    }
                }
                pose = pose.withPanes(lit);
            }
            return pose;
        }
    }

    /** How long a missile's tail is at its full speed, in cells. */
    static final double MISSILE_TAIL = 0.75;

    // ---- shared marks ----------------------------------------------------------------------------------------

    /** The one "an upgrade is ready" mark, as the game draws it, for the cell's top-left corner. */
    static void upgradeArrow(Graphics2D g) {
        td.ui.tower.TowerArtGame.paintUpgradeArrow(g);
    }

}
