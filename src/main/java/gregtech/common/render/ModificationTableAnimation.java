package gregtech.common.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.common.render.ModificationTablePiece.Layer;

@SideOnly(Side.CLIENT)
final class ModificationTableAnimation {

    static final float PLATE_Y = 15.4F;
    static final float PLATE_Z = 1.2F;
    static final float PLATE_THICKNESS = 2F;
    static final float PLATE_TILT = 14F;

    static final float CENTER_X = 8F;
    static final float SHOULDER_Y = 27.6F;
    static final float SHOULDER_Z = 6.1F;
    private static final float UPPER_ARM = 3.9F;
    private static final float FOREARM = 3.75F;
    static final float HAND = 2.7F;

    static final float PROJECTOR_Y = 24.2F;
    static final float PROJECTOR_Z = 14.98F;

    static final float FORMING_Y = 22.75F;
    static final float FORMING_Z = 8.05F;
    static final float FORMING_ANGLE = 50F;

    private static final int CYCLE_TICKS = 590;
    private static final float CLEAR_TICKS = 48F;
    private static final float FORM_TICKS = 20F;
    private static final float FORM_LATE_TICKS = 10F;
    private static final float GRIP_TICKS = 7F;
    private static final float CARRY_TICKS = 32F;
    private static final float RETURN_TICKS = 28F;
    private static final float PARK_TICKS = 28F;
    private static final float PROJECTOR_RISES = 25.4F;
    private static final float PROJECTOR_RISE_TICKS = 23F;
    private static final float PROJECTOR_LOWERS = CLEAR_TICKS + FORM_TICKS
        + GRIP_TICKS * 3F
        + (CARRY_TICKS + RETURN_TICKS + FORM_LATE_TICKS) * 2F;
    private static final float PROJECTOR_LOWER_TICKS = 36F;

    private static final float HAND_GAP = 0.5F;
    private static final float FINGER_GAP = 0.55F;
    private static final float RELEASED = 0.8F;
    private static final float PARKED_HEIGHT = 2.6F;
    private static final float CORE_GLOW_TICKS = 26F;

    private static final Layer[] ORDER = { Layer.SKELETON, Layer.FRAME, Layer.CORES };

    private final ModificationTablePiece[] pieces = { new ModificationTablePiece("helmet", 3.5F),
        new ModificationTablePiece("chestplate", 2.5F), new ModificationTablePiece("leggings", 3.5F),
        new ModificationTablePiece("boots", 4.5F) };

    ModificationTablePiece piece;
    long index;
    Layer onPlate;
    Layer held;
    Layer projected;
    boolean projectedOnPlate;
    float solid;
    float hologram;
    float light;
    float onPlateHeight;
    float coreTop;
    float coreFlash;
    float projectorAngle;

    float handY, handZ, handAngle, fingerReach;
    float wristY, wristZ, armLength;
    float armPitch, upperArmAngle, forearmAngle, elbowX, elbowY;

    void update(long ticks, float partialTicks) {
        reset(Math.floorDiv(ticks, (long) CYCLE_TICKS));
        float time = Math.floorMod(ticks, (long) CYCLE_TICKS) + partialTicks;
        advance(time);
        aimProjector(time);
        bendArm();
    }

    void showFinished(long index) {
        reset(index);
        onPlate = Layer.FINISHED;
        park();
        aimProjector(CYCLE_TICKS);
        bendArm();
    }

    private void reset(long index) {
        select(index);
        onPlate = held = projected = null;
        onPlateHeight = ModificationTablePiece.HEIGHT;
        solid = hologram = light = coreTop = coreFlash = 0F;
    }

    private void select(long index) {
        this.index = index;
        piece = pieces[(int) Math.floorMod(index, (long) pieces.length)];
    }

