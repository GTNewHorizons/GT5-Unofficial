package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.MultiAmpEnergy;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.powInt;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialCokeOven extends MTEExtendedPowerMultiBlockBase<MTEIndustrialCokeOven>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int casingAmount;
    private static final int MAX_LENGTH = 16;
    private static final double EU_MODIFIER = 0.98D;
    private static final int PARALLELS_T1 = 16;
    private static final int PARALLELS_T2 = 32;
    private static final int SLICE_PARALLELS_T1 = 8;
    private static final int SLICE_PARALLELS_T2 = 16;

    private static final int OFFSET_X_MAIN = 1;
    private static final int OFFSET_Y_MAIN = 5;
    private static final int OFFSET_Z_MAIN = 1;

    private static final int OFFSET_X_SLICE = -1;
    private static final int OFFSET_Y_SLICE = 5;
    private static final int OFFSET_Z_SLICE = 1;
    private static final String STRUCTURE_PIECE_FIRST = "main";
    private static final String STRUCTURE_PIECE_NEXT = "slice";

    private static final Knob<Integer> OVEN_TIER = Knob
        .ofInt("gregtech:coke_oven_tier", 0, 1, tier -> createCasing(tier).getDisplayName())
        .inStructure(GTStructureChannels.COKE_OVEN_CASING, MTEIndustrialCokeOven::createCasing);
    // the hologram and the planner stop at 64 extra slices with Eternal Coils
    private static final Knob<Integer> OVEN_WIDTH = Knob.ofInt("gregtech:coke_oven_width", 0, 64)
        .upTo(Knobs.COIL, coil -> isCoilUnlimited(coil) ? 64 : MAX_LENGTH - 1);
    // built on first use, because GT++ can create the casing blocks of ModBlocks after this class loads
    private static final Supplier<IStructureDefinition<MTEIndustrialCokeOven>> STRUCTURE_DEFINITION = Suppliers
        .memoize(MTEIndustrialCokeOven::createStructureDefinition);
    public static final MachineSpec<MTEIndustrialCokeOven> SPEC = MachineSpec.builder(MTEIndustrialCokeOven.class)
        .knob(Knobs.COIL)
        .knob(OVEN_TIER)
        .knob(OVEN_WIDTH)
        .euDiscountPerTier(Knobs.COIL, EU_MODIFIER)
        .when(
            OVEN_TIER,
            0,
            stats -> stats.parallels(PARALLELS_T1)
                .parallelsPerUnit(OVEN_WIDTH, SLICE_PARALLELS_T1))
        .when(
            OVEN_TIER,
            1,
            stats -> stats.parallels(PARALLELS_T2)
                .parallelsPerUnit(OVEN_WIDTH, SLICE_PARALLELS_T2))
        .build();

    public MTEIndustrialCokeOven(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialCokeOven(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialCokeOven(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.industrial_coke_oven"))
            .addSpecLines(describeSpec())
            .addMarkdown(new ResourceLocation("gregtech", "industrial-coke-oven"))
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginVariableStructureBlock(6, 36, 7, 7, 5, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_left_center_2nd_layer"))
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_structural_casing_on_base"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_structural_casing_on_base"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_structural_casing_on_base"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_structural_casing_on_base"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_structural_casing_on_base"), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Base"))
            .addCasing("35-48", Casings.StructuralCokeOvenCasing.getLocalizedName(), false)
            .addCasing("10", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("8", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("8", StatCollector.translateToLocal("gt.mbtt.structure.heat_resistant_proof_coke_oven_casing"), true)
            .addCasing("7", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Structure.Slice"))
            .addCasing("19", Casings.StructuralCokeOvenCasing.getLocalizedName(), false)
            .addCasing("10", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Steel), false)
            .addCasing("8", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("5", StatCollector.translateToLocal("gt.mbtt.structure.heat_resistant_proof_coke_oven_casing"), true)
            .addCasing("3", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.STRUCTURE_LENGTH)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialCokeOven> getStructureDefinition() {
        return STRUCTURE_DEFINITION.get();
    }

    private static IStructureDefinition<MTEIndustrialCokeOven> createStructureDefinition() {
        return StructureDefinition.<MTEIndustrialCokeOven>builder()
            .addShape(
                STRUCTURE_PIECE_FIRST,
                new String[][] { { "      ", "   C  ", "   C  ", "   C  ", "   C  ", "   C  ", "   DDD" },
                    { "      ", "   E  ", "  DBD ", " DDBD ", "DDDBD ", "D~DBD ", "DDDDDD" },
                    { " AAA  ", " A A  ", " AD D ", " AE E ", "D E E ", "D E E ", "DDDDDD" },
                    { "      ", "   E  ", "  DBD ", " DDBD ", "DDDBD ", "DDDBD ", "DDDDDD" },
                    { "      ", "   C  ", "   C  ", "   C  ", "   C  ", "   C  ", "   DDD" } })
            .addShape(
                STRUCTURE_PIECE_NEXT,
                new String[][] { { "    ", " C  ", " C  ", " C  ", " C  ", " C  ", "  FF" },
                    { "    ", " E  ", " BF ", " BF ", " BF ", " BF ", "  FF" },
                    { "AA  ", " A  ", "  F ", "  E ", "  E ", "  E ", "  FF" },
                    { "    ", " E  ", " BF ", " BF ", " BF ", " BF ", "  FF" },
                    { "    ", " C  ", " C  ", " C  ", " C  ", " C  ", "  FF" } })
            .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), 1, 16)
            .addElement(
                'D',
                buildHatchAdder(MTEIndustrialCokeOven.class)
                    .atLeast(
                        InputBus,
                        OutputBus,
                        InputHatch,
                        OutputHatch,
                        Maintenance,
                        Energy.or(MultiAmpEnergy),
                        Muffler)
                    .casingIndex(Casings.StructuralCokeOvenCasing.textureId)
                    .hint(1)
                    .buildAndChain(onElementPass(x -> ++x.casingAmount, Casings.StructuralCokeOvenCasing.asElement())))
            .addElement('A', Casings.SteelPipeCasing.asElement())
            .addElement('B', activeCoils(Knobs.COIL.element()))
            .addElement('C', ofFrame(Materials.Steel))
            .addElement('E', OVEN_TIER.element())
            .addElement('F', onElementPass(x -> ++x.casingAmount, Casings.StructuralCokeOvenCasing.asElement()))
            .build();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        final int extraSlices = GTStructureChannels.STRUCTURE_LENGTH
            .getValueLimited(stackSize, 1, OVEN_WIDTH.maxValue(this) + 1);
        buildPiece(STRUCTURE_PIECE_FIRST, stackSize, hintsOnly, OFFSET_X_MAIN, OFFSET_Y_MAIN, OFFSET_Z_MAIN);
        for (int i = 1; i < extraSlices; i++) {
            buildPiece(
                STRUCTURE_PIECE_NEXT,
                stackSize,
                hintsOnly,
                OFFSET_X_SLICE - (i * 2),
                OFFSET_Y_SLICE,
                OFFSET_Z_SLICE);
        }
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        final int extraSlices = GTStructureChannels.STRUCTURE_LENGTH
            .getValueLimited(stackSize, 1, OVEN_WIDTH.maxValue(this) + 1);
        int built = 0, temp;

        temp = survivalBuildPiece(
            STRUCTURE_PIECE_FIRST,
            stackSize,
            OFFSET_X_MAIN,
            OFFSET_Y_MAIN,
            OFFSET_Z_MAIN,
            elementBudget - built,
            env,
            false,
            true);
        if (temp > -1) built += temp;
        if (elementBudget - built <= 0) return built;

        for (int i = 1; i < extraSlices; i++) {
            temp = survivalBuildPiece(
                STRUCTURE_PIECE_NEXT,
                stackSize,
                OFFSET_X_SLICE - (i * 2),
                OFFSET_Y_SLICE,
                OFFSET_Z_SLICE,
                elementBudget - built,
                env,
                false,
                true);
            if (temp > -1) built += temp;
            if (elementBudget - built <= 0) return built;
        }

        return built == 0 ? -1 : built;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        if (!checkPiece(STRUCTURE_PIECE_FIRST, OFFSET_X_MAIN, OFFSET_Y_MAIN, OFFSET_Z_MAIN, errors)) {
            return;
        }

        final int maxWidth = OVEN_WIDTH.maxValue(this);
        int width = 0;
        while (width < maxWidth && checkPiece(
            STRUCTURE_PIECE_NEXT,
            OFFSET_X_SLICE - (width + 1) * 2,
            OFFSET_Y_SLICE,
            OFFSET_Z_SLICE,
            errors)) {
            width++;
        }
        setKnob(OVEN_WIDTH, width);
        errors.clear();

        checkCasingMin(errors, casingAmount, 35);
        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (getCoilTier() <= HeatingCoilLevel.UMV.getTier()) {
                errors.add(StructureErrorRegistry.EXOTIC_HATCH_INSUFFICIENT_COIL_TIER);
            }
        } else {
            checkHasEnergyHatch(errors);
        }
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasAnyInput(errors);
        checkHasAnyOutput(errors);
    }

    @Override
    protected SoundResource getProcessStartSound() {
        return SoundResource.GTCEU_OP_CLICK;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_FIRE;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.oMCACokeOven,
            TexturesGtBlock.oMCACokeOvenGlow,
            TexturesGtBlock.oMCACokeOvenActive,
            TexturesGtBlock.oMCACokeOvenActiveGlow);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.StructuralCokeOvenCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.industrialCokeOvenRecipes;
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialCokeOven;
    }

    /** Returns 0 without a coil, and 1 for the LV coil. */
    private int getCoilTier() {
        final HeatingCoilLevel coil = getKnob(Knobs.COIL);
        return coil == null ? 0 : (int) coil.getTier() + 1;
    }

    private static boolean isCoilUnlimited(@Nullable HeatingCoilLevel coil) {
        return coil != null && coil.getTier() >= HeatingCoilLevel.MAX.getTier();
    }

    private static ItemStack createCasing(int ovenTier) {
        return new ItemStack(ModBlocks.blockCasingsMisc, 1, ovenTier + 2);
    }

    public double euModifier(int coilTier) {
        return powInt(EU_MODIFIER, coilTier);
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("coilTier", getCoilTier());
        tag.setInteger("parallels", getMaxParallelRecipes());
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            StatCollector.translateToLocal("GT5U.multiblock.coilLevel") + ": "
                + EnumChatFormatting.WHITE
                + Math.max(0, tag.getInteger("coilTier")));
        list.add(
            StatCollector.translateToLocal("GT5U.multiblock.euModifier") + ": "
                + EnumChatFormatting.WHITE
                + formatNumber(euModifier(tag.getInteger("coilTier")) * 100)
                + "%");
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
