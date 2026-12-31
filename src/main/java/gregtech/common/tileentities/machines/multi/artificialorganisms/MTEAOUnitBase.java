package gregtech.common.tileentities.machines.multi.artificialorganisms;

import org.jetbrains.annotations.NotNull;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.gui.modularui.GUITextureSet;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.recipe.AORecipeData;

public abstract class MTEAOUnitBase<T extends MTEExtendedPowerMultiBlockBase<T>>
    extends MTEExtendedPowerMultiBlockBase<T> implements MTEHatchAOInput.BioHatchHolder, ICasingTextureProvider {

    protected MTEHatchAOInput bioHatch;

    protected MTEAOUnitBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTEAOUnitBase(String aName) {
        super(aName);
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        bioHatch = null;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {

                AORecipeData data = recipe.getMetadata(GTRecipeConstants.AO_DATA);
                // If there is no AO data on this recipe, skip AO logic. Multiblocks like the biolab use
                // recipemaps with no AO data and should implement their own logic.
                if (data == null) {
                    return super.validateRecipe(recipe);
                }

                ArtificialOrganism currentOrganism = getAO();
                if (currentOrganism == null) return SimpleCheckRecipeResult.ofFailure("missing_ao");

                int parallelism = predictParallels(recipe);
                int aoCost = (int) Math.round(data.requiredCount * currentOrganism.getAOConsumptionMultiplier())
                    * parallelism;
                if (!currentOrganism.immortal && currentOrganism.getCount() < aoCost)
                    return SimpleCheckRecipeResult.ofFailure("insufficient_ao");
                if (currentOrganism.getIntelligence() < data.requiredIntelligence)
                    return SimpleCheckRecipeResult.ofFailure("ao_too_stupid");

                setSpeedBonus(currentOrganism.calculateSpeedBonus());

                doAORecipeModifiers(recipe);

                currentOrganism.consumeAOs(aoCost);
                return super.validateRecipe(recipe);
            }

            private int predictParallels(@NotNull GTRecipe recipe) {
                ParallelHelper probe = createParallelHelper(recipe);
                probe.setConsumption(false);
                probe.setCalculator(createOverclockCalculator(recipe));
                probe.build();
                return probe.getResult()
                    .wasSuccessful() ? probe.getCurrentParallel() : 0;
            }

            @NotNull
            @Override
            protected ParallelHelper createParallelHelper(@NotNull GTRecipe recipe) {
                ParallelHelper helper = super.createParallelHelper(recipe);
                ArtificialOrganism organism = getAO();
                if (organism != null && organism.genius) {
                    helper.setChanceMultiplier(1.2);
                }
                int parallelLevel = getAORecipeParallelLevel();
                if (parallelLevel > 1) {
                    helper.setMaxParallel(parallelLevel);
                }
                return helper;
            }
        };
    }

    /**
     * Called during validateRecipe so AO multis can easily do modifications to the recipe.
     */
    public void doAORecipeModifiers(@NotNull GTRecipe recipe) {

    }

    /**
     * Parallel level for AO machine.
     */
    protected int getAORecipeParallelLevel() {
        return 1;
    }

    protected ArtificialOrganism getAO() {
        if (bioHatch != null && bioHatch.getNetwork() != null) {
            return bioHatch.getNetwork()
                .getAO();
        }
        return null;
    }

    protected boolean addBioHatch(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        return MTEHatchAOInput.addBioHatch(this, aTileEntity, aBaseCasingIndex);
    }

    @Override
    public MTEHatchAOInput getBioHatch() {
        return bioHatch;
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(Casings.HazardShieldedCasing.getTextureId());
    }

    @Override
    public void setBioHatch(MTEHatchAOInput hatch) {
        bioHatch = hatch;
        if (hatch != null) doPeriodicChecks = true;
    }

    @Override
    public GUITextureSet getGUITextureSet() {
        return GUITextureSet.ORGANIC;
    }
}
