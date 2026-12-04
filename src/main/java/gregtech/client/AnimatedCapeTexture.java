package gregtech.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.data.AnimationMetadataSection;
import net.minecraft.util.ResourceLocation;

import gregtech.common.config.Client;

public class AnimatedCapeTexture extends AbstractTexture {

    private final ResourceLocation source;
    private char[][] frames;
    private int[] palette;
    private int[] buffer;
    private int[] sequence;
    private int[] times;
    private int frameWidth;
    private int frameHeight;
    private int step;
    private int ticks;
    private boolean still;
    private boolean active;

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
        this.frames = null;
        this.palette = null;
        this.buffer = null;
        this.sequence = null;
        this.times = null;
        this.deleteGlTexture();
    }

    @Override
    public void loadTexture(IResourceManager resourceManager) throws IOException {
        this.deleteGlTexture();
        if (!this.active) {
            this.release();
            return;
        }
        IResource resource = resourceManager.getResource(this.source);
        BufferedImage image;
        try (InputStream stream = resource.getInputStream()) {
            image = ImageIO.read(stream);
        }
        if (image == null) {
            throw new IOException("Could not read cape texture " + this.source);
        }
        int textureWidth;
        int textureHeight;
        this.frameWidth = image.getWidth();
        if (this.frameWidth % 64 == 0) {
            this.frameHeight = this.frameWidth / 2;
            textureWidth = this.frameWidth;
            textureHeight = this.frameHeight;
        } else {
            int scale = Math.max(1, this.frameWidth / 22);
            this.frameHeight = 17 * scale;
            textureWidth = 64 * scale;
            textureHeight = 32 * scale;
        }
        this.frameHeight = Math.max(1, Math.min(image.getHeight(), this.frameHeight));
        int count = Math.max(1, image.getHeight() / this.frameHeight);
        int size = this.frameWidth * this.frameHeight;
        Map<Integer, Integer> colors = new HashMap<>();
        this.frames = new char[count][];
        int[] row = new int[size];
        for (int i = 0; i < count; i++) {
            image.getRGB(0, i * this.frameHeight, this.frameWidth, this.frameHeight, row, 0, this.frameWidth);
            char[] frame = new char[size];
            for (int p = 0; p < size; p++) {
                Integer index = colors.get(row[p]);
                if (index == null) {
                    index = colors.size();
                    colors.put(row[p], index);
                }
                frame[p] = (char) index.intValue();
            }
            this.frames[i] = frame;
        }
        this.palette = new int[colors.size()];
        for (Map.Entry<Integer, Integer> entry : colors.entrySet()) {
            this.palette[entry.getValue()] = entry.getKey();
        }
        this.buffer = row;
        AnimationMetadataSection animation = (AnimationMetadataSection) resource.getMetadata("animation");
        int defaultTime = animation != null ? Math.max(1, animation.getFrameTime()) : 1;
        if (animation != null && animation.getFrameCount() > 0) {
            int length = animation.getFrameCount();
            this.sequence = new int[length];
            this.times = new int[length];
            for (int i = 0; i < length; i++) {
                this.sequence[i] = Math.max(0, Math.min(count - 1, animation.getFrameIndex(i)));
                this.times[i] = animation.frameHasTime(i) ? Math.max(1, animation.getFrameTimeSingle(i)) : defaultTime;
            }
        } else {
            this.sequence = new int[count];
            this.times = new int[count];
            for (int i = 0; i < count; i++) {
                this.sequence[i] = i;
                this.times[i] = defaultTime;
            }
        }
        this.step = 0;
        this.ticks = 0;
        this.still = !animationsEnabled();
        TextureUtil.allocateTexture(this.getGlTextureId(), textureWidth, textureHeight);
        TextureUtil
            .uploadTexture(this.getGlTextureId(), new int[textureWidth * textureHeight], textureWidth, textureHeight);
        this.upload(this.still ? 0 : this.sequence[0]);
    }

    private static boolean animationsEnabled() {
        return Client.render.renderAnimatedCapes;
    }

    private void upload(int frame) {
        char[] indices = this.frames[frame];
        for (int p = 0; p < indices.length; p++) {
            this.buffer[p] = this.palette[indices[p]];
        }
        TextureUtil.uploadTexture(this.getGlTextureId(), this.buffer, this.frameWidth, this.frameHeight);
    }

    public void tick() {
        if (this.sequence == null || this.sequence.length < 2) {
            return;
        }
        if (!animationsEnabled()) {
            if (!this.still) {
                this.still = true;
                this.step = 0;
                this.ticks = 0;
                this.upload(0);
            }
            return;
        }
        if (this.still) {
            this.still = false;
            this.step = 0;
            this.ticks = 0;
            this.upload(this.sequence[0]);
            return;
        }
        if (++this.ticks < this.times[this.step]) {
            return;
        }
        this.ticks = 0;
        int previous = this.sequence[this.step];
        this.step = (this.step + 1) % this.sequence.length;
        if (this.sequence[this.step] != previous) {
            this.upload(this.sequence[this.step]);
        }
    }
}
