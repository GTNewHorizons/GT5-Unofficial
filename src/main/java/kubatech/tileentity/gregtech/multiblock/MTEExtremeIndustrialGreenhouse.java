/*
 * spotless:off
 * KubaTech - Gregtech Addon
 * Copyright (C) 2022 - 2024  kuba6000
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this library. If not, see <https://www.gnu.org/licenses/>.
 * spotless:on
 */

package kubatech.tileentity.gregtech.multiblock;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.getFluidUnit;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Mods.ProjectRedIllumination;
import static gregtech.api.enums.Mods.RandomThings;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofAnyWater;
import static gregtech.api.util.GTUtility.validMTEList;
import static gregtech.api.util.StringUtils.voltageTooltipFormatted;
import static gregtech.api.util.tooltip.TooltipHelper.anyCasingText;
import static kubatech.api.utils.ItemUtils.readItemStackFromNBT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.VoidProtectionHelper;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tileentities.machines.outputme.MTEHatchOutputBusME;
import kubatech.api.eig.EIGBucket;
import kubatech.api.eig.EIGBucketFactoryRegistry;
import kubatech.api.eig.EIGDropTable;
import kubatech.api.implementations.KubaTechGTMultiBlockBase;
import kubatech.client.effect.CropRenderer;
import kubatech.gui.modularui2.MTEExtremeIndustrialGreenhouseGui;

