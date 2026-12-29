package gtnhlanth.common.tileentity;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.getFluidUnit;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_OIL_CRACKER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase.BeamHatchElement.BeamlineInput;
import static gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase.BeamHatchElement.BeamlineOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TickTime;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.scanner.ChatComponentFluidUnit;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.SimpleShutDownReason;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.multi.beamcrafting.MTEBeamMultiBase;
import gtnhlanth.common.beamline.BeamInformation;
import gtnhlanth.common.beamline.BeamLinePacket;
import gtnhlanth.common.beamline.Particle;
import gtnhlanth.common.hatch.MTEHatchInputBeamline;
import gtnhlanth.common.hatch.MTEHatchOutputBeamline;
import gtnhlanth.common.register.LanthItemList;
import gtnhlanth.common.tileentity.recipe.beamline.BeamlineRecipeLoader;
import gtnhlanth.util.Util;

@IMetaTileEntity.SkipGenerateDescription
public class MTELINAC extends MTEBeamMultiBase<MTELINAC> implements ISurvivalConstructable, ICasingTextureProvider {

    private static final IStructureDefinition<MTELINAC> STRUCTURE_DEFINITION;

    protected static final String STRUCTURE_PIECE_BASE = "base";
    protected static final String STRUCTURE_PIECE_LAYER = "layer";
    protected static final String STRUCTURE_PIECE_END = "end"; // Coolant temperature

    private static final int ShieldedAccCasingTextureID = Casings.ShieldedAcceleratorCasing.getTextureId();

    private int glassTier = -1;
    private int machineTemp = 0;
    private int length;

    private float outputEnergy;
    private int outputParticleID;
    private int outputRate;
    private float outputFocus;

    /*
     * g: Grate Machine Casing b: Borosilicate glass c: Shielded accelerator casing v: Vacuum k: Shielded glass d:
     * Coolant Delivery casing y: Superconducting coil
     */

