import td.level.BuiltInLevelCatalog;
import td.ui.paint.KeptPictures;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A film of one look painted straight by its painter over its progress, for what the game cannot bring to a chosen
 * moment: {@code java -cp "$CP" LookFilm <films> <KIND> [in=td.ui.tower] [frames=24] [seeds=1] [size=4] [zoom=3]
 * [floor=0]}, with the paint on stdin. The paint is a Java body run once a frame with {@code g} (board pixels, already
 * zoomed), {@code cx} and {@code cy} (the picture's centre), {@code p} (progress, 0 at the first frame and 1 at the last),
 * {@code frame}, {@code seed} and {@code cell} (pixels a cell) in scope; leading {@code import} lines are its imports.
 * <p>
 * The body is compiled into the package {@code in=} names, so it reaches that package's painters and records, which are
 * mostly package-private, and it runs inside {@link KeptPictures} as the board's painter does. Run with the classpath
 * of another worktree, the same body films that build. Writes {@code <films>/<KIND>/000.png...}, or one folder
 * {@code <KIND>-s<seed>} a seed when {@code seeds} is above one, for {@code films.py}.
 */
public final class LookFilm {

    private static final String CLASS = "LookFilmBody";
    private static final float CELL = 32f;

    private LookFilm() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.out.println("Usage: LookFilm <films> <KIND> [in=<package>] [frames=24] [seeds=1] [size=4] [zoom=3] [floor=0] < paint body");
            return;
        }
        String in = option(args, "in", "td.ui.tower");
        int frames = Integer.parseInt(option(args, "frames", "24"));
        int seeds = Integer.parseInt(option(args, "seeds", "1"));
        double size = Double.parseDouble(option(args, "size", "4"));
        double zoom = Double.parseDouble(option(args, "zoom", "3"));
        int floorLevel = Integer.parseInt(option(args, "floor", "0"));

        List<String> lines = new String(System.in.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
        List<String> imports = lines.stream().filter(line -> line.strip().startsWith("import ")).toList();
        String body = lines.stream().filter(line -> !line.strip().startsWith("import ")).collect(Collectors.joining("\n"));
        Method paint = compile(in, imports, body);

        Color floor = new Color(new BuiltInLevelCatalog().levels().get(floorLevel).ground().floorRgb());
        int pixels = (int) Math.round(size * CELL * zoom);
        float centre = (float) (size * CELL / 2);
        KeptPictures pictures = new KeptPictures();
        for (int seed = 1; seed <= seeds; seed++) {
            File folder = new File(args[0], seeds > 1 ? args[1] + "-s" + seed : args[1]);
            for (int frame = 0; frame < frames; frame++) {
                BufferedImage image = new BufferedImage(pixels, pixels, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = image.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(floor);
                g.fillRect(0, 0, pixels, pixels);
                g.scale(zoom, zoom);
                float progress = frames > 1 ? frame / (float) (frames - 1) : 0f;
                Object[] values = {g, centre, centre, progress, frame, seed, CELL};
                pictures.paint(() -> run(paint, values));
                g.dispose();
                Film.png(new File(folder, String.format(Locale.ROOT, "%03d.png", frame)), image);
            }
        }
        System.out.println("OK " + seeds * frames + " frames of " + args[1] + " in " + args[0]);
    }

    /** The body as a static method of a class defined in package {@code in}, beside the painters it calls. */
    private static Method compile(String in, List<String> imports, String body) throws Exception {
        Path work = Files.createTempDirectory("lookfilm");
        try {
            Path source = work.resolve(CLASS + ".java");
            Files.writeString(source, "package " + in + ";\n" + String.join("\n", imports) + "\n"
                    + "final class " + CLASS + " {\n"
                    + "    static void paint(java.awt.Graphics2D g, float cx, float cy, float p, int frame, int seed, float cell) {\n"
                    + body + "\n    }\n}\n");
            JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
            ByteArrayOutputStream errors = new ByteArrayOutputStream();
            int status = javac.run(null, null, errors, "-nowarn", "--release", "25", "-proc:none",
                    "-cp", System.getProperty("java.class.path"), "-d", work.toString(), source.toString());
            if (status != 0) {
                throw new IllegalArgumentException("the paint does not compile:\n" + errors.toString(StandardCharsets.UTF_8));
            }
            byte[] bytes = Files.readAllBytes(work.resolve(in.replace('.', File.separatorChar)).resolve(CLASS + ".class"));
            Class<?> defined = MethodHandles.privateLookupIn(anchor(in), MethodHandles.lookup()).defineClass(bytes);
            Method paint = defined.getDeclaredMethod("paint", Graphics2D.class, float.class, float.class, float.class,
                    int.class, int.class, float.class);
            paint.setAccessible(true);
            return paint;
        } finally {
            try (Stream<Path> files = Files.walk(work)) {
                files.sorted((a, b) -> b.getNameCount() - a.getNameCount()).forEach(path -> path.toFile().delete());
            }
        }
    }

    /** A class of package {@code in}, found on the classpath, that the body's class is defined beside. */
    private static Class<?> anchor(String in) throws ClassNotFoundException {
        String folder = in.replace('.', '/');
        for (String entry : System.getProperty("java.class.path").split(File.pathSeparator)) {
            File[] classes = new File(entry, folder).listFiles((dir, name) -> name.endsWith(".class") && !name.contains("$"));
            if (classes != null && classes.length > 0) {
                Arrays.sort(classes);
                return Class.forName(in + "." + classes[0].getName().replace(".class", ""));
            }
        }
        throw new ClassNotFoundException("no class of package " + in + " in a classpath folder");
    }

    private static void run(Method paint, Object[] values) {
        try {
            paint.invoke(null, values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("the paint threw", e.getCause() != null ? e.getCause() : e);
        }
    }

    private static String option(String[] args, String name, String fallback) {
        return Arrays.stream(args).filter(arg -> arg.startsWith(name + "=")).map(arg -> arg.substring(name.length() + 1))
                .findFirst().orElse(fallback);
    }
}
