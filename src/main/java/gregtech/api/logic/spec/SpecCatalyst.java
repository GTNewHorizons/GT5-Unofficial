package gregtech.api.logic.spec;

import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.objects.overclockdescriber.EUOverclockDescriber;
import gregtech.api.objects.overclockdescriber.SteamOverclockDescriber;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.OverclockCalculator;
import gregtech.nei.RecipeDisplayInfo;

/**
 * The NEI page of a catalyst has the recipes with the calculator and the recipe checks of the machine at the catalyst
 * knob values, so overrides of {@code createCalculator()} and {@code validateRecipe()} change the page too. The energy
 * lines come from {@link EUOverclockDescriber}.
 */
final class SpecCatalyst extends EUOverclockDescriber {

    private final MTEMultiBlockBase machine;
    private final KnobValues knobs;
    private final String tierLabel;
    private final EnergyLines energyLines;

    SpecCatalyst(MTEMultiBlockBase machine, KnobValues knobs, OverclockCalculator calculator, String tierLabel,
        EnergyLines energyLines) {
        // EUNoOverclockDescriber prints the EU/t of a recipe divided by this amperage
        super((byte) GTUtility.getTier(calculator.getEUt()), 1);
        this.machine = machine;
        this.knobs = knobs;
        this.tierLabel = tierLabel;
        this.energyLines = energyLines;
    }

    @Override
    public String getTierString() {
        return tierLabel;
    }

    @Override
    public OverclockCalculator createCalculator(OverclockCalculator template, GTRecipe recipe) {
        return machine.createCalculator(knobs)
            .forRecipe(recipe);
    }

    @Override
    public void drawEnergyInfo(RecipeDisplayInfo recipeInfo) {
        switch (energyLines) {
            case EU -> super.drawEnergyInfo(recipeInfo);
            case STEAM -> SteamOverclockDescriber.drawSteamInfo(recipeInfo);
            case NONE -> {}
        }
    }

    @Override
    public boolean canHandle(GTRecipe recipe) {
        return super.canHandle(recipe) && machine.validateRecipe(knobs, recipe)
            .wasSuccessful();
    }
}
