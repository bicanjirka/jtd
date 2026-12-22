import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

/**
 * Part 6: ui.build of recipes/E2/ui.py by hand, its first variant, mono. java BuildSound <folder> <how many>: one file a
 * seed. Everything from "The recipe" down to "The kernel" is what the sound itself needs; the rest any sound would share.
 */
final class BuildSound {
    private static final int RATE = 44100;
    private static final double SILENCE = 0.001;
    private static final double[] STONE = {1, 1.43, 1.91, 2.37, 3.13, 4.21, 5.67};

    public static void main(String[] args) throws IOException {
        Path folder = Files.createDirectories(Path.of(args[0]));
        int count = Integer.parseInt(args[1]);
        long[] took = new long[count];
        for (int seed = 0; seed < count; seed++) {
            long start = System.nanoTime();
            Random chance = new Random(seed);
            double[] x = render(chance, openSpace(chance));
            took[seed] = System.nanoTime() - start;
            short[] samples = new short[x.length];
            for (int i = 0; i < x.length; i++) {
                samples[i] = (short) Math.rint(x[i] * 32767);
            }
            new Wav(RATE, 1, samples).write(folder.resolve("build." + seed + ".wav"));
        }
        System.out.printf("first render, its space made too, %.1f ms; ", took[0] / 1e6);
        double[] space = openSpace(new Random(0));
        for (int i = 0; i < 300; i++) {
            long start = System.nanoTime();
            render(new Random(i), space);
            took[i % count] = System.nanoTime() - start;
        }
        Arrays.sort(took);
        System.out.printf("warm median %.2f ms for %.3f s of sound, the space kept%n", took[count / 2] / 1e6, 0.3);
    }

    // ---- The recipe

    static double[] render(Random chance, double[] space) {
        double[] dry = new double[frames(0.3)];
        double[] tap = biquad(biquad(pink(frames(0.022), chance), highPass(700)), lowPass(3000));
        lay(dry, 0, layer(tap, 0.002, 0, 0.02, 0, -11));
        lay(dry, 0, layer(strike(frames(0.197), 205, 0.35, 0.19, chance), 0.002, 0.005, 0.19, 0, 0));
        lay(dry, 0, layer(sine(frames(0.214), 98), 0.004, 0.01, 0.2, 6, -4));
        lay(dry, frames(0.035), layer(grains(frames(0.201), 90, 1200, 3200, 0.008, 0.025, chance), 0.001, 0, 0.2, 0, -17));
        double[] wet = convolved(dry, space, dry.length);
        for (int i = 0; i < dry.length; i++) {
            dry[i] += wet[i] * amplitude(-18);
        }
        double[] whole = closed(driven(biquad(dry, highPass(25)), 2), 0.036);
        scale(whole, amplitude(-20 - loudest200(whole)));
        scale(whole, Math.min(1, amplitude(-1.02) / truePeak(whole)));
        return whole;
    }

    // ---- The kernel: sources

    static double[] pink(int n, Random chance) {
        return Arrays.copyOf(coloured(Math.max(n, 4096), chance, hz -> 1), n);
    }

    /** Pink noise with `more` on top, by its spectrum. The size grows to a power of two, which only this FFT wants. */
    static double[] coloured(int n, Random chance, DoubleUnaryOperator more) {
        int size = powerOfTwo(n);
        double[] re = new double[size];
        double[] im = new double[size];
        for (int i = 0; i < size; i++) {
            re[i] = chance.nextGaussian();
        }
        fft(re, im, false);
        for (int i = 0; i < size; i++) {
            double hz = Math.min(i, size - i) * (double) RATE / size;
            double gain = hz < 25 ? 0 : amplitude(-3.01 * Math.log(hz / 1000) / Math.log(2)) * more.applyAsDouble(hz);
            re[i] *= gain;
            im[i] *= gain;
        }
        fft(re, im, true);
        return re;
    }

