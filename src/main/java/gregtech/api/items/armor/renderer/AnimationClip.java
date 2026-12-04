package gregtech.api.items.armor.renderer;

import java.util.Map;

public final class AnimationClip {

    public enum LoopMode {
        /** Plays once, afterwards the bones return to their rest pose. */
        ONCE,
        /** Plays once and stays on the last frame. */
        HOLD,
        /** Repeats forever. */
        LOOP
    }

    public static final class BoneChannels {

        public final AnimationChannel rotation;
        public final AnimationChannel position;
        public final AnimationChannel scale;

        public BoneChannels(AnimationChannel rotation, AnimationChannel position, AnimationChannel scale) {
            this.rotation = rotation;
            this.position = position;
            this.scale = scale;
        }
    }

    public final String name;
    public final float lengthSeconds;
    public final LoopMode loopMode;
    public final Map<String, BoneChannels> channelsByBoneName;

    private final float[] sampledValue = new float[3];

    public AnimationClip(String name, float lengthSeconds, LoopMode loopMode,
        Map<String, BoneChannels> channelsByBoneName) {
        this.name = name;
        this.lengthSeconds = lengthSeconds;
        this.loopMode = loopMode;
        this.channelsByBoneName = channelsByBoneName;
    }

    public void applyTo(float elapsedSeconds, Map<String, BoneTransform> poseByBoneName) {
        float clipTime;
        switch (loopMode) {
            case LOOP -> clipTime = lengthSeconds > 0 ? elapsedSeconds % lengthSeconds : 0;
            case HOLD -> clipTime = Math.min(elapsedSeconds, lengthSeconds);
            default -> {
                if (elapsedSeconds > lengthSeconds) return;
                clipTime = elapsedSeconds;
            }
        }

        for (Map.Entry<String, BoneChannels> entry : channelsByBoneName.entrySet()) {
            BoneTransform transform = poseByBoneName.get(entry.getKey());
            if (transform == null) continue;

            BoneChannels channels = entry.getValue();
            if (channels.rotation != null) {
                channels.rotation.sample(clipTime, sampledValue);
                transform.rotationX += sampledValue[0];
                transform.rotationY += sampledValue[1];
                transform.rotationZ += sampledValue[2];
            }
            if (channels.position != null) {
                channels.position.sample(clipTime, sampledValue);
                transform.positionX += sampledValue[0];
                transform.positionY += sampledValue[1];
                transform.positionZ += sampledValue[2];
            }
            if (channels.scale != null) {
                channels.scale.sample(clipTime, sampledValue);
                transform.scaleX *= sampledValue[0];
                transform.scaleY *= sampledValue[1];
                transform.scaleZ *= sampledValue[2];
            }
        }
    }
}
