package gregtech.api.items.armor.renderer;

public final class BoneTransform {

    public float rotationX, rotationY, rotationZ;
    public float positionX, positionY, positionZ;
    public float scaleX = 1, scaleY = 1, scaleZ = 1;

    public void reset() {
        rotationX = rotationY = rotationZ = 0;
        positionX = positionY = positionZ = 0;
        scaleX = scaleY = scaleZ = 1;
    }
}
