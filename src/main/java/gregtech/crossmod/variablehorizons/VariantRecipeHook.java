package gregtech.crossmod.variablehorizons;

import javax.annotation.Nullable;

public final class VariantRecipeHook {

    private static volatile VariantRecipeHookInterface hook;

    private VariantRecipeHook() {}

    public static void set(VariantRecipeHookInterface h) {
        hook = h;
    }

    @Nullable
    public static VariantRecipeHookInterface get() {
        return hook;
    }
}
