package gregtech.api.items.armor.renderer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BakedArmorModel {

    public final int textureWidth, textureHeight;
    public final Map<String, BakedBone> bonesByName = new LinkedHashMap<>();
    public final List<AnimationClip> animations = new ArrayList<>();

    public BakedArmorModel(int textureWidth, int textureHeight) {
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }
}