    private void advance(float time) {
        if (time < CLEAR_TICKS) {
            clear(time);
            return;
        }
        time -= CLEAR_TICKS;
        for (int i = 0; i < ORDER.length; i++) {
            Layer layer = ORDER[i];
            if (i > 0) {
                if (time < RETURN_TICKS) {
                    comeBack(ORDER[i - 1], layer, time);
                    return;
                }
                time -= RETURN_TICKS;
            }
            float formTicks = i == 0 ? FORM_TICKS : FORM_LATE_TICKS;
            if (time < formTicks) {
                form(layer, 1F - (formTicks - time) / FORM_TICKS);
                hold(HAND_GAP, piece.openReach(layer, FINGER_GAP));
                return;
            }
            time -= formTicks;
            if (time < GRIP_TICKS) {
                form(layer, 1F);
                float progress = time / GRIP_TICKS;
                hold(
                    HAND_GAP * (1F - ease(progress / 0.8F)),
                    piece.openReach(layer, FINGER_GAP * (1F - ease(progress))));
                return;
            }
            time -= GRIP_TICKS;
            if (time < CARRY_TICKS) {
                carry(layer, time / CARRY_TICKS);
                return;
            }
            time -= CARRY_TICKS;
            onPlate = layer == Layer.CORES ? Layer.FINISHED : layer;
        }
        finish(time);
    }

    private void finish(float time) {
        float progress = time / PARK_TICKS, lifted = ease((progress - 0.12F) / 0.88F);
        place(Layer.CORES);
        moveTowards(plateWrist(Layer.FINISHED, PARKED_HEIGHT), PLATE_TILT, lifted, lifted);
        release(Layer.CORES, piece.gripReach(Layer.FINISHED), progress);
        if (time >= CORE_GLOW_TICKS) return;
        coreTop = mix(piece.landedHeight(Layer.CORES), ModificationTablePiece.HEIGHT, ease((time - 3F) / 14F));
        coreFlash = ease(time / 9F) * (1F - ease((time - 10F) / (CORE_GLOW_TICKS - 10F)));
    }

    private void release(Layer layer, float reach, float progress) {
        float opened = mix(
            piece.gripReach(layer),
            piece.openReach(layer, FINGER_GAP * RELEASED),
            ease(progress / 0.3F));
        fingerReach = mix(opened, reach, ease((progress - 0.3F) / 0.6F));
    }

    private void clear(float time) {
        float opened = piece.openReach(Layer.FRAME, FINGER_GAP);
        select(index - 1);
        projected = Layer.FINISHED;
        projectedOnPlate = true;
        light = ease(time / 5F) * (1F - ease((time - 21F) / 5F));
        solid = 1F - ease((time - 5F) / 14F);
        hologram = 1F - ease((time - 19F) / 6F);
        float moved = ease(time / CLEAR_TICKS);
        park();
        moveTowards(formingWrist(HAND_GAP), FORMING_ANGLE, moved, moved);
        fingerReach = mix(fingerReach, opened, moved);
    }

    private void form(Layer layer, float progress) {
        if (progress <= 0F) return;
        projected = layer;
        projectedOnPlate = false;
        light = ease(progress / 0.14F) * (1F - ease((progress - 0.9F) / 0.1F));
        hologram = ease((progress - 0.08F) / 0.2F);
        solid = ease((progress - 0.36F) / 0.52F);
    }

    private void comeBack(Layer from, Layer next, float time) {
        float progress = time / RETURN_TICKS;
        form(next, (time - RETURN_TICKS + FORM_TICKS - FORM_LATE_TICKS) / FORM_TICKS);
        place(from);
        moveTowards(
            formingWrist(HAND_GAP),
            FORMING_ANGLE,
            ease((progress - 0.12F) / 0.7F),
            ease((progress - 0.3F) / 0.7F));
        release(from, piece.openReach(next, FINGER_GAP), progress);
    }

    private void carry(Layer layer, float progress) {
        held = layer;
        hold(0F, piece.gripReach(layer));
        float lowered = 0.82F * ease((progress - 0.08F) / 0.74F) + 0.18F * ease((progress - 0.45F) / 0.55F);
        moveTowards(plateWrist(layer, 0F), PLATE_TILT, lowered, ease(progress / 0.64F));
        if (layer == Layer.FRAME) onPlateHeight = Math.max(0F, heightOverPlate(layer));
    }

    private void hold(float gap, float reach) {
        setHand(formingWrist(gap), FORMING_ANGLE);
        fingerReach = reach;
    }

    private void place(Layer layer) {
        setHand(plateWrist(layer, 0F), PLATE_TILT);
    }

