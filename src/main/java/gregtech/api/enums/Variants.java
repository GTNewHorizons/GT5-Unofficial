package gregtech.api.enums;

import gregtech.crossmod.variablehorizons.VariantRecipeHook;
import gregtech.crossmod.variablehorizons.VariantRecipeHookInterface;

public enum Variants {

    NoRocket("NO_ROCKET"),
    GardenOfGrind("GARDEN_OF_GRIND"),
    AlteredPricing("ALTERED_PRICING"),
    WirelessPower("WIRELESS"),
    RecursionSquared("RECURSION_SQUARED"),

    ;

    public final String ID;

    Variants(String ID) {
        this.ID = ID;
    }

    public String getID() {
        return ID;
    }

    public static boolean checkIfActive(Variants... variants) {
        VariantRecipeHookInterface hook = VariantRecipeHook.get();
        if (hook == null) {
            return false;
        }
        for (final Variants variant : variants) {
            if (hook.isActive(variant.ID)) {
                return true;
            }
        }
        return false;
    }
}