@SuppressWarnings("unused")
@IMetaTileEntity.SkipGenerateDescription
public class MTEExtremeIndustrialGreenhouse extends KubaTechGTMultiBlockBase<MTEExtremeIndustrialGreenhouse>
    implements ISurvivalConstructable, ICasingTextureProvider {

    public static final int EIG_BALANCE_REGULAR_MODE_MIN_TIER = VoltageIndex.EV;
    public static final double EIG_BALANCE_MAX_FERTILIZER_BOOST = 4.0d;
    public static final int EIG_BALANCE_WEED_EX_USAGE_BEGINS_AT = 1000;
    public static final int EIG_BALANCE_WATER_USAGE_PER_SEED = 1000;

    private static final int EIG_SLOTS_STARTING = 1;
    private static final int EIG_SLOTS_PER_TIER_MULTIPLIER = 2;
    private static final int EIG_SEED_CAPACITY_PER_SLOT = 64;
    private static final int EIG_MAX_FERTILIZER_PER_SEED = 2;
    private static final double EIG_FERTILIZER_BONUS_MULTIPLIER = 2.0d;

    private static final String[] SETUP_PHASE_KEYS = { "kubatech.gui.text.operating", "kubatech.gui.text.input",
        "kubatech.gui.text.output" };

    private static final Fluid WEEDEX_FLUID = Materials.WeedEX9000.mFluid;
    private static final List<ItemStack> FERTILIZER_ITEM_LIST = new ArrayList<>();

    public static void addFertilizerItem(ItemStack fertilizer) {
        FERTILIZER_ITEM_LIST.add(fertilizer);
    }

    private static final Block DIRT_BLOCK = RandomThings.isModLoaded()
        ? Block.getBlockFromName("RandomThings:fertilizedDirt")
        : Blocks.dirt;
    private static final Block TILLED_DIRT_BLOCK = RandomThings.isModLoaded()
        ? Block.getBlockFromName("RandomThings:fertilizedDirt_tilled")
        : Blocks.farmland;

    private static final boolean debug = false;

    /***
     * Changing this variable will cause ALL EIGs in the world to regenerate their drop tables.
     */
    private static final int NBT_REVISION = 2;
    private static final int CONFIGURATION_WINDOW_ID = 999;

    public final List<EIGBucket> buckets = new ArrayList<>();
    public final EIGDropTable dropTracker = new EIGDropTable();
    public Collection<EIGMigrationHolder> toMigrate;
    public EIGDropTable guiDropTracker = new EIGDropTable();
    private int maxSeedTypes = 0;
    private int maxSeedCount = 0;
    /**
     * The setup phase of the EIG. 0 operation. 1 input. 2 output.
     */
    private int setupPhase = 1;
    /**
     * The amount of water used per cycle.
     */
    private int waterUsage = 0;
    /**
     * The tier of the glass on the EIG.
     */
    private byte glassTier = -1;
    /**
     * The Amount of Weed-EX used per cycle.
     */
    private int weedEXUsage = 0;
    private boolean isCheckingDirtWater = false;
    // TODO: Remove after 2.9
    private boolean isOldStructure = false;

    public boolean isOldStructure() {
        return this.isOldStructure;
    }

    public int getSetupPhase() {
        return this.setupPhase;
    }

    public void setSetupPhase(int phase) {
        if (this.mMaxProgresstime > 0) return;

        this.setupPhase = Math.floorMod(phase, SETUP_PHASE_KEYS.length);
        this.updateSeedLimits();
    }

    public int getMaxSeedTypes() {
        return this.maxSeedTypes;
    }

    public int getMaxSeedCount() {
        return this.maxSeedCount;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEExtremeIndustrialGreenhouseGui(this);
    }

    // region structure stuff

    private int mCasing = 0;
    private static final Casings CASING = Casings.SterileFarmCasing;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_H = 3;
    private static final int OFFSET_V = 6;
    private static final int OFFSET_D = 0;
    private static final String STRUCTURE_PIECE_MAIN_OLD = "mainold";
    private static final Casings CASING_OLD = Casings.CleanStainlessSteelMachineCasing;
    private static final String[][] STRUCTURE_MAIN = transpose(
        new String[][] { // spotless:off
            {"  fff  ","  ggg  ","  ggg  ","  ggg  ","  fff  ","  ggg  ","  ggg  ","  ggg  ","  fff  "},
            {" fgggf "," g   g "," g   g "," g   g "," flllf "," g   g "," g   g "," g   g "," fgggf "},
            {"fgggggf","g     g","g     g","g     g","f     f","g     g","g     g","g     g","fgggggf"},
            {"fgggggf","g     g","g     g","g     g","f     f","g     g","g     g","g     g","fgggggf"},
            {"fgggggf","g     g","g     g","g     g","f     f","g     g","g     g","g     g","fgggggf"},
            {"aaaaaaa","awdddwa","awdddwa","awdddwa","awdddwa","awdddwa","awdddwa","awdddwa","aaaaaaa"},
            {"aaa~aaa","aaaaaaa","aaaaaaa","aaaaaaa","aaaaaaa","aaaaaaa","aaaaaaa","aaaaaaa","aaaaaaa"}
        } // spotless:on
    );
    private static final String[][] STRUCTURE_MAIN_OLD = transpose(
        new String[][] { // spotless:off
            { "ccccc", "ccccc", "ccccc", "ccccc", "ccccc" },
            { "ccccc", "clllc", "clllc", "clllc", "ccccc" },
            { "ggggg", "g---g", "g---g", "g---g", "ggggg" },
            { "ggggg", "g---g", "g---g", "g---g", "ggggg" },
            { "ccccc", "cdddc", "cdwdc", "cdddc", "ccccc" },
            { "cc~cc", "cCCCc", "cCCCc", "cCCCc", "ccccc" },
        } // spotless:on
    );
    private static final IStructureDefinition<MTEExtremeIndustrialGreenhouse> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEExtremeIndustrialGreenhouse>builder()
        .addShape(STRUCTURE_PIECE_MAIN, STRUCTURE_MAIN)
        .addShape(STRUCTURE_PIECE_MAIN_OLD, STRUCTURE_MAIN_OLD)
        .addElement(
            'a',
            buildHatchAdder(MTEExtremeIndustrialGreenhouse.class)
                .atLeast(InputBus, OutputBus, Energy, Maintenance, InputHatch)
                .casingIndex(CASING.textureId)
                .hint(1)
                .buildAndChain(onElementPass(t -> t.mCasing++, CASING.asElement())))
        .addElement('f', ofBlock(GregTechAPI.sBlockFrames, 316))
        .addElement(
            'l',
            ProjectRedIllumination.isModLoaded()
                ? ofChain(
                    ofBlock(Block.getBlockFromName("ProjRed|Illumination:projectred.illumination.lamp"), 10),
                    ofBlock(Block.getBlockFromName("ProjRed|Illumination:projectred.illumination.lamp"), 26))
                : ofChain(ofBlock(Blocks.redstone_lamp, 0)))
        .addElement('g', chainAllGlasses(-1, (te, t) -> te.glassTier = t.byteValue(), te -> (int) te.glassTier))
        .addElement('d', ofChain(ofBlock(TILLED_DIRT_BLOCK, 0), ofBlock(DIRT_BLOCK, 0)))
        .addElement('w', ofChain(ofAnyWater(false), isAir()))
        .addElement(
            'c',
            buildHatchAdder(MTEExtremeIndustrialGreenhouse.class)
                .atLeast(InputBus, OutputBus, Energy, Maintenance, InputHatch)
                .casingIndex(CASING_OLD.textureId)
                .hint(1)
                .buildAndChain(onElementPass(t -> t.mCasing++, Casings.CleanStainlessSteelMachineCasing.asElement())))
        .addElement('C', onElementPass(t -> t.mCasing++, Casings.CleanStainlessSteelMachineCasing.asElement()))
        .build();

    @Override
    public IStructureDefinition<MTEExtremeIndustrialGreenhouse> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity iGregTechTileEntity, ItemStack itemStack,
        List<StructureError> errors) {
        mCasing = 0;
        glassTier = -1;
        isCheckingDirtWater = false;
        if (debug) glassTier = 13;

        if (isOldStructure && !checkPiece(STRUCTURE_PIECE_MAIN_OLD, 2, 5, 0, errors)) return;
        if (!isOldStructure && !checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_H, OFFSET_V, OFFSET_D, errors)) {
            isCheckingDirtWater = GTStructureUtility.hasWaterAtStructurePosition(
                iGregTechTileEntity,
                getExtendedFacing(),
                STRUCTURE_MAIN,
                OFFSET_H,
                OFFSET_V,
                OFFSET_D,
                'w');
            return;
        }

        for (MTEHatchEnergy hatchEnergy : this.mEnergyHatches) {
            if (this.glassTier < hatchEnergy.getTierForStructure()) {
                errors.add(StructureErrors.glassTierNotEnough(hatchEnergy.mTier));
                break;
            }
        }

        checkCasingMin(errors, mCasing, 70);
        checkHasEnergyHatch(errors);
        checkOneMaintenanceHatch(errors);
        checkHasAnyInput(errors);
        checkHasOutputBus(errors);

        if (!errors.isEmpty()) return;

        this.updateSeedLimits();
        isCheckingDirtWater = true;
    }

    @Override
    public void construct(ItemStack itemStack, boolean b) {
        if (isOldStructure) buildPiece(STRUCTURE_PIECE_MAIN_OLD, itemStack, b, 2, 5, 0);
        else buildPiece(STRUCTURE_PIECE_MAIN, itemStack, b, OFFSET_H, OFFSET_V, OFFSET_D);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (isOldStructure)
            return survivalBuildPiece(STRUCTURE_PIECE_MAIN_OLD, stackSize, 2, 5, 0, elementBudget, env, true);
        else return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_H,
            OFFSET_V,
            OFFSET_D,
            elementBudget,
            env,
            true);
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated() && f.isNotFlipped();
    }

    // endregion structure stuff

    // region tooltip

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.machine_type"))
            .addMarkdown(
                new ResourceLocation("gregtech", "extreme-industrial-greenhouse"),
                ImmutableMap.of("weedexName", new FluidStack(WEEDEX_FLUID, 1).getLocalizedName(), "unit", getFluidUnit()));

        Map<String, Object> ttVars = new HashMap<>();
        ttVars.put("minVoltageTier", voltageTooltipFormatted(EIG_BALANCE_REGULAR_MODE_MIN_TIER));
        ttVars.put("minVoltageTierMinus1", voltageTooltipFormatted(EIG_BALANCE_REGULAR_MODE_MIN_TIER - 1));
        ttVars.put("startingSlotCount", EIG_SLOTS_STARTING);
        ttVars.put("slotPerTierMultiplier", EIG_SLOTS_PER_TIER_MULTIPLIER);
        ttVars.put("seedCapacityPerSlot", EIG_SEED_CAPACITY_PER_SLOT);
        ttVars.put("maxFertilizerUsagePerSeed", EIG_MAX_FERTILIZER_PER_SEED);
        ttVars.put("fertilizerBonus", String.format("%.0f%%", EIG_FERTILIZER_BONUS_MULTIPLIER * 100));
        tt.addMarkdown(new ResourceLocation("gregtech", "extreme-industrial-greenhouse-normal-mode"), ttVars);

        tt.beginStructureBlock(7, 7, 9, true)
            .addEnergyHatchGlassTier()
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing("102", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), true)
            .addCasing("70-86", StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.sterile_farm_casing"), false)
            .addCasing("33", StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.frame_box"), false)
            .addCasing("21", StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.fertilized_dirt"), false)
            .addCasing("3", StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.purple_lamp"), false)
            .addEnergyHatch("1+", anyCasingText(), 1)
            .addMaintenanceHatch("1", anyCasingText(), 1)
            .addInputAny("1+", anyCasingText(), 1)
            .addOutputBus("1+", anyCasingText(), 1)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("kubatech.multiblock.ExtremeIndustrialGreenhouse.footer"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    // endregion tooltip

    // region (de)constructor

    public MTEExtremeIndustrialGreenhouse(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEExtremeIndustrialGreenhouse(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity iGregTechTileEntity) {
        return new MTEExtremeIndustrialGreenhouse(this.mName);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity aBaseMetaTileEntity) {
        super.onFirstTick(aBaseMetaTileEntity);
        if (this.toMigrate != null) {
            for (EIGMigrationHolder holder : toMigrate) {
                holder.seed.stackSize = holder.count;
                EIGBucket bucket = EIGBucketFactoryRegistry
                    .tryCreateNewBucket(this, holder.seed, Integer.MAX_VALUE, false);
                if (bucket == null) {
                    holder.seed.stackSize = holder.count;
                    this.addOutputPartial(holder.seed);
                    continue;
                }
                this.buckets.add(bucket);
            }
        }
    }

    /**
     * Ejects all the seeds when the controller is broken.
     */
    @Override
    public void onRemoval() {
        super.onRemoval();

        // attempt to empty all buckets
        buckets.removeIf(this::tryEmptyBucket);
        if (buckets.isEmpty()) return;

        // attempt to drop non outputted items into the world.
        IGregTechTileEntity mte = this.getBaseMetaTileEntity();
        for (EIGBucket bucket : this.buckets) {
            for (ItemStack stack : bucket.tryRemoveSeed(bucket.getSeedCount(), false)) {
                EntityItem entityitem = new EntityItem(
                    mte.getWorld(),
                    mte.getXCoord(),
                    mte.getYCoord(),
                    mte.getZCoord(),
                    stack);
                entityitem.delayBeforeCanPickup = 10;
                mte.getWorld()
                    .spawnEntityInWorld(entityitem);
            }
        }
    }

    // endregion

    // region tool interactions

    /**
     * Right click = change setup phase
     */
    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        tryChangeSetupPhase(aPlayer);
    }

    // endregion tool interactions

    // region mode change standardisation

    private void tryChangeSetupPhase(EntityPlayer aPlayer) {
        if (this.mMaxProgresstime > 0) {
            GTUtility.sendChatTrans(aPlayer, "kubatech.chat.forbidden_while_running");
            return;
        }

        this.setupPhase = (this.setupPhase + 1) % SETUP_PHASE_KEYS.length;
        this.updateSeedLimits();

        GTUtility.sendChatTrans(
            aPlayer,
            "kubatech.chat.mode.generic",
            StatCollector.translateToLocal(SETUP_PHASE_KEYS[this.setupPhase]));
    }

    // endregion mode change standardisation

    // region (de)serialisations

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("version", NBT_REVISION);
        aNBT.setByte("glassTier", this.glassTier);
        aNBT.setInteger("setupPhase", this.setupPhase);
        NBTTagList bucketListNBT = new NBTTagList();
        for (EIGBucket b : this.buckets) {
            bucketListNBT.appendTag(b.save());
        }
        aNBT.setTag(
            "progress",
            this.dropTracker.intersect(this.guiDropTracker)
                .save());
        aNBT.setTag("buckets", bucketListNBT);
        // TODO: Remove after 2.9
        aNBT.setBoolean("isOldStructure", this.isOldStructure);
    }

    private static class EIGMigrationHolder {

        public final ItemStack seed;
        public final ItemStack supportBlock;
        public int count;
        public boolean isValid = false;

        public EIGMigrationHolder(NBTTagCompound nbt) {
            this.seed = readItemStackFromNBT(nbt.getCompoundTag("input"));
            this.count = this.seed.stackSize;
            this.seed.stackSize = 1;
            this.supportBlock = nbt.hasKey("undercrop", 10) ? readItemStackFromNBT(nbt.getCompoundTag("undercrop"))
                : null;
            this.isValid = true;
        }

        public String getKey() {
            if (this.supportBlock == null) return seed.toString();
            return "(" + this.seed.toString() + "," + this.supportBlock + ")";
        }

    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        int revision = aNBT.hasKey("version", 3) ? aNBT.getInteger("version") : 0;
        if (revision <= 0) {
            // migrate old EIG with greenhouse slots to new mode and fix variable names
            this.glassTier = aNBT.getByte("glasTier");
            this.setupPhase = aNBT.getInteger("setupphase");
            // aggregate all seed types
            HashMap<String, EIGMigrationHolder> toMigrate = new HashMap<>();
            for (int i = 0; i < aNBT.getInteger("mStorageSize"); i++) {
                EIGMigrationHolder holder = new EIGMigrationHolder(aNBT.getCompoundTag("mStorage." + i));
                EIGMigrationHolder previous = toMigrate.putIfAbsent(holder.getKey(), holder);
                if (previous != null) {
                    previous.count += holder.count;
                }
            }

            this.toMigrate = toMigrate.values();
        } else {
            if (revision == 1) isOldStructure = true;
            else isOldStructure = aNBT.getBoolean("isOldStructure");
            this.glassTier = aNBT.getByte("glassTier");
            this.setupPhase = aNBT.getInteger("setupPhase");
            EIGBucketFactoryRegistry.restoreBuckets(aNBT.getTagList("buckets", 10), this.buckets);
            new EIGDropTable(aNBT.getTagList("progress", 10)).addTo(this.dropTracker);
        }
    }

    // endregion

    // region crop visuals rendering

    private static final int CROP_VISUAL_REFRESH_INTERVAL = 40;

    @SideOnly(Side.CLIENT)
    private CropRenderer cropRenderer;

    @Override
    public byte getUpdateData() {
        return isOldStructure ? (byte) 1 : (byte) 0;
    }

    @Override
    public void receiveClientEvent(byte eventID, byte value) {
        if (eventID == GregTechTileClientEvents.CHANGE_CUSTOM_DATA) {
            isOldStructure = value == 0b1;
        }
    }

    @SideOnly(Side.CLIENT)
    private void updateVisualCrops(IGregTechTileEntity baseTile, long tick) {
        if (!baseTile.isActive()) {
            if (cropRenderer != null) {
                cropRenderer.setDead();
                cropRenderer = null;
            }
            return;
        }

        World world = baseTile.getWorld();
        ExtendedFacing facing = getExtendedFacing();
        if (cropRenderer != null && (cropRenderer.worldObj != world || cropRenderer.isOldStructure() != isOldStructure
            || !cropRenderer.keepAlive())) {
            cropRenderer.setDead();
            cropRenderer = null;
        }

        if (cropRenderer == null || !cropRenderer.isFacing(facing)) {
            int[] abc = { 0, -2, isOldStructure ? 2 : 1 };
            int[] xyz = new int[3];
            facing.getWorldOffset(abc, xyz);
            int x = baseTile.getXCoord() + xyz[0];
            int y = baseTile.getYCoord() + xyz[1];
            int z = baseTile.getZCoord() + xyz[2];

            if (cropRenderer == null) {
                cropRenderer = new CropRenderer(world, x, y, z, facing, CROP_VISUAL_REFRESH_INTERVAL, isOldStructure);
                Minecraft.getMinecraft().effectRenderer.addEffect(cropRenderer);
                return;
            }

            cropRenderer.updateOrigin(x, y, z);
            cropRenderer.updateFacing(facing);
        }

        if (tick % CROP_VISUAL_REFRESH_INTERVAL == 0) {
            cropRenderer.refreshGrowthStages();
        }
    }

    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isClientSide()) {
            updateVisualCrops(aBaseMetaTileEntity, aTick);
        } else {
            if (!isOldStructure && isCheckingDirtWater && aTick % 20 == 0) {
                World world = aBaseMetaTileEntity.getWorld();
                final ExtendedFacing extendedFacing = this.getExtendedFacing();
                final int[] abc = new int[] { 0, -1, 0 };
                final int[] xyz = new int[3];
                int didPlace = 0;
                // try to till the dirt and place the water
                for (int x = -1; x <= 1; x++) {
                    for (int z = 1; z <= 7; z++) {
                        if (didPlace >= 3) return;
                        abc[0] = x;
                        abc[2] = z;
                        extendedFacing.getWorldOffset(abc, xyz);
                        xyz[0] += aBaseMetaTileEntity.getXCoord();
                        xyz[1] += aBaseMetaTileEntity.getYCoord();
                        xyz[2] += aBaseMetaTileEntity.getZCoord();
                        Block block = world.getBlock(xyz[0], xyz[1], xyz[2]);
                        if (block == DIRT_BLOCK) {
                            world.setBlock(xyz[0], xyz[1], xyz[2], TILLED_DIRT_BLOCK, 0, 3);
                            world.playSoundEffect(
                                xyz[0] + 0.5f,
                                xyz[1] + 0.5f,
                                xyz[2] + 0.5f,
                                Blocks.farmland.stepSound.getStepResourcePath(),
                                (Blocks.farmland.stepSound.getVolume() + 1.0F) / 2.0F,
                                Blocks.farmland.stepSound.getPitch() * 0.8F);
                            didPlace++;
                        }
                    }
                }
                for (int x = -2; x <= 2; x += 4) {
                    for (int z = 1; z <= 7; z++) {
                        if (didPlace >= 3) return;
                        abc[0] = x;
                        abc[2] = z;
                        extendedFacing.getWorldOffset(abc, xyz);
                        xyz[0] += aBaseMetaTileEntity.getXCoord();
                        xyz[1] += aBaseMetaTileEntity.getYCoord();
                        xyz[2] += aBaseMetaTileEntity.getZCoord();
                        boolean isReplaceable = GTUtility.canReplaceBlockWithWater(world, xyz[0], xyz[1], xyz[2]);
                        if (isReplaceable) {
                            world.setBlock(xyz[0], xyz[1], xyz[2], Blocks.water, 0, 3);
                            world.playSoundEffect(
                                xyz[0] + 0.5f,
                                xyz[1] + 0.5f,
                                xyz[2] + 0.5f,
                                "random.splash",
                                0.5F,
                                1.0F);
                            didPlace++;
                        }
                    }
                }
                isCheckingDirtWater = false;
            }
        }
    }

    // endregion crop visuals rendering

    /**
     * Calculates the total amount of seeds in the EIG
     *
     * @return The number of seeds in the EIG.
     */
    public int getTotalSeedCount() {
        int total = 0;
        for (int i = 0; i < this.buckets.size(); i++) total += this.buckets.get(i)
            .getSeedCount();
        return total;
    }

    /**
     * Updates the max seed counts of the machine
     */
    private void updateSeedLimits() {
        int tierAboveMin = getVoltageTier() - EIG_BALANCE_REGULAR_MODE_MIN_TIER;
        this.maxSeedTypes = tierAboveMin < 0 ? 0
            : EIG_SLOTS_STARTING * (int) Math.pow(EIG_SLOTS_PER_TIER_MULTIPLIER, tierAboveMin);
        this.maxSeedCount = this.maxSeedTypes * EIG_SEED_CAPACITY_PER_SLOT;
    }

    /**
     * Attempts to drain the multi of a given fluid, will only return true if all fluid is consumed.
     *
     * @param toConsume    A fluid stack of the fluid to consume.
     * @param drainPartial True to allow partial consumption.
     * @return True when all the fluid has been consumed.
     */
    private boolean tryDrain(FluidStack toConsume, boolean drainPartial) {
        // Nothing to consume = success I guess?
        if (toConsume == null || toConsume.amount <= 0) return true;
        // TODO: improve fluid draining logic.
        List<FluidStack> fluids = this.getStoredFluids();
        List<FluidStack> fluidsToUse = new ArrayList<>(fluids.size());
        int remaining = toConsume.amount;
        for (FluidStack fluid : fluids) {
            if (fluid.isFluidEqual(toConsume)) {
                remaining -= fluid.amount;
                fluidsToUse.add(fluid);
                if (remaining <= 0) break;
            }
        }
        if (!drainPartial && remaining > 0 && !debug) return false;
        boolean success = remaining <= 0;
        remaining = toConsume.amount - Math.max(0, remaining);
        for (FluidStack fluid : fluidsToUse) {
            int used = Math.min(remaining, fluid.amount);
            fluid.amount -= used;
            remaining -= used;
        }
        return success;
    }

    /**
     * Checks if a stack contains an item that can be used as fertilizer
     *
     * @param item A stack of item to validate
     * @return True if the item can be consumed as fertilizer.
     */
    public static boolean isFertilizer(ItemStack item) {
        if (item == null || item.stackSize <= 0) return false;
        for (int i = 0; i < FERTILIZER_ITEM_LIST.size(); i++) {
            if (GTUtility.areStacksEqual(item, FERTILIZER_ITEM_LIST.get(i))) return true;
        }
        return false;
    }

    private boolean tryEmptyBucket(EIGBucket bucket) {
        // check if it's already empty
        if (bucket.getSeedCount() <= 0) return true;

        // check if we have an ME output bus to output to.
        for (MTEHatchOutputBus tHatch : validMTEList(mOutputBusses)) {
            if (!(tHatch instanceof MTEHatchOutputBusME)) continue;
            for (ItemStack stack : bucket.tryRemoveSeed(bucket.getSeedCount(), false)) {
                tHatch.storePartial(stack);
            }
            return true;
        }

        // Else attempt to empty the bucket while not voiding anything.
        ItemStack[] simulated = bucket.tryRemoveSeed(1, true);
        VoidProtectionHelper helper = new VoidProtectionHelper().setMachine(this, true, false)
            .setItemOutputs(simulated)
            .setMaxParallel(bucket.getSeedCount())
            .build();
        if (helper.getMaxParallel() > 0) {
            for (ItemStack toOutput : bucket.tryRemoveSeed(helper.getMaxParallel(), false)) {
                for (MTEHatchOutputBus tHatch : validMTEList(mOutputBusses)) {
                    if (tHatch.storePartial(toOutput)) break;
                }
            }
        }
        return bucket.getSeedCount() <= 0;
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        int tier = getVoltageTier();
        updateSeedLimits();

        if (setupPhase > 0) {
            if ((buckets.size() >= maxSeedTypes && setupPhase == 1) || (buckets.isEmpty() && setupPhase == 2))
                return CheckRecipeResultRegistry.NO_RECIPE;

            if (setupPhase == 1) {
                List<ItemStack> inputs = getStoredInputs();
                for (ItemStack input : inputs) {
                    addCrop(input);
                    if (buckets.size() >= maxSeedTypes) break;
                }
            } else if (setupPhase == 2) {
                for (Iterator<EIGBucket> iterator = this.buckets.iterator(); iterator.hasNext();) {
                    EIGBucket bucket = iterator.next();
                    if (tryEmptyBucket(bucket)) {
                        iterator.remove();
                    } else {
                        this.mMaxProgresstime = 20;
                        this.lEUt = 0;
                        return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
                    }
                }
            }

            this.updateSlots();
            this.mMaxProgresstime = 5;
            this.lEUt = 0;
            this.mEfficiency = (10000 - (getIdealStatus() - getRepairStatus()) * 1000);
            this.mEfficiencyIncrease = 10000;
            return CheckRecipeResultRegistry.SUCCESSFUL;
        }
        if (this.maxSeedTypes < this.buckets.size()) {
            return SimpleCheckRecipeResult.ofFailure("EIG_slotoverflow");
        }
        int seedCount = this.getTotalSeedCount();
        if (this.maxSeedCount < seedCount) {
            return SimpleCheckRecipeResult.ofFailure("EIG_seedOverflow");
        }

        // Kick out bad buckets.
        for (Iterator<EIGBucket> iterator = this.buckets.iterator(); iterator.hasNext();) {
            EIGBucket bucket = iterator.next();
            if (bucket.isValid() || bucket.revalidate(this)) continue;
            // attempt to empty the bucket
            tryEmptyBucket(bucket);
            // remove empty bucket and attempt to revalidate invalid buckets
            if (bucket.getSeedCount() <= 0) {
                iterator.remove();
            }
        }

        if (this.buckets.isEmpty()) return CheckRecipeResultRegistry.NO_RECIPE;

        // Compute the Weed-EX and water requirements,
        // TODO: We only really need to update water usage and WeedEX usage when adding seeds or when loading NBT.
        this.waterUsage = seedCount * EIG_BALANCE_WATER_USAGE_PER_SEED;
        this.weedEXUsage = seedCount >= EIG_BALANCE_WEED_EX_USAGE_BEGINS_AT ? seedCount : 0;

        // Consume water, fail if we don't have enough
        if (!this.tryDrain(new FluidStack(FluidRegistry.WATER, this.waterUsage), false)) {
            return SimpleCheckRecipeResult.ofFailure("EIG_missingwater");
        }

        // Consume weed ex, if there isn't enough we consume what's there but don't fail
        if (weedEXUsage > 0 && !this.tryDrain(new FluidStack(WEEDEX_FLUID, this.weedEXUsage), true)) {
            IGregTechTileEntity baseMTE = this.getBaseMetaTileEntity();
            // Cap seed murder to the Weed EX limit, no more senseless murder of bystanders
            int killLimit = (seedCount - EIG_BALANCE_WEED_EX_USAGE_BEGINS_AT + 1);
            int toKill = Math.min(killLimit, baseMTE.getRandomNumber((int) ((double) seedCount * 0.02d) + 1));
            if (toKill > 0) {
                for (Iterator<EIGBucket> iterator = this.buckets.iterator(); iterator.hasNext();) {
                    EIGBucket bucket = iterator.next();
                    ItemStack[] removed = bucket.tryRemoveSeed(toKill, false);
                    if (removed == null || removed[0].stackSize <= 0) continue;
                    toKill -= removed[0].stackSize;
                    // if bucket is empty, yeet it out.
                    if (bucket.getSeedCount() <= 0) iterator.remove();
                    // if we are out of crops to kill we can just leave
                    if (toKill <= 0) break;
                }
            }
        }

        int consumedFertilizer = 0;
        int maxFertilizerToConsume = 0;
        for (EIGBucket bucket : this.buckets)
            maxFertilizerToConsume += bucket.getSeedCount() * EIG_MAX_FERTILIZER_PER_SEED;

        ArrayList<ItemStack> inputs = getStoredInputs();
        for (ItemStack i : inputs) {
            if (isFertilizer(i)) {
                int used = Math.min(i.stackSize, maxFertilizerToConsume - consumedFertilizer);
                i.stackSize -= used;
                consumedFertilizer += used;
            }
            if (consumedFertilizer == maxFertilizerToConsume) break;
        }
        double multiplier = 1.0d;
        if (maxFertilizerToConsume > 0) {
            double ratio = (double) consumedFertilizer / maxFertilizerToConsume;
            multiplier += ratio * EIG_BALANCE_MAX_FERTILIZER_BOOST;
        }

        // compute drops based on the drop tracker
        this.guiDropTracker = new EIGDropTable();
        this.mMaxProgresstime = Math.max(20, 100 / Math.max(1, tier - 3)); // Min 1 s
        for (EIGBucket bucket : this.buckets) {
            bucket.addProgress(multiplier, this.guiDropTracker);
        }

        this.guiDropTracker.addTo(this.dropTracker);
        this.mOutputItems = this.dropTracker.getDrops();

        // consume power
        this.lEUt = -(long) ((double) GTValues.V[tier] * 0.99d);
        this.mEfficiency = (10000 - (getIdealStatus() - getRepairStatus()) * 1000);
        this.mEfficiencyIncrease = 10000;
        this.updateSlots();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    public ItemStack addCrop(ItemStack input) {
        return addCrop(input, false) ? input : null;
    }

    /**
     * Adds a seed to the EIG
     *
     * @param input    The item to add to the EIG.
     * @param simulate Set to true to not actually consume any input.
     * @return True if all items were consumed
     */
    private boolean addCrop(ItemStack input, boolean simulate) {
        // Nothing to add = success since technically nothing should have changed?
        if (input == null || input.stackSize <= 0) return true;

        // For safety's sake copy the input if we are simulating to make sure we aren't modifying it
        if (simulate) input = input.copy();

        // Cap input count to current seed max
        int addCap = Math.min(input.stackSize, this.maxSeedCount - this.getTotalSeedCount());
        if (addCap <= 0) return false;

        // Attempt to find a compatible bucket that already exists
        for (EIGBucket bucket : this.buckets) {
            int consumed = bucket.tryAddSeed(this, input, addCap, simulate);
            if (consumed <= 0) continue;
            return input.stackSize <= 0;
        }

        // Check if we have space for a new bucket
        if (this.maxSeedTypes <= this.buckets.size()) {
            return false;
        }

        // try creating a new bucket, this only returns valid buckets.
        EIGBucket bucket = EIGBucketFactoryRegistry.tryCreateNewBucket(this, input, addCap, simulate);
        if (bucket == null) return false;
        this.buckets.add(bucket);
        return input.stackSize <= 0;
    }

    // region ui

    @Override
    public String[] getInfoData() {
        List<String> info = new ArrayList<>(
            Arrays.asList(
                this.setupPhase == 0 ? "kubatech.infodata.eig.running_mode.operational"
                    : (this.setupPhase == 1 ? "kubatech.infodata.eig.running_mode.setup_mode.input"
                        : "kubatech.infodata.eig.running_mode.setup_mode.output"),
                IGregTechDeviceInformation.encode("kubatech.infodata.eig.uses.water", waterUsage),
                IGregTechDeviceInformation.encode("kubatech.infodata.eig.uses.weedex", weedEXUsage),
                IGregTechDeviceInformation.encode("kubatech.infodata.eig.max_slots", this.maxSeedTypes),
                IGregTechDeviceInformation.encode(
                    "kubatech.infodata.eig.used_slots",
                    ((this.buckets.size() > maxSeedTypes) ? EnumChatFormatting.RED : EnumChatFormatting.GREEN)
                        + Integer.toString(this.buckets.size())
                        + EnumChatFormatting.RESET)));
        for (EIGBucket bucket : buckets) {
            info.add(bucket.getInfoData());
        }
        if (this.buckets.size() > this.maxSeedTypes) {
            info.add("kubatech.infodata.eig.too_many_types");
        }
        if (this.getTotalSeedCount() > this.maxSeedCount) {
            info.add("kubatech.infodata.eig.too_many_seeds");
        }
        info.addAll(Arrays.asList(super.getInfoData()));
        return info.toArray(new String[0]);
    }

    private static final ITexture OVERLAY_TOWER = TextureFactory.builder()
        .addIcon(OVERLAY_FRONT_DISTILLATION_TOWER)
        .extFacing()
        .build();
    private static final ITexture OVERLAY_TOWER_GLOW = TextureFactory.builder()
        .addIcon(OVERLAY_FRONT_DISTILLATION_TOWER_GLOW)
        .extFacing()
        .glow()
        .build();
    private static final ITexture OVERLAY_TOWER_ACTIVE = TextureFactory.builder()
        .addIcon(OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE)
        .extFacing()
        .build();
    private static final ITexture OVERLAY_TOWER_ACTIVE_GLOW = TextureFactory.builder()
        .addIcon(OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE_GLOW)
        .extFacing()
        .glow()
        .build();

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        final ITexture casingTexture = getCasingTexture();
        if (side == facing) {
            return aActive ? new ITexture[] { casingTexture, OVERLAY_TOWER_ACTIVE, OVERLAY_TOWER_ACTIVE_GLOW }
                : new ITexture[] { casingTexture, OVERLAY_TOWER, OVERLAY_TOWER_GLOW };
        }
        return new ITexture[] { casingTexture };
    }

    @Override
    public ITexture getCasingTexture() {
        return isOldStructure ? CASING_OLD.getCasingTexture() : CASING.getCasingTexture();
    }

    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    // endregion ui
}
