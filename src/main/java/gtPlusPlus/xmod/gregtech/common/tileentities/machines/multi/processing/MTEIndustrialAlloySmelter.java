package gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.activeCoils;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.text.DecimalFormat;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.StructureKnobs;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.common.pollution.PollutionConfig;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialAlloySmelter extends MTEExtendedPowerMultiBlockBase<MTEIndustrialAlloySmelter>
    implements ISurvivalConstructable, ICasingTextureProvider {

    /** Coil heat needed for each perfect overclock */
    private static final int HEAT_PER_PERFECT_OVERCLOCK = 900;

    private int coilLevel = 0;

    private int casingAmount;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    // spotless:off
    private static final String[][] structure = {
        { "CCC", "CCC", "CCC" },
        { "HHH", "H-H", "HHH" },
        { "VVV", "V-V", "VVV" },
        { "HHH", "H-H", "HHH" },
        { "C~C", "CCC", "CCC" }, };

    public static final MachineSpec<MTEIndustrialAlloySmelter> SPEC = MachineSpec.builder(MTEIndustrialAlloySmelter.class)
        .knob(StructureKnobs.COIL)
        .speed((machine, knobs) -> (100 + 5 * (knobs.get(StructureKnobs.COIL).getTier() + 1)) / 100.0)
        // every HEAT_PER_PERFECT_OVERCLOCK of coil heat counts as one heat overclock
        .setting("gregtech.spec.industrial_alloy_smelter.heat", (machine, knobs, calculator) -> calculator.setHeatOC(true)
            .setRecipeHeat(0)
            .setMachineHeat((int) (knobs.get(StructureKnobs.COIL).getHeat() * OverclockCalculator.HEAT_OVERCLOCK_THRESHOLD / HEAT_PER_PERFECT_OVERCLOCK)))
        .parallels((machine, knobs) -> (knobs.get(StructureKnobs.COIL).getTier() + 1) * GTUtility.getTier(knobs.maxInputVoltage()))
        .build();

    // spotless:on
    private static IStructureDefinition<MTEIndustrialAlloySmelter> STRUCTURE_DEFINITION = null;

    public MTEIndustrialAlloySmelter(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialAlloySmelter(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialAlloySmelter(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_SMELTER,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_SMELTER_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_SMELTER_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_SMELTER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.InconelReinforcedCasing.getCasingTexture();
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.alloySmelterRecipes;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialAlloySmelter;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.alloy_smelter"))
            .addSpecLines(describeSpec())
            .addInfo(StatCollector.translateToLocalFormatted("GT5U.MBTT.Parallel.Base", TooltipHelper.parallelText(StatCollector.translateToLocal("gt.mbtt.formula.voltage_tier_times_coil_tier"))))
            .addSeparator()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(3, 5, 3, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("16", StatCollector.translateToLocal("GT5U.structure.heating_coil"), true)
            .addCasing("5-12", Casings.InconelReinforcedCasing.getLocalizedName(), false)
            .addCasing("8", Casings.IntegralEncasementEV.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialAlloySmelter> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialAlloySmelter>builder()
                .addShape(STRUCTURE_PIECE_MAIN, transpose(structure))
                .addElement(
                    'C',
                    buildHatchAdder(MTEIndustrialAlloySmelter.class)
                        .atLeast(InputBus, OutputBus, Maintenance, Energy, Muffler)
                        .casingIndex(Casings.InconelReinforcedCasing.textureId)
                        .hint(1)
                        .buildAndChain(
                            onElementPass(x -> ++x.casingAmount, Casings.InconelReinforcedCasing.asElement())))
                .addElement('H', activeCoils(StructureKnobs.COIL.element()))
                .addElement('V', Casings.IntegralEncasementEV.asElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 4, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 4, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        coilLevel = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 4, 0, errors)) return;
        if (getKnob(StructureKnobs.COIL) == null) {
            errors.add(StructureErrorRegistry.COIL_LEVEL_NOT_ENOUGH);
        }
        checkCasingMin(errors, casingAmount, 5);
        coilLevel = getKnob(StructureKnobs.COIL).getTier() + 1;
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    public double getSpeedBonus() {
        return 1.0D / (1.0D + 0.05D * coilLevel);
    }

    @Override
    public boolean isInputSeparationEnabled() {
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

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setDouble("speedBonus", getSpeedBonus());
    }

    private static final DecimalFormat dfNone = new DecimalFormat("#");

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            StatCollector.translateToLocal("GT5U.multiblock.speed") + ": "
                + EnumChatFormatting.WHITE
                + dfNone.format(Math.max(0, 100 / tag.getFloat("speedBonus")))
                + "%");
    }
}
