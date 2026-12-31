package gregtech.common.tileentities.machines.multi.pcb;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.GTValues.VN;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ASSEMBLY_LINE_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.GregTechTileClientEvents;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchNanite;
import gregtech.api.objects.ArtificialOrganism;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.metadata.PCBFactoryTierKey;
import gregtech.api.recipe.metadata.PCBFactoryUpgrade;
import gregtech.api.recipe.metadata.PCBFactoryUpgradeKey;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.DataStickDisplay;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.api.util.recipe.AORecipeData;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.blocks.BlockCasings8;
import gregtech.common.gui.modularui.multiblock.MTEPCBFactoryGui;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@SuppressWarnings("SpellCheckingInspection")
@IMetaTileEntity.SkipGenerateDescription
public class MTEPCBFactory extends MTEExtendedPowerMultiBlockBase<MTEPCBFactory>
    implements ISurvivalConstructable, INEIPreviewModifier, ICasingTextureProvider {

    public static final int UPGRADE_RANGE = 16;
    private static final String tier1 = "tier1";
    private static final String tier2 = "tier2";
    private static final String tier3 = "tier3";
    private static final int COOLANT_CONSUMED_PER_SEC = 10;
    private static final double NANITE_PARALLEL_EXPONENT = 0.75;
    private static final int MAX_PARALLEL = 256;
    public static final int MIN_TRACE_SIZE = 50;
    public static final int MAX_TRACE_SIZE = 200;
    private float mRoughnessMultiplier = 1;
    private boolean processingWetware;
    private byte mTier = 1;
    private int mMaxParallel = 0;
    private int casingAmount;

    // for backwards compatibility (upgrades don't need a controller in this mode)
    private CompatMode compatMode = new CompatMode();
    private static final String OCUpgradeCompat = "OCUpgradeCompat";

    private MTEPCBBioChamber mBioChamber;
    private int mBioChamberX;
    private int mBioChamberY;
    private int mBioChamberZ;
    private MTEPCBCoolingTower mCoolingTower;
    private int mCoolingTowerX;
    private int mCoolingTowerY;
    private int mCoolingTowerZ;
    private final ArrayList<MTEHatchNanite> naniteBuses = new ArrayList<>();
    private static final byte mTextureBitmap = 0b1;
    private static final IStructureDefinition<MTEPCBFactory> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEPCBFactory>builder()
        .addShape(
            tier1,
            transpose(
                new String[][] {
                    // spotless:off
                    {"       ", "E     E", "E     E", "EEEEEEE", "E     E", "E     E", "       "},
                    {"EEEEEEE", "CAAAAAC", "CAAAAAC", "CCCCCCC", "CCCCCCC", "CCCCCCC", "E     E"},
                    {"EAAAAAE", "C-----C", "C-----C", "C-----C", "C-----C", "C-----C", "ECCCCCE"},
                    {"EAAAAAE", "C-----C", "B-----B", "B-----B", "B-----B", "C-----C", "ECCCCCE"},
                    {"EAAAAAE", "C-----C", "B-FFF-B", "B-FFF-B", "B-FFF-B", "C-----C", "EPPPPPE"},
                    {"ECC~CCE", "CDDDDDC", "CDDDDDC", "CDDDDDC", "CDDDDDC", "CDDDDDC", "EPPPPPE"}
                    //spotless:on
                }))
        .addShape(
            tier2,
            transpose(
                new String[][] {
                    // spotless:off
                    {"    ", "    ", "    ", "HGGH", "HGGH", "HGGH", "HGGH", "HGGH", "    ", "    ", "    "},
                    {"    ", "    ", "HGGH", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "HGGH", "    ", "    "},
                    {"    ", "HGGH", "GGGG", "G  G", "G  G", "G  G", "G  G", "G  G", "GGGG", "HGGH", "    "},
                    {"    ", "HGGH", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "HGGH", "    "},
                    {"HGGH", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "HGGH"},
                    {"HGGH", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "G  G", "HGGH"},
                    {"HGGH", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "GGGG", "HGGH"}
                    //spotless:on
                }))
        .addShape(
            tier3,
            transpose(
                new String[][] {
                    // spotless:off
                    {"       ", "       ", "       ", "       ", "   I   ", "   I   ", "       ", "       ", "       ", "       "},
                    {"       ", "       ", "       ", "   I   ", "   I   ", "   I   ", "   I   ", "       ", "       ", "       "},
                    {"       ", "       ", "  KKK  ", "  KIK  ", "  K K  ", "  K K  ", "   I   ", "       ", "       ", "       "},
                    {"       ", "       ", "  KKK  ", "  K K  ", "  K K  ", "  K K  ", "   I   ", "       ", "       ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", "  K K  ", "   I   ", "       ", "       ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", "  K K  ", "   I   ", "       ", "       ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", "  K K  ", "  KIK  ", "       ", "       ", "       "},
                    {"       ", "  I I  ", " I K I ", " I   I ", " I   I ", "  K K  ", "  KIK  ", "       ", "       ", "       "},
                    {"       ", "  I I  ", " I K I ", " I   I ", " I   I ", "  K K  ", "  K K  ", "  KKK  ", "       ", "       "},
                    {"       ", "  I I  ", " I K I ", " I   I ", " I   I ", "  K K  ", "  K K  ", "  KKK  ", "       ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", "  K K  ", "  K K  ", "  K K  ", "  K K  ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "       ", "  KKK  ", "  K K  ", "  K K  ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "       ", "  KKK  ", "  K K  ", "  K K  ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "       ", "  KKK  ", "  K K  ", "  K K  ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {"       ", "  III  ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", " I   I ", "  III  ", "       "},
                    {" II~II ", "IIIIIII", "IIIIIII", "IIIIIII", "IIIIIII", "IIIIIII", "IIIIIII", "IIIIIII", "IIIIIII", " IIIII "}
                    //spotless:on
                }))
        .addShape(
            OCUpgradeCompat,
            transpose(
                new String[][] {
                    // spotless:off
                    {"     ", "     ","  L  ","     ","     "}
                    //spotless:on
                }))
        .addElement('A', chainAllGlasses())
        .addElement('B', ofBlock(GregTechAPI.sBlockCasings3, 10))
        .addElement('C', ofBlock(GregTechAPI.sBlockCasings8, 11))
        .addElement('D', ofBlock(GregTechAPI.sBlockReinforced, 2))
        .addElement('E', ofFrame(Materials.DamascusSteel))
        .addElement('F', ofFrame(Materials.VibrantAlloy))
        .addElement('G', ofBlock(GregTechAPI.sBlockCasings8, 12))
        .addElement('H', ofFrame(Materials.Duranium))
        .addElement(
            'I',
            buildHatchAdder(MTEPCBFactory.class)
                .atLeast(
                    InputHatch,
                    OutputBus,
                    InputBus,
                    Maintenance,
                    Energy.or(ExoticEnergy),
                    SpecialHatchElement.NaniteBus)
                .hint(1)
                .casingIndex(((BlockCasings8) GregTechAPI.sBlockCasings8).getTextureIndex(13))
                .buildAndChain(
                    onElementPass(
                        MTEPCBFactory::onCasingAdded,
                        Casings.RadiationProofPhotolithographicFrameworkCasing.asElement())))
        .addElement('K', ofBlock(GregTechAPI.sBlockCasings8, 10))
        .addElement(
            'L',
            InputHatch.withAdder(MTEPCBFactory::addCoolantInputToMachineList)
                .newAny(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings8, 12), 2))
        .addElement(
            'P',
            buildHatchAdder(MTEPCBFactory.class)
                .atLeast(
                    InputHatch,
                    OutputBus,
                    InputBus,
                    Maintenance,
                    Energy.or(ExoticEnergy),
                    SpecialHatchElement.NaniteBus)
                .hint(1)
                .casingIndex(((BlockCasings8) GregTechAPI.sBlockCasings8).getTextureIndex(11))
                .buildAndChain(GregTechAPI.sBlockCasings8, 11))
        .build();

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        if (stackSize.stackSize < 3) {
            buildPiece(tier1, stackSize, hintsOnly, 3, 5, 0);
            if (stackSize.stackSize == 2) {
                buildPiece(tier2, stackSize, hintsOnly, 7, 6, 2);
            }
            return;
        }
        buildPiece(tier3, stackSize, hintsOnly, 3, 21, 0);
    }

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        int built = 0;
        if (mMachine) return -1;
        if (stackSize.stackSize < 3) {
            built += survivalBuildPiece(tier1, stackSize, 3, 5, 0, elementBudget, env, false, true);
            if (stackSize.stackSize == 2) {
                built += survivalBuildPiece(tier2, stackSize, 7, 6, 2, elementBudget, env, false, true);
            }
        } else {
            built += survivalBuildPiece(tier3, stackSize, 3, 21, 0, elementBudget, env, false, true);
        }
        return built;
    }

    public MTEPCBFactory(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEPCBFactory(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEPCBFactory(this.mName);
    }

    @Override
    public byte getUpdateData() {
        return (mTier < 3 ? 0 : mTextureBitmap);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_ASSEMBLY_LINE,
            OVERLAY_FRONT_ASSEMBLY_LINE_GLOW,
            OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE,
            OVERLAY_FRONT_ASSEMBLY_LINE_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return BlockIcons
            .getCasingTextureForId(((BlockCasings8) GregTechAPI.sBlockCasings8).getTextureIndex(mTier < 3 ? 11 : 13));
    }

    @Override
    public IStructureDefinition<MTEPCBFactory> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void receiveClientEvent(byte eventID, byte value) {
        if (eventID == 1) {
            if ((value & 1) == 1) {
                mTier = 3;
            }
        }
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        casingAmount = 0;

        byte newTier = checkForNewTier();
        if (newTier == 0) {
            errors.add(StructureErrorRegistry.UNKNOWN_TIER);
            return;
        }
        if (newTier != mTier) {
            mTier = newTier;
            getBaseMetaTileEntity().sendBlockEvent(GregTechTileClientEvents.CHANGE_CUSTOM_DATA, getUpdateData());
        }

        if (compatMode.isSet && compatMode.OCTier != 0) {
            if (!checkPiece(OCUpgradeCompat, compatMode.OCX, 0, compatMode.OCZ, errors)) return;
        }
        if (newTier == 3) checkCasingMin(errors, casingAmount, 256); // 292 - 36

        checkExoticAndNormalEnergyHatches(errors);
        checkOneMaintenanceHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
    }

    /**
     * check wether the tier of the structure has changed.
     * Optimised by first looking at the previously known structure tier
     *
     * @return 0 = invalid, others = tier number
     */
    private byte checkForNewTier() {
        if (mTier < 3) {
            byte tier1Or2 = getTier1Or2();
            if (tier1Or2 > 0) return tier1Or2;
            return (byte) (checkPiece(tier3, 3, 21, 0, null) ? 3 : 0);
        }

        // mTier == 3
        return checkPiece(tier3, 3, 21, 0, null) ? 3 : getTier1Or2();
    }

    /**
     * return wether the structure is tier 1, 2 or neither
     *
     * @return 0 = neither tier 1 or 2, 1 = tier 1, 2 = tier 2
     */
    private byte getTier1Or2() {
        if (checkPiece(tier1, 3, 5, 0, null)) {
            return (byte) (checkPiece(tier2, 7, 6, 2, null) ? 2 : 1);
        }
        return 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.pcbFactoryRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                processingWetware = false;
                // Here we check the dynamic parallels, which depend on the recipe
                int numberOfNanites = 0;
                Materials naniteMaterial = recipe.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL);
                if (naniteMaterial != null) {
                    if (naniteBuses.isEmpty()) {
                        return SimpleCheckRecipeResult.ofFailure("nanites_missing");
                    }
                    boolean nanitesFound = false;
                    for (MTEHatchNanite naniteBus : naniteBuses) {
                        ItemStack storedNanites = naniteBus.getItemStack();
                        Materials storedNaniteMaterial = naniteBus.getStoredNaniteMaterial();
                        if (storedNanites == null || storedNaniteMaterial != naniteMaterial) {
                            continue;
                        }
                        numberOfNanites = naniteBus.getItemCount();
                        nanitesFound = true;
                        break;
                    }
                    if (!nanitesFound) {
                        return SimpleCheckRecipeResult.ofFailure("nanites_missing");
                    }
                }
                maxParallel = (int) Math
                    .min(Math.max(Math.ceil(Math.pow(numberOfNanites, NANITE_PARALLEL_EXPONENT)), 1), MAX_PARALLEL);
                mMaxParallel = maxParallel;

                PCBFactoryUpgrade requiredUpgrade = recipe.getMetadata(PCBFactoryUpgradeKey.INSTANCE);
                if (!compatMode.isSet) {
                    if (requiredUpgrade == PCBFactoryUpgrade.BIO && mBioChamber == null
                        || requiredUpgrade == PCBFactoryUpgrade.BIO && !mBioChamber.isAllowedToWork())
                        return SimpleCheckRecipeResult.ofFailure("bio_upgrade_missing");
                } else {
                    if (requiredUpgrade == PCBFactoryUpgrade.BIO && !compatMode.bioUpgrade) {
                        return SimpleCheckRecipeResult.ofFailure("bio_upgrade_missing");
                    }
                }
                int requiredPCBTier = recipe.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 1);
                if (requiredPCBTier > mTier) return CheckRecipeResultRegistry.insufficientMachineTier(requiredPCBTier);

                if (!compatMode.isSet) {
                    AORecipeData aoData = recipe.getMetadata(GTRecipeConstants.AO_DATA);
                    if (aoData != null) {
                        ArtificialOrganism organism = getBioChamberAO();
                        int aoCost = organism == null ? 0
                            : (int) Math.round(aoData.requiredCount * organism.getAOConsumptionMultiplier());
                        if (isWetwareRecipe(recipe)) {
                            // Wetware boards run normally without AOs; AOs are only spent for the speed bonus.
                            if (organism != null
                                && (organism.immortal || (organism.getIntelligence() >= aoData.requiredIntelligence
                                    && organism.getCount() > aoCost))) {
                                organism.consumeAOs(aoCost);
                                processingWetware = true;
                            }
                        } else {
                            if (organism == null) return SimpleCheckRecipeResult.ofFailure("missing_ao");
                            if (!organism.immortal && organism.getCount() <= aoCost)
                                return SimpleCheckRecipeResult.ofFailure("insufficient_ao");
                            if (organism.getIntelligence() < aoData.requiredIntelligence)
                                return SimpleCheckRecipeResult.ofFailure("ao_too_stupid");
                            organism.consumeAOs(aoCost);
                        }
                    }
                }

                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
                int structures = 1;
                if (mBioChamber != null) {
                    structures++;
                }
                if (mCoolingTower != null) {
                    structures++;
                }
                double durationModifier = getDurationMultiplierFromRoughness();
                if (processingWetware) {
                    ArtificialOrganism organism = getBioChamberAO();
                    if (organism != null) durationModifier *= organism.calculateSpeedBonus();
                }
                if (compatMode.isSet) {
                    structures = 1;
                    if (compatMode.OCTier != 0 || mCoolingTower != null) {
                        structures++;
                    }
                    if (compatMode.bioUpgrade) structures++;
                    return super.createOverclockCalculator(recipe).setNoOverclock(!isOC())
                        .setEUtDiscount(Math.sqrt(structures))
                        .setDurationModifier(durationModifier)
                        .setDurationDecreasePerOC(compatMode.OCTier == 2 ? 4.0 : 2.0);
                }
                if (mCoolingTower != null) {
                    return super.createOverclockCalculator(recipe).setNoOverclock(!isOC())
                        .setEUtDiscount(Math.sqrt(structures))
                        .setDurationModifier(durationModifier)
                        .setDurationDecreasePerOC(!mCoolingTower.isTier1 ? 4.0 : 2.0);
                }
                return super.createOverclockCalculator(recipe).setNoOverclock(!isOC())
                    .setEUtDiscount(Math.sqrt(structures))
                    .setDurationModifier(durationModifier);
            }

            @Nonnull
            @Override
            protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
                int structures = 1;
                if (mBioChamber != null) {
                    structures++;
                }
                if (mCoolingTower != null) {
                    structures++;
                }
                return super.createParallelHelper(recipe).setEUtModifier((float) Math.sqrt(structures))
                    .setChanceMultiplier(mRoughnessMultiplier);
            }
        };
    }

    private boolean isOC() {
        if (compatMode.isSet && compatMode.OCTier != 0) {
            return true;
        }
        if (mCoolingTower == null) return false;

        return mCoolingTower.isAllowedToWork();
    }

    private double getDurationMultiplierFromRoughness() {
        return mRoughnessMultiplier * mRoughnessMultiplier;
    }

    private ArtificialOrganism getBioChamberAO() {
        if (mBioChamber == null || !mBioChamber.isAllowedToWork()) return null;
        return mBioChamber.getAO();
    }

    private static boolean isWetwareRecipe(GTRecipe recipe) {
        if (recipe.mOutputs == null) return false;
        for (ItemStack output : recipe.mOutputs) {
            if (ItemList.Circuit_Board_Wetware_Extreme.isStackEqual(output, false, true)) return true;
        }
        return false;
    }

    private int ticker = 0;

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) {
            return false;
        }

        if (ticker % 20 == 0) {
            if (isOC()) {
                if (compatMode.isSet && compatMode.OCTier != 0) {
                    if (compatMode.coolantHatch != null) {
                        FluidStack tFluid = compatMode.OCTier == 1
                            ? GTModHandler.getDistilledWater(COOLANT_CONSUMED_PER_SEC)
                            : Materials.SuperCoolant.getFluid(COOLANT_CONSUMED_PER_SEC);
                        if (!drain(compatMode.coolantHatch, tFluid, true)) {
                            stopMachine(ShutDownReasonRegistry.outOfFluid(tFluid));
                        }
                    } else {
                        stopMachine(ShutDownReasonRegistry.STRUCTURE_INCOMPLETE);
                    }
                } else {
                    FluidStack tFluid = mCoolingTower.isTier1 ? GTModHandler.getDistilledWater(COOLANT_CONSUMED_PER_SEC)
                        : Materials.SuperCoolant.getFluid(COOLANT_CONSUMED_PER_SEC);
                    if (!mCoolingTower.drain(mCoolingTower.mCoolantInputHatch, tFluid, true)) {
                        stopMachine(ShutDownReasonRegistry.outOfFluid(tFluid));
                        return false;
                    }
                }
            }
            ticker = 0;
        }

        ticker++;

        return true;
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        if (mCoolingTower != null) {
            mCoolingTower.cancelRecipe(this);
        }
        if (mBioChamber != null) {
            mBioChamber.cancelRecipe(this);
        }
        super.stopMachine(reason);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aBaseMetaTileEntity.isServerSide()) {
            // TODO: Look for proper fix
            // Updates every 10 sec
            if (mUpdate <= -150) mUpdate = 50;
        }
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (!(aPlayer instanceof EntityPlayerMP)) return;

        // Save link data to data stick, very similar to Crafting Input Buffer.

        ItemStack dataStick = aPlayer.inventory.getCurrentItem();
        if (!ItemList.Tool_DataStick.isStackEqual(dataStick, false, true)) return;

        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", "PCBFactory");
        tag.setInteger("x", aBaseMetaTileEntity.getXCoord());
        tag.setInteger("y", aBaseMetaTileEntity.getYCoord());
        tag.setInteger("z", aBaseMetaTileEntity.getZCoord());

        DataStickDisplay
            .write(dataStick, tag, "pcb_link", tag.getInteger("x"), tag.getInteger("y"), tag.getInteger("z"));
        aPlayer.addChatMessage(new ChatComponentTranslation("GT5U.chat.link.saved"));
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return (int) (10000f * mRoughnessMultiplier);
    }

    private int getTier() {
        return mTier;
    }

    private ExtendedFacing transformFacing(ExtendedFacing facing) {
        ForgeDirection curDirection = facing.getDirection();
        Rotation curRotation = facing.getRotation();
        Flip curFlip = facing.getFlip();
        ForgeDirection newDirection = curDirection;
        Rotation newRotation = curRotation;
        Flip newFlip = curFlip;

        if (curDirection == ForgeDirection.UP || curDirection == ForgeDirection.DOWN) {
            switch (curRotation) {
                case CLOCKWISE, COUNTER_CLOCKWISE -> {
                    newFlip = curFlip == Flip.NONE ? Flip.HORIZONTAL : Flip.NONE;
                    newDirection = curDirection == ForgeDirection.UP ? ForgeDirection.NORTH : ForgeDirection.SOUTH;
                }
                case NORMAL -> {
                    newRotation = curDirection == ForgeDirection.UP ? Rotation.CLOCKWISE : Rotation.COUNTER_CLOCKWISE;
                    newDirection = curDirection == ForgeDirection.UP ? ForgeDirection.EAST : ForgeDirection.WEST;
                    newFlip = Flip.NONE;
                }
                case UPSIDE_DOWN -> {
                    newRotation = curDirection == ForgeDirection.UP ? Rotation.COUNTER_CLOCKWISE : Rotation.CLOCKWISE;
                    newDirection = curDirection == ForgeDirection.UP ? ForgeDirection.EAST : ForgeDirection.WEST;
                    newFlip = Flip.NONE;
                }
            }
        } else if (curRotation == Rotation.CLOCKWISE || curRotation == Rotation.COUNTER_CLOCKWISE) {
            newFlip = curRotation == Rotation.CLOCKWISE ? curFlip == Flip.NONE ? Flip.NONE : Flip.HORIZONTAL
                : curFlip != Flip.NONE ? Flip.NONE : Flip.HORIZONTAL;
            newDirection = curRotation == Rotation.CLOCKWISE ? ForgeDirection.UP : ForgeDirection.DOWN;
        } else {
            newDirection = switch (curDirection) {
                case EAST -> ForgeDirection.SOUTH;
                case NORTH -> ForgeDirection.EAST;
                case WEST -> ForgeDirection.NORTH;
                case SOUTH -> ForgeDirection.WEST;
                default -> curDirection;
            };
        }

        if (curRotation == Rotation.UPSIDE_DOWN) {
            if (curDirection != ForgeDirection.UP && curDirection != ForgeDirection.DOWN) {
                newFlip = curFlip == Flip.NONE ? Flip.HORIZONTAL : Flip.NONE;
            }
        }

        return ExtendedFacing.of(newDirection, newRotation, newFlip);
    }

    @Override
    protected long getActualEnergyUsage() {
        return (-this.lEUt * 10000) / Math.min(Math.max(1000, mEfficiency), 10000);
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        inputSeparation = !inputSeparation;
        GTUtility.sendChatTrans(
            aPlayer,
            inputSeparation ? "GT5U.machines.separatebus.true" : "GT5U.machines.separatebus.false");
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEPCBFactoryGui(this);
    }

    public int getTraceSize() {
        return Math.round(100f / mRoughnessMultiplier);
    }

    public void setTraceSize(int value) {
        mRoughnessMultiplier = 100f / MathHelper.clamp_int(value, MIN_TRACE_SIZE, MAX_TRACE_SIZE);
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        long storedEnergy = 0;
        long maxEnergy = 0;
        for (MTEHatch tHatch : getExoticAndNormalEnergyHatchList()) {
            storedEnergy += tHatch.getBaseMetaTileEntity()
                .getStoredEU();
            maxEnergy += tHatch.getBaseMetaTileEntity()
                .getEUCapacity();
        }
        long voltage = getAverageInputVoltage();
        long amps = getMaxInputAmps();

        int mCurrentParallel = 0;
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.Progress.fmt.s",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.energy.fmt",
                new ChatComponentNumber(storedEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(maxEnergy).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.usage.fmt",
                new ChatComponentNumber(getActualEnergyUsage())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.mei.fmt.xA",
                new ChatComponentNumber(voltage).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentNumber(amps).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW)),
                new ChatComponentText(VN[GTUtility.getTier(voltage)])
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.problems.efficiency.fmt",
                new ChatComponentNumber(getIdealStatus() - getRepairStatus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)),
                new ChatComponentNumber(mEfficiency / 100.0F).appendText(" %")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        info.add(
            new ChatComponentTranslation("GT5U.multiblock.parallelism").appendText(": ")
                .appendSibling(
                    new ChatComponentNumber(mMaxParallel)
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)))
                .appendText(", ")
                .appendSibling(new ChatComponentTranslation("GT5U.multiblock.curparallelism"))
                .appendText(": ")
                .appendSibling(
                    new ChatComponentNumber(mCurrentParallel)
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
        IChatComponent upgrades = new ChatComponentText("");
        if (mBioChamber == null && mCoolingTower == null) {
            upgrades.appendSibling(
                new ChatComponentTranslation("GT5U.infodata.none")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED)));
        }
        if (mBioChamber != null) {
            upgrades.appendSibling(
                new ChatComponentTranslation("gt.blockmachines.multimachine.pcbbiochamber.name")
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)));
            if (mCoolingTower != null) upgrades.appendText(", ");
        }
        if (mCoolingTower != null) {
            upgrades.appendSibling(
                new ChatComponentTranslation(
                    "GT5U.infodata.pcb_factory.cooling_tower",
                    new ChatComponentTranslation("gt.blockmachines.multimachine.pcbcoolingtower.name"),
                    new ChatComponentNumber(mCoolingTower.isTier1 ? 1 : 2)
                        .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GOLD)))
                            .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)));
        }
        info.add(new ChatComponentTranslation("GT5U.infodata.pcb_factory.upgrades", upgrades));
        /* 8 */
        info.add(
            new ChatComponentTranslation(
                "GT5U.multiblock.recipesDone.fmt",
                new ChatComponentNumber(recipesDone).setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN))));
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        // spotless:off
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String lowerBackCasing = StatCollector.translateToLocal("gt.mbtt.structure.any_lower_back_casing");
        String photolithographicCasing = StatCollector
            .translateToLocal("gt.mbtt.structure.any_photolithographic_casing");
        String naniteBus = StatCollector.translateToLocal("GT5U.MBTT.NaniteContainmentBus");
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.circuit_board_fabricator"))
            .addMarkdown(
                new ResourceLocation("gregtech", "pcb-factory"),
                ImmutableMap.of(
                    "exponent", NANITE_PARALLEL_EXPONENT,
                    "max_parallel", MAX_PARALLEL,
                    "coolant", COOLANT_CONSUMED_PER_SEC))
            .addSupportAny()
            .beginStructureBlock(7, 6, 7, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_bottom_center"))
            .addEnergyHatch("1-2", lowerBackCasing, 1)
            .addMaintenanceHatch("1", lowerBackCasing, 1)
            .addInputBus("1+", lowerBackCasing, 1)
            .addInputHatch("1+", lowerBackCasing, 1)
            .addOutputBus("1+", lowerBackCasing, 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.One"))
            .addStructureInfo(EnumChatFormatting.ITALIC + StatCollector.translateToLocalFormatted("gt.mbtt.structure.unlocks_tier_recipes", 1))
            .addCasing("67-72", Casings.BasicPhotolithographicFrameworkCasing.getLocalizedName(), false)
            .addCasing("40", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.DamascusSteel), false)
            .addCasing("25", ItemList.Block_Plascrete.get(1).getDisplayName(), false)
            .addCasing("25", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("12", Casings.GrateMachineCasing.getLocalizedName(), false)
            .addCasing("9", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.VibrantAlloy), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Two") + " " + EnumChatFormatting.BLUE + StatCollector.translateToLocalFormatted("gt.mbtt.structure.adds_to_tier", 1))
            .addStructureInfo(EnumChatFormatting.ITALIC + StatCollector.translateToLocalFormatted("gt.mbtt.structure.unlocks_tier_recipes_and_parallels", 2, OrePrefixes.nanite.getLocalizedNameForItem(Materials.Silver)))
            .addCasing("158", Casings.ReinforcedPhotolithographicFrameworkCasing.getLocalizedName(), false)
            .addCasing("34", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Duranium), false)
            .addMiscHatch("0-1", naniteBus, lowerBackCasing, 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Three") + " " + EnumChatFormatting.BLUE + StatCollector.translateToLocal("gt.mbtt.structure.new_structure"))
            .addStructureInfo(EnumChatFormatting.ITALIC + StatCollector.translateToLocalFormatted("gt.mbtt.structure.unlocks_tier_recipes_and_parallels", 3, OrePrefixes.nanite.getLocalizedNameForItem(Materials.Gold)))
            .addCasing("256-292", Casings.RadiationProofPhotolithographicFrameworkCasing.getLocalizedName(), false)
            .addCasing("76", Casings.RadiantNaquadahAlloyCasing.getLocalizedName(), false)
            .addMiscHatch("0-1", naniteBus, photolithographicCasing, 1)
            .addEnergyHatch("1-2", photolithographicCasing, 1)
            .addMaintenanceHatch("1", photolithographicCasing, 1)
            .addInputBus("1+", photolithographicCasing, 1)
            .addInputHatch("1+", photolithographicCasing, 1)
            .addOutputBus("1+", photolithographicCasing, 1)
            .addStructureInfo("")
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.structuretier"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void onBlockDestroyed() {
        if (mBioChamber != null) {
            mBioChamber.removeController(this);
        }
        if (mCoolingTower != null) {
            mCoolingTower.removeController(this);
        }

        super.onBlockDestroyed();
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (mBioChamber != null) {
            NBTTagCompound bioChamber = new NBTTagCompound();
            bioChamber.setInteger("x", mBioChamberX);
            bioChamber.setInteger("y", mBioChamberY);
            bioChamber.setInteger("z", mBioChamberZ);
            aNBT.setTag("mBioChamber", bioChamber);
        }
        if (mCoolingTower != null) {
            NBTTagCompound coolingTower = new NBTTagCompound();
            coolingTower.setInteger("x", mCoolingTowerX);
            coolingTower.setInteger("y", mCoolingTowerY);
            coolingTower.setInteger("z", mCoolingTowerZ);
            aNBT.setTag("mCoolingTower", coolingTower);
        }
        if (compatMode.isSet) {
            compatMode.saveNBTData(aNBT);
        }
        aNBT.setFloat("mRoughnessMultiplier", mRoughnessMultiplier);
        aNBT.setByte("mTier", mTier);
    }

    @Override
    public void loadNBTData(final NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        if (aNBT.hasKey("mSeparate")) {
            // backwards compatibility
            inputSeparation = aNBT.getBoolean("mSeparate");
        }

        if (aNBT.hasKey("mSetTier")) {
            // backwards compatibility
            boolean mBioUpgrade = aNBT.getBoolean("mBioUpgrade");
            boolean mOCTier1 = aNBT.getBoolean("mOCTier1Upgrade");
            boolean mOCTier2 = aNBT.getBoolean("mOCTier2Upgrade");
            // set compatibility mode if any of these upgrades are enabled
            compatMode.isSet = mBioUpgrade || mOCTier1 || mOCTier2;
            compatMode.bioUpgrade = mBioUpgrade;

            if (mOCTier1) {
                compatMode.OCX = aNBT.getInteger("mOCTier1OffsetX");
                compatMode.OCZ = aNBT.getInteger("mOCTier1OffsetZ");
                compatMode.OCTier = 1;
            }
            if (mOCTier2) {
                compatMode.OCX = aNBT.getInteger("mOCTier2OffsetX");
                compatMode.OCZ = aNBT.getInteger("mOCTier2OffsetZ");
                compatMode.OCTier = 2;
            }
        }
        // more backwards compatibility, but the NBT already contains the required data.
        if (aNBT.hasKey("compatMode")) {
            compatMode = new CompatMode(aNBT);
        }

        if (aNBT.hasKey("mBioChamber")) {
            NBTTagCompound bioChamber = aNBT.getCompoundTag("mBioChamber");
            mBioChamberX = bioChamber.getInteger("x");
            mBioChamberY = bioChamber.getInteger("y");
            mBioChamberZ = bioChamber.getInteger("z");
        }
        if (aNBT.hasKey("mCoolingTower")) {
            NBTTagCompound coolingTower = aNBT.getCompoundTag("mCoolingTower");
            mCoolingTowerX = coolingTower.getInteger("x");
            mCoolingTowerY = coolingTower.getInteger("y");
            mCoolingTowerZ = coolingTower.getInteger("z");
        }

        if (aNBT.hasKey("mRoughnessMultiplier")) {
            mRoughnessMultiplier = MathHelper
                .clamp_float(aNBT.getFloat("mRoughnessMultiplier"), 100f / MAX_TRACE_SIZE, 100f / MIN_TRACE_SIZE);
        }
        mTier = aNBT.getByte("mTier");
    }

    public boolean addCoolantInputToMachineList(IGregTechTileEntity aTileEntity, int aBaseCasingIndex) {
        if (compatMode.isSet) {
            if (aTileEntity == null) return false;
            IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
            if (aMetaTileEntity == null) return false;
            if (aMetaTileEntity instanceof MTEHatchInput) {
                addIfSmartInput(aMetaTileEntity);
                ((MTEHatch) aMetaTileEntity).updateTexture(aBaseCasingIndex);
                ((MTEHatchInput) aMetaTileEntity).mRecipeMap = null;
                compatMode.coolantHatch = (MTEHatchInput) aMetaTileEntity;
                return true;
            }
        }
        return false;
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_ASSEMBLER;
    }

    public boolean addNaniteBusToMachineList(IGregTechTileEntity tileEntity, int baseCasingIndex) {
        if (tileEntity == null) return false;
        IMetaTileEntity metaTileEntity = tileEntity.getMetaTileEntity();
        if (metaTileEntity instanceof MTEHatchNanite naniteBus) {
            addIfSmartInput(naniteBus);
            naniteBus.updateTexture(baseCasingIndex);
            this.naniteBuses.add(naniteBus);
            return true;
        }
        return false;
    }

    public void registerLinkedUnit(MTEPCBUpgradeBase<?> unit) {
        if (unit instanceof MTEPCBBioChamber) {
            if (mBioChamber != null && mBioChamber != unit) {
                mBioChamber.unlinkController(this);
            }
            mBioChamber = (MTEPCBBioChamber) unit;
            mBioChamberX = unit.getBaseMetaTileEntity()
                .getXCoord();
            mBioChamberY = unit.getBaseMetaTileEntity()
                .getYCoord();
            mBioChamberZ = unit.getBaseMetaTileEntity()
                .getZCoord();
        } else if (unit instanceof MTEPCBCoolingTower) {
            if (mCoolingTower != null && mCoolingTower != unit) {
                mCoolingTower.unlinkController(this);
            }
            mCoolingTower = (MTEPCBCoolingTower) unit;
            mCoolingTowerX = unit.getBaseMetaTileEntity()
                .getXCoord();
            mCoolingTowerY = unit.getBaseMetaTileEntity()
                .getYCoord();
            mCoolingTowerZ = unit.getBaseMetaTileEntity()
                .getZCoord();
        }
    }

    public void unregisterLinkedUnit(MTEPCBUpgradeBase<?> unit) {
        if (unit instanceof MTEPCBBioChamber) {
            mBioChamber = null;
        } else if (unit instanceof MTEPCBCoolingTower) mCoolingTower = null;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        CheckRecipeResult result = super.checkProcessing();
        if (result.wasSuccessful()) {
            if (mBioChamber != null && mBioChamber.isAllowedToWork()) {
                mBioChamber.addRecipe(this);
            }
            if (mCoolingTower != null && mCoolingTower.isAllowedToWork()) {
                mCoolingTower.addRecipe(this);
            }
        }
        return result;
    }

    private enum SpecialHatchElement implements IHatchElement<MTEPCBFactory> {

        NaniteBus("GT5U.MBTT.NaniteContainmentBus", MTEPCBFactory::addNaniteBusToMachineList, MTEHatchNanite.class) {

            @Override
            public long count(MTEPCBFactory gtMetaTileEntityPCBFactory) {
                return gtMetaTileEntityPCBFactory.naniteBuses.size();
            }
        };

        private final String name;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTEPCBFactory> adder;

        @SafeVarargs
        SpecialHatchElement(String name, IGTHatchAdder<MTEPCBFactory> adder,
            Class<? extends IMetaTileEntity>... mteClasses) {
            this.name = name;
            this.mteClasses = Collections.unmodifiableList(Arrays.asList(mteClasses));
            this.adder = adder;
        }

        @Override
        public List<? extends Class<? extends IMetaTileEntity>> mteClasses() {
            return mteClasses;
        }

        @Override
        public IGTHatchAdder<? super MTEPCBFactory> adder() {
            return adder;
        }

        @Override
        public String getDisplayName() {
            return StatCollector.translateToLocal(name);
        }

        @Override
        public String getDescriptionLangKey() {
            return name;
        }
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {

        // Display linked controller in Waila.
        if (tag.hasKey("mBioChamber")) {
            NBTTagCompound bioChamber = tag.getCompoundTag("mBioChamber");
            list.add(
                EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                    "GT5U.waila.pcb.linked_to_bio_chamber_at",
                    bioChamber.getInteger("x"),
                    bioChamber.getInteger("y"),
                    bioChamber.getInteger("z")));
        }
        if (tag.hasKey("mCoolingTower")) {
            NBTTagCompound coolingTower = tag.getCompoundTag("mCoolingTower");
            list.add(
                EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                    "GT5U.waila.pcb.linked_to_colling_tower_at",
                    coolingTower.getInteger("x"),
                    coolingTower.getInteger("y"),
                    coolingTower.getInteger("z")));
        }
        if (tag.hasKey("compatMode")) {
            CompatMode compat = new CompatMode(tag);
            if (compat.isSet) {
                list.add(EnumChatFormatting.RED + StatCollector.translateToLocal("GT5U.waila.pcb.compat_mode"));
            }
        }
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        if (mBioChamber != null) {
            NBTTagCompound bioChamber = new NBTTagCompound();
            bioChamber.setInteger("x", mBioChamberX);
            bioChamber.setInteger("y", mBioChamberY);
            bioChamber.setInteger("z", mBioChamberZ);
            tag.setTag("mBioChamber", bioChamber);
        }
        if (mCoolingTower != null) {
            NBTTagCompound coolingTower = new NBTTagCompound();
            coolingTower.setInteger("x", mCoolingTowerX);
            coolingTower.setInteger("y", mCoolingTowerY);
            coolingTower.setInteger("z", mCoolingTowerZ);
            tag.setTag("mCoolingTower", coolingTower);
        }
        if (compatMode.isSet) {
            compatMode.saveNBTData(tag);
        }
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    private static class CompatMode {

        byte OCTier;
        int OCX;
        int OCZ;
        MTEHatchInput coolantHatch;

        boolean bioUpgrade;

        boolean isSet = false;

        public CompatMode() {}

        public CompatMode(NBTTagCompound aNBT) {
            NBTTagCompound compat = aNBT.getCompoundTag("compatMode");
            isSet = true;

            OCTier = compat.getByte("OCTier");
            OCX = compat.getInteger("OCX");
            OCZ = compat.getInteger("OCZ");

            bioUpgrade = compat.getBoolean("bioUpgrade");
        }

        public void saveNBTData(NBTTagCompound aNBT) {
            NBTTagCompound compat = new NBTTagCompound();
            compat.setByte("OCTier", OCTier);
            compat.setInteger("OCX", OCX);
            compat.setInteger("OCZ", OCZ);
            compat.setBoolean("bioUpgrade", bioUpgrade);
            aNBT.setTag("compatMode", compat);
        }
    }
}
