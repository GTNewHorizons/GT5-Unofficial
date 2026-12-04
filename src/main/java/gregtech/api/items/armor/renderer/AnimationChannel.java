package gregtech.api.items.armor.renderer;

import java.util.Arrays;

public final class AnimationChannel {

    public enum Interpolation {
        LINEAR,
        CATMULLROM,
        STEP
    }

    private final float[] keyframeTimes;
    private final float[] valuesArriving;
    private final float[] valuesLeaving;
    private final Interpolation[] interpolations;

    public AnimationChannel(float[] keyframeTimes, float[] valuesArriving, float[] valuesLeaving,
        Interpolation[] interpolations) {
        this.keyframeTimes = keyframeTimes;
        this.valuesArriving = valuesArriving;
        this.valuesLeaving = valuesLeaving;
        this.interpolations = interpolations;
    }

    public float lastKeyframeTime() {
        return keyframeTimes.length == 0 ? 0 : keyframeTimes[keyframeTimes.length - 1];
    }

    public void sample(float timeSeconds, float[] result) {
        int keyframeCount = keyframeTimes.length;
        if (keyframeCount == 0) return;

        if (timeSeconds <= keyframeTimes[0]) {
            copyValue(valuesArriving, 0, result);
            return;
        }
        if (timeSeconds >= keyframeTimes[keyframeCount - 1]) {
            copyValue(valuesLeaving, keyframeCount - 1, result);
            return;
        }

        int searchResult = Arrays.binarySearch(keyframeTimes, timeSeconds);
        if (searchResult >= 0) {
            copyValue(valuesArriving, searchResult, result);
            return;
        }

        int afterIndex = -searchResult - 1;
        int beforeIndex = afterIndex - 1;
        float segmentProgress = (timeSeconds - keyframeTimes[beforeIndex])
            / (keyframeTimes[afterIndex] - keyframeTimes[beforeIndex]);

        Interpolation beforeMode = interpolations[beforeIndex];
        Interpolation afterMode = interpolations[afterIndex];

        if (beforeMode == Interpolation.STEP) {
            copyValue(valuesLeaving, beforeIndex, result);
        } else if (beforeMode == Interpolation.CATMULLROM || afterMode == Interpolation.CATMULLROM) {
            int previousIndex = Math.max(beforeIndex - 1, 0);
            int nextIndex = Math.min(afterIndex + 1, keyframeCount - 1);
            for (int axis = 0; axis < 3; axis++) {
                result[axis] = catmullRom(
                    valuesLeaving[previousIndex * 3 + axis],
                    valuesLeaving[beforeIndex * 3 + axis],
                    valuesArriving[afterIndex * 3 + axis],
                    valuesArriving[nextIndex * 3 + axis],
                    segmentProgress);
            }
        } else {
            for (int axis = 0; axis < 3; axis++) {
                float start = valuesLeaving[beforeIndex * 3 + axis];
                float end = valuesArriving[afterIndex * 3 + axis];
                result[axis] = start + (end - start) * segmentProgress;
            }
        }
    }

    private static void copyValue(float[] values, int keyframeIndex, float[] result) {
        result[0] = values[keyframeIndex * 3];
        result[1] = values[keyframeIndex * 3 + 1];
        result[2] = values[keyframeIndex * 3 + 2];
    }

    private static float catmullRom(float previous, float start, float end, float next, float progress) {
        float progressSquared = progress * progress;
        float progressCubed = progressSquared * progress;
        return 0.5F * (2 * start + (end - previous) * progress
            + (2 * previous - 5 * start + 4 * end - next) * progressSquared
            + (-previous + 3 * start - 3 * end + next) * progressCubed);
    }
}
