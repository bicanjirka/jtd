package td.ui.tower;

import td.ui.being.BeingStamps;
import td.ui.being.BeingStamps.Motif;
import td.ui.paint.EffectLooks;
import td.ui.paint.SceneLight;
import td.ui.render.EffectLook;
import td.ui.render.ShellTrail;

import java.awt.Graphics2D;
import java.util.List;

/**
 * A shell's tail in flight, a Mortar's or a spell's: a few painted pieces strung back along the tail's points, each
 * further down its tone's ramp and fainter than the one before it. Every piece is a kept stamp placed whole, a function
 * of the tail's points; nothing is stored.
 */
final class ShellTrailArt {

    /** The most pieces a tail is drawn with. */
    static final int MOST_PIECES = 5;
    /** Stamps are sized in board pixels: a cell of one pixel. */
    private static final int PIXELS = 1;
    /** How many beads a spell or a curse trails, and how far back along its tail they reach. */
    private static final int BEADS = 3;
    private static final float BEADS_REACH = 0.45f;
    /** How many tongues of flame a burning shell trails before its smoke. */
    private static final int TONGUES = 2;
    /** How far a tarry glob drops below its point by the tail's end, in head radii. */
    private static final float TAR_DROP = 2.2f;

    private ShellTrailArt() {
    }

    /**
     * A shell's tail, head radius {@code radius}: a few puffs in its payload's colour, growing as they age; a burning
     * shell's first are tongues of flame, a tarry one sheds falling globs, a freezing one a shard of ice; a spell and a
     * curse trail a few beads of their light.
     */
    static void trail(Graphics2D g2, ShellTrail trail, double radius) {
        List<ShellTrail.Point> points = trail.points();
        if (points.size() < 2) {
            return;
        }
        Tail tail = new Tail(g2, points, (float) (radius * trail.width()));
        switch (trail.look()) {
            case NAPALM -> tail.napalm();
            case TAR -> tail.tar();
            case CRYO -> tail.cryo();
            case FLARE -> tail.beads(EffectLook.FLARE, MOST_PIECES, 1f, 0.26f, 1f);
            case NUKE -> tail.puffs(EffectLook.NUKE_TRAIL, MOST_PIECES, 0.75f);
            case STORM -> tail.beads(EffectLook.ARC, BEADS, BEADS_REACH, 0.3f, 0.85f);
            case ARCANE -> tail.beads(EffectLook.CAST, BEADS, BEADS_REACH, 0.3f, 0.85f);
            case DOOM -> tail.beads(EffectLook.CURSE_DOOM, BEADS, BEADS_REACH, 0.3f, 0.85f);
            case BLIGHT -> tail.beads(EffectLook.CURSE_BLIGHT, BEADS, BEADS_REACH, 0.3f, 0.85f);
            case BACKLASH -> tail.beads(EffectLook.CURSE_BACKLASH, BEADS, BEADS_REACH, 0.3f, 0.85f);
        }
    }

    /** One tail being painted: its points from the head back and its radius at the head, {@code r}. */
    private record Tail(Graphics2D g2, List<ShellTrail.Point> points, float r) {

        /** The point of piece {@code k} of {@code count}, strung over {@code reach} of the tail. */
        ShellTrail.Point at(int k, int count, float reach) {
            return this.points.get(Math.round(k * (this.points.size() - 1) * reach / count));
        }

        /** How old piece {@code k} of {@code count} is, 0 new to 1 spent. */
        static float age(int k, int count) {
            return (float) k / (count + 1);
        }

        static int step(float age) {
            return Math.round(age * (EffectLooks.TONE_STEPS - 1));
        }

        void place(Motif motif, EffectLook tone, int step, float x, float y, float size, float alpha, int pose) {
            BeingStamps.paint(this.g2, motif, tone, step, x, y, size, PIXELS, SceneLight.none(), alpha, pose);
        }

        /** Puffs growing and fading as they age, the oldest painted first. */
        void puffs(EffectLook tone, int count, float alpha) {
            for (int k = count; k >= 1; k--) {
                float age = age(k, count);
                ShellTrail.Point point = this.at(k, count, 1f);
                this.place(Motif.PUFF, tone, step(age), point.x(), point.y(), this.r * (0.5f + 0.6f * age),
                        alpha * (1f - age), k % BeingStamps.POSES);
            }
        }

        /** Beads shrinking and fading as they age. */
        void beads(EffectLook tone, int count, float reach, float size, float alpha) {
            for (int k = count; k >= 1; k--) {
                float age = age(k, count);
                ShellTrail.Point point = this.at(k, count, reach);
                this.place(Motif.BEAD, tone, step(age), point.x(), point.y(), this.r * size * (1f - 0.5f * age),
                        alpha * (1f - age), BeingStamps.POSES / 2);
            }
        }

        /** Two tongues of flame leaning back off the shell, then smoke. */
        void napalm() {
            ShellTrail.Point head = this.points.getFirst();
            ShellTrail.Point end = this.points.getLast();
            int backward = BeingStamps.leaning(Math.signum(end.x() - head.x()) / 2);
            for (int k = MOST_PIECES; k >= 1; k--) {
                float age = age(k, MOST_PIECES);
                ShellTrail.Point point = this.at(k, MOST_PIECES, 1f);
                if (k <= TONGUES) {
                    this.place(Motif.TONGUE, EffectLook.NAPALM, k * 2 - 2, point.x(), point.y() + this.r * 0.4f,
                            this.r * (2.4f - 0.6f * k), 0.95f * (1f - age), backward);
                } else {
                    this.place(Motif.PUFF, EffectLook.SMOKE, step(age), point.x(), point.y(),
                            this.r * (0.45f + 0.6f * age), 0.6f * (1f - age), k % BeingStamps.POSES);
                }
            }
        }

        /** Glossy globs dropping away as they age. */
        void tar() {
            int count = MOST_PIECES - 1;
            for (int k = count; k >= 1; k--) {
                float age = age(k, count);
                ShellTrail.Point point = this.at(k, count, 1f);
                this.place(Motif.CHIP, EffectLook.TAR, step(age), point.x(), point.y() + this.r * TAR_DROP * age,
                        this.r * (0.42f - 0.18f * age), 1f - age, BeingStamps.POSES / 2);
            }
        }

        /** Frost puffs, and a speck of ice falling off them. */
        void cryo() {
            this.puffs(EffectLook.FROST, MOST_PIECES - 1, 0.75f);
            ShellTrail.Point point = this.at(2, MOST_PIECES - 1, 1f);
            this.place(Motif.SHARD, EffectLook.FROST, 0, point.x() + this.r * 0.4f, point.y() + this.r * 1.4f,
                    this.r * 0.9f, 1f - age(2, MOST_PIECES - 1), 2);
        }
    }
}