    static double[] strike(int n, double hz, double hard, double fall, Random chance) {
        double[] out = new double[n];
        for (int k = 0; k < STONE.length; k++) {
            double ratio = STONE[k];
            double bent = ratio * (1 + 0.012 * between(chance, -1, 1) * (k > 0 ? 1 : 0));
            double weight = Math.pow(ratio, -3 * (1 - hard)) * amplitude(between(chance, -4, 4));
            for (int i = 0; i < n; i++) {
                double now = (double) i / RATE;
                out[i] += weight * Math.sin(2 * Math.PI * hz * bent * now) * Math.pow(SILENCE, now / fall * (ratio - 1));
            }
        }
        return out;
    }

    static double[] sine(int n, double hz) {
        double[] out = new double[n];
        Arrays.setAll(out, i -> Math.sin(2 * Math.PI * hz * i / RATE));
        return out;
    }

    /** A steady `rate`: the waits between grains are drawn, which comes to the kernel's Poisson count. */
    static double[] grains(int n, double rate, double low, double high, double shortest, double longest, Random chance) {
        double[] out = new double[n];
        for (double at = -Math.log(1 - chance.nextDouble()) / rate; at * RATE < n; at -= Math.log(1 - chance.nextDouble()) / rate) {
            double size = between(chance, shortest, longest);
            double[] burst = new double[Math.max(8, frames(size))];
            Arrays.setAll(burst, i -> chance.nextGaussian());
            burst = biquad(burst, band(low * Math.pow(high / low, chance.nextDouble()), 0.7));
            double power = 0;
            for (double v : burst) {
                power += v * v;
            }
            double gain = amplitude(-between(chance, 0, 24)) / (Math.sqrt(power / burst.length) + 1e-9);
            for (int i = 0; i < burst.length; i++) {
                double now = (double) i / RATE;
                burst[i] *= gain * swell(now / Math.min(0.0012, size / 4)) * silenced(now / size);
            }
            lay(out, (int) (at * RATE), burst);
        }
        return out;
    }

    // ---- The kernel: shaping

    static double[] layer(double[] x, double attack, double hold, double fall, double drive, double gain) {
        for (int i = 0; i < x.length; i++) {
            double now = (double) i / RATE;
            x[i] *= silenced(Math.max(0, now - attack - hold) / fall) * swell(now / attack);
        }
        double[] out = driven(x, drive);
        scale(out, amplitude(gain) / (loudest10(out) + 1e-12));
        return out;
    }

    static double silenced(double falls) {
        return Math.max(0, Math.pow(SILENCE, falls) - SILENCE) / (1 - SILENCE);
    }

    static double swell(double way) {
        double s = Math.sin(Math.PI / 2 * Math.min(1, way));
        return s * s;
    }

    static double[] driven(double[] x, double db) {
        if (db == 0) {
            return x;
        }
        double most = 1e-12;
        for (double v : x) {
            most = Math.max(most, Math.abs(v));
        }
        double[] fine = finer(x);
        double push = amplitude(db);
        for (int i = 0; i < fine.length; i++) {
            fine[i] = Math.tanh(push * fine[i] / most) / Math.tanh(push);
        }
        double[] out = new double[x.length];
        for (int i = 0; i < out.length; i++) {
            for (int k = 0; k < SINC.length; k++) {
                int from = 4 * i + 40 - k;
                out[i] += from >= 0 && from < fine.length ? SINC[k] * fine[from] : 0;
            }
        }
        return out;
    }

    /** Four times the rate. */
    static double[] finer(double[] x) {
        double[] out = new double[x.length * 4];
        for (int i = 0; i < out.length; i++) {
            for (int k = i % 4; k < SINC.length; k += 4) {
                int from = (i + 40 - k) / 4;
                out[i] += i + 40 - k >= 0 && from < x.length ? 4 * SINC[k] * x[from] : 0;
            }
        }
        return out;
    }

    /** scipy's own low-pass of resample_poly for a factor of 4: a sinc under a Kaiser window of 5. */
    private static final double[] SINC = sinc();

    private static double[] sinc() {
        double[] h = new double[81];
        double sum = 0;
        for (int i = 0; i < h.length; i++) {
            double t = (i - 40) / 4.0;
            h[i] = (t == 0 ? 1 : Math.sin(Math.PI * t) / (Math.PI * t)) * bessel(5 * Math.sqrt(1 - Math.pow((i - 40) / 40.0, 2)));
            sum += h[i];
        }
        for (int i = 0; i < h.length; i++) {
            h[i] /= sum;
        }
        return h;
    }

