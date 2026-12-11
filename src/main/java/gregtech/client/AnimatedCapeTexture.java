package gregtech.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.util.ResourceLocation;

import gregtech.common.config.Client;

public class AnimatedCapeTexture extends AbstractTexture {

    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "GT5U Cape Decoder");
        thread.setDaemon(true);
        return thread;
    });

    private final ResourceLocation source;
    private volatile Decoded pending;
    private volatile int generation;
    private Decoded data;
    private byte[] indices;
    private int[] buffer;
    private Inflater inflater;
    private int step;
    private int ticks;
    private boolean still;
    private boolean active;
    private boolean allocated;
    private boolean placeholder;
    private int wantedFrame;
    private int shownFrame = -1;

    public AnimatedCapeTexture(ResourceLocation source) {
        this.source = source;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setActive(boolean active) {
        this.active = active;
        if (!active) {
            this.release();
        }
    }

    private void release() {
        this.generation++;
        this.pending = null;
        this.data = null;
        this.indices = null;
        this.buffer = null;
        if (this.inflater != null) {
            this.inflater.end();
            this.inflater = null;
        }
        this.allocated = false;
        this.placeholder = false;
        this.shownFrame = -1;
        this.deleteGlTexture();
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException {
        this.release();
        if (!this.active) {
            return;
        }
        IResource resource = resourceManager.getResource(this.source);
        AnimationMetadataSection animation = (AnimationMetadataSection) resource.getMetadata("animation");
        byte[] bytes;
        try (InputStream stream = resource.getInputStream()) {
            bytes = readAll(stream);
        }
        int expected = this.generation;
        DECODER.execute(() -> {
            try {
                Decoded decoded = decode(bytes, animation);
                if (this.generation == expected) {
                    decoded.generation = expected;
                    this.pending = decoded;
                }
            } catch (IOException ignored) {}
        });
    }

    private static byte[] readAll(InputStream stream) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = stream.read(chunk)) != -1) {
            out.write(chunk, 0, read);
        }
        return out.toByteArray();
    }

    private static Decoded decode(byte[] bytes, AnimationMetadataSection animation) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        if (image == null) {
            throw new IOException("Could not read cape texture");
        }
        Decoded decoded = new Decoded();
        decoded.frameWidth = image.getWidth();
        if (decoded.frameWidth % 64 == 0) {
            decoded.frameHeight = decoded.frameWidth / 2;
            decoded.textureWidth = decoded.frameWidth;
            decoded.textureHeight = decoded.frameHeight;
        } else {
            int scale = Math.max(1, decoded.frameWidth / 22);
            decoded.frameHeight = 17 * scale;
            decoded.textureWidth = 64 * scale;
            decoded.textureHeight = 32 * scale;
        }
        decoded.frameHeight = Math.max(1, Math.min(image.getHeight(), decoded.frameHeight));
        int count = Math.max(1, image.getHeight() / decoded.frameHeight);
        int size = decoded.frameWidth * decoded.frameHeight;
        int[] row = new int[size];
        Map<Integer, Integer> colors = new HashMap<>();
        for (int i = 0; i < count; i++) {
            image.getRGB(
                0,
                i * decoded.frameHeight,
                decoded.frameWidth,
                decoded.frameHeight,
                row,
                0,
                decoded.frameWidth);
            for (int p = 0; p < size; p++) {
                if (!colors.containsKey(row[p])) {
                    colors.put(row[p], colors.size());
                }
            }
        }
        decoded.palette = new int[colors.size()];
        for (Map.Entry<Integer, Integer> entry : colors.entrySet()) {
            decoded.palette[entry.getValue()] = entry.getKey();
        }
        decoded.wideIndices = decoded.palette.length > 256;
        byte[] indices = new byte[decoded.wideIndices ? size * 2 : size];
        decoded.frames = new byte[count][];
        Deflater deflater = new Deflater();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        try {
            for (int i = 0; i < count; i++) {
                image.getRGB(
                    0,
                    i * decoded.frameHeight,
                    decoded.frameWidth,
                    decoded.frameHeight,
                    row,
                    0,
                    decoded.frameWidth);
                for (int p = 0; p < size; p++) {
                    int index = colors.get(row[p]);
                    if (decoded.wideIndices) {
                        indices[p * 2] = (byte) (index >> 8);
                        indices[p * 2 + 1] = (byte) index;
                    } else {
                        indices[p] = (byte) index;
                    }
                }
                deflater.reset();
                deflater.setInput(indices);
                deflater.finish();
                out.reset();
                while (!deflater.finished()) {
                    out.write(chunk, 0, deflater.deflate(chunk));
                }
                decoded.frames[i] = out.toByteArray();
            }
        } finally {
            deflater.end();
        }
        int defaultTime = animation != null ? Math.max(1, animation.getFrameTime()) : 1;
        if (animation != null && animation.getFrameCount() > 0) {
            int length = animation.getFrameCount();
            decoded.sequence = new int[length];
            decoded.times = new int[length];
            for (int i = 0; i < length; i++) {
                decoded.sequence[i] = Math.max(0, Math.min(count - 1, animation.getFrameIndex(i)));
                decoded.times[i] = animation.frameHasTime(i) ? Math.max(1, animation.getFrameTimeSingle(i))
                    : defaultTime;
            }
        } else {
            decoded.sequence = new int[count];
            decoded.times = new int[count];
            for (int i = 0; i < count; i++) {
                decoded.sequence[i] = i;
                decoded.times[i] = defaultTime;
            }
        }
        return decoded;
    }

    private void applyPending() {
        Decoded decoded = this.pending;
        if (decoded == null) {
            return;
        }
        this.pending = null;
        if (decoded.generation != this.generation || !this.active) {
            return;
        }
        this.data = decoded;
        this.indices = new byte[decoded.wideIndices ? decoded.frameWidth * decoded.frameHeight * 2
            : decoded.frameWidth * decoded.frameHeight];
        this.buffer = new int[decoded.frameWidth * decoded.frameHeight];
        this.inflater = new Inflater();
        this.step = 0;
        this.ticks = 0;
        this.still = !animationsEnabled();
        this.wantedFrame = this.still ? 0 : decoded.sequence[0];
        this.shownFrame = -1;
        this.allocated = false;
    }

    private static boolean animationsEnabled() {
        return Client.render.renderAnimatedCapes;
    }

    @Override
    public int getGlTextureId() {
        this.applyPending();
        int id = super.getGlTextureId();
        Decoded decoded = this.data;
        if (decoded == null) {
            if (!this.placeholder) {
                this.placeholder = true;
                TextureUtil.allocateTexture(id, 1, 1);
                TextureUtil.uploadTexture(id, new int[1], 1, 1);
            }
            return id;
        }
        if (!this.allocated) {
            this.allocated = true;
            TextureUtil.allocateTexture(id, decoded.textureWidth, decoded.textureHeight);
            TextureUtil.uploadTexture(
                id,
                new int[decoded.textureWidth * decoded.textureHeight],
                decoded.textureWidth,
                decoded.textureHeight);
            this.shownFrame = -1;
        }
        if (this.wantedFrame != this.shownFrame) {
            this.shownFrame = this.wantedFrame;
            this.upload(id, decoded, this.wantedFrame);
        }
        return id;
    }

    private void upload(int id, Decoded decoded, int frame) {
        try {
            this.inflater.reset();
            this.inflater.setInput(decoded.frames[frame]);
            int read = 0;
            while (read < this.indices.length && !this.inflater.finished()) {
                read += this.inflater.inflate(this.indices, read, this.indices.length - read);
            }
        } catch (DataFormatException e) {
            return;
        }
        int[] palette = decoded.palette;
        if (decoded.wideIndices) {
            for (int p = 0; p < this.buffer.length; p++) {
                this.buffer[p] = palette[((this.indices[p * 2] & 0xFF) << 8) | (this.indices[p * 2 + 1] & 0xFF)];
            }
        } else {
            for (int p = 0; p < this.buffer.length; p++) {
                this.buffer[p] = palette[this.indices[p] & 0xFF];
            }
        }
        TextureUtil.uploadTexture(id, this.buffer, decoded.frameWidth, decoded.frameHeight);
    }

    public void tick() {
        this.applyPending();
        Decoded decoded = this.data;
        if (decoded == null || decoded.sequence.length < 2) {
            return;
        }
        if (!animationsEnabled()) {
            if (!this.still) {
                this.still = true;
                this.step = 0;
                this.ticks = 0;
                this.wantedFrame = 0;
            }
            return;
        }
        if (this.still) {
            this.still = false;
            this.step = 0;
            this.ticks = 0;
            this.wantedFrame = decoded.sequence[0];
            return;
        }
        if (++this.ticks < decoded.times[this.step]) {
            return;
        }
        this.ticks = 0;
        this.step = (this.step + 1) % decoded.sequence.length;
        this.wantedFrame = decoded.sequence[this.step];
    }

    private static final class Decoded {

        private int generation;
        private byte[][] frames;
        private int[] palette;
        private boolean wideIndices;
        private int[] sequence;
        private int[] times;
        private int frameWidth;
        private int frameHeight;
        private int textureWidth;
        private int textureHeight;
    }
}
