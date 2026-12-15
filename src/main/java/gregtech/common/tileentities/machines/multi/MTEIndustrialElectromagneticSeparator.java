package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.*;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_EMS;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_EMS_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_EMS_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_EMS_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.Arrays;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.MachineMode;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchMagnet;
import gregtech.api.modularui2.GTGuiTextures;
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
import gregtech.common.blocks.BlockCasings10;
import gregtech.common.items.MetaGeneratedItem01;
import gregtech.common.misc.GTStructureChannels;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIndustrialElectromagneticSeparator
    extends MTEExtendedPowerMultiBlockBase<MTEIndustrialElectromagneticSeparator>
    implements ISurvivalConstructable, ICasingTextureProvider {

    public enum MagnetTiers {

        Iron(8, 0.8D, 1.1D, false),
        Steel(24, 0.75D, 1.25D, false),
        Neodymium(48, 0.7D, 1.5D, false),
        Samarium(96, 0.6D, 2.0D, false),
        Tengam(256, 0.5D, 2.5D, true);

        final int maxParallel;
        final double euModifier, speedBoost;
        final boolean supportsExotic;

        MagnetTiers(int maxParallel, double euModifier, double speedBoost, boolean supportsExotic) {
            this.maxParallel = maxParallel;
            this.euModifier = euModifier;
            this.speedBoost = 1.0D / speedBoost;
            this.supportsExotic = supportsExotic;
        }

        public static String buildMagnetTooltip(MagnetTiers m) {
            String tooltip = StatCollector.translateToLocalFormatted(
                "gt.magnet.tooltip.base",
                EnumChatFormatting.LIGHT_PURPLE,
                Math.round((1F / m.speedBoost * 100) - 100),
                EnumChatFormatting.DARK_PURPLE,
                Math.round(m.euModifier * 100),
                EnumChatFormatting.AQUA,
                m.maxParallel);

            if (m.supportsExotic) {
                tooltip = tooltip + "\\n"
                    + StatCollector.translateToLocalFormatted(
                        "gt.magnet.tooltip.exotic",
                        EnumChatFormatting.BOLD,
                        EnumChatFormatting.GREEN,
                        EnumChatFormatting.RED);
            }

            return tooltip;
        }
    }

    final int MIN_CASING = 64;
    private MTEHatchMagnet mMagHatch = null;
    private MagnetTiers magnetTier = null;

    private static final MachineMode SEPARATOR = new MachineMode(
        RecipeMaps.electroMagneticSeparatorRecipes,
        "GT5U.INDUSTRIAL_ELECTROMAGNETIC_SEPARATOR.mode.0",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_SEPARATOR);
    private static final MachineMode POLARIZER = new MachineMode(
        RecipeMaps.polarizerRecipes,
        "GT5U.INDUSTRIAL_ELECTROMAGNETIC_SEPARATOR.mode.1",
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_POLARIZER);
    private static final List<MachineMode> MODES = List.of(SEPARATOR, POLARIZER);

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final IStructureDefinition<MTEIndustrialElectromagneticSeparator> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEIndustrialElectromagneticSeparator>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            (new String[][] { { "  CCC  ", "       ", "       ", "       ", "       ", "  B~B  " },
                { " CC CC ", "       ", "  BBB  ", "  AAA  ", "  BEB  ", " BBBBB " },
                { "CC   CC", "       ", " BBBBB ", " A   A ", " BBBBB ", "BBBBBBB" },
                { "C     C", "C     C", "CBBBBBC", "CA C AC", "CBBBBBC", "BBBBBBB" },
                { "CC   CC", "       ", " BBBBB ", " A   A ", " BBBBB ", "BBBBBBB" },
                { " CC CC ", "       ", "  BBB  ", "  AAA  ", "  BBB  ", " BBBBB " },
                { "  CCC  ", "   C   ", "   C   ", "   C   ", "   C   ", "  BBB  " } }))
        .addElement('A', chainAllGlasses())
        .addElement(
            'B',
            ofChain(
                buildHatchAdder(MTEIndustrialElectromagneticSeparator.class)
                    .atLeast(InputBus, OutputBus, Maintenance, Energy.or(MultiAmpEnergy))
                    .casingIndex(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(0))
                    .hint(1)
                    .buildAndChain(
                        onElementPass(
                            MTEIndustrialElectromagneticSeparator::onCasingAdded,
                            ofBlock(GregTechAPI.sBlockCasings10, 0)))))
        .addElement('C', ofFrame(Materials.NeodymiumMagnetic))
        .addElement(
            'E',
            buildHatchAdder(MTEIndustrialElectromagneticSeparator.class)
                .adder(MTEIndustrialElectromagneticSeparator::addMagHatch)
                .hatchId(MetaTileEntityIDs.MAG_HATCH.ID)
                .casingIndex(((BlockCasings10) GregTechAPI.sBlockCasings10).getTextureIndex(0))
                .hint(2)
                .exclusive()
                .build())
        .build();

    public MTEIndustrialElectromagneticSeparator(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEIndustrialElectromagneticSeparator(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTEIndustrialElectromagneticSeparator> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIndustrialElectromagneticSeparator(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_EMS,
            OVERLAY_FRONT_EMS_GLOW,
            OVERLAY_FRONT_EMS_ACTIVE,
            OVERLAY_FRONT_EMS_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings10, 0));
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.electromagnetic_separator"))
            .addMarkdown(
                new ResourceLocation("gregtech", "industrial-electromagnetic-separator"),
                ImmutableMap.<String, Object>builder().build())
            .beginStructureBlock(7, 6, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addCasing(MIN_CASING + "-73", Casings.MagTechCasing.getLocalizedName(), false)
            .addCasing("37", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.NeodymiumMagnetic), false)
            .addCasing("12", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addMiscHatch(
                "1",
                StatCollector.translateToLocal("GT5U.tooltip.structure.electromagnet_housing"),
                StatCollector.translateToLocal("gt.mbtt.structure.one_block_above_behind_controller"),
                2)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 3, 5, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 3, 5, 0, elementBudget, env, false, true);
    }

    private int mCasingAmount;

    private void onCasingAdded() {
        mCasingAmount++;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mCasingAmount = 0;
        mMagHatch = null;
        mExoticEnergyHatches.clear();
        mEnergyHatches.clear();

        if (!checkPiece(STRUCTURE_PIECE_MAIN, 3, 5, 0, errors)) return;
        checkCasingMin(errors, mCasingAmount, MIN_CASING);
        if (!mExoticEnergyHatches.isEmpty()) {
            if (!mEnergyHatches.isEmpty()) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
            if (mExoticEnergyHatches.size() != 1) errors.add(StructureErrorRegistry.ONE_ENERGY_HATCH_ON_MULTI_OR_LASER);
        } else {
            checkHasEnergyHatch(errors);
        }
        checkHasMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    private static final Knob<MagnetTiers> MAGNET = Knob
        .ofValues("gregtech:electromagnet", Arrays.asList(MagnetTiers.values()), MagnetTiers::name);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(MAGNET, this::findMagnet)
            .add(Knobs.EXOTIC_ENERGY_HATCH, () -> !mExoticEnergyHatches.isEmpty());
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final MagnetTiers magnet = knobs.get(MAGNET);
        final OverclockCalculator calculator = super.createCalculator(knobs);
        if (magnet == null) return calculator;

        return calculator.setEUtDiscount(magnet.euModifier)
            .setDurationModifier(magnet.speedBoost)
            .setParallel(magnet.maxParallel);
    }

    @Override
    @NotNull
    public CheckRecipeResult validateRecipe(KnobValues knobs, GTRecipe recipe) {
        final MagnetTiers magnet = knobs.get(MAGNET);
        if (magnet == null) return SimpleCheckRecipeResult.ofFailure("electromagnet_missing");
        if (knobs.get(Knobs.EXOTIC_ENERGY_HATCH) && !magnet.supportsExotic) {
            return SimpleCheckRecipeResult.ofFailure("electromagnet_insufficient");
        }
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().noRecipeCaching();
    }

    @Nonnull
    @Override
    public List<MachineMode> getMachineModes() {
        return MODES;
    }

    @Override
    public int getRecipeCatalystPriority() {
        return -10;
    }

    // TODO remove after 2.10
    @Override
    protected void migrateMachineModeNBT(NBTTagCompound aNBT) {
        if (!aNBT.hasKey("polarizerMode")) return;
        aNBT.setInteger("machineMode", MODES.indexOf(aNBT.getBoolean("polarizerMode") ? POLARIZER : SEPARATOR));
        aNBT.removeTag("polarizerMode");
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        setMachineMode(nextMachineMode());
        GTUtility
            .sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", new ChatComponentTranslation(getMachineModeKey()));
    }

    @Override
    public void clearHatches() {
        super.clearHatches();
        mExoticEnergyHatches.clear();
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setString("mode", getMachineModeName());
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
    public boolean supportsInputSeparation() {
        return true;
    }

    private MagnetTiers findMagnet() {
        magnetTier = null;
        if (mMagHatch != null) {
            ItemStack aSlot = mMagHatch.getStackInSlot(0);
            if (aSlot != null) {
                switch (aSlot.getItemDamage()) {
                    case 32345 -> magnetTier = MagnetTiers.Iron;
                    case 32346 -> magnetTier = MagnetTiers.Steel;
                    case 32347 -> magnetTier = MagnetTiers.Neodymium;
                    case 32348 -> magnetTier = MagnetTiers.Samarium;
                    case 32349 -> magnetTier = MagnetTiers.Tengam;
                    default -> magnetTier = null;
                }
            }

        }
        return magnetTier;
    }

    public static boolean isValidElectromagnet(ItemStack aMagnet) {
        return aMagnet != null && aMagnet.getItem() instanceof MetaGeneratedItem01
            && aMagnet.getItemDamage() >= 32345
            && aMagnet.getItemDamage() <= 32349;
    }

    private boolean addMagHatch(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (aTileEntity != null) {
            final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
            if (aMetaTileEntity instanceof MTEHatchMagnet) {
                ((MTEHatchMagnet) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                if (mMagHatch == null) {
                    mMagHatch = (MTEHatchMagnet) aMetaTileEntity;
                    return true;
                }
            }
        }
        return false;
    }
}