    static {
        STRUCTURE_DEFINITION = StructureDefinition.<MTELINAC>builder()
            .addShape(
                STRUCTURE_PIECE_BASE,
                new String[][] { { "ggggggg", "gbbbbbg", "gbbbbbg", "gbbibbg", "gbbbbbg", "gbbbbbg", "ggg~ggg" },
                    { "ggggggg", "gcccccg", "gcccccg", "gcc-ccg", "gcccccg", "gcccccg", "ggggggg" },
                    { "ccccccc", "cvvvvvc", "kvvvvvk", "kvv-vvk", "kvvvvvk", "cvvvvvc", "jcccccj" },
                    { "cckkkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "jcccccj" },
                    { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "jcccccj" },
                    { "cckkkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "jcccccj" },
                    { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "jcccccj" },
                    { "cckhkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "jcccccj" }, })
            .addShape(
                STRUCTURE_PIECE_LAYER,
                new String[][] { { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "ccccccc" },
                    { "cckkkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "ccccccc" } })
            .addShape(
                STRUCTURE_PIECE_END,
                new String[][] { { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "ccccccc" },
                    { "cckhkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "ccccccc" },
                    { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "ccccccc" },
                    { "cckkkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "ccccccc" },
                    { "cckkkcc", "cdvvvdc", "kvvvvvk", "kdv-vdk", "kvvvvvk", "cdvvvdc", "ccccccc" },
                    { "cckkkcc", "cdddddc", "kdyyydk", "kdy-ydk", "kdyyydk", "cdddddc", "ccccccc" },
                    { "ccccccc", "cvvvvvc", "kvvvvvk", "kvv-vvk", "kvvvvvk", "cvvvvvc", "ccccccc" },
                    { "ccccccc", "ccccccc", "ccccccc", "ccc-ccc", "ccccccc", "ccccccc", "ccccccc" },
                    { "ccccccc", "cbbbbbc", "cbbbbbc", "cbbobbc", "cbbbbbc", "cbbbbbc", "ccccccc" } })
            .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), 19, 83)
            .addElement('c', Casings.ShieldedAcceleratorCasing.asElement())
            .addElement('g', Casings.GrateMachineCasing.asElement())
            .addElement('b', chainAllGlasses(-1, (te, t) -> te.glassTier = t, te -> te.glassTier))
            .addElement(
                'i',
                buildHatchAdder(MTELINAC.class).atLeast(BeamlineInput)
                    .casingIndex(ShieldedAccCasingTextureID)
                    .hint(1)
                    .exclusive()
                    .build())
            .addElement(
                'o',
                buildHatchAdder(MTELINAC.class).atLeast(BeamlineOutput)
                    .casingIndex(ShieldedAccCasingTextureID)
                    .hint(4)
                    .exclusive()
                    .build())
            .addElement('v', ofBlock(LanthItemList.ELECTRODE_CASING, 0))
            .addElement('k', ofBlock(LanthItemList.SHIELDED_ACCELERATOR_GLASS, 0))
            .addElement('d', ofBlock(LanthItemList.COOLANT_DELIVERY_CASING, 0))
            .addElement('y', Casings.SuperconductingCoilBlock.asElement())
            .addElement(
                'h',
                buildHatchAdder(MTELINAC.class).atLeast(InputHatch, OutputHatch)
                    .casingIndex(ShieldedAccCasingTextureID)
                    .hint(2)
                    .build())
            .addElement(
                'j',
                buildHatchAdder(MTELINAC.class).atLeast(Maintenance, Energy)
                    .casingIndex(ShieldedAccCasingTextureID)
                    .hint(3)
                    .buildAndChain(Casings.ShieldedAcceleratorCasing.asElement()))
            .build();
    }

    public MTELINAC(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
        this.hasMaintenanceChecks = true;
    }

    public MTELINAC(String name) {
        super(name);
        this.hasMaintenanceChecks = true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity te) {
        return new MTELINAC(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final Map<String, Object> tooltipVars = Map.of("fluidUnit", getFluidUnit());
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gtnhlanth.tt.linac.machinetype"))
            .addMarkdown(new ResourceLocation("gregtech", "beam/linac"), tooltipVars)
            .beginVariableStructureBlock(7, 7, 7, 7, 19, 83, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("325-1285", Casings.ShieldedAcceleratorCasing.getLocalizedName(), false)
            .addCasing("148-852", LanthItemList.COOLANT_DELIVERY_CASING.getLocalizedName(), false)
            .addCasing("156-732", LanthItemList.ELECTRODE_CASING.getLocalizedName(), false)
            .addCasing("127-703", LanthItemList.SHIELDED_ACCELERATOR_GLASS.getLocalizedName(), false)
            .addCasing("56-312", Casings.SuperconductingCoilBlock.getLocalizedName(), false)
            .addCasing("48", StatCollector.translateToLocalFormatted("gt.mbtt.structure.min_tiered_glass", GTValues.VN[VoltageIndex.LuV]), false)
            .addCasing("47", Casings.GrateMachineCasing.getLocalizedName(), false)
            .addMiscHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.hatch.beaminput"), StatCollector.translateToLocal("gt.mbtt.structure.front_center_casing"), 1)
            .addMiscHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.hatch.beamoutput"), StatCollector.translateToLocal("gt.mbtt.structure.back_center_casing"), 4)
            .addEnergyHatch("1-2", StatCollector.translateToLocal("gtnhlanth.tt.linac.structure.hatch_pos"), 3)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.linac.structure.hatch_pos"), 3)
            .addInputHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.linac.structure.input_hatch_pos"), 2)
            .addOutputHatch("1", StatCollector.translateToLocal("gtnhlanth.tt.linac.structure.output_hatch_pos"), 2)
            .addAir(StatCollector.translateToLocal("gt.mbtt.structure.interior"))
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.STRUCTURE_LENGTH)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @NotNull
    @Override
    public CheckRecipeResult checkProcessing() {
        ArrayList<FluidStack> tFluidInputs = this.getStoredFluids();
        if (tFluidInputs.isEmpty()) {
            this.doRandomMaintenanceDamage(); // Penalise letting coolant run dry
            this.stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.nocoolant"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        FluidStack fluidCoolant = tFluidInputs.get(0);

        BeamInformation inputInfo = this.getInputInformation();
        if (inputInfo == null) return CheckRecipeResultRegistry.NO_RECIPE;

        float inputEnergy = inputInfo.getEnergy();
        int inputParticleID = inputInfo.getParticleId();
        Particle inputParticle = Particle.getParticleFromId(inputParticleID);
        float inputFocus = inputInfo.getFocus();
        int inputRate = inputInfo.getRate();
        if (inputEnergy == 0) return CheckRecipeResultRegistry.NO_RECIPE;

        if (!inputParticle.canAccelerate()) {
            stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.noaccel"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        this.machineTemp = Util.coolantFluidTemperature(fluidCoolant); // Used for tricorder too
        float tempFactor = calculateTemperatureFactor(this.machineTemp);

        this.mEfficiency = (10000 - (this.getIdealStatus() - this.getRepairStatus()) * 1000);
        this.mEfficiencyIncrease = 10000;
        this.mMaxProgresstime = TickTime.SECOND;
        this.lEUt = (int) ((this.mEnergyHatches.size() == 1) ? -GTValues.VP[(int) this.getInputVoltageTier()]
            : (int) (-this.getMaxInputAmps() * GTValues.VP[(int) this.getInputVoltageTier()]));

        // 1A of full power if one energy hatch, 4A if two
        long voltage = (this.mEnergyHatches.size() == 1) ? this.getMaxInputVoltage() : this.getMaxInputPower();
        float machineEnergy = (float) Math.max((this.length - 1) / 4.0 * Math.pow(voltage, 1.0 / 3.0), 50);
        inputEnergy = Math.min(inputEnergy, 7500); // Does not scale past 7500 keV, prevents double LINAC issue
        this.outputEnergy = (float) Math.pow(10, 1 + inputEnergy / inputParticle.maxSourceEnergy()) * machineEnergy;

        this.outputParticleID = inputParticleID;

        float machineFocus = ((-0.9f) * (this.length - 1) * tempFactor) + 110;
        machineFocus = Math.min(Math.max(machineFocus, 5), 90);
        this.outputFocus = (inputFocus > machineFocus) ? ((inputFocus + machineFocus) / 2)
            : inputFocus * (machineFocus / 100);

        this.outputRate = inputRate;

        final int fluidConsumed = 1000 * (this.length);
        if (Util.coolantFluidCheck(fluidCoolant, fluidConsumed)) {
            this.stopMachine(SimpleShutDownReason.ofCritical("gtnhlanth.inscoolant"));
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        Fluid fluidOutput = BeamlineRecipeLoader.coolantMap.get(
            fluidCoolant.getFluid()
                .getName());
        if (Objects.isNull(fluidOutput)) return CheckRecipeResultRegistry.NO_RECIPE;

        fluidCoolant.amount -= fluidConsumed;
        FluidStack fluidOutputStack = new FluidStack(fluidOutput, fluidConsumed);
        this.addFluidOutputs(new FluidStack[] { fluidOutputStack });

        outputPacketAfterRecipe();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private void outputPacketAfterRecipe() {
        if (!mOutputBeamline.isEmpty()) {
            BeamLinePacket packet = new BeamLinePacket(
                new BeamInformation(outputEnergy, outputRate, outputParticleID, outputFocus));

            for (MTEHatchOutputBeamline o : mOutputBeamline) {
                o.dataPacket = packet;
            }
        }
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        outputFocus = 0;
        outputEnergy = 0;
        outputParticleID = 0;
        outputRate = 0;
        machineTemp = 0;
        super.stopMachine(reason);
    }

    @Nullable
    private BeamInformation getInputInformation() {
        for (MTEHatchInputBeamline in : this.mInputBeamline) {
            if (in.dataPacket == null) return new BeamInformation(0, 0, 0, 0);
            return in.dataPacket.getContent();
        }
        return null;
    }

    private static float calculateTemperatureFactor(int fluidTemp) {
        return (float) Math.pow(1.1, 0.2 * fluidTemp);
    }

    @Override
    public void checkMachine(IGregTechTileEntity mte, ItemStack stack, List<StructureError> errors) {
        this.outputEnergy = 0;
        this.outputRate = 0;
        this.outputParticleID = 0;
        this.outputFocus = 0;

        this.glassTier = -1;

        length = 8; // Base piece length

        if (!checkPiece(STRUCTURE_PIECE_BASE, 3, 6, 0, errors)) return;

        while (length < 128) {
            if (!checkPiece(STRUCTURE_PIECE_LAYER, 3, 6, -length, errors)) {
                errors.clear();
                if (!checkPiece(STRUCTURE_PIECE_END, 3, 6, -length, errors)) {
                    return;
                }
                break;
            }
            length += 2;
        }

        length += 9;

        checkHatchMax(errors, Energy, 2);
        checkHasMaintenanceHatch(errors);

        if (glassTier < VoltageIndex.LuV) {
            errors.add(StructureErrors.glassTierNotEnough(VoltageIndex.LuV));
        }
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_BASE, stackSize, hintsOnly, 3, 6, 0);

        int channelValue = GTStructureChannels.STRUCTURE_LENGTH.getValueClamped(stackSize, 1, 83);
        int totalLength = (channelValue <= 19) ? 19 : channelValue;
        if ((totalLength & 1) == 0) {
            totalLength++; // Otherwise you get gaps at the end
        }
        int lLength = totalLength - 11;

        for (int i = -8; i > -lLength - 1; i -= 2) {
            buildPiece(STRUCTURE_PIECE_LAYER, stackSize, hintsOnly, 3, 6, i);
        }

        buildPiece(STRUCTURE_PIECE_END, stackSize, hintsOnly, 3, 6, -(lLength + 2));
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        elementBudget = 200;

        if (this.mMachine) return -1;

        int build = survivalBuildPiece(STRUCTURE_PIECE_BASE, stackSize, 3, 6, 0, elementBudget, env, false, true);
        if (build >= 0) return build; // Incomplete

        int channelValue = GTStructureChannels.STRUCTURE_LENGTH.getValueClamped(stackSize, 1, 83);
        int totalLength = (channelValue <= 19) ? 19 : channelValue;
        if ((totalLength & 1) == 0) {
            totalLength++; // Otherwise you get gaps at the end
        }
        int lLength = totalLength - 11;

        for (int i = -8; i > -lLength - 1; i -= 2) {
            build = survivalBuildPiece(STRUCTURE_PIECE_LAYER, stackSize, 3, 6, i, elementBudget, env, false, true);
            if (build >= 0) return build;
        }

        return survivalBuildPiece(
            STRUCTURE_PIECE_END,
            stackSize,
            3,
            6,
            -(lLength + 2),
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_OIL_CRACKER,
            OVERLAY_FRONT_OIL_CRACKER_GLOW,
            OVERLAY_FRONT_OIL_CRACKER_ACTIVE,
            OVERLAY_FRONT_OIL_CRACKER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.RobustTungstenSteelMachineCasing.getCasingTexture();
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatchEnergy tHatch : mEnergyHatches) {
            if (tHatch.isValid()) {
                storedEnergy += tHatch.getBaseMetaTileEntity()
                    .getStoredEU();
                maxEnergy += tHatch.getBaseMetaTileEntity()
                    .getEUCapacity();
            }
        }

        BeamInformation information = this.getInputInformation();
        if (information == null) {
            information = new BeamInformation(0, 0, 0, 0);
        }

        // from super()
        /* 1 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.Progress.fmt.s",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 2 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 3 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.usage.fmt",
                new ChatComponentNumber(getActualEnergyUsage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        /* 4 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.mei.fmt.xA",
                new ChatComponentNumber(getMaxInputVoltage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(getMaxInputAmps())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentText(VN[GTUtility.getTier(getMaxInputVoltage())])
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 5 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.problems.efficiency.fmt",
                new ChatComponentNumber(getIdealStatus() - getRepairStatus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)),
                new ChatComponentNumber(mEfficiency / 100.0F).appendText(" %")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        /* 6 Pollution not included */
        // Beamline-specific
        info.add(new ChatComponentTranslation("beamline.info.hdr"));
        info.add(
            new ChatComponentTranslation(
                "beamline.temperature.fmt",
                new ChatComponentNumber(machineTemp)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.coolusage.fmt",
                ChatComponentFluidUnit.amount(1000L * length, EnumChatFormatting.AQUA)));
        info.add(new ChatComponentTranslation("beamline.in_pre.hdr"));
        info.add(
            Particle.getParticleFromId(information.getParticleId())
                .getInfoComponent());
        info.add(
            new ChatComponentTranslation(
                "beamline.energy.keV.fmt",
                new ChatComponentNumber(information.getEnergy())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.focus.fmt",
                new ChatComponentNumber(information.getFocus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "beamline.amount.fmt",
                new ChatComponentNumber(information.getRate())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.LIGHT_PURPLE))));
        info.add(new ChatComponentTranslation("beamline.out_pre.hdr"));
        info.add(
            Particle.getParticleFromId(this.outputParticleID)
                .getInfoComponent());
        info.add(
            new ChatComponentTranslation(
                "beamline.energy.keV.fmt",
                new ChatComponentNumber(this.outputEnergy)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.DARK_RED))));
        info.add(
            new ChatComponentTranslation(
                "beamline.focus.fmt",
                new ChatComponentNumber(this.outputFocus)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.BLUE))));
        info.add(
            new ChatComponentTranslation(
                "beamline.amount.fmt",
                new ChatComponentNumber(this.outputRate)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.LIGHT_PURPLE))));
    }

    @Override
    public IStructureDefinition<MTELINAC> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    private String createFocusText(String text) {
        return String.format("%s%s%s", EnumChatFormatting.RED, text, EnumChatFormatting.GRAY);
    }

    private String createEnergyText(String text) {
        return String.format("%s%s%s", EnumChatFormatting.BLUE, text, EnumChatFormatting.GRAY);
    }

    private String coolantLine(String coolant, int kelvin) {
        return "  " + EnumChatFormatting.AQUA
            + coolant
            + EnumChatFormatting.GRAY
            + " : "
            + EnumChatFormatting.GOLD
            + kelvin
            + "K";
    }
}
