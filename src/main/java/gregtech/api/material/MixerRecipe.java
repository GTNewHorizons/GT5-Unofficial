package gregtech.api.material;

/// The mixer recipe [gregtech.loaders.materialrecipes.LoaderMixerRecipes] generates for a material from its
/// [GTMaterialProperties#COMPOSITION].
///
/// @param circuit the integrated circuit number the recipe takes, from 1 to 24, or 0 for none
public record MixerRecipe(int circuit) {

    /// A mixer recipe that takes no integrated circuit.
    public static final MixerRecipe NO_CIRCUIT = new MixerRecipe(0);

    public MixerRecipe {
        if (circuit < 0 || circuit > 24) {
            throw new IllegalArgumentException("Integrated circuit " + circuit + " is not between 0 and 24");
        }
    }
}
