package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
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
import static gregtech.api.util.GTStructureUtility.ofCoil;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.powInt;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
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
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialCokeOven extends MTEExtendedPowerMultiBlockBase<MTEIndustrialCokeOven>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private int tier = 0;
    private int width = 0;
    private int casingAmount;
    private HeatingCoilLevel coilLevel;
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
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-coke-oven"),
                ImmutableMap.<String, Object>builder()
                    .put("base_para_t1", PARALLELS_T1)
                    .put("slice_para_t1", SLICE_PARALLELS_T1)
                    .put("base_para_t2", PARALLELS_T2)
                    .put("slice_para_t2", SLICE_PARALLELS_T2)
                    .put("eu_reduction", Math.round((1 - EU_MODIFIER) * 100))
                    .put("max_slices", MAX_LENGTH - 1)
                    .build())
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
            .addElement(
                'B',
                GTStructureChannels.HEATING_COIL
                    .use(activeCoils(ofCoil(MTEIndustrialCokeOven::setCoilLevel, MTEIndustrialCokeOven::getCoilLevel))))
            .addElement('C', ofFrame(Materials.Steel))
            .addElement('E', GTStructureChannels.COKE_OVEN_CASING.use(ofBlocksTiered((block, meta) -> {
                if (block == ModBlocks.blockCasingsMisc && meta == 2) return 0;
                if (block == ModBlocks.blockCasingsMisc && meta == 3) return 1;
                return null;
            },
                ImmutableList.of(Pair.of(ModBlocks.blockCasingsMisc, 2), Pair.of(ModBlocks.blockCasingsMisc, 3)),
                -1,
                (t, tier1) -> t.tier = tier1,
                t -> t.tier)))
            .addElement('F', onElementPass(x -> ++x.casingAmount, Casings.StructuralCokeOvenCasing.asElement()))
            .build();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int extraSlices;
        if (getCoilTier() >= HeatingCoilLevel.MAX.getTier() + 1) {
            extraSlices = GTStructureChannels.STRUCTURE_LENGTH.getValue(stackSize);
        } else {
            extraSlices = GTStructureChannels.STRUCTURE_LENGTH.getValueLimited(stackSize, 1, MAX_LENGTH);
        }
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
        int extraSlices;

        if (getCoilTier() >= HeatingCoilLevel.MAX.getTier() + 1) {
            extraSlices = GTStructureChannels.STRUCTURE_LENGTH.getValue(stackSize);
        } else {
            extraSlices = GTStructureChannels.STRUCTURE_LENGTH.getValueLimited(stackSize, 1, MAX_LENGTH);
        }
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
        tier = -1;
        width = 0;
        setCoilLevel(HeatingCoilLevel.None);

        if (!checkPiece(STRUCTURE_PIECE_FIRST, OFFSET_X_MAIN, OFFSET_Y_MAIN, OFFSET_Z_MAIN, errors)) {
            return;
        }

        if (getCoilTier() >= HeatingCoilLevel.MAX.getTier() + 1) {
            while (checkPiece(
                STRUCTURE_PIECE_NEXT,
                OFFSET_X_SLICE - (width + 1) * 2,
                OFFSET_Y_SLICE,
                OFFSET_Z_SLICE,
                errors)) {
                width++;
            }
        } else {
            while (width < MAX_LENGTH - 1 && checkPiece(
                STRUCTURE_PIECE_NEXT,
                OFFSET_X_SLICE - (width + 1) * 2,
                OFFSET_Y_SLICE,
                OFFSET_Z_SLICE,
                errors)) {
                width++;
            }
        }
        errors.clear();

        checkCasingMin(errors, casingAmount, 35);
        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (getCoilTier() < HeatingCoilLevel.UMV.getTier() + 1) {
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

    private static final Knob<Integer> OVEN_TIER = Knob.ofInt("gregtech:coke_oven_tier", 0, 1)
        .inStructure(
            GTStructureChannels.COKE_OVEN_CASING,
            tier -> new ItemStack(ModBlocks.blockCasingsMisc, 1, tier + 2));
    private static final Knob<Integer> OVEN_WIDTH = Knob.ofInt("gregtech:coke_oven_width", 0, 64);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(Knobs.COIL, () -> coilLevel)
            .add(OVEN_TIER, () -> tier)
            .add(OVEN_WIDTH, () -> width);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final HeatingCoilLevel coil = knobs.get(Knobs.COIL);
        final int coilTier = coil == null ? 0 : coil.getTier() + 1;
        final boolean isTier1 = knobs.get(OVEN_TIER) == 0;
        final int base = isTier1 ? PARALLELS_T1 : PARALLELS_T2;
        final int perSlice = isTier1 ? SLICE_PARALLELS_T1 : SLICE_PARALLELS_T2;

        return super.createCalculator(knobs).setEUtDiscount(powInt(EU_MODIFIER, coilTier))
            .setParallel(base + knobs.get(OVEN_WIDTH) * perSlice);
    }

    public double getEuModifier() {
        return powInt(EU_MODIFIER, getCoilTier());
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialCokeOven;
    }

    public void setCoilLevel(HeatingCoilLevel coilLevel) {
        this.coilLevel = coilLevel;
    }

    public int getCoilTier() {
        return this.coilLevel == null ? 0 : (int) this.coilLevel.getTier() + 1;
    }

    public HeatingCoilLevel getCoilLevel() {
        return this.coilLevel;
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
