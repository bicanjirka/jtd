import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Part 5: opens a line and closes it, writing nothing. Run by the JDK it finds the laptop's sound; run by an image without
 * the native sound library (see java_spike.md) it stands on a machine that has none.
 */
final class Silent {
    public static void main(String[] args) {
        System.out.println("mixers: " + AudioSystem.getMixerInfo().length);
        AudioFormat format = new AudioFormat(44100, 16, 2, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, 44100 / 25 * 4);
            System.out.println("sound: " + line.getBufferSize());
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException fault) {
            System.out.println("goes on in silence: " + fault);
        }
    }
}
