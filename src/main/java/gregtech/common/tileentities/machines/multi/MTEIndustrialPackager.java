package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.StructureKnobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialPackager extends MTEExtendedPowerMultiBlockBase<MTEIndustrialPackager>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final MachineMode UNPACKAGER = new MachineMode(
        RecipeMaps.unpackagerRecipes,
        "GT5U.GTPP_MULTI_PACKAGER.mode.1",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_UNPACKAGER);
    private static final double SPEED_INCREASE_TIER = 1.0D;
    private static final int PARALLEL_PER_TIER = 16;
    private static final MachineMode PACKAGER = new MachineMode(
        RecipeMaps.packagerRecipes,
        "GT5U.GTPP_MULTI_PACKAGER.mode.0",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_PACKAGER);
    private static final double EU_EFFICIENCY = 0.75D;
    public static final MachineSpec<MTEIndustrialPackager> SPEC = MachineSpec
        .machineBuilder(MTEIndustrialPackager.class)
        .modes(PACKAGER, UNPACKAGER)
        .knob(StructureKnobs.ITEM_PIPE_CASING)
        .speedPerUnit(StructureKnobs.ITEM_PIPE_CASING, SPEED_INCREASE_TIER, SPEED_INCREASE_TIER)
        .euUsage(EU_EFFICIENCY)
        .parallelsPerVoltageTier(PARALLEL_PER_TIER)
        .build();

    private static IStructureDefinition<MTEIndustrialPackager> STRUCTURE_DEFINITION = null;
    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final int OFFSET_X = 4;
    private static final int OFFSET_Y = 1;
    private static final int OFFSET_Z = 0;

    public MTEIndustrialPackager(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialPackager(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialPackager(this.mName);
    }

    @Override
    public IStructureDefinition<MTEIndustrialPackager> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialPackager>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    // spotless:off
                    new String[][]{{
                        "     ",
                        "D   ~",
                        "DDCDD"
                    },{
                        "DDDDD",
                        "DAAAD",
                        "DBBBD"
                    },{
                        "     ",
                        "D   D",
                        "DDCDD"
                    }})
                //spotless:on
                .addElement('A', chainAllGlasses())
                .addElement('B', StructureKnobs.ITEM_PIPE_CASING.element())
                .addElement('C', ofFrame(Materials.Iron))
                .addElement(
                    'D',
                    buildHatchAdder(MTEIndustrialPackager.class)
                        .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.SupplyDepotCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(MTEIndustrialPackager::onCasingAdded, Casings.SupplyDepotCasing.asElement())))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCAAmazonPackager,
            TexturesGtBlock.oMCAAmazonPackagerGlow,
            TexturesGtBlock.oMCAAmazonPackagerActive,
            TexturesGtBlock.oMCAAmazonPackagerActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.SupplyDepotCasing.getCasingTexture();
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.packager_unpackager"))
            .addMarkdown(new ResourceLocation("gregtech", "industrial-packager"))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 3, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_right_2nd_layer"))
            .addCasing("4-15", Casings.SupplyDepotCasing.getLocalizedName(), false)
            .addCasing("3", StatCollector.translateToLocal("GT5U.MBTT.Tiers.ItemPipe"), true)
            .addCasing("3", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("2", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Iron), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(StructureKnobs.GLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(RecipeMap<?> map) {
                Stream<GTRecipe> recipes = super.findRecipeMatches(map);
                if (map != RecipeMaps.packagerRecipes) return recipes;
                GTRecipe schematicRecipe = findSchematicRecipe(inputItems);
                return schematicRecipe == null ? recipes : Stream.concat(recipes, Stream.of(schematicRecipe));
            }
        };
    }

    private static GTRecipe findSchematicRecipe(ItemStack[] inputs) {
        for (ItemStack schematic : inputs) {
            final int width = getSchematicWidth(schematic);
            if (width == 0) continue;

            for (ItemStack input : inputs) {
                if (GTUtility.isStackInvalid(input) || input == schematic
                    || GTUtility.getContainerItem(input, true) != null) continue;
                final GTRecipe recipe = createSchematicRecipe(input, schematic, width);
                if (recipe != null) return recipe;
            }
            return null;
        }
        return null;
    }

    /** Returns the width of the crafting grid of a packaging schematic, or 0 when {@code stack} isn't one. */
    public static int getSchematicWidth(ItemStack stack) {
        if (ItemList.Schematic_1by1.isStackEqual(stack)) return 1;
        if (ItemList.Schematic_2by2.isStackEqual(stack)) return 2;
        if (ItemList.Schematic_3by3.isStackEqual(stack)) return 3;
        return 0;
    }

    /**
     * Returns the crafting recipe that fills a square grid of {@code width} with {@code input} as a packager recipe at
     * 30 EU/t, or {@code null} when the crafting recipe doesn't exist. The 2x2 grid leaves the third slot empty.
     */
    @Nullable
    public static GTRecipe createSchematicRecipe(ItemStack input, ItemStack schematic, int width) {
        final ItemStack output = switch (width) {
            case 1 -> GTModHandler.getRecipeOutput(input);
            case 2 -> GTModHandler.getRecipeOutput(input, input, null, input, input);
            case 3 -> GTModHandler.getRecipeOutput(input, input, input, input, input, input, input, input, input);
            default -> null;
        };
        if (output == null) return null;

        return GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.copyAmount(width * width, input), GTUtility.copyAmount(0, schematic))
            .itemOutputs(output)
            .duration(16 << (width - 1))
            .eut(30)
            .nbtSensitive()
            .build()
            .orElse(null);
    }

    private int casingAmount;

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkCasingMin(errors, casingAmount, 4);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        if (aNBT.hasKey("packageMode")) {
            machineMode = aNBT.getInteger("packageMode");
        }
        super.loadNBTData(aNBT);
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiPackager;
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility
            .sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }
}
