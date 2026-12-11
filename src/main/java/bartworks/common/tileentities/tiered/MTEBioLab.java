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

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.common.items.ItemLabModule;
import bartworks.util.BioLabModuleRecipe;
import gregtech.api.enums.GTValues;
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
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEBioLabGui;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEBioLab extends MTEBasicMachine {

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

    @Override
    public int checkRecipe(boolean skipOC) {
        if (hasModuleInstalled()) {
            return processModuleRecipe(
                this.getSpecialSlot()
                    .getItemDamage());
        }
        return super.checkRecipe(skipOC);
    }

    private int processModuleRecipe(int module) {
        List<ItemStack> inputs = new ArrayList<>(this.mInputSlotCount);
        for (int i = 0; i < this.mInputSlotCount; i++) {
            inputs.add(this.mInventory[this.getInputSlot() + i]);
        }
        BioLabModuleRecipe.Match match = BioLabModuleRecipe.find(module, inputs);
        if (match == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (!hasFluid(match.fluid, match.fluid.amount)) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (this.mTier < match.tier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

        for (int slot : match.consumedSlots) {
            this.mInventory[this.getInputSlot() + slot].stackSize--;
        }
        this.mFluid.amount -= match.fluid.amount;
        for (int i = 0; i < match.outputs.length; i++) {
            int chance = match.outputChances[i];
            this.mOutputItems[i] = chance >= 100_00 || chance > XSTR_INSTANCE.nextInt(100_00) ? match.outputs[i].copy()
                : null;
        }
        this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[match.tier]), 500);
        return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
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

}
