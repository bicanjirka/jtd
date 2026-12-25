package td;

import td.sound.mix.Sample;
import td.ui.board.Java2DFrameRenderer;
import td.ui.board.PaintClock;
import td.ui.render.RenderFrame;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * The board of a play as a film without sound, painted as the window paints it: ffmpeg is started with the first picture, so
 * a play that shows none leaves no file. Its pictures come at a steady pace counted in frames of the sound, from 0.
 */
final class BoardFilm {

    private static final int PICTURES_PER_SECOND = 30;
    private static final int WIDTH = 800;

    private final Path file;
    private final Java2DFrameRenderer painter = new Java2DFrameRenderer(PaintClock.none());
    private Optional<Reel> reel = Optional.empty();
    private long pictures;

    BoardFilm(Path file) {
        this.file = file;
    }

    /** Shows {@code board} on each picture that is due by {@code frame} of the sound. */
    void showUntil(long frame, Optional<RenderFrame> board) throws IOException {
        if (board.isEmpty() || !this.isDue(frame)) {
            return;
        }
        if (this.reel.isEmpty()) {
            this.reel = Optional.of(Reel.of(this.file, board.get()));
        }
        Reel running = this.reel.get();
        running.paint(this.painter, board.get());
        while (this.isDue(frame)) {
            running.write();
            this.pictures++;
        }
    }

    private boolean isDue(long frame) {
        return this.pictures * Sample.FRAMES_PER_SECOND <= frame * PICTURES_PER_SECOND;
    }

    void close() throws IOException, InterruptedException {
        if (this.reel.isPresent()) {
            this.reel.get().close();
        }
    }

    /** The encoder, and the one picture that is painted over and over. */
    private record Reel(Process encoder, OutputStream pictures, BufferedImage picture, double zoom, byte[] bytes) {

        private static Reel of(Path file, RenderFrame board) throws IOException {
            double zoom = WIDTH / (double) board.maxX();
            // H.264 takes even sides alone.
            int height = (int) Math.round(board.maxY() * zoom / 2) * 2;
            Process encoder = new ProcessBuilder(List.of("ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgr0", "-s", WIDTH + "x" + height,
                    "-r", String.valueOf(PICTURES_PER_SECOND), "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "27", "-threads", "2",
                    // It can be cut at every full second without being encoded again.
                    "-g", String.valueOf(PICTURES_PER_SECOND), "-sc_threshold", "0", "-bf", "0", "-pix_fmt", "yuv420p", "-movflags", "+faststart", file.toString()))
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start();
            return new Reel(encoder, new BufferedOutputStream(encoder.getOutputStream()),
                    new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB), zoom, new byte[WIDTH * height * Integer.BYTES]);
        }

        private void paint(Java2DFrameRenderer painter, RenderFrame board) {
            Graphics2D g2 = this.picture.createGraphics();
            g2.scale(this.zoom, this.zoom);
            painter.paint(g2, board);
            g2.dispose();
            ByteBuffer.wrap(this.bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer()
                    .put(((DataBufferInt) this.picture.getRaster().getDataBuffer()).getData());
        }

        private void write() throws IOException {
            this.pictures.write(this.bytes);
        }

        private void close() throws IOException, InterruptedException {
            this.pictures.close();
            if (this.encoder.waitFor() != 0) {
                throw new IOException("ffmpeg could not write the film");
            }
        }
    }
}
