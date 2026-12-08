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

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import bartworks.API.enums.BioCultureEnum;
import bartworks.API.enums.BioDataEnum;
import bartworks.API.recipe.BartWorksRecipeMaps;
import bartworks.common.items.ItemLabModule;
import bartworks.common.loaders.FluidLoader;
import bartworks.util.BioCulture;
import bartworks.util.BioData;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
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
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEBioLabGui;
import gregtech.common.items.MetaGeneratedItem98;
import gregtech.common.items.behaviors.BehaviourDataOrb;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEBioLab extends MTEBasicMachine {

    private static final int PRIMER_SYNTHESIS_MODULE = 0;
    private static final int PCR_THERMOCYCLE_MODULE = 1;
    private static final int PLASMID_SYNTHESIS_MODULE = 2;
    private static final int TRANSFORMATION_MODULE = 3;
    private static final int STEMCELL_CHANCE = 25_00;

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

    private boolean isDNAFlask(ItemStack stack, boolean isFilled) {
        return GTUtility.areStacksEqual(stack, ItemList.EmptyDNAFlask.get(1), isFilled)
            && isFilled == (stack.getTagCompound() != null);
    }

    private boolean isPlasmidFlask(ItemStack stack, boolean isFilled) {
        return GTUtility.areStacksEqual(stack, ItemList.EmptyPlasmid.get(1), isFilled)
            && isFilled == (stack.getTagCompound() != null);
    }

    private boolean isDNAFlaskOf(ItemStack stack, BioDataEnum data) {
        if (!isDNAFlask(stack, true)) return false;
        BioData bioData = getBioDataFromFlaskOrPlasmid(stack);
        return bioData != null && data.name.equals(bioData.getName());
    }

    private boolean isFibroblastCluster(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Fibroblast_Cell_Cluster.get(1));
    }

    private boolean isStemCell(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Circuit_Chip_Stemcell.get(1));
    }

    private boolean isCell(ItemStack stack, MetaGeneratedItem98.FluidCell cell) {
        return GTUtility.areStacksEqual(stack, cell.get());
    }

    private boolean isDataball(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Tool_DataOrb.get(1), true)
            && "DNA Sample".equals(BehaviourDataOrb.getDataTitle(stack))
            && !BehaviourDataOrb.getDataName(stack)
                .isEmpty();
    }

    private boolean isPrimer(ItemStack stack) {
        return GTUtility.areStacksEqual(stack, ItemList.Primer.get(1), true) && stack.getTagCompound() != null
            && !stack.getTagCompound()
                .getString("Name")
                .isEmpty();
    }

    private BioData getBioDataFromOrb(ItemStack stack) {
        BioDataEnum gene = BioDataEnum.LOOKUPS_BY_NAME.get(BehaviourDataOrb.getDataName(stack));
        return gene == null ? null : gene.getBioData();
    }

    private BioData getBioDataFromFlaskOrPlasmid(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null) return null;
        BioDataEnum gene = BioDataEnum.LOOKUPS_BY_NAME.get(
            stack.getTagCompound()
                .getString("Name"));
        return gene == null ? null : gene.getBioData();
    }

    /**
     * Finds one distinct input slot per predicate. Returns null if any predicate has no match.
     */
    private int[] matchInputs(List<Predicate<ItemStack>> predicates) {
        int inputSlot = this.getInputSlot();
        int[] slots = new int[predicates.size()];
        Arrays.fill(slots, -1);
        for (int i = 0; i < this.mInputSlotCount; i++) {
            ItemStack stack = this.mInventory[inputSlot + i];
            if (stack == null || !GTUtility.isStackValid(stack)) continue;
            for (int p = 0; p < predicates.size(); p++) {
                if (slots[p] == -1 && predicates.get(p)
                    .test(stack)) {
                    slots[p] = inputSlot + i;
                    break;
                }
            }
        }
        for (int slot : slots) {
            if (slot == -1) return null;
        }
        return slots;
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
        int[] slots = matchInputs(
            List.of(
                this::isDataball,
                stack -> isCell(stack, MetaGeneratedItem98.FluidCell.BENZENESULFONIC_ACID),
                stack -> GTUtility.areStacksEqual(stack, Materials.Ammonia.getCells(1)),
                stack -> GTOreDictUnificator.isItemStackInstanceOf(stack, "dustIodine")));
        if (slots == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (!hasFluid(new FluidStack(FluidLoader.ProtectedMononucleotides, 1_000), 1_000))
            return MTEBasicMachine.DID_NOT_FIND_RECIPE;

        BioData gene = getBioDataFromOrb(this.mInventory[slots[0]]);
        if (gene == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;

        int effectiveRecipeTier = gene.getTier();
        if (this.mTier < effectiveRecipeTier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

        ItemStack primer = ItemList.Primer.get(1);
        primer.setTagCompound(BioData.getNBTTagFromBioData(gene));
        this.mOutputItems[0] = primer;
        this.mOutputItems[1] = ItemList.Cell_Empty.get(2);

        for (int i = 1; i < slots.length; i++) {
            this.mInventory[slots[i]].stackSize--;
        }
        this.mFluid.amount -= 1_000;
        this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[effectiveRecipeTier]), 500);
        return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    private int processPCRModuleLogic() {
        int[] slots = matchInputs(
            List.of(
                stack -> isDNAFlask(stack, true) || isPlasmidFlask(stack, true),
                this::isPrimer,
                stack -> isCell(stack, MetaGeneratedItem98.FluidCell.POLYMERASE),
                stack -> GTUtility.areStacksEqual(stack, Materials.Magnesiumchloride.getDust(1))));
        if (slots == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;

        BioData template = getBioDataFromFlaskOrPlasmid(this.mInventory[slots[0]]);
        BioData primer = getBioDataFromFlaskOrPlasmid(this.mInventory[slots[1]]);
        if (template == null || primer == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        boolean directTemplate = template.getName()
            .equals(primer.getName());
        boolean genomeTemplate = (template.getName()
            .equals(BioDataEnum.PenicilliumChrysogenum.name)
            && primer.getName()
                .equals(BioDataEnum.PenicillinSynthase.name))
            || (template.getName()
                .equals(BioDataEnum.EscherichiaCadaver.name)
                && primer.getName()
                    .equals(BioDataEnum.BetaLactamase.name))
            || (template.getName()
                .equals(BioDataEnum.MammalianGenome.name)
                && primer.getName()
                    .equals(BioDataEnum.Oct4Sox2Klf4cMyc.name))
            || (template.getName()
                .equals(BioDataEnum.BarnadafisArboriatoris.name)
                && primer.getName()
                    .equals(BioDataEnum.XenoxeneSynthase.name))
            || (template.getName()
                .equals(BioDataEnum.TcetieisFucusSerratus.name)
                && primer.getName()
                    .equals(BioDataEnum.TcetiEPSIII.name));
        if (!directTemplate && !genomeTemplate) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (!hasFluid(new FluidStack(FluidLoader.Mononucleotides, 1_000), 1_000))
            return MTEBasicMachine.DID_NOT_FIND_RECIPE;

        int effectiveRecipeTier = 1 + primer.getTier();
        if (this.mTier < effectiveRecipeTier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

        if (primer.getChance() > XSTR_INSTANCE.nextInt(100_00)) {
            this.mOutputItems[0] = BioDataEnum.getDNASampleFlask(primer);
        }
        this.mOutputItems[1] = ItemList.Cell_Empty.get(1);

        for (int slot : slots) {
            this.mInventory[slot].stackSize--;
        }
        this.mFluid.amount -= 1_000;
        this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[effectiveRecipeTier]), 500);
        return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    private int processSynthesisModuleLogic() {
        Predicate<ItemStack> endonuclease = stack -> isCell(
            stack,
            MetaGeneratedItem98.FluidCell.RESTRICTION_ENDONUCLEASE);
        Predicate<ItemStack> ligase = stack -> isCell(stack, MetaGeneratedItem98.FluidCell.DNA_LIGASE);
        Predicate<ItemStack> magnesium = stack -> GTUtility
            .areStacksEqual(stack, Materials.Magnesiumchloride.getDust(1));

        int[] slots = matchInputs(
            List.of(
                endonuclease,
                ligase,
                stack -> isDNAFlask(stack, true),
                stack -> isPlasmidFlask(stack, true),
                magnesium));
        boolean dnaVector = false;
        if (slots == null) {
            slots = matchInputs(
                List.of(
                    endonuclease,
                    ligase,
                    stack -> isDNAFlaskOf(stack, BioDataEnum.BetaLactamase),
                    stack -> isDNAFlaskOf(stack, BioDataEnum.EscherichiaKoli),
                    magnesium));
            if (slots == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
            dnaVector = true;
        }

        BioData gene = getBioDataFromFlaskOrPlasmid(this.mInventory[slots[2]]);
        BioData vector = getBioDataFromFlaskOrPlasmid(this.mInventory[slots[3]]);
        if (gene == null || vector == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        boolean xenoxeneVector = BioDataEnum.XenoxeneSynthase.name.equals(vector.getName());
        if (!dnaVector && !BioDataEnum.BetaLactamase.name.equals(vector.getName()) && !xenoxeneVector)
            return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (!dnaVector && xenoxeneVector && !BioDataEnum.TcetiEPSIII.name.equals(gene.getName()))
            return MTEBasicMachine.DID_NOT_FIND_RECIPE;
        if (!hasFluid(GTModHandler.getDistilledWater(1_000), 1_000)) return MTEBasicMachine.DID_NOT_FIND_RECIPE;

        int effectiveRecipeTier = 1 + gene.getTier();
        if (this.mTier < effectiveRecipeTier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

        int plasmidChance = BioDataEnum.LOOKUPS_BY_BIODATA.getOrDefault(gene, BioDataEnum.NullBioData).plasmidChance;
        if (plasmidChance > XSTR_INSTANCE.nextInt(100_00)) {
            this.mOutputItems[0] = !dnaVector && xenoxeneVector ? BioDataEnum.XenoxeneTransformation.plasmidCell.get(1)
                : BioDataEnum.getPlasmidCell(gene);
        }
        this.mOutputItems[1] = ItemList.Cell_Empty.get(2);

        for (int slot : slots) {
            this.mInventory[slot].stackSize--;
        }
        this.mFluid.amount -= 1_000;
        this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[effectiveRecipeTier]), 500);
        return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    private int processTransformationModule() {
        int inputSlot = this.getInputSlot();
        int cellSlot = -1;
        int plasmidSlot = -1;
        int cultureSlot = -1;
        int phosphateSlot = -1;
        int recipeFluidAmount = 1_000;
        for (int i = 0; i < this.mInputSlotCount; i++) {
            if (this.mInventory[inputSlot + i] == null || !GTUtility.isStackValid(this.mInventory[inputSlot + i])) {
                continue;
            }
            if (cultureSlot == -1 && (isValidCulture(this.mInventory[inputSlot + i])
                || isFibroblastCluster(this.mInventory[inputSlot + i])
                || isStemCell(this.mInventory[inputSlot + i]))) {
                cultureSlot = inputSlot + i;
                continue;
            }
            if (plasmidSlot == -1 && isPlasmidFlask(this.mInventory[inputSlot + i], true)) {
                plasmidSlot = inputSlot + i;
                continue;
            }
            if (cellSlot == -1 && isPenicillinCell(this.mInventory[inputSlot + i])) {
                cellSlot = inputSlot + i;
                continue;
            }
            if (phosphateSlot == -1
                && GTUtility.areStacksEqual(this.mInventory[inputSlot + i], Materials.TricalciumPhosphate.getDust(1))) {
                phosphateSlot = inputSlot + i;
            }
        }

        boolean hasItems = cellSlot != -1 && plasmidSlot != -1 && cultureSlot != -1 && phosphateSlot != -1;

        if (hasItems && hasFluid(GTModHandler.getDistilledWater(1_000), recipeFluidAmount)) {
            boolean fibroblast = isFibroblastCluster(this.mInventory[cultureSlot]);
            boolean stemCell = isStemCell(this.mInventory[cultureSlot]);
            BioData cultureDNABioData = getBioDataFromFlaskOrPlasmid(this.mInventory[plasmidSlot]);
            if (cultureDNABioData == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
            BioCulture bioCulture = null;
            if (!fibroblast && !stemCell) {
                bioCulture = BioCulture.getBioCultureFromNBTTag(this.mInventory[cultureSlot].getTagCompound());
                if (bioCulture == null) return MTEBasicMachine.DID_NOT_FIND_RECIPE;
            }
            if (fibroblast && !BioDataEnum.Oct4Sox2Klf4cMyc.name.equals(cultureDNABioData.getName()))
                return MTEBasicMachine.DID_NOT_FIND_RECIPE;
            if (stemCell && !BioDataEnum.XenoxeneTransformation.name.equals(cultureDNABioData.getName()))
                return MTEBasicMachine.DID_NOT_FIND_RECIPE;

            int effectiveRecipeTier = 1 + cultureDNABioData.getTier();

            if (this.mTier < effectiveRecipeTier) return MTEBasicMachine.FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;

            this.mInventory[cellSlot].stackSize--;
            this.mInventory[plasmidSlot].stackSize--;
            this.mInventory[cultureSlot].stackSize--;
            this.mInventory[phosphateSlot].stackSize--;

            this.mFluid.amount -= recipeFluidAmount;
            if (!fibroblast && !stemCell) bioCulture = bioCulture.setPlasmid(cultureDNABioData);
            int chance = fibroblast ? STEMCELL_CHANCE : cultureDNABioData.getChance();
            if (chance > XSTR_INSTANCE.nextInt(100_00)) {
                if (stemCell) {
                    this.mOutputItems[0] = ItemList.Xenoxene_Stemcell.get(1);
                } else if (fibroblast) {
                    this.mOutputItems[0] = ItemList.Circuit_Chip_Stemcell.get(1);
                } else {
                    this.mOutputItems[0] = BioCultureEnum.getPetriDish(bioCulture);
                }
            }
            this.mOutputItems[1] = ItemList.Cell_Empty.get(1);
            this.calculateOverclockedNess(GTUtility.safeInt(GTValues.V[effectiveRecipeTier]), 500);
            return MTEBasicMachine.FOUND_AND_SUCCESSFULLY_USED_RECIPE;
        }
        return MTEBasicMachine.DID_NOT_FIND_RECIPE;
    }
}
