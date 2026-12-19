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

package bartworks.common.tileentities.multis;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import bartworks.common.items.SimpleSubItemClass;
import bartworks.util.MathUtils;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.enums.TierEU;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;

@IMetaTileEntity.SkipGenerateDescription
public class MTEThoriumHighTempReactor extends MTEEnhancedMultiBlockBase<MTEThoriumHighTempReactor>
    implements ISurvivalConstructable {

    private static final int BASECASINGINDEX = 44;
    private int mCasingAmount = 0;

    private static final int HELIUM_NEEDED = 730_000;
    private static final int POWER_USAGE = (int) TierEU.RECIPE_IV / 2;
    private static final int MAX_CAPACITY = 675_000;
    private static final int MIN_CAPACITY_TO_START = 100_000;
    private static final double FUEL_CONSUMPTION_RATE = 0.005D;
    private static final double COOLANT_PER_TICK = 4800.0D;
    private static final int OPERATION_DURATION_TICKS = 648_000;
    private int heliumSupply;
    private int fuelSupply;
    private boolean emptyingMode;
    private int coolingPerTick = 0;

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final IStructureDefinition<MTEThoriumHighTempReactor> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEThoriumHighTempReactor>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose(
                new String[][] {
                    { "  BBBBBBB  ", " BBBBBBBBB ", "BBBBBBBBBBB", "BBBBBBBBBBB", "BBBBBBBBBBB", "BBBBBBBBBBB",
                        "BBBBBBBBBBB", "BBBBBBBBBBB", "BBBBBBBBBBB", " BBBBBBBBB ", "  BBBBBBB  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  ccccccc  ", " c-------c ", "c---------c", "c---------c", "c---------c", "c---------c",
                        "c---------c", "c---------c", "c---------c", " c-------c ", "  ccccccc  " },
                    { "  bbb~bbb  ", " bbbbbbbbb ", "bbbbbbbbbbb", "bbbbbbbbbbb", "bbbbbbbbbbb", "bbbbbbbbbbb",
                        "bbbbbbbbbbb", "bbbbbbbbbbb", "bbbbbbbbbbb", " bbbbbbbbb ", "  bbbbbbb  " }, }))
        .addElement('c', onElementPass(x -> x.mCasingAmount++, ofBlock(GregTechAPI.sBlockCasings3, 12)))
        .addElement(
            'b',
            ofChain(
                buildHatchAdder(MTEThoriumHighTempReactor.class).atLeast(Energy, OutputHatch, OutputBus, Maintenance)
                    .hint(1)
                    .casingIndex(BASECASINGINDEX)
                    .build(),
                onElementPass(x -> x.mCasingAmount++, ofBlock(GregTechAPI.sBlockCasings3, 12))))
        .addElement(
            'B',
            ofChain(
                buildHatchAdder(MTEThoriumHighTempReactor.class).atLeast(InputHatch, InputBus)
                    .hint(2)
                    .casingIndex(BASECASINGINDEX)
                    .build(),
                onElementPass(x -> x.mCasingAmount++, ofBlock(GregTechAPI.sBlockCasings3, 12))))
        .build();

    public MTEThoriumHighTempReactor(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    private MTEThoriumHighTempReactor(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEThoriumHighTempReactor> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.high_temperature_reactor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "thorium-high-temp-reactor"),
                ImmutableMap.<String, Object>builder()
                    .put("helium", formatNumber(HELIUM_NEEDED))
                    .put("min_pebbles", formatNumber(MIN_CAPACITY_TO_START))
                    .put("max_pebbles", formatNumber(MAX_CAPACITY))
                    .put("power_usage", formatNumber(POWER_USAGE))
                    .put("consumption", formatNumber(FUEL_CONSUMPTION_RATE * 100))
                    .put("coolant_rate", formatNumber(COOLANT_PER_TICK))
                    .put("duration", formatNumber(OPERATION_DURATION_TICKS / 20 / 60 / 60))
                    .build())
            .beginStructureBlock(11, 12, 11, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("500-531", Casings.RadiationProofMachineCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_casing"), 2)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_top_casing"), 2)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_bottom_casing"), 1)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && f.isNotFlipped();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        this.buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 5, 11, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 5, 11, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        this.mCasingAmount = 0;
        if (!this.checkPiece(STRUCTURE_PIECE_MAIN, 5, 11, 0, errors)) return;
        checkCasingMin(errors, this.mCasingAmount, 500);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
        checkHasOutputHatch(errors);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        this.heliumSupply = aNBT.getInteger("HeliumSupply");
        this.fuelSupply = aNBT.getInteger("fuelsupply");
        this.coolingPerTick = aNBT.getInteger("coolanttaking");
        this.emptyingMode = aNBT.getBoolean("EmptyMode");
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("HeliumSupply", this.heliumSupply);
        aNBT.setInteger("fuelsupply", this.fuelSupply);
        aNBT.setInteger("coolanttaking", this.coolingPerTick);
        aNBT.setBoolean("EmptyMode", this.emptyingMode);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && !this.emptyingMode) {
            if (this.heliumSupply < MTEThoriumHighTempReactor.HELIUM_NEEDED) {
                for (FluidStack fluidStack : this.getStoredFluids()) {
                    if (fluidStack
                        .isFluidEqual(MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGas, 1))) {
                        int toget = Math
                            .min(MTEThoriumHighTempReactor.HELIUM_NEEDED - this.heliumSupply, fluidStack.amount);
                        fluidStack.amount -= toget;
                        this.heliumSupply += toget;
                    }
                }
            }
            if (this.fuelSupply < MAX_CAPACITY) {
                this.startRecipeProcessing();
                for (ItemStack itemStack : this.getStoredInputs()) {
                    if (GTUtility.areStacksEqual(
                        itemStack,
                        new ItemStack(THTRMaterials.aTHTR_Materials, 1, THTRMaterials.MATERIAL_FUEL_INDEX))) {
                        int toget = Math.min(MAX_CAPACITY - this.fuelSupply, itemStack.stackSize);
                        if (toget == 0) continue;
                        itemStack.stackSize -= toget;
                        this.fuelSupply += toget;
                    }
                }
                this.endRecipeProcessing();
                this.updateSlots();
            }
        }
    }

    private double getEfficiency() {
        double base = (this.fuelSupply - MIN_CAPACITY_TO_START) / ((MAX_CAPACITY - MIN_CAPACITY_TO_START) / 10D);
        return Math.min(base * base + 1, 100D) / 100D - (this.getIdealStatus() - this.getRepairStatus()) / 10D;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        if (emptyingMode) {
            if (!(heliumSupply > 0 || fuelSupply > 0)) return CheckRecipeResultRegistry.NO_RECIPE;
            this.mEfficiency = 10000;
            this.mMaxProgresstime = 100;
        } else {
            if (this.heliumSupply < MTEThoriumHighTempReactor.HELIUM_NEEDED || this.fuelSupply < MIN_CAPACITY_TO_START)
                return CheckRecipeResultRegistry.NO_RECIPE;

            double efficiency = getEfficiency();
            if (efficiency <= 0.0) return CheckRecipeResultRegistry.NO_RECIPE;

            int toReduce = MathUtils.floorInt(this.fuelSupply * FUEL_CONSUMPTION_RATE * efficiency);

            final int originalToReduce = toReduce;
            int burnedBalls = toReduce / 64;
            if (burnedBalls > 0) toReduce -= burnedBalls * 64;

            int meta = THTRMaterials.MATERIAL_USED_FUEL_INDEX;

            ItemStack[] toOutput = { new ItemStack(THTRMaterials.aTHTR_Materials, burnedBalls, meta),
                new ItemStack(THTRMaterials.aTHTR_Materials, toReduce, meta + 1) };
            if (!this.canOutputAll(toOutput)) return CheckRecipeResultRegistry.NO_RECIPE;

            this.fuelSupply -= originalToReduce;
            this.mOutputItems = toOutput;

            this.coolingPerTick = (int) (COOLANT_PER_TICK * efficiency);
            this.mEfficiency = (int) (efficiency * 10000.0);
            this.mEUt = -POWER_USAGE;
            this.mMaxProgresstime = OPERATION_DURATION_TICKS;
        }
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {

        if (this.emptyingMode) {
            this.addOutputPartial(
                MaterialLibAPI.getFluidStack(Materials.Helium, FluidShapes.fluidGas, this.heliumSupply));
            this.addOutputPartial(
                new ItemStack(THTRMaterials.aTHTR_Materials, this.fuelSupply, THTRMaterials.MATERIAL_FUEL_INDEX));
            this.heliumSupply = 0;
            this.fuelSupply = 0;
            this.updateSlots();
            return true;
        }

        if (!super.onRunningTick(aStack)) return false;

        int takecoolant = this.coolingPerTick;
        int drainedamount = 0;

        for (MTEHatchInput tHatch : validMTEList(mInputHatches)) {
            FluidStack tLiquid = tHatch.getFluid();
            if (tLiquid != null && tLiquid.isFluidEqual(GTModHandler.getIC2Coolant(1))) {
                FluidStack drained = tHatch.drain(takecoolant, true);
                takecoolant -= drained.amount;
                drainedamount += drained.amount;
                if (takecoolant <= 0) break;
            }
        }

        if (drainedamount > 0) this.addOutputPartial(FluidRegistry.getFluidStack("ic2hotcoolant", drainedamount));

        this.updateSlots();

        return true;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEThoriumHighTempReactor(this.mName);
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(
            new ChatComponentTranslation(
                "BW.infoData.thtr.progress",
                new ChatComponentNumber(this.mProgresstime / 20),
                new ChatComponentNumber(this.mMaxProgresstime / 20)));
        info.add(
            new ChatComponentTranslation(
                "BW.infoData.thtr.triso_pebbles",
                new ChatComponentNumber(this.fuelSupply),
                new ChatComponentNumber(this.fuelSupply)));
        info.add(
            new ChatComponentTranslation(
                "BW.infoData.htr.helium_level",
                new ChatComponentFluid(this.heliumSupply),
                new ChatComponentFluid(MTEThoriumHighTempReactor.HELIUM_NEEDED)));
        info.add(
            new ChatComponentTranslation(
                "BW.infoData.thtr.coolant",
                new ChatComponentFluid(this.mProgresstime == 0 ? 0 : this.coolingPerTick)));
        info.add(
            new ChatComponentTranslation(
                "BW.infoData.htr.problems",
                new ChatComponentNumber(this.getIdealStatus() - this.getRepairStatus())));
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int aColorIndex, boolean aActive, boolean aRedstone) {
        if (side == facing) {
            if (aActive) return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(MTEThoriumHighTempReactor.BASECASINGINDEX),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(MTEThoriumHighTempReactor.BASECASINGINDEX),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_HEAT_EXCHANGER_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { Textures.BlockIcons.getCasingTextureForId(MTEThoriumHighTempReactor.BASECASINGINDEX) };
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (this.mMaxProgresstime > 0) {
            GTUtility.sendChatTrans(aPlayer, "BW.chat.thtr.cannot_change_mode");
            return;
        }
        this.emptyingMode = !this.emptyingMode;
        GTUtility.sendChatTrans(
            aPlayer,
            this.emptyingMode ? "BW.chat.thtr.running_in.emptying" : "BW.chat.thtr.running_in.normal");
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    public static class THTRMaterials {

        public static final SimpleSubItemClass aTHTR_Materials = new SimpleSubItemClass(
            "BISOPelletCompound", // 0
            "BISOPelletBall", // 1
            "TRISOPelletCompound", // 2
            "TRISOPelletBall", // 3
            "TRISOPellet", // 4
            "BurnedOutTRISOPelletBall", // 5
            "BurnedOutTRISOPellet" // 6
        );
        public static final int MATERIAL_FUEL_INDEX = 4;
        public static final int MATERIAL_USED_FUEL_INDEX = 5;

        public static void registeraTHR_Materials() {
            GameRegistry.registerItem(MTEThoriumHighTempReactor.THTRMaterials.aTHTR_Materials, "bw.THTRMaterials");
        }
    }
}
