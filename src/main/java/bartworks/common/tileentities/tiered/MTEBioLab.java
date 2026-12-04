/*
 * Copyright (c) 2018-2020 bartimaeusnek Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following
 * conditions: The above copyright notice and this permission notice shall be included in all copies or substantial
 * portions of the Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.
 * IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN
 * ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER
 * DEALINGS IN THE SOFTWARE.
 */

package bartworks.common.tileentities.tiered;

import static gregtech.api.objects.XSTR.XSTR_INSTANCE;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import bartworks.API.enums.BioCultureEnum;
import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.common.items.ItemLabModule;
import bartworks.util.BioCulture;
import bartworks.util.BioData;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.modularui2.GTGuiTheme;
import gregtech.api.modularui2.GTGuiThemes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEBioLabGui;
import gregtech.common.items.MetaGeneratedItem98;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEBioLab extends MTEBasicMachine {

    private static final int PRIMER_SYNTHESIS_MODULE = 0;
    private static final int PCR_THERMOCYCLE_MODULE = 1;
    private static final int PLASMID_SYNTHESIS_MODULE = 2;
    private static final int TRANSFORMATION_MODULE = 3;

    public MTEBioLab(int aID, String aName, String aNameRegional, int aTier) {
        // spotless:off
        super(aID, aName, aNameRegional, aTier, 1, (String) null, 6, 2, TextureFactory.of(
            TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/fluid_extractor/OVERLAY_SIDE_ACTIVE")),
            TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/fluid_extractor/OVERLAY_SIDE_ACTIVE_GLOW")).glow().build()
        ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/fluid_extractor/OVERLAY_SIDE")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/fluid_extractor/OVERLAY_SIDE_GLOW")).glow().build()
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/microwave/OVERLAY_FRONT_ACTIVE")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/microwave/OVERLAY_FRONT_ACTIVE_GLOW")).glow().build()
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/microwave/OVERLAY_FRONT")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/microwave/OVERLAY_FRONT_GLOW")).glow().build()
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/chemical_reactor/OVERLAY_FRONT_ACTIVE")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/chemical_reactor/OVERLAY_FRONT_ACTIVE_GLOW")).glow().build() /* this is topactive */
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/chemical_reactor/OVERLAY_FRONT")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/chemical_reactor/OVERLAY_FRONT_GLOW")).glow().build() /* this is top */
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/polarizer/OVERLAY_BOTTOM_ACTIVE")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/polarizer/OVERLAY_BOTTOM_ACTIVE_GLOW")).glow().build()
            ),
            TextureFactory.of(
                TextureFactory.of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/polarizer/OVERLAY_BOTTOM")),
                TextureFactory.builder().addIcon(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain,"basicmachines/polarizer/OVERLAY_BOTTOM_GLOW")).glow().build()
            ));
        // spotless:on
    }

    public MTEBioLab(String aName, int aTier, int aAmperage, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, aAmperage, aDescription, aTextures, 6, 2);
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector.translateToLocal("tile.biolab.tier." + mTier + ".name");
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEBioLab(this.mName, this.mTier, this.mAmperage, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public final RecipeMap<?> getRecipeMap() {
        return BartWorksRecipeMaps.bioLabRecipes;
    }

    @Override
    public final int getCapacity() {
        return this.mTier * 1000;
    }

    private boolean isValidCulture(ItemStack stack) {
        // hyp: if it has a NBT then the Name field exist and is correct
        return GTUtility.areStacksEqual(stack, BioCultureEnum.NullBioCulture.culture.get(1), true)
            && stack.getTagCompound() != null;
    }

    private boolean isPlasmidFlask(ItemStack stack, boolean isFilled) {
        return GTUtility.areStacksEqual(stack, ItemList.EmptyPlasmid.get(1), isFilled)
            && isFilled == (stack.getTagCompound() != null);
    }

    private boolean isPenicillinCell(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, MetaGeneratedItem98.FluidCell.PENICILLIN.get());
    }

    @Override
    public int checkRecipe(boolean skipOC) {
        if (hasModuleInstalled()) {
            int moduleType = this.getSpecialSlot()
                .getItemDamage();
            return switch (moduleType) {
                case PRIMER_SYNTHESIS_MODULE -> processPrimerSynthesisModule();
                case PCR_THERMOCYCLE_MODULE -> processPCRModuleLogic();
                case PLASMID_SYNTHESIS_MODULE -> processSynthesisModuleLogic();
                case TRANSFORMATION_MODULE -> processTransformationModule();
                default -> super.checkRecipe(skipOC);
            };
        }
        return super.checkRecipe(skipOC);
    }

    private boolean hasModuleInstalled() {
        return this.getSpecialSlot() != null && this.getSpecialSlot()
            .getItem() instanceof ItemLabModule;
    }

    private boolean hasFluid(FluidStack fluid, int atLeast) {
        return this.mFluid != null && this.mFluid.isFluidEqual(fluid) && this.mFluid.amount >= atLeast;
    }

    @Override
    public String[] getDescription() {
        return new String[] { StatCollector.translateToLocal("tooltip.tile.biolab.0.name") };
    }

    @Override
    public GTGuiTheme getGuiTheme() {
        return GTGuiThemes.BARTWORKS;
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEBioLabGui(this, getUIProperties()).build(guiData, syncManager, uiSettings);
    }

    private int processPrimerSynthesisModule() {
        // TODO: databall (non-consumed) + DMT-mononucleotides + acetic acid + ammonia + iodine -> primer
        return MTEBasicMachine.DID_NOT_FIND_RECIPE;
    }

    private int processPCRModuleLogic() {
        // TODO: template (plasmid/genome DNA) + primers + DNA polymerase + mononucleotides -> full-length DNA
        return MTEBasicMachine.DID_NOT_FIND_RECIPE;
    }

    private int processSynthesisModuleLogic() {
        // TODO: restriction endonuclease + DNA ligase + PCR product + vector plasmid (beta-lactamase)
        return MTEBasicMachine.DID_NOT_FIND_RECIPE;
    }

    private int processTransformationModule() {
        int inputSlot = this.getInputSlot();
        int cellSlot = -1;
        int plasmidSlot = -1;
        int cultureSlot = -1;
        int recipeFluidAmount = 1_000;
        for (int i = 0; i < this.mInputSlotCount; i++) {
            if (this.mInventory[inputSlot + i] == null || !GTUtility.isStackValid(this.mInventory[inputSlot + i])) {
                continue;
            }
            if (cultureSlot == -1 && isValidCulture(this.mInventory[inputSlot + i])) {
                cultureSlot = inputSlot + i;
                continue;
            }
            if (plasmidSlot == -1 && isPlasmidFlask(this.mInventory[inputSlot + i], true)) {
                plasmidSlot = inputSlot + i;
                continue;
            }
            if (cellSlot == -1 && isPenicillinCell(this.mInventory[inputSlot + i])) {
                cellSlot = inputSlot + i;
            }
        }

        boolean hasItems = cellSlot != -1 && plasmidSlot != -1 && cultureSlot != -1;

        if (hasItems && hasFluid(GTModHandler.getDistilledWater(1_000), recipeFluidAmount)) {
            BioData cultureDNABioData = BioData.getBioDataFromNBTTag(this.mInventory[plasmidSlot].getTagCompound());
            BioCulture bioCulture = BioCulture.getBioCultureFromNBTTag(this.mInventory[cultureSlot].getTagCompound());
            if (cultureDNABioData == null || bioCulture == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;

            int effectiveRecipeTier = 1 + cultureDNABioData.getTier();

            if (this.mTier < effectiveRecipeTier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

            this.mInventory[cellSlot].stackSize--;
            this.mInventory[plasmidSlot].stackSize--;
            this.mInventory[cultureSlot].stackSize--;

            this.mFluid.amount -= recipeFluidAmount;
            bioCulture = bioCulture.setPlasmid(cultureDNABioData);
            if (cultureDNABioData.getChance() > XSTR_INSTANCE.nextInt(100_00)) {
                this.mOutputItems[0] = BioCultureEnum.getPetriDish(bioCulture);
            }
            this.mOutputItems[1] = ItemList.Cell_Empty.get(1);
            this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[effectiveRecipeTier]), 500);
            return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
        }
        return MTEBasicMachine.DID_NOT_FIND_RECIPE;
    }
}
