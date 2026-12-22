import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

/** 16-bit PCM, channels interleaved. */
record Wav(int rate, int channels, short[] samples) {
    int frames() {
        return samples.length / channels;
    }

    static Wav read(Path path) throws IOException {
        ByteBuffer bytes = ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
        int rate = 0;
        int channels = 0;
        bytes.position(12);
        while (bytes.remaining() >= 8) {
            int id = bytes.getInt();
            int size = bytes.getInt();
            int start = bytes.position();
            if (id == 0x20746d66) {
                channels = bytes.getShort(start + 2);
                rate = bytes.getInt(start + 4);
                if (bytes.getShort(start + 14) != 16) {
                    throw new IOException(path + " is not 16-bit");
                }
            } else if (id == 0x61746164) {
                short[] samples = new short[Math.min(size, bytes.remaining()) / 2];
                bytes.asShortBuffer().get(samples);
                return new Wav(rate, channels, samples);
            }
            bytes.position(start + size + (size & 1));
        }
        throw new IOException(path + " has no data");
    }

    void write(Path path) throws IOException {
        int size = samples.length * 2;
        ByteBuffer bytes = ByteBuffer.allocate(44 + size).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putInt(0x46464952).putInt(36 + size).putInt(0x45564157).putInt(0x20746d66).putInt(16)
                .putShort((short) 1).putShort((short) channels).putInt(rate).putInt(rate * channels * 2)
                .putShort((short) (channels * 2)).putShort((short) 16).putInt(0x61746164).putInt(size);
        bytes.asShortBuffer().put(samples);
        Files.write(path, bytes.array());
    }
}
