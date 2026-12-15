package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.tooltip.TooltipHelper.anyCasingText;

import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.pollution.PollutionConfig;
import gregtech.common.tileentities.machines.IDualInputHatch;
import gtPlusPlus.core.util.minecraft.ItemUtils;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialMacerator extends MTEExtendedPowerMultiBlockBase<MTEIndustrialMacerator>
    implements ISurvivalConstructable, INEIPreviewModifier, ICasingTextureProvider {

    public static final String TIER = "mTier";
    private int controllerTier = 1;
    private int structureTier;
    private int casingAmount;

    private static final String STRUCTURE_PIECE_MAIN_T1 = "main_t1";
    private static final String STRUCTURE_PIECE_MAIN_T2 = "main_t2";

    private static final int OFFSET_X_T1 = 1;
    private static final int OFFSET_Y_T1 = 5;
    private static final int OFFSET_Z_T1 = 0;

    private static final int OFFSET_X_T2 = 2;
    private static final int OFFSET_Y_T2 = 6;
    private static final int OFFSET_Z_T2 = 0;

    private static final int PARALLEL_T1 = 2;
    private static final int PARALLEL_T2 = PARALLEL_T1 * (2 * 2);

    private static final double SPEED_T1 = 1.6D;
    private static final double SPEED_T2 = SPEED_T1 * (2 * 2);

    // Lazy allocation since GTPP blocks are not loaded during init
    private static IStructureDefinition<MTEIndustrialMacerator> STRUCTURE_DEFINITION = null;

    public MTEIndustrialMacerator(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialMacerator(final String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(final IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialMacerator(this.mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.macerator_ims"))
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-maceration-stack"),
                ImmutableMap.<String, Object>builder()
                    .put("parallel_base", PARALLEL_T1)
                    .put("speed_base", SPEED_T1 * 100)
                    .put(
                        "chip",
                        GregtechItemList.Maceration_Upgrade_Chip.get(1)
                            .getDisplayName())
                    .build())
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(5, 7, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addEnergyHatch("1+", anyCasingText(), 1)
            .addMaintenanceHatch("1", anyCasingText(), 1)
            .addMufflerHatch("1", anyCasingText(), 1)
            .addInputBus("1+", anyCasingText(), 1)
            .addOutputBus("1+", anyCasingText(), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.One"))
            .addCasing("26-44", Casings.StableTitaniumMachineCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Two"))
            .addCasing("69-87", Casings.MacerationStackCasing.getLocalizedName(), false)
            .addCasing("20", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.HSSG), false)
            .addCasing("18", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addCasing("8", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("6", Casings.GrateMachineCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.structuretier"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public IStructureDefinition<MTEIndustrialMacerator> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTEIndustrialMacerator>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN_T1,
                    transpose(
                        new String[][] { { "CCC", "CCC", "CCC" }, { "CCC", "C C", "CCC" }, { "CCC", "C C", "CCC" },
                            { "CCC", "C C", "CCC" }, { "CCC", "C C", "CCC" }, { "C~C", "CCC", "CCC" } }))
                .addShape(
                    STRUCTURE_PIECE_MAIN_T2,
                    transpose(
                        new String[][] { { "CCCCC", "C   C", "C   C", "C   C", "CCCCC" },
                            { "DCCCD", "CA AC", "CA AC", "CA AC", "DCECD" },
                            { "DCECD", "C B C", "C B C", "C B C", "DCECD" },
                            { "DCECD", "CA AC", "CA AC", "CA AC", "DCECD" },
                            { "DCECD", "C B C", "C B C", "C B C", "DCECD" },
                            { "DCCCD", "CA AC", "CA AC", "CA AC", "DCECD" },
                            { "CC~CC", "CCCCC", "CCCCC", "CCCCC", "CCCCC" } }))
                .addElement(
                    'C',
                    buildHatchAdder(MTEIndustrialMacerator.class)
                        .atLeast(Energy, Maintenance, InputBus, Muffler, OutputBus)
                        .casingIndex(Casings.StableTitaniumMachineCasing.textureId)
                        .hint(1)
                        .allowOnly(ForgeDirection.NORTH)
                        .buildAndChain(
                            onElementPass(
                                m -> m.casingAmount++,
                                ofBlocksTiered(
                                    MTEIndustrialMacerator::getStructureCasingTier,
                                    ImmutableList.of(
                                        Pair.of(
                                            Casings.StableTitaniumMachineCasing.getBlock(),
                                            Casings.StableTitaniumMachineCasing.getBlockMeta()),
                                        Pair.of(
                                            Casings.MacerationStackCasing.getBlock(),
                                            Casings.MacerationStackCasing.getBlockMeta())),
                                    -1,
                                    (m, t) -> m.structureTier = t,
                                    m -> m.structureTier))))
                .addElement('A', Casings.SteelGearBoxCasing.asElement())
                .addElement('B', Casings.GrateMachineCasing.asElement())
                .addElement('E', chainAllGlasses())
                .addElement('D', ofFrame(Materials.HSSG))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int tier = getTierFromHint(stackSize);
        String piece = tier == 2 ? STRUCTURE_PIECE_MAIN_T2 : STRUCTURE_PIECE_MAIN_T1;
        int offX = tier == 2 ? OFFSET_X_T2 : OFFSET_X_T1;
        int offY = tier == 2 ? OFFSET_Y_T2 : OFFSET_Y_T1;
        int offZ = tier == 2 ? OFFSET_Z_T2 : OFFSET_Z_T1;
        this.buildPiece(piece, stackSize, hintsOnly, offX, offY, offZ);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        int tier = getTierFromHint(stackSize);
        String piece = tier == 2 ? STRUCTURE_PIECE_MAIN_T2 : STRUCTURE_PIECE_MAIN_T1;
        int offX = tier == 2 ? OFFSET_X_T2 : OFFSET_X_T1;
        int offY = tier == 2 ? OFFSET_Y_T2 : OFFSET_Y_T1;
        int offZ = tier == 2 ? OFFSET_Z_T2 : OFFSET_Z_T1;
        return survivalBuildPiece(piece, stackSize, offX, offY, offZ, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;
        structureTier = -1;
        if (!checkPiece(getActiveStructurePiece(), getActiveOffsetX(), getActiveOffsetY(), getActiveOffsetZ(), errors))
            return;
        if (controllerTier == 2) {
            structureTier = 2;
        } else structureTier = 1;
        int minCasings = structureTier == 2 ? 69 : 26;
        checkCasingMin(errors, casingAmount, minCasings);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (errors.isEmpty()) updateHatchTexture();
    }

    protected void updateHatchTexture() {
        int textureID = structureTier == 2 ? Casings.MacerationStackCasing.textureId
            : Casings.StableTitaniumMachineCasing.textureId;
        for (MTEHatch h : mInputBusses) h.updateTexture(textureID);
        for (IDualInputHatch h : mDualInputHatches) h.updateTexture(textureID);
        for (MTEHatch h : mOutputBusses) h.updateTexture(textureID);
        for (MTEHatch h : mMaintenanceHatches) h.updateTexture(textureID);
        for (MTEHatch h : mMufflerHatches) h.updateTexture(textureID);
        for (MTEHatch h : mEnergyHatches) h.updateTexture(textureID);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TexturesGtBlock.Overlay_MatterFab,
            TexturesGtBlock.Overlay_MatterFab_Glow,
            TexturesGtBlock.Overlay_MatterFab_Active,
            TexturesGtBlock.Overlay_MatterFab_Active_Glow);
    }

    @Override
    public ITexture getCasingTexture() {
        return structureTier == 2 ? Casings.MacerationStackCasing.getCasingTexture()
            : Casings.StableTitaniumMachineCasing.getCasingTexture();
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_MACERATOR;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.maceratorRecipes;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -10;
    }

    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPreTick(final IGregTechTileEntity aBaseMetaTileEntity, final long aTick) {
        super.onPreTick(aBaseMetaTileEntity, aTick);
        if ((aBaseMetaTileEntity.isClientSide()) && (aBaseMetaTileEntity.isActive())
            && (aBaseMetaTileEntity.getFrontFacing() != ForgeDirection.UP)
            && (!aBaseMetaTileEntity.hasCoverAtSide(ForgeDirection.UP))
            && (!aBaseMetaTileEntity.getOpacityAtSide(ForgeDirection.UP))) {
            final Random tRandom = aBaseMetaTileEntity.getWorld().rand;
            aBaseMetaTileEntity.getWorld()
                .spawnParticle(
                    "smoke",
                    (aBaseMetaTileEntity.getXCoord() + 0.8F) - (tRandom.nextFloat() * 0.6F),
                    aBaseMetaTileEntity.getYCoord() + 0.3f + (tRandom.nextFloat() * 0.2F),
                    (aBaseMetaTileEntity.getZCoord() + 1.2F) - (tRandom.nextFloat() * 1.6F),
                    0.0D,
                    0.0D,
                    0.0D);
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide() && aTick % 20 == 0 && controllerTier == 1) {
            ItemStack aGuiStack = this.getControllerSlot();
            if (GregtechItemList.Maceration_Upgrade_Chip.isStackEqual(aGuiStack, false, true)) {
                controllerTier = 2;
                mInventory[1] = ItemUtils.depleteStack(aGuiStack, 1);
                markDirty();
                // schedule a structure check
                mUpdated = true;
            }
        }
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer, ForgeDirection side,
        float aX, float aY, float aZ) {
        if (controllerTier == 1 && !aPlayer.isSneaking()) {
            ItemStack heldItem = aPlayer.getHeldItem();
            if (GregtechItemList.Maceration_Upgrade_Chip.isStackEqual(heldItem, false, true)) {
                controllerTier = 2;
                aPlayer.setCurrentItemOrArmor(0, ItemUtils.depleteStack(heldItem, 1));
                if (getBaseMetaTileEntity().isServerSide()) {
                    markDirty();
                    aPlayer.inventory.markDirty();
                    // schedule a structure check
                    mUpdated = true;
                }
                return true;
            }
        }
        return super.onRightclick(aBaseMetaTileEntity, aPlayer, side, aX, aY, aZ);
    }

    @Override
    public void onValueUpdate(byte aValue) {
        structureTier = aValue;
    }

    @Override
    public byte getUpdateData() {
        return (byte) structureTier;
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
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setByte(TIER, (byte) controllerTier);
        aNBT.setByte("structureTier", (byte) structureTier);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (!aNBT.hasKey(TIER, NBT.TAG_BYTE))
            // we assume old macerators are all T2 variants, as they were made before price reduction and shouldn't need
            // to worry about upgrading
            controllerTier = 2;
        else controllerTier = aNBT.getByte(TIER);

        structureTier = aNBT.getByte("structureTier");
    }

    @Override
    public void initDefaultModes(NBTTagCompound aNBT) {
        super.initDefaultModes(aNBT);
        if (aNBT == null || !aNBT.hasKey(TIER)) {
            controllerTier = 1;
        } else {
            controllerTier = aNBT.getByte(TIER);
        }
    }

    @Override
    public void setItemNBT(NBTTagCompound aNBT) {
        super.setItemNBT(aNBT);
        if (controllerTier > 1) aNBT.setByte(TIER, (byte) controllerTier);
    }

    private static final Knob<Boolean> UPGRADE_CHIP = Knob.ofBoolean("gregtech:maceration_upgrade_chip")
        .inItem("gt.knob.place.controller", chip -> chip ? GregtechItemList.Maceration_Upgrade_Chip.get(1) : null);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(UPGRADE_CHIP, () -> controllerTier == 2);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final boolean hasChip = knobs.get(UPGRADE_CHIP);
        final int tier = Math.max(1, GTUtility.getTier(knobs.maxInputVoltage()));
        return super.createCalculator(knobs).setParallel((hasChip ? PARALLEL_T2 : PARALLEL_T1) * tier)
            .setDurationModifier(1.0D / (hasChip ? SPEED_T2 : SPEED_T1));
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().noRecipeCaching();
    }

    @Override
    public int getPollutionPerSecond(final ItemStack aStack) {
        return PollutionConfig.pollutionPerSecondMultiIndustrialMacerator;
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("tier", controllerTier);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        if (tag.hasKey("tier")) {
            list.add(
                StatCollector.translateToLocal("GT5U.machines.tier") + ": "
                    + EnumChatFormatting.YELLOW
                    + formatNumber(tag.getInteger("tier"))
                    + EnumChatFormatting.RESET);
        }
    }

    @Override
    public void addAdditionalTooltipInformation(ItemStack stack, List<String> tooltip) {
        int tier = stack.hasTagCompound() && stack.getTagCompound()
            .hasKey(TIER) ? stack.getTagCompound()
                .getByte(TIER) : 1;
        // Right under the item name, so T1 and T2 controllers are easy to tell apart
        tooltip.add(
            1,
            StatCollector.translateToLocal("GT5U.machines.tier") + ": "
                + EnumChatFormatting.YELLOW
                + formatNumber(tier)
                + EnumChatFormatting.RESET);
    }

    private String getActiveStructurePiece() {
        return controllerTier == 2 ? STRUCTURE_PIECE_MAIN_T2 : STRUCTURE_PIECE_MAIN_T1;
    }

    private int getActiveOffsetX() {
        return controllerTier == 2 ? OFFSET_X_T2 : OFFSET_X_T1;
    }

    private int getActiveOffsetY() {
        return controllerTier == 2 ? OFFSET_Y_T2 : OFFSET_Y_T1;
    }

    private int getActiveOffsetZ() {
        return controllerTier == 2 ? OFFSET_Z_T2 : OFFSET_Z_T1;
    }

    private int getTierFromHint(ItemStack stackSize) {
        if (stackSize == null || stackSize.stackSize <= 1) return 1;
        return 2;
    }

    @Override
    public void onPreviewConstruct(@NotNull ItemStack trigger) {
        if (trigger.stackSize >= 2) {
            controllerTier = 2;
        }
    }

    @Nullable
    private static Integer getStructureCasingTier(Block b, int m) {
        if (b == Casings.StableTitaniumMachineCasing.getBlock()
            && m == Casings.StableTitaniumMachineCasing.getBlockMeta()) return 1;
        if (b == Casings.MacerationStackCasing.getBlock() && m == Casings.MacerationStackCasing.getBlockMeta())
            return 2;
        return null;
    }
}
