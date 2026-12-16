package gregtech.common.tileentities.machines.multi.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.GregTechAPI.*;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofAnyWater;
import static gregtech.common.misc.GTStructureChannels.STEAM_PRESSURE_TIER;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.multiblock.base.MTESteamMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTESteamMultiBlockBase;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTESteamWasher extends MTESteamMultiBlockBase<MTESteamWasher> implements ISurvivalConstructable {

    public MTESteamWasher(String aName) {
        super(aName);
    }

    public MTESteamWasher(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESteamWasher(this.mName);
    }

    @Override
    public String getMachineType() {
        return StatCollector.translateToLocal("gt.mbtt.machine_type.ore_washer_simple_washer");
    }

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private IStructureDefinition<MTESteamWasher> STRUCTURE_DEFINITION = null;

    private final String[][] shape = new String[][] {
        { "         ", "         ", " CCCCCC  ", "         ", "         " },
        { "         ", "         ", " C    C  ", "         ", "         " },
        { "     AAA ", "    A   A", " C  A C A", "    A   A", "     AAA " },
        { "    ADDDA", "AAA D   D", "AAA D C D", "AAA D   D", "    ADDDA" },
        { "    ADDDA", "A~A DEEED", "AAA DECED", "AAA DEEED", "    ADDDA" },
        { "    AAAAA", "AAA ABBBA", "AAA ABABA", "AAA ABBBA", "    AAAAA" } };

    private static final int HORIZONTAL_OFF_SET = 1;
    private static final int VERTICAL_OFF_SET = 4;
    private static final int DEPTH_OFF_SET = 1;

    private static final int MACHINEMODE_OREWASH = 0;
    private static final int MACHINEMODE_SIMPLEWASH = 1;

    private boolean isBroken = true;

    private int tierGearBoxCasing = -1;
    private int tierPipeCasing = -1;
    private int tierMachineCasing = -1;
    private int tierMachine = 1;

    private int tCountCasing = 0;

    @Nullable
    public Integer getTierMachineCasing(Block block, int meta) {
        if (block == sBlockCasings1 && 10 == meta) {
            tCountCasing++;
            return 1;
        }
        if (block == sBlockCasings2 && 0 == meta) {
            tCountCasing++;
            return 2;
        }
        return null;
    }

    @Nullable
    public static Integer getTierGearBoxCasing(Block block, int meta) {
        if (block == sBlockCasings2 && 2 == meta) return 1;
        if (block == sBlockCasings2 && 3 == meta) return 2;
        return null;
    }

    @Nullable
    public static Integer getTierPipeCasing(Block block, int meta) {
        if (block == sBlockCasings2 && 12 == meta) return 1;
        if (block == sBlockCasings2 && 13 == meta) return 2;
        return null;
    }

    protected void updateHatchTexture() {
        for (MTEHatch h : mSteamInputs) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mSteamOutputs) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mSteamInputFluids) h.updateTexture(getCasingTextureId());
        for (MTEHatch h : mInputHatches) h.updateTexture(getCasingTextureId());
    }

    @Override
    protected boolean isHighPressure() {
        return tierGearBoxCasing == 2 || tierPipeCasing == 2 || tierMachineCasing == 2;
    }

    @Override
    public void onValueUpdate(byte aValue) {
        tierMachineCasing = aValue;
    }

    @Override
    public byte getUpdateData() {
        return (byte) tierMachineCasing;
    }

    @Override
    protected IIconContainer getInactiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER;
    }

    @Override
    protected IIconContainer getActiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_ACTIVE;
    }

    @Override
    protected IIconContainer getInactiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_GLOW;
    }

    @Override
    protected IIconContainer getActiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_ACTIVE_GLOW;
    }

    @Override
    public IStructureDefinition<MTESteamWasher> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {

            STRUCTURE_DEFINITION = StructureDefinition.<MTESteamWasher>builder()

                .addShape(STRUCTURE_PIECE_MAIN, transpose(shape))
                .addElement(
                    'B',
                    STEAM_PRESSURE_TIER.use(
                        ofBlocksTiered(
                            MTESteamWasher::getTierGearBoxCasing,
                            ImmutableList.of(Pair.of(sBlockCasings2, 2), Pair.of(sBlockCasings2, 3)),
                            -1,
                            (t, m) -> t.tierGearBoxCasing = m,
                            t -> t.tierGearBoxCasing)))
                .addElement(
                    'C',
                    STEAM_PRESSURE_TIER.use(
                        ofBlocksTiered(
                            MTESteamWasher::getTierPipeCasing,
                            ImmutableList.of(Pair.of(sBlockCasings2, 12), Pair.of(sBlockCasings2, 13)),
                            -1,
                            (t, m) -> t.tierPipeCasing = m,
                            t -> t.tierPipeCasing)))
                .addElement('D', ofBlock(Blocks.glass, 0))
                .addElement('E', ofChain(ofAnyWater(false), isAir()))
                .addElement(
                    'A',
                    ofChain(
                        buildSteamInput(MTESteamWasher.class).casingIndex(10)
                            .hint(1)
                            .allowOnly(ForgeDirection.NORTH)
                            .build(),
                        buildHatchAdder(MTESteamWasher.class)
                            .atLeast(SteamHatchElement.InputBus_Steam, SteamHatchElement.OutputBus_Steam, InputHatch)
                            .casingIndex(10)
                            .hint(1)
                            .allowOnly(ForgeDirection.NORTH)
                            .buildAndChain(),
                        STEAM_PRESSURE_TIER.use(
                            ofBlocksTiered(
                                this::getTierMachineCasing,
                                ImmutableList.of(Pair.of(sBlockCasings1, 10), Pair.of(sBlockCasings2, 0)),
                                -1,
                                (t, m) -> t.tierMachineCasing = m,
                                t -> t.tierMachineCasing))))
                .build();

        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        this.buildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            hintsOnly,
            HORIZONTAL_OFF_SET,
            VERTICAL_OFF_SET,
            DEPTH_OFF_SET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (this.mMachine) return -1;
        return this.survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFF_SET,
            VERTICAL_OFF_SET,
            DEPTH_OFF_SET,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        tierGearBoxCasing = -1;
        tierPipeCasing = -1;
        tierMachineCasing = -1;
        tCountCasing = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFF_SET, VERTICAL_OFF_SET, DEPTH_OFF_SET, errors)) return;
        if (tierMachineCasing >= 1 && tierMachineCasing == tierGearBoxCasing && tierMachineCasing == tierPipeCasing) {
            tierMachine = tierMachineCasing;
            updateHatchTexture();
        } else {
            errors.add(StructureErrorRegistry.UNKNOWN_TIER);
            return;
        }
        checkCasingMin(errors, tCountCasing, 55);
        checkHasSteamInput(errors);
        checkHasSteamInputBus(errors);
        checkHasInputHatch(errors);
        checkHasSteamOutputBus(errors);
    }

    @Override
    public int getMaxParallelRecipes() {
        return 8;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        if (machineMode == MACHINEMODE_SIMPLEWASH) {
            return RecipeMaps.simpleWasherRecipes;
        }
        return RecipeMaps.oreWasherRecipes;
    }

    @NotNull
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(RecipeMaps.simpleWasherRecipes, RecipeMaps.oreWasherRecipes);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {

        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                if (isBroken) {
                    checkForWater();
                    isBroken = false;
                } else if (availableVoltage < recipe.mEUt) {
                    return CheckRecipeResultRegistry.insufficientPower(recipe.mEUt);
                } else return CheckRecipeResultRegistry.SUCCESSFUL;
                return SimpleCheckRecipeResult.ofFailure("no_water");
            }

            @Override
            @Nonnull
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return OverclockCalculator.ofNoOverclock(recipe)
                    .setEUtDiscount(1.25 * tierMachine)
                    .setDurationModifier(1.6 / tierMachine);
            }
        }.noRecipeCaching()
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    public int getTierRecipes() {
        return 1;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String anyNormalCasing = StatCollector.translateToLocal("gt.mbtt.structure.any_normal_casing");
        String anyTieredGlass = StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass");
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(getMachineType())
            .addSteamBulkMachineInfo(8, 1.25f, 0.625f)
            .addInfo(StatCollector.translateToLocal("GT5U.MBTT.Steam.HighPressure"))
            .addInfo(StatCollector.translateToLocal("GT5U.MBTT.Steam.ScrewdriverMode"))
            .beginStructureBlock(9, 6, 5, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_small_cube_2nd_layer"))
            .addSteamHatch("1", anyNormalCasing, 1)
            .addSteamInputBus("1+", anyNormalCasing, 1)
            .addInputHatch("1+", anyNormalCasing, 1)
            .addSteamOutputBus("1+", anyNormalCasing, 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Basic"))
            .addCasing("55-59", Casings.BronzePlatedBricks.getLocalizedName(), false)
            .addCasing("24", anyTieredGlass, false)
            .addCasing("12", Casings.BronzePipeCasing.getLocalizedName(), false)
            .addCasing("8", Casings.BronzeGearBoxCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.HighPressure"))
            .addCasing("55-59", Casings.SolidSteelMachineCasing.getLocalizedName(), false)
            .addCasing("24", anyTieredGlass, false)
            .addCasing("12", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addCasing("8", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addSubChannel(STEAM_PRESSURE_TIER)
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        super.getInfoData(info);
        info.add(
            new ChatComponentTranslation(
                "gtpp.infodata.multi.steam.tier",
                new ChatComponentNumber(tierMachine)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "gtpp.infodata.multi.steam.parallel",
                new ChatComponentNumber(getMaxParallelRecipes())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(
            StatCollector.translateToLocal("GT5U.multiblock.runningMode") + " "
                + EnumChatFormatting.WHITE
                + tag.getString("mode")
                + EnumChatFormatting.RESET);
        list.add(
            StatCollector.translateToLocal("GTPP.machines.tier") + ": "
                + EnumChatFormatting.YELLOW
                + getSteamTierTextForWaila(tag)
                + EnumChatFormatting.RESET);
        list.add(
            StatCollector.translateToLocal("GT5U.multiblock.curparallelism") + ": "
                + EnumChatFormatting.BLUE
                + tag.getInteger("parallel")
                + EnumChatFormatting.RESET);
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("tierMachine", tierMachine);
        tag.setInteger("parallel", getTrueParallel());
        tag.setString("mode", getMachineModeName());
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("tierMachine", tierMachine);
        aNBT.setInteger("mMode", machineMode);
        aNBT.setInteger("tierMachineCasing", tierMachineCasing);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        tierMachine = aNBT.getInteger("tierMachine");
        machineMode = aNBT.getInteger("mMode");
        tierMachineCasing = aNBT.getInteger("tierMachineCasing");
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        super.onScrewdriverRightClick(side, aPlayer, aX, aY, aZ, aTool);
        setMachineMode(nextMachineMode());
        GTUtility
            .sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // don't rotate a washer, water will flow out.
        return (d, r, f) -> d.offsetY == 0 && r.isNotRotated();
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_STEAM_WASHER_LOOP;
    }

    @Override
    public boolean supportsMachineModeSwitch() {
        return true;
    }

    @Override
    public int nextMachineMode() {
        if (machineMode == MACHINEMODE_OREWASH) return MACHINEMODE_SIMPLEWASH;
        else return MACHINEMODE_OREWASH;
    }

    @Override
    public void setMachineModeIcons() {
        machineModeIcons.add(GTUITextures.OVERLAY_BUTTON_MACHINEMODE_WASHPLANT);
        machineModeIcons.add(GTUITextures.OVERLAY_BUTTON_MACHINEMODE_SIMPLEWASHER);
    }

    @Override
    public String getMachineModeKey() {
        return "GT5U.GTPP_MULTI_WASH_PLANT.mode." + machineMode;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) {
            if (mUpdate < -250) mUpdate = 50;
            if ((aTick % 1200) == 0) {
                isBroken = true;
            }
        }
    }

    private void checkForWater() {
        ExtendedFacing facing = getExtendedFacing();
        final ForgeDirection frontFacing = facing.getDirection();
        final Flip curFlip = facing.getFlip();
        IGregTechTileEntity gregTechTileEntity = this.getBaseMetaTileEntity();

        double xOffset = getExtendedFacing().getRelativeBackInWorld().offsetX;
        double zOffset = getExtendedFacing().getRelativeBackInWorld().offsetZ;
        double yOffset = getExtendedFacing().getRelativeBackInWorld().offsetY;

        switch (frontFacing) {
            case WEST -> {
                xOffset -= 1;
                zOffset += curFlip.isHorizontallyFlipped() ? -6 : 4;
            }
            case EAST -> {
                xOffset -= 1;
                zOffset += curFlip.isHorizontallyFlipped() ? 4 : -6;
            }
            case NORTH -> {
                zOffset -= 1;
                xOffset += curFlip.isHorizontallyFlipped() ? 4 : -6;
            }
            case SOUTH -> {
                zOffset -= 1;
                xOffset += curFlip.isHorizontallyFlipped() ? -6 : 4;
            }
        }

        int x = gregTechTileEntity.getXCoord();
        int y = gregTechTileEntity.getYCoord();
        int z = gregTechTileEntity.getZCoord();

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                Block tBlock = this.getBaseMetaTileEntity()
                    .getWorld()
                    .getBlock((int) (i + xOffset + x), (int) (y + yOffset), (int) (j + zOffset + z));
                if (tBlock == Blocks.air) {
                    if (tryConsumeWater()) {
                        this.getBaseMetaTileEntity()
                            .getWorld()
                            .setBlock(
                                (int) (i + xOffset + x),
                                (int) (y + yOffset),
                                (int) (j + zOffset + z),
                                Blocks.water);
                    }
                }
            }
        }
    }

    private boolean tryConsumeWater() {
        if (getStoredFluids() != null) {
            for (FluidStack waterCapacity : this.getStoredFluids()) {
                if (waterCapacity.isFluidEqual(Materials.Water.getFluid(1_000))) {
                    if (waterCapacity.amount >= 1000) {
                        waterCapacity.amount -= 1000;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTESteamMultiBlockBaseGui(this).withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_WASHPLANT,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_SIMPLEWASHER);
    }

}
