package td.ui.enemy;

import td.ui.being.BodyExtent;
import td.ui.render.BodyRow;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.EnemyHiddenDraw;
import td.ui.render.PlacedDraw;
import td.ui.render.TowerSpriteDraw;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the enemies that nearer bodies and towers hide. Each is taken for the ellipse it fills on screen: close enough to
 * tell a body nearly gone from one its neighbour overlaps in an ordinary file, which keeps its look.
 */
final class EnemyHiddenFrameBuilder {

    /** The share of a body that must be covered for its outline to begin to show, and to show whole. */
    private static final float SHOWS_FROM = 0.58f;
    private static final float SHOWS_WHOLE = 0.78f;
    /** How strongly it shows behind ordinary enemies alone: a file of them hides its own all the time. */
    private static final float BEHIND_NEIGHBOURS = 0.5f;
    /** How softly a cover ends, in shares of its size, so an outline comes and goes with the walk and never blinks. */
    private static final float SOFT = 0.25f;
    /** A tower on screen, in cells: half its width, half its height and how far up its middle is. */
    private static final float TOWER_HALF_WIDTH = 0.32f;
    private static final float TOWER_HALF_HEIGHT = 0.46f;
    private static final float TOWER_LIFT = 0.16f;
    /** A long tail or feeler covers nothing and needs no cover. */
    private static final float MOST_REACH = 1.2f;
    /** Where on a body its cover is asked for, in shares of its half width and half height. */
    private static final float[][] SAMPLES = {{0, 0}, {-0.45f, 0}, {0.45f, 0}, {0, -0.45f}, {0, 0.45f}, {-0.85f, 0}, {0.85f, 0},
        {0, -0.85f}, {0, 0.85f}, {-0.6f, -0.6f}, {0.6f, -0.6f}, {-0.6f, 0.6f}, {0.6f, 0.6f}};

    private EnemyHiddenFrameBuilder() {
    }

    /**
     * What a body or a tower fills on screen, painted at {@code row}; {@code great} for a boss or a
     * tower, and {@code solid} from 0 to 1 for how much of what is behind it it takes from sight.
     */
    record Cover(float x, float y, float halfWidth, float halfHeight, float row, boolean great, float solid) {

        static Cover of(Living enemy) {
            EnemyBodyDraw body = enemy.body();
            float solid = 1f - body.cloakProgress();
            if (EnemyBodyLooks.bosses().contains(body.look())) {
                BossCovers.Ellipse fills = BossCovers.of(body.look(), body.headingRadians());
                return new Cover(body.x() + fills.x() * body.scale(), body.y() + fills.y() * body.scale(),
                        fills.halfWidth() * body.scale(), fills.halfHeight() * body.scale(), enemy.row().foot(), true, solid);
            }
            BodyExtent extent = EnemyExtents.of(body.look(), body.rank());
            float above = Math.min(extent.above(), MOST_REACH);
            float beneath = Math.min(extent.beneath(), MOST_REACH);
            return new Cover(body.x(), body.y() - body.scale() * (above - beneath) / 2f, body.scale(),
                    body.scale() * (above + beneath) / 2f, enemy.row().foot(), false, solid);
        }

        static Cover of(TowerSpriteDraw tower, int scale) {
            return new Cover(tower.centerX(), tower.centerY() - TOWER_LIFT * scale, TOWER_HALF_WIDTH * scale,
                    TOWER_HALF_HEIGHT * scale, tower.centerY(), true, 1f);
        }

        /** How far it covers the point ({@code px}, {@code py}): 0 outside it, 1 well inside. */
        float at(float px, float py) {
            float dx = (px - this.x) / this.halfWidth;
            float dy = (py - this.y) / this.halfHeight;
            return Math.clamp((1f - (float) Math.sqrt(dx * dx + dy * dy)) / SOFT, 0f, 1f) * this.solid;
        }

        boolean isNear(Cover other) {
            return Math.abs(other.x - this.x) < other.halfWidth + this.halfWidth
                    && Math.abs(other.y - this.y) < other.halfHeight + this.halfHeight;
        }
    }

    /** A living enemy's body and the row it is painted at, which a body in flight does not stand on. */
    record Living(EnemyBodyDraw body, BodyRow row) {
    }

    /** What {@code enemies}, in their order, and then {@code towers} fill on screen. */
    static List<Cover> covers(List<Living> enemies, List<TowerSpriteDraw> towers, int scale) {
        List<Cover> covers = new ArrayList<>(enemies.size() + towers.size());
        for (Living enemy : enemies) {
            covers.add(Cover.of(enemy));
        }
        for (TowerSpriteDraw tower : towers) {
            covers.add(Cover.of(tower, scale));
        }
        return covers;
    }

    /** Adds to {@code into} the outline of each of {@code enemies} that others of {@code covers}, which begin with theirs, hide. */
    static void add(List<Living> enemies, List<Cover> covers, List<PlacedDraw> into) {
        List<Cover> before = new ArrayList<>();
        for (int i = 0; i < enemies.size(); i++) {
            gatherBefore(covers, i, before);
            EnemyHiddenDraw outline = before.isEmpty() ? null : outline(enemies.get(i).body(), covers.get(i), before);
            if (outline != null) {
                into.add(enemies.get(i).row().place(outline));
            }
        }
    }

    /** Puts into {@code before} those of {@code covers} that are painted after the {@code index}th and reach it. */
    private static void gatherBefore(List<Cover> covers, int index, List<Cover> before) {
        Cover body = covers.get(index);
        before.clear();
        for (int i = 0; i < covers.size(); i++) {
            Cover cover = covers.get(i);
            if ((cover.row() > body.row() || cover.row() == body.row() && i > index) && cover.isNear(body)) {
                before.add(cover);
            }
        }
    }

    /** The outline of {@code body}, or {@code null} where those {@code before} it leave enough of it to be seen. */
    private static EnemyHiddenDraw outline(EnemyBodyDraw body, Cover place, List<Cover> before) {
        float hidden = 0f;
        float behindGreat = 0f;
        for (float[] sample : SAMPLES) {
            float x = place.x() + sample[0] * place.halfWidth();
            float y = place.y() + sample[1] * place.halfHeight();
            float most = 0f;
            float mostGreat = 0f;
            for (int i = 0; i < before.size() && mostGreat < 1f; i++) {
                Cover cover = before.get(i);
                float here = cover.at(x, y);
                most = Math.max(most, here);
                mostGreat = cover.great() ? Math.max(mostGreat, here) : mostGreat;
            }
            hidden += most;
            behindGreat += mostGreat;
        }
        float shown = Math.clamp((hidden / SAMPLES.length - SHOWS_FROM) / (SHOWS_WHOLE - SHOWS_FROM), 0f, 1f);
        // One that goes unseen by its own doing is never given away.
        float seen = shown * (1f - body.cloakProgress());
        if (seen <= 0f) {
            return null;
        }
        float through = behindGreat / hidden;
        EnemyBodyDraw standing = new EnemyBodyDraw(body.look(), body.x(), body.y(), body.headingRadians(), body.scale(), 0f,
                body.rank(), 0f, 0f, body.body(), body.affix());
        return new EnemyHiddenDraw(standing, seen * (BEHIND_NEIGHBOURS + (1f - BEHIND_NEIGHBOURS) * through), through);
    }
}
