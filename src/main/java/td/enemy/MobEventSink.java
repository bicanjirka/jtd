package td.enemy;

/** Where an observed mob's events go. */
@FunctionalInterface
public interface MobEventSink {

    static MobEventSink none() {
        return _ -> {
        };
    }

    void report(MobEvent event);
}