    private static double bessel(double x) {
        double sum = 1;
        double term = 1;
        for (int k = 1; k < 30; k++) {
            term *= x * x / 4 / k / k;
            sum += term;
        }
        return sum;
    }

    // ---- The kernel: filters, each {b0, b1, b2, a1, a2}

    static double[] lowPass(double hz) {
        double k = Math.tan(Math.PI * hz / RATE);
        double norm = 1 + Math.sqrt(2) * k + k * k;
        return new double[] {k * k / norm, 2 * k * k / norm, k * k / norm, 2 * (k * k - 1) / norm, (1 - Math.sqrt(2) * k + k * k) / norm};
    }

    static double[] highPass(double hz) {
        double k = Math.tan(Math.PI * hz / RATE);
        double norm = 1 + Math.sqrt(2) * k + k * k;
        return new double[] {1 / norm, -2 / norm, 1 / norm, 2 * (k * k - 1) / norm, (1 - Math.sqrt(2) * k + k * k) / norm};
    }

    static double[] band(double hz, double q) {
        double w = 2 * Math.PI * hz / RATE;
        double gain = 1 / (1 + Math.tan(w / q / 2));
        return new double[] {1 - gain, 0, gain - 1, -2 * gain * Math.cos(w), 2 * gain - 1};
    }

    static double[] biquad(double[] x, double[] c) {
        double[] out = new double[x.length];
        double s1 = 0;
        double s2 = 0;
        for (int i = 0; i < x.length; i++) {
            double y = c[0] * x[i] + s1;
            s1 = c[1] * x[i] - c[3] * y + s2;
            s2 = c[2] * x[i] - c[4] * y;
            out[i] = y;
        }
        return out;
    }

    // ---- The kernel: the space

    static double[] openSpace(Random chance) {
        int n = frames(0.22);
        double[] middle = coloured(n, chance, hz -> 1);
        double[] side = coloured(n, chance, hz -> 0.8 * hz * hz / (hz * hz + 90000));
        double[][] out = new double[2][n];
        for (int i = 0; i < n; i++) {
            double now = (double) i / RATE;
            double level = Math.pow(SILENCE, now / 0.2) * Math.min(1, now / 0.012);
            out[0][i] = (middle[i] + side[i]) * level;
            out[1][i] = (middle[i] - side[i]) * level;
        }
        even(out, 0.7);
        double[][] returns = {{0.017, 0.55}, {0.031, 0.38}, {0.053, 0.24}};
        for (double[] one : returns) {
            out[0][frames(one[0])] += one[1];
            out[1][frames(one[0] * 1.06)] += one[1];
        }
        for (int c = 0; c < 2; c++) {
            out[c] = biquad(biquad(out[c], lowPass(1900)), highPass(260));
            for (int i = 0; i < 441; i++) {
                out[c][n - 441 + i] *= 1 - i / 440.0;
            }
        }
        even(out, 1);
        return out[0];
    }

    private static void even(double[][] x, double target) {
        double sum = 0;
        for (double[] side : x) {
            for (double v : side) {
                sum += v * v;
            }
        }
        for (double[] side : x) {
            scale(side, target / Math.sqrt(sum / x.length));
        }
    }

    static double[] convolved(double[] x, double[] response, int n) {
        int size = powerOfTwo(x.length + response.length);
        double[] ar = Arrays.copyOf(x, size);
        double[] ai = new double[size];
        double[] br = Arrays.copyOf(response, size);
        double[] bi = new double[size];
        fft(ar, ai, false);
        fft(br, bi, false);
        for (int i = 0; i < size; i++) {
            double re = ar[i] * br[i] - ai[i] * bi[i];
            ai[i] = ar[i] * bi[i] + ai[i] * br[i];
            ar[i] = re;
        }
        fft(ar, ai, true);
        return Arrays.copyOf(ar, n);
    }

    // ---- The kernel: levels

    static double loudest10(double[] x) {
        return Math.sqrt(most(x, frames(0.01)));
    }

