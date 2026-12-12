package gregtech.common.items.armor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;

@SideOnly(Side.CLIENT)
public final class MechArmorAugmentModels {

    private static final Map<Augments, AugmentModel> BY_AUGMENT = new EnumMap<>(Augments.class);
    private static final List<AugmentModel> MODELS = new ArrayList<>();
    private static int cursorU;
    private static int cursorV;
    private static int rowHeight;

    private MechArmorAugmentModels() {}

    public static void register(AugmentModel model, Augments... augments) {
        if (model.hasTexture()) place(model);
        MODELS.add(model);
        for (Augments augment : augments) {
            BY_AUGMENT.put(augment, model);
        }
    }

    static AugmentModel get(Augments augment) {
        return BY_AUGMENT.get(augment);
    }

    static List<AugmentModel> all() {
        return Collections.unmodifiableList(MODELS);
    }

    private static void place(AugmentModel model) {
        if (cursorU + model.width() > MechArmorTexture.AUGMENT_WIDTH) {
            cursorU = 0;
            cursorV += rowHeight;
            rowHeight = 0;
        }
        if (model.width() > MechArmorTexture.AUGMENT_WIDTH
            || cursorV + model.height() > MechArmorTexture.SECTION_HEIGHT) {
            throw new IllegalStateException("Mech armor texture has no room left for augment model " + model.name());
        }
        model.place(MechArmorTexture.AUGMENT_U + cursorU, cursorV);
        cursorU += model.width();
        rowHeight = Math.max(rowHeight, model.height());
    }
}
