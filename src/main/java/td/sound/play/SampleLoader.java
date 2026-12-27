package td.sound.play;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import td.sound.mix.Sample;
import td.sound.mix.SampleSource;
import td.sound.mix.SoundBank;
import td.util.Threads;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Decodes the sounds that are wanted, name by name in the order they are asked for, those wanted ahead after all others, and
 * keeps them until it is told to forget them. The executor does the work, one task at a time; whoever asks never waits. A
 * long sound that has one take is in the bank as soon as its first seconds are decoded. The rest is written into the same
 * sample, far faster than it is heard, and a bank published after each stretch of it makes that stretch seen by whoever reads
 * the bank before it reads the frames.
 */
public final class SampleLoader implements SampleSource {

    private static final Logger LOG = LoggerFactory.getLogger(SampleLoader.class);
    private static final double BYTES_PER_MEGABYTE = 1_000_000;
    /** What is read is published only whole, and together. */
    private static final Consumer<Sample> NOT_BEFORE_ALL = _ -> {
    };

    private final SoundFiles files;
    private final Executor executor;
    /** Every name asked for so far and not forgotten; it stays with the thread that asks. */
    private final Set<String> asked = new LinkedHashSet<>();
    /** What the executor is to do, in its order; it does what is ahead of its need only while nothing else is left. */
    private final Queue<Runnable> tasks = new ConcurrentLinkedQueue<>();
    private final Queue<Runnable> tasksAhead = new ConcurrentLinkedQueue<>();
    /** Published by the executor's tasks alone. */
    private volatile SoundBank bank = SoundBank.empty();

    /** @param executor runs one task after the other, in the order they come */
    public SampleLoader(SoundFiles files, Executor executor) {
        this.files = files;
        this.executor = executor;
    }

    /** With a thread of its own, begun with the first sound asked for, which gives way to every other. */
    public static SampleLoader onItsOwnThread(SoundFiles files) {
        return new SampleLoader(files, new SoundWorker(Threads.SOUND_LOADER, Thread.MIN_PRIORITY));
    }

    @Override
    public SoundBank bank() {
        return this.bank;
    }

    @Override
    public void want(String name) {
        this.want(name, this.tasks);
    }

    /** Never for a name that is forgotten again: it could be loaded after that. */
    @Override
    public void wantAhead(String name) {
        this.want(name, this.tasksAhead);
    }

    private void want(String name, Queue<Runnable> lane) {
        if (this.asked.add(name)) {
            this.hand(lane, () -> this.load(List.of(name), begun -> this.bank = this.bank.with(Map.of(name, List.of(begun)))));
        }
    }

    /** One turn of the executor for each task, whichever of them it then takes. */
    private void hand(Queue<Runnable> lane, Runnable task) {
        lane.add(task);
        this.executor.execute(this::doNext);
    }

    private void doNext() {
        Runnable next = this.tasks.poll();
        (next == null ? this.tasksAhead.remove() : next).run();
    }

    @Override
    public void forget(Collection<String> names) {
        List<String> known = names.stream().filter(this.asked::remove).toList();
        if (!known.isEmpty()) {
            this.hand(this.tasks, () -> this.drop(known));
        }
    }

    private void drop(List<String> names) {
        SoundBank next = this.bank.without(names);
        this.bank = next;
        LOG.debug("Forgot {}; {} MB in all", names, megabytes(next.bytes()));
    }

    @Override
    public void reload() {
        List<String> names = List.copyOf(this.asked);
        this.hand(this.tasks, () -> this.load(names, NOT_BEFORE_ALL));
    }

    private void load(List<String> names, Consumer<Sample> begun) {
        Map<String, List<Sample>> loaded = new HashMap<>();
        names.forEach(name -> loaded.put(name, this.takesOf(name, begun)));
        SoundBank next = this.bank.with(loaded);
        this.bank = next;
        loaded.forEach((name, takes) -> {
            if (!takes.isEmpty()) {
                LOG.debug("Loaded {}: takes {}, {} MB; {} MB in all", name, takes.size(),
                        megabytes(takes.stream().mapToLong(Sample::bytes).sum()), megabytes(next.bytes()));
            }
        });
    }

    /** The takes to be tried where there are any and all can be read, or else the game's own; none where neither can. */
    private List<Sample> takesOf(String name, Consumer<Sample> begun) {
        List<SoundFiles.Take> tried = this.files.tried(name);
        return Optional.of(tried).filter(takes -> !takes.isEmpty()).flatMap(takes -> read(takes, begun))
                .or(() -> read(this.files.builtIn(name), begun)).orElse(List.of());
    }

    /** All of {@code takes} or nothing, since the number of a take can have a meaning. */
    private static Optional<List<Sample>> read(List<SoundFiles.Take> takes, Consumer<Sample> begun) {
        List<Sample> samples = new ArrayList<>();
        for (SoundFiles.Take take : takes) {
            try {
                samples.add(take.read(takes.size() == 1 ? begun : NOT_BEFORE_ALL));
            } catch (IOException | RuntimeException e) {
                // The decoder answers a broken file with whatever its arithmetic runs into.
                LOG.error("{} cannot be read, so its sound is not heard from it", take.file(), e);
                return Optional.empty();
            }
        }
        return Optional.of(samples);
    }

    private static String megabytes(long bytes) {
        return String.format(Locale.ROOT, "%.1f", bytes / BYTES_PER_MEGABYTE);
    }
}