    /** The loudest 200 ms after the hearing filter of ITU-R BS.1770, silence round a shorter sound. */
    static double loudest200(double[] x) {
        double k = Math.tan(Math.PI * 1681.974450955533 / RATE);
        double q = 0.7071752369554196;
        double high = Math.pow(10, 3.999843853973347 / 20);
        double middle = Math.pow(high, 0.4996667741545416);
        double norm = 1 + k / q + k * k;
        double[] shelf = {(high + middle * k / q + k * k) / norm, 2 * (k * k - high) / norm, (high - middle * k / q + k * k) / norm,
            2 * (k * k - 1) / norm, (1 - k / q + k * k) / norm};
        k = Math.tan(Math.PI * 38.13547087602444 / RATE);
        q = 0.5003270373238773;
        norm = 1 + k / q + k * k;
        double[] cut = {1, -2, 1, 2 * (k * k - 1) / norm, (1 - k / q + k * k) / norm};
        return -0.691 + 10 * Math.log10(most(biquad(biquad(Arrays.copyOf(x, x.length + frames(0.4)), shelf), cut), frames(0.2)));
    }

    private static double most(double[] x, int window) {
        double sum = 0;
        double most = 0;
        for (int i = 0; i < x.length; i++) {
            sum += x[i] * x[i] - (i >= window ? x[i - window] * x[i - window] : 0);
            most = Math.max(most, sum);
        }
        return most / window;
    }

    static double truePeak(double[] x) {
        double most = 0;
        for (double v : finer(Arrays.copyOf(x, x.length + 32))) {
            most = Math.max(most, Math.abs(v));
        }
        for (double v : x) {
            most = Math.max(most, Math.abs(v));
        }
        return most;
    }

    // ---- The kernel: small parts

    static double[] closed(double[] x, double fade) {
        double most = 0;
        for (double v : x) {
            most = Math.max(most, Math.abs(v));
        }
        int end = x.length;
        while (Math.abs(x[end - 1]) <= SILENCE * most) {
            end--;
        }
        double[] out = Arrays.copyOf(x, end);
        int size = Math.min(end / 2, frames(fade));
        for (int i = 1; i <= size; i++) {
            out[end - size + i - 1] *= Math.pow(Math.cos(Math.PI / 2 * i / size), 2);
        }
        return out;
    }

    static void lay(double[] out, int at, double[] part) {
        for (int i = 0; i < part.length && at + i < out.length; i++) {
            out[at + i] += part[i];
        }
    }

    static void scale(double[] x, double gain) {
        for (int i = 0; i < x.length; i++) {
            x[i] *= gain;
        }
    }

    static int frames(double seconds) {
        return (int) Math.round(seconds * RATE);
    }

    static double amplitude(double db) {
        return Math.pow(10, db / 20);
    }

    static double between(Random chance, double low, double high) {
        return low + (high - low) * chance.nextDouble();
    }

    static int powerOfTwo(int n) {
        return Integer.highestOneBit(Math.max(1, n - 1)) * 2;
    }

    static void fft(double[] re, double[] im, boolean back) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                double t = re[i];
                re[i] = re[j];
                re[j] = t;
                t = im[i];
                im[i] = im[j];
                im[j] = t;
            }
        }
        double[] cos = new double[n / 2];
        double[] sin = new double[n / 2];
        for (int i = 0; i < n / 2; i++) {
            cos[i] = Math.cos(2 * Math.PI * i / n);
            sin[i] = (back ? 1 : -1) * Math.sin(2 * Math.PI * i / n);
        }
        for (int half = 1; half < n; half *= 2) {
            for (int start = 0; start < n; start += 2 * half) {
                for (int k = 0; k < half; k++) {
                    double c = cos[k * (n / 2 / half)];
                    double s = sin[k * (n / 2 / half)];
                    int a = start + k;
                    int b = a + half;
                    double r = re[b] * c - im[b] * s;
                    double m = re[b] * s + im[b] * c;
                    re[b] = re[a] - r;
                    im[b] = im[a] - m;
                    re[a] += r;
                    im[a] += m;
                }
            }
        }
        for (int i = 0; back && i < n; i++) {
            re[i] /= n;
            im[i] /= n;
        }
    }
}
