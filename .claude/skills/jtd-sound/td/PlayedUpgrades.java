package td;

import td.path.Point;
import td.sound.scene.SoundScene;
import td.tower.TowerFactory.Type;
import td.ui.render.RenderFrame;
import td.util.TickSpeed;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A real play of a few rounds against towers that own the nodes named and nothing else but the nodes before them, so that
 * what those nodes do is heard: few enough that the enemies live to cast, to be cursed and to be hunted.
 */
public abstract class PlayedUpgrades implements SceneScripts.Script {

    /** A tower on the cell {@code x, y} that owns {@code nodes}, by their ids. */
    public record Owner(Type type, int x, int y, Set<String> nodes) {
    }

    private final PlayScripts play;

    /**
     * @param round  the first round played, the first of the level being 1
     * @param rounds how many are played
     */
    protected PlayedUpgrades(int round, int rounds, TickSpeed speed, List<Owner> towers) {
        this.play = new PlayScripts(round, rounds, speed, engine -> towers.forEach(owner -> build(engine, owner)));
    }

    private static void build(GameEngine engine, Owner owner) {
        HarnessBoard.buyNamed(HarnessBoard.place(engine, owner.type(), new Point(owner.x(), owner.y())), owner.nodes());
        HarnessBoard.requireBought(owner.nodes(), List.of(engine.getTowers().getLast()));
    }

    @Override
    public final SoundScene sceneAt(long frame) {
        return this.play.sceneAt(frame);
    }

    @Override
    public final Optional<RenderFrame> seen() {
        return this.play.seen();
    }

    @Override
    public final boolean isOver(long frame) {
        return this.play.isOver(frame);
    }
}
