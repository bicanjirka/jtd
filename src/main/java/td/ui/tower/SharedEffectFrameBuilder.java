package td.ui.tower;

import td.effect.IceKind;
import td.enemy.EnemyMob;
import td.tower.ShatterMark;
import td.tower.Tower;
import td.ui.enemy.EnemyFrameBuilder;
import td.ui.paint.MomentLength;
import td.ui.paint.Wind;
import td.ui.render.BoardDraw;
import td.ui.render.EffectLook;
import td.ui.render.EnemyBodyDraw;
import td.ui.render.LoadedMissile;
import td.ui.render.PlacedDraw;
import td.ui.render.ShatterDraw;
import td.ui.render.TowerEffectDraw;
import td.ui.render.Underpasses;
import td.util.ThreadConfined;
import td.util.TickRate;

import java.util.ArrayList;
import java.util.List;

/**
 * What every tower's effect builder shares in one frame: the draws added so far, each with its place in the board's
 * paint order, the foot of the tower being visited, the board's scale and the two clocks.
 */
@ThreadConfined(value = ThreadConfined.Owner.ENCLOSING)
final class SharedEffectFrameBuilder {

    private static final int SHATTER_TICKS = MomentLength.BEAT.ticks();
    private static final int SEED_MIX = 31;

    /** What is drawn, in the order it was added, each with its place in the board's paint order. */
    private final List<PlacedDraw> draws = new ArrayList<>();
    private final int scale;
    private final int gameTime;
    private final double interpolationAlpha;
    private final double animationSeconds;
    /** Where the enemies are under what stands on the level's place. */
    private final Underpasses underpasses;
    /** The foot of the tower being visited, where what it does at itself stands. */
    private float towerFoot;

    SharedEffectFrameBuilder(int scale, int gameTime, double interpolationAlpha, double animationSeconds, Underpasses underpasses) {
        this.scale = scale;
        this.gameTime = gameTime;
        this.interpolationAlpha = interpolationAlpha;
        this.animationSeconds = animationSeconds;
        this.underpasses = underpasses;
    }

    int scale() {
        return this.scale;
    }

    int gameTime() {
        return this.gameTime;
    }

    double interpolationAlpha() {
        return this.interpolationAlpha;
    }

    double animationSeconds() {
        return this.animationSeconds;
    }

    /** What is added through {@link #add} from now on stands at {@code foot}, the screen row of a tower's ground. */
    void footAt(float foot) {
        this.towerFoot = foot;
    }

    /** Something the tower being visited does at itself, standing at its foot. */
    void add(TowerEffectDraw draw) {
        this.addAt(draw, this.towerFoot);
    }

    /** Something that stands, flies or lands at its own place: {@code foot} is the screen row of its ground. */
    void addAt(BoardDraw draw, float foot) {
        this.draws.add(PlacedDraw.of(draw, foot));
    }

    /** Something on {@code enemy}, whose {@code body} it is: painted with that body, and hidden with it. */
    void addOn(EnemyMob enemy, EnemyBodyDraw body, BoardDraw draw) {
        this.addOn(enemy, body, draw, 0f);
    }

    /** The same, so many rows {@code nearer} the eye than what else is on it. */
    void addOn(EnemyMob enemy, EnemyBodyDraw body, BoardDraw draw, float nearer) {
        this.draws.add(EnemyFrameBuilder.rowOf(enemy, body, this.underpasses).place(draw, nearer));
    }

    /** What was added, in the order it was. */
    List<PlacedDraw> draws() {
        return this.draws;
    }

    /** The tick clock in seconds, between the last two ticks. */
    float tickSeconds() {
        return (float) ((this.gameTime() + this.interpolationAlpha()) / TickRate.TICKS_PER_SECOND);
    }

    /** The one gust's lean over {@code tower} this frame, which its smoke, steam, embers, dust and birds drift with. */
    float windOver(Tower tower) {
        return Wind.at(tower.getX() / (float) this.scale, tower.getY() / (float) this.scale, this.animationSeconds);
    }

    /** The shards of {@code mark}'s ice while they fly, from the frozen enemy out to its reach, standing where it stood. */
    void shatter(ShatterMark mark) {
        float progress = (this.gameTime - mark.startedAtTick() + (float) this.interpolationAlpha) / SHATTER_TICKS;
        if (progress < 0f || progress >= 1f) {
            return;
        }
        float x = (float) mark.at().x();
        float y = (float) mark.at().y();
        // Where it burst is in the seed: enemies burst by one stream's end on one tick each scatter their own way.
        int seed = mark.startedAtTick() * SEED_MIX + Math.round(x) * SEED_MIX * SEED_MIX + Math.round(y);
        this.addAt(new ShatterDraw(x, y, mark.radius(), iceLookOf(mark.ice()), progress, seed, this.scale), y);
    }

    /** The tone of {@code ice}'s shards and wake: the tone of the missile whose freeze is of that ice. */
    static EffectLook iceLookOf(IceKind ice) {
        return switch (ice) {
            case FROST -> LoadedMissile.FROST.look();
            case RUBY -> LoadedMissile.RUBY.look();
            case SHADE -> LoadedMissile.SHADE.look();
        };
    }

    /** {@code ticks} since a moment and the frame's share of the next tick, as a share of a moment {@code window} long. */
    float progressOf(int ticks, int window) {
        return (ticks + (float) this.interpolationAlpha()) / window;
    }
    /** Between {@code previous} and {@code now} by the frame's share of the next tick. */
    float lerp(double previous, double now) {
        return (float) (previous + (now - previous) * this.interpolationAlpha());
    }
}
