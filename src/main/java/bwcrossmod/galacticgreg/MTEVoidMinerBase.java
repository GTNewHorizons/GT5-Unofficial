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

package bwcrossmod.galacticgreg;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.utils.item.ItemStackHandler;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizons.modularui.api.math.Alignment;
import com.gtnewhorizons.modularui.common.widget.DynamicPositionedColumn;
import com.gtnewhorizons.modularui.common.widget.SlotWidget;
import com.gtnewhorizons.modularui.common.widget.TextWidget;

import galacticgreg.api.ModDimensionDef;
import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.spec.MachineSpec;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.MTEVoidMinerBaseGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.tileentities.machines.multi.MTEDrillerBase;
import gtneioreplugin.util.DimensionHelper;

public abstract class MTEVoidMinerBase<T extends MTEVoidMinerBase<T>> extends MTEEnhancedMultiBlockBase<T>
    implements ISurvivalConstructable, IDataCopyable {

    public static final String COPIED_DATA_IDENTIFIER = "voidMiner";

    private static final int MIN_TIER_OFFSET = 5;
    private static final int BASE_ORE_OUTPUT_PER_SECOND = 2;
    private static final int BATCH_MULTIPLIER = 16;
    private static final int RECIPE_DURATION_TICKS = 10;
    private static final int NEON_BOOST = 4;
    private static final int KRYPTON_BOOST = 8;
    private static final int XENON_BOOST = 16;
    private static final int OGANESSON_BOOST = 64;
    private static final int NOBLE_GAS_CONSUMPTION_PER_TIER = 2;
    private static final int NO_GAS = 0;

    // the knob value of gas i of `VoidMinerUtility.NOBLE_GASSES` is i + 1
    private static final Knob<Integer> BOOST_GAS = Knob
        .ofInt("bartworks:void_miner_gas", NO_GAS, 4, MTEVoidMinerBase::readGasName);
    public static final MachineSpec<?> SPEC = MachineSpec.<MTEVoidMinerBase<?>>machineBuilder(MTEVoidMinerBase.class)
        .knob(BOOST_GAS, machine -> machine.boostGas)
        .noOverclocks()
        .when(BOOST_GAS, NO_GAS, stats -> stats.parallels((machine, knobs) -> machine.TIER_MULTIPLIER))
        .when(BOOST_GAS, 1, stats -> stats.parallels((machine, knobs) -> machine.TIER_MULTIPLIER * NEON_BOOST))
        .when(BOOST_GAS, 2, stats -> stats.parallels((machine, knobs) -> machine.TIER_MULTIPLIER * KRYPTON_BOOST))
        .when(BOOST_GAS, 3, stats -> stats.parallels((machine, knobs) -> machine.TIER_MULTIPLIER * XENON_BOOST))
        .when(BOOST_GAS, 4, stats -> stats.parallels((machine, knobs) -> machine.TIER_MULTIPLIER * OGANESSON_BOOST))
        .build();

    private ModDimensionDef dimensionDef;
    private boolean canVoidMine = true;
    public VoidMinerUtility.DropMap dropMap = null;
    public VoidMinerUtility.DropMap extraDropMap = null;
    protected int casingTextureIndex;
    private float totalWeight;

    private int multiplier = 1;
    private int boostGas = NO_GAS;
    protected final byte TIER_MULTIPLIER;

    public ItemStackHandler selected = new ItemStackHandler();
    public boolean blacklist = false;

    public MTEVoidMinerBase(int aID, String aName, String aNameRegional, int tier) {
        super(aID, aName, aNameRegional);
        this.TIER_MULTIPLIER = (byte) Math.max(tier, 1);
        casingTextureIndex = getControllerTextureIndex();
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setBoolean("mBlacklist", this.blacklist);
        aNBT.setTag("selected", selected.serializeNBT());
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        this.blacklist = aNBT.getBoolean("mBlacklist");
        this.selected.deserializeNBT(aNBT.getCompoundTag("selected"));
    }

    public MTEVoidMinerBase(String aName, int tier) {
        super(aName);
        this.TIER_MULTIPLIER = (byte) tier;
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        if (!canVoidMine) {
            this.stopMachine(ShutDownReasonRegistry.NONE);
            return SimpleCheckRecipeResult.ofFailurePersistOnShutdown("void_miner_wrong_dim");
        }

        if (this.totalWeight == 0.f) {
            this.stopMachine(ShutDownReasonRegistry.NONE);
            return SimpleCheckRecipeResult.ofFailurePersistOnShutdown("void_miner_no_ores");
        }

        batchMultiplier = batchMode ? BATCH_MULTIPLIER : 1;
        this.handleFluidConsumption();
        setElectricityStats();
        // Multiblock base already includes 1 parallel
        recipesDone += batchMultiplier - 1;
        return SimpleCheckRecipeResult.ofSuccess("drill_extracting_ores");
    }

    protected int getMinTier() {
        return this.TIER_MULTIPLIER + MIN_TIER_OFFSET;
    }

    int batchMultiplier = 1;

    protected void setElectricityStats() {
        final OverclockCalculator calculator = createCalculator(readKnobs());
        this.multiplier = calculator.getParallel();
        // the EU/t doesn't grow with the noble gas
        calculator.setRecipeEUt(GTValues.VP[this.getMinTier()])
            .setDuration(RECIPE_DURATION_TICKS * batchMultiplier)
            .setCurrentParallel(1)
            .calculate();

        this.mEUt = -Math.toIntExact(calculator.getConsumption());
        this.mOutputItems = GTValues.emptyItemStackArray;
        this.mProgresstime = 0;
        this.mMaxProgresstime = calculator.getDuration();
        this.mEfficiency = this.getCurrentEfficiency(null);
        this.mEfficiencyIncrease = 10000;
    }

    @Override
    protected void outputAfterRecipe() {
        if (this.totalWeight != 0.f) this.handleOutputs();
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.miner"))
            .addMarkdown(
                new ResourceLocation("gregtech", "void-miner"),
                ImmutableMap.<String, Object>builder()
                    .put("power", formatNumber(GTValues.VP[this.getMinTier()]))
                    .put("gas_rate", NOBLE_GAS_CONSUMPTION_PER_TIER)
                    .put("ores_per_second", BASE_ORE_OUTPUT_PER_SECOND * this.TIER_MULTIPLIER)
                    .build());
        // spotless:on
        return tt;
    }

    @Override
    protected void drawTexts(DynamicPositionedColumn screenElements, SlotWidget inventorySlot) {
        super.drawTexts(screenElements, inventorySlot);

        if (!canVoidMine) {
            String dimensionName = dimensionDef == null ? "unknown"
                : DimensionHelper.getDimLocalizedName(dimensionDef.getDimensionName());
            String text = I18n.format("GT5U.gui.text.no_void_mining", dimensionName);
            screenElements.addChild(new TextWidget(text).setTextAlignment(Alignment.TopLeft));
        }
    }

    protected List<IHatchElement<? super MTEDrillerBase>> getAllowedHatches() {
        return ImmutableList.of(InputHatch, InputBus, OutputBus, Maintenance, Energy);
    }

    /**
     * method used to pick the next ore in the dropMap.
     *
     * @return the chosen ore
     */
    private ItemStack nextOre() {
        return this.dropMap.nextOre()
            .getItemStack();
    }

    /** Returns the {@link #BOOST_GAS} value of the first noble gas in the hatches. */
    private int findNobleGas() {
        for (FluidStack s : this.getStoredFluids()) {
            for (int i = 0; i < VoidMinerUtility.NOBLE_GASSES.length; i++) {
                if (VoidMinerUtility.NOBLE_GASSES[i].isFluidEqual(s)) return i + 1;
            }
        }
        return NO_GAS;
    }

    private static String readGasName(int gas) {
        if (gas == NO_GAS) return StatCollector.translateToLocal("gt.knob.bartworks.void_miner_gas.none");
        return VoidMinerUtility.NOBLE_GASSES[gas - 1].getLocalizedName();
    }

    /**
     * method used to decrement the quantity of gas in the hatch
     *
     * @param gasToConsume the fluid stack in the hatch
     * @return if yes or no it was able to decrement the quantity of the fluidStack
     */
    private boolean consumeNobleGas(FluidStack gasToConsume) {
        for (FluidStack s : this.getStoredFluids()) {
            if (s.isFluidEqual(gasToConsume) && s.amount >= batchMultiplier) {
                s.amount -= batchMultiplier;
                this.updateSlots();
                return true;
            }
        }
        return false;
    }

    /**
     * handler for the fluid consumption
     */
    private void handleFluidConsumption() {
        final int gas = findNobleGas();
        final boolean isConsumed = gas != NO_GAS && consumeNobleGas(VoidMinerUtility.NOBLE_GASSES[gas - 1]);
        this.boostGas = isConsumed ? gas : NO_GAS;
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        calculateDropMap();
        if (this.dropMap == null) return;
        int size = dropMap.getOres().length;
        if (selected.getSlots() != size) selected.setSize(size);
    }

    /**
     * Computes first the ores related to the dim the VM is in, then the ores added manually, then it computes the
     * totalWeight for normalisation
     */
    private void calculateDropMap() {
        this.dropMap = null;
        this.extraDropMap = null;
        this.totalWeight = 0;
        this.canVoidMine = false;

        dimensionDef = DimensionDef.getDefForWorld(getBaseMetaTileEntity().getWorld());

        if (dimensionDef == null || !dimensionDef.canBeVoidMined()) return;

        this.canVoidMine = true;

        this.dropMap = VoidMinerUtility.dropMapsByDimName
            .getOrDefault(dimensionDef.getDimensionName(), new VoidMinerUtility.DropMap());
        this.extraDropMap = VoidMinerUtility.extraDropsByDimName
            .getOrDefault(dimensionDef.getDimensionName(), new VoidMinerUtility.DropMap());

        this.dropMap.isDistributionCached(this.extraDropMap);

        this.totalWeight = dropMap.getTotalWeight() + extraDropMap.getTotalWeight();
    }

    /**
     * Output logic of the VM
     */
    private void handleOutputs() {
        final List<ItemStack> inputOres = this.getStoredInputs()
            .stream()
            .filter(GTUtility::isOre)
            .collect(Collectors.toList());
        if (canVoidMine) {
            ItemStack[] outputs = new ItemStack[batchMultiplier];

            for (int i = 0; i < batchMultiplier; i++) {
                outputs[i] = this.nextOre();
            }

            for (ItemStack output : outputs) {
                if (output != null) {
                    output.stackSize = multiplier;

                    boolean matchesFilter = contains(selected.getStacks(), output) || contains(inputOres, output);

                    if ((isSelectedEmpty() && inputOres.isEmpty())
                        || (this.blacklist ? !matchesFilter : matchesFilter)) {
                        this.addOutputPartial(output);
                    }
                }
            }
        }

        this.updateSlots();
    }

    private static boolean contains(List<ItemStack> list, ItemStack stack) {
        for (ItemStack cursor : list) {
            if (GTUtility.areStacksEqual(cursor, stack)) return true;
        }

        return false;
    }

    private boolean isSelectedEmpty() {
        for (ItemStack stack : selected.getStacks()) {
            if (stack != null) return false;
        }
        return true;
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        this.blacklist = !this.blacklist;
        GTUtility.sendChatTrans(
            aPlayer,
            this.blacklist ? "GT5U.chat.void_miner.mode.black_list" : "GT5U.chat.void_miner.mode.white_list");
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player, ForgeDirection side,
        float x, float y, float z) {
        if (!baseMetaTileEntity.isServerSide()) return super.onRightclick(baseMetaTileEntity, player, side, x, y, z);
        ItemStack dataStick = player.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) {
            return super.onRightclick(baseMetaTileEntity, player, side, x, y, z);
        }

        if (!pasteCopiedData(player, dataStick.stackTagCompound)) return false;

        player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.loaded"));
        return true;
    }

    @Override
    public void onLeftclick(IGregTechTileEntity baseMetaTileEntity, EntityPlayer player) {
        if (!baseMetaTileEntity.isServerSide()) return;
        ItemStack dataStick = player.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) {
            super.onLeftclick(baseMetaTileEntity, player);
            return;
        }
        DataStickDisplay.write(dataStick, getCopiedData(player), "void_miner");
        player.addChatMessage(new ChatComponentTranslation("GT5U.gui.text.data_stick.saved"));
    }

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPIED_DATA_IDENTIFIER;
    }

    @Override
    public NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPIED_DATA_IDENTIFIER);
        tag.setString("dimension", dimensionDef.getDimIdentifier());
        tag.setTag("selected", selected.serializeNBT());
        tag.setBoolean("blacklist", blacklist);
        return tag;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, NBTTagCompound nbt) {
        if (nbt == null || !(nbt.getString("type")
            .equals(COPIED_DATA_IDENTIFIER))) return false;
        if (!nbt.getString("dimension")
            .equals(dimensionDef.getDimIdentifier())) return false;
        this.selected.deserializeNBT(nbt.getCompoundTag("selected"));
        this.blacklist = nbt.getBoolean("blacklist");
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEVoidMinerBaseGui(this);
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection sideDirection,
        ForgeDirection facingDirection, int colorIndex, boolean active, boolean redstoneLevel) {
        if (sideDirection == facingDirection) {
            if (active) return new ITexture[] { getCasingTextureForId(casingTextureIndex), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ORE_DRILL_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ORE_DRILL_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { getCasingTextureForId(casingTextureIndex), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ORE_DRILL)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ORE_DRILL_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { getCasingTextureForId(casingTextureIndex) };
    }

    protected void checkHatches(List<StructureError> errors) {
        checkHasEnergyHatch(errors);
        checkOneMaintenanceHatch(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public abstract int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env);

    protected abstract int getControllerTextureIndex();

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return 10000;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack aStack) {
        return true;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack aStack) {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Collections.singletonList(RecipeMaps.voidMinerRecipes);
    }
}
