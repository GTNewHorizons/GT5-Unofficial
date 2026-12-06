package gregtech.common.tileentities.machines.multi.artificialorganisms;

import org.jetbrains.annotations.NotNull;

import gregtech.api.factory.artificialorganisms.MTEHatchAOInput;
import gregtech.api.gui.modularui.GUITextureSet;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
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
    extends MTEExtendedPowerMultiBlockBase<T> {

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

                int aoCost = (int) Math.round(data.requiredCount * currentOrganism.getAOConsumptionMultiplier());
                if (!currentOrganism.immortal && currentOrganism.getCount() <= aoCost)
                    return SimpleCheckRecipeResult.ofFailure("insufficient_ao");
                if (currentOrganism.getIntelligence() < data.requiredIntelligence)
                    return SimpleCheckRecipeResult.ofFailure("ao_too_stupid");

                setSpeedBonus(currentOrganism.calculateSpeedBonus());

                doAORecipeModifiers(recipe);

                currentOrganism.consumeAOs(aoCost);
                return super.validateRecipe(recipe);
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

    @Override
    public void onRecipeEnd() {
        ArtificialOrganism currentOrganism = getAO();
        if (currentOrganism != null) {
            currentOrganism.increaseSentience(10);
        }
        super.onRecipeEnd();
    }

    protected ArtificialOrganism getAO() {
        if (bioHatch != null && bioHatch.getNetwork() != null) {
            return bioHatch.getNetwork()
                .getAO();
        }
        return null;
    }

    protected boolean addBioHatch(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity != null) {
            final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
            if (aMetaTileEntity instanceof MTEHatchAOInput) {
                ((MTEHatchAOInput) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                if (bioHatch == null) {
                    bioHatch = (MTEHatchAOInput) aMetaTileEntity;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public GUITextureSet getGUITextureSet() {
        return GUITextureSet.ORGANIC;
    }
}
