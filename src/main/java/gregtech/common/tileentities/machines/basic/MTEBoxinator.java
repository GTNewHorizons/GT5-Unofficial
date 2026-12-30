package gregtech.common.tileentities.machines.basic;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.MachineType;
import gregtech.api.enums.Mods;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.base.MTEBasicMachineBaseGui;
import gregtech.common.tileentities.machines.multi.MTEIndustrialPackager;

@IMetaTileEntity.SkipGenerateDescription
public class MTEBoxinator extends MTEBasicMachine {

    // the lookup of a crafting recipe is slow
    private ItemStack cachedInput;
    private int cachedWidth;
    private GTRecipe cachedRecipe;

    public MTEBoxinator(int aID, String aName, String aNameRegional, int aTier) {
        super(
            aID,
            aName,
            aNameRegional,
            aTier,
            1,
            MachineType.PACKAGER.tooltipDescription(),
            2,
            1,
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_SIDE_BOXINATOR_ACTIVE")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_SIDE_BOXINATOR_ACTIVE_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_SIDE_BOXINATOR")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_SIDE_BOXINATOR_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_FRONT_BOXINATOR_ACTIVE")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_FRONT_BOXINATOR_ACTIVE_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_FRONT_BOXINATOR")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_FRONT_BOXINATOR_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_TOP_BOXINATOR_ACTIVE")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_TOP_BOXINATOR_ACTIVE_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons
                        .customOptional(Mods.GregTech.resourceDomain, "basicmachines/boxinator/OVERLAY_TOP_BOXINATOR")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_TOP_BOXINATOR_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_BOTTOM_BOXINATOR_ACTIVE")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_BOTTOM_BOXINATOR_ACTIVE_GLOW"))
                    .glow()
                    .build()),
            TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons.customOptional(
                        Mods.GregTech.resourceDomain,
                        "basicmachines/boxinator/OVERLAY_BOTTOM_BOXINATOR")),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons.customOptional(
                            Mods.GregTech.resourceDomain,
                            "basicmachines/boxinator/OVERLAY_BOTTOM_BOXINATOR_GLOW"))
                    .glow()
                    .build()));
    }

    public MTEBoxinator(String aName, int aTier, String[] aDescription, ITexture[][][] aTextures) {
        super(aName, aTier, 1, aDescription, aTextures, 2, 1);
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEBoxinator(this.mName, this.mTier, this.mDescriptionArray, this.mTextures);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.packagerRecipes;
    }

    @Override
    public int checkRecipe() {
        final int result = super.checkRecipe();
        if (result != DID_NOT_FIND_RECIPE) return result;

        final ItemStack input = getInputAt(0);
        final int width = MTEIndustrialPackager.getSchematicWidth(getInputAt(1));
        if (width == 0 || GTUtility.isStackInvalid(input) || GTUtility.getContainerItem(input, true) != null) {
            return DID_NOT_FIND_RECIPE;
        }
        if (input.stackSize < width * width) return DID_NOT_FIND_RECIPE;

        final GTRecipe recipe = findSchematicRecipe(input, width);
        if (recipe == null || !canOutput(recipe.mOutputs)) return DID_NOT_FIND_RECIPE;
        mOutputItems[0] = recipe.mOutputs[0].copy();
        input.stackSize -= width * width;
        calculateCustomOverclock(recipe);
        // In case recipe is too OP for that machine
        if (mMaxProgresstime == Integer.MAX_VALUE - 1 && mEUt == Integer.MAX_VALUE - 1) {
            return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        }

        cachedInput = input.copy();
        cachedWidth = width;
        cachedRecipe = recipe;
        return FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    /** Returns the cached recipe, or clears the cache and looks up the crafting recipe. */
    private GTRecipe findSchematicRecipe(ItemStack input, int width) {
        if (isCachedInput(input) && cachedWidth == width) return cachedRecipe;
        cachedInput = null;
        cachedRecipe = null;
        return MTEIndustrialPackager.createSchematicRecipe(input, getInputAt(1), width);
    }

    private boolean isCachedInput(ItemStack stack) {
        return cachedRecipe != null && cachedInput.isItemEqual(stack)
            && ItemStack.areItemStackTagsEqual(stack, cachedInput);
    }

    @Override
    protected boolean allowPutStackValidated(IGregTechTileEntity aBaseMetaTileEntity, int aIndex, ForgeDirection side,
        ItemStack aStack) {
        if (!super.allowPutStackValidated(aBaseMetaTileEntity, aIndex, side, aStack)) {
            return false;
        }
        final ItemStack schematic = getInputAt(1);
        final int width = MTEIndustrialPackager.getSchematicWidth(schematic);
        if (width == 0) return RecipeMaps.packagerRecipes.containsInput(aStack);
        if (isCachedInput(aStack)) return true;

        final GTRecipe recipe = RecipeMaps.packagerRecipes.findRecipeQuery()
            .caching(false)
            .items(GTUtility.copyAmount(64, aStack), schematic)
            .voltage(GTValues.V[mTier])
            .notUnificated(true)
            .find();
        return recipe != null || MTEIndustrialPackager.createSchematicRecipe(aStack, schematic, width) != null;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_ASSEMBLER;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEBasicMachineBaseGui<>(this, this.getUIProperties()).useGregTechLogo(true)
            .build(data, syncManager, uiSettings);
    }

    @Override
    protected boolean useMui2() {
        return true;
    }
}
