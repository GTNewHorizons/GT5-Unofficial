package gregtech.loaders.postload.recipes;

import static gregtech.api.enums.Mods.Forestry;
import static gregtech.api.enums.Mods.NotEnoughItems;

import codechicken.nei.api.API;
import gregtech.api.enums.ItemList;

public final class NEIHiding {

    private NEIHiding() {}

    public static void load() {
        if (!NotEnoughItems.isModLoaded() || !Forestry.isModLoaded()) {
            return;
        }

        for (ItemList plank : ItemList.FORESTRY_DECORATIVE_PLANKS) {
            API.hideItem(plank.get(1));
        }
    }
}