    private void park() {
        setHand(plateWrist(Layer.FINISHED, PARKED_HEIGHT), PLATE_TILT);
        fingerReach = piece.gripReach(Layer.FINISHED);
    }

    private static float[] formingWrist(float gap) {
        return wrist(FORMING_Y, FORMING_Z, FORMING_ANGLE, gap);
    }

    private float[] plateWrist(Layer layer, float gap) {
        float row = piece.gripRow(layer);
        float landed = piece.landedHeight(layer) - ModificationTablePiece.HEIGHT;
        return wrist(plateY(row) + cos(PLATE_TILT) * landed, plateZ(row) - sin(PLATE_TILT) * landed, PLATE_TILT, gap);
    }

    private static float[] wrist(float y, float z, float angle, float gap) {
        float down = SHOULDER_Y - y - cos(angle) * HAND, forward = SHOULDER_Z - z + sin(angle) * HAND;
        return new float[] { (float) Math.toDegrees(Math.atan2(forward, down)),
            (float) Math.sqrt(down * down + forward * forward) - gap };
    }

    private void setHand(float[] wrist, float angle) {
        armPitch = wrist[0];
        armLength = wrist[1];
        handAngle = angle;
    }

    private void moveTowards(float[] wrist, float angle, float stretched, float turned) {
        armPitch = mix(armPitch, wrist[0], turned);
        armLength = mix(armLength, wrist[1], stretched);
        handAngle = mix(handAngle, angle, turned);
        findHand();
    }

    private void findHand() {
        wristY = SHOULDER_Y - cos(armPitch) * armLength;
        wristZ = SHOULDER_Z - sin(armPitch) * armLength;
        handY = wristY - cos(handAngle) * HAND;
        handZ = wristZ + sin(handAngle) * HAND;
    }

    private float heightOverPlate(Layer layer) {
        float row = piece.gripRow(layer);
        return (handY - plateY(row)) * cos(PLATE_TILT) - (handZ - plateZ(row)) * sin(PLATE_TILT);
    }

    private void aimProjector(float time) {
        float lowered = time < PROJECTOR_LOWERS ? 1F - ease((time - PROJECTOR_RISES) / PROJECTOR_RISE_TICKS)
            : ease((time - PROJECTOR_LOWERS) / PROJECTOR_LOWER_TICKS);
        float row = piece.gripRow(Layer.FINISHED);
        projectorAngle = mix(
            angleFromProjector(FORMING_Y, FORMING_Z),
            angleFromProjector(plateY(row), plateZ(row)),
            lowered);
    }

    private static float angleFromProjector(float y, float z) {
        return (float) Math.toDegrees(Math.atan2(PROJECTOR_Y - y, PROJECTOR_Z - z));
    }

    private void bendArm() {
        findHand();
        float along = (UPPER_ARM * UPPER_ARM - FOREARM * FOREARM + armLength * armLength) / (2F * armLength);
        float out = (float) Math.sqrt(Math.max(0F, UPPER_ARM * UPPER_ARM - along * along));
        upperArmAngle = (float) -Math.toDegrees(Math.atan2(out, along));
        forearmAngle = (float) Math.toDegrees(Math.atan2(out, armLength - along));
        elbowX = -out;
        elbowY = -along;
    }

    static float plateY(float row) {
        return PLATE_Y + (PLATE_THICKNESS + ModificationTablePiece.HEIGHT) * cos(PLATE_TILT)
            + rowZ(row) * sin(PLATE_TILT);
    }

    static float plateZ(float row) {
        return PLATE_Z + rowZ(row) * cos(PLATE_TILT)
            - (PLATE_THICKNESS + ModificationTablePiece.HEIGHT) * sin(PLATE_TILT);
    }

    private static float rowZ(float row) {
        return 11F - (row + 0.5F) * ModificationTablePiece.CELL;
    }

    static float sin(float degrees) {
        return (float) Math.sin(Math.toRadians(degrees));
    }

    static float cos(float degrees) {
        return (float) Math.cos(Math.toRadians(degrees));
    }

    static float ease(float t) {
        float clamped = Math.max(0F, Math.min(1F, t));
        return clamped * clamped * clamped * (clamped * (6F * clamped - 15F) + 10F);
    }

    static float mix(float from, float to, float amount) {
        return from + (to - from) * amount;
    }
}
