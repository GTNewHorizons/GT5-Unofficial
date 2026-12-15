package gregtech.common.tileentities.machines.multi;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.lazy;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static goodgenerator.loader.Loaders.supercriticalFluidTurbineCasing;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.structure.error.StructureErrorRegistry.UNKNOWN_TIER;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.utils.item.LimitingItemStackHandler;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import fox.spiteful.avaritia.blocks.LudicrousBlocks;
import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.enums.Mods;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IDataCopyable;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.IToolStats;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.logic.knob.Knob;
import gregtech.api.logic.knob.KnobList;
import gregtech.api.logic.knob.KnobValues;
import gregtech.api.logic.knob.Knobs;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.recipe.metadata.CentrifugeRecipeKey;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.IGTHatchAdder;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReason;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.blocks.BlockCasings12;
import gregtech.common.gui.modularui.multiblock.MTESpinmatronGui;
import gregtech.common.items.MetaGeneratedTool01;
import gregtech.common.misc.GTStructureChannels;
import gregtech.common.tools.ToolTurbineHuge;
import gregtech.common.tools.ToolTurbineLarge;
import gregtech.common.tools.ToolTurbineNormal;
import gregtech.common.tools.ToolTurbineSmall;
import gtPlusPlus.core.fluids.GTPPFluids;
import gtPlusPlus.core.material.MaterialsAlloy;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchTurbine;

@IMetaTileEntity.SkipGenerateDescription
public class MTESpinmatron extends MTEExtendedPowerMultiBlockBase<MTESpinmatron>
    implements ISurvivalConstructable, ICasingTextureProvider, IDataCopyable {

    private static final String COPY_PASTE_IDENTIFIER = "spinmatron";

    private static final int TURBINE_SLOTS_PER_TIER = 2;
    private static final int PARALLELS_PER_ROTOR_LEVEL = 4;
    private static final double BASE_SPEED = 3.0D;
    private static final double LIGHT_MODE_SPEED = 4.0D;
    private static final double BASE_EU_MODIFIER = 0.7D;
    private static final int FLUID_PER_RECIPE_TIER = 10;
    private static final double TIER2_FLUID_PARALLEL_MULTIPLIER = 1.25;
    private static final int LIGHT_MODE_TIER_OFFSET = 3;
    private static final int HEAVY_MODE_PARALLEL_DIVISOR = 32;
    private static final int HEAVY_MODE_EU_MULTIPLIER = 16;

    public boolean tier2Fluid = false;
    public double mode = 1.0; // i think it has to be a double cuz slider. 0 = speed, 1 = normal, 2 = heavy
    public int RP = 0;
    public double speed = BASE_SPEED;
    private final int horizontalOffset = 8; // base offset for tier 1
    private final int verticalOffset = 8; // base offset for tier 2
    private final int depthOffset = 2;
    private int amountToDrain = 1; // drain amount.
    private int tier;
    private int lastCheckedTierIndex = 0;
    private List<StructureData> tierCheckOrderList = Arrays.asList(StructureData.values());
    public final LimitingItemStackHandler turbineHolder = new LimitingItemStackHandler(8, 1);
    private static final String STRUCTURE_TIER_1 = "t1";
    private static final String STRUCTURE_TIER_2 = "t2";
    private static final String STRUCTURE_TIER_3 = "t3";
    private static final String STRUCTURE_TIER_4 = "t4";
    private static final IIconContainer TEXTURE_CONTROLLER = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/TFFT");
    private static final IIconContainer TEXTURE_CONTROLLER_GLOW = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/TFFT_GLOW");
    private static final IIconContainer TEXTURE_CONTROLLER_ACTIVE = Textures.BlockIcons
        .custom(Mods.GregTech.resourceDomain, "iconsets/TFFT_ACTIVE");
    private static final IIconContainer TEXTURE_CONTROLLER_ACTIVE_GLOW = Textures.BlockIcons
        .customOptional(Mods.GregTech.resourceDomain, "iconsets/TFFT_ACTIVE_GLOW");
    public ArrayList<MTEHatchTurbine> turbineRotorHatchList = new ArrayList<>();

    private int ticker = 1; // just increments and drains (amountToDrain) of the given

    private boolean staticAnimations = false;
    // spotless:off

    private static final IStructureDefinition<MTESpinmatron> STRUCTURE_DEFINITION = StructureDefinition.<MTESpinmatron>builder()
        .addShape(
            STRUCTURE_TIER_1,
            transpose(
                new String[][] {
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   aaa   A   ", "  A   aaaaa   A  ", " GGGGaaEEEaaGGGG ", " GGGGaaEEEaaGGGG ", " GGGGaaEEEaaGGGG ", "  A   aaaaa   A  ", "   A   aaa   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  b  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AA~AA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  b  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  b  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   aaa   A   ", "  A   aaaaa   A  ", " GGGGaaEEEaaGGGG ", " GGGGaaEEEaaGGGG ", " GGGGaaEEEaaGGGG ", "  A   aaaaa   A  ", "   A   aaa   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " } }))
        .addShape(
            STRUCTURE_TIER_2,
            transpose(
                new String[][] {
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   ccc   A   ", "  A   ccccc   A  ", " GGGGccEEEccGGGG ", " GGGGccEEEccGGGG ", " GGGGccEEEccGGGG ", "  A   ccccc   A  ", "   A   ccc   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  d  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AA~AA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  d  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  d  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   ccc   A   ", "  A   ccccc   A  ", " GGGGccEEEccGGGG ", " GGGGccEEEccGGGG ", " GGGGccEEEccGGGG ", "  A   ccccc   A  ", "   A   ccc   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " } }))
        .addShape(
            STRUCTURE_TIER_3,
            transpose(
                new String[][] {

                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   eee   A   ", "  A   eeeee   A  ", " GGGGeeEEEeeGGGG ", " GGGGeeEEEeeGGGG ", " GGGGeeEEEeeGGGG ", "  A   eeeee   A  ", "   A   eee   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  f  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AA~AA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  f  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  f  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   eee   A   ", "  A   eeeee   A  ", " GGGGeeEEEeeGGGG ", " GGGGeeEEEeeGGGG ", " GGGGeeEEEeeGGGG ", "  A   eeeee   A  ", "   A   eee   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " } }))
        .addShape(
            STRUCTURE_TIER_4,
            transpose(
                new String[][] {
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   ggg   A   ", "  A   ggggg   A  ", " GGGGggEEEggGGGG ", " GGGGggEEEggGGGG ", " GGGGggEEEggGGGG ", "  A   ggggg   A  ", "   A   ggg   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  h  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AA~AA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      ADDDA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  D  C     C  D  ", "  D  C  h  C  D  ", "  D  C     C  D  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      ADDDA      ", "                 ", "                 " },
                    { "                 ", "                 ", "      AAAAA      ", "    BA     AB    ", "   B         B   ", "   A   CCC   A   ", "  A   C   C   A  ", "  A  C     C  A  ", "  A  C  h  C  A  ", "  A  C     C  A  ", "  A   C   C   A  ", "   A   CCC   A   ", "   B         B   ", "    BA     AB    ", "      AAAAA      ", "                 ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A   ggg   A   ", "  A   ggggg   A  ", " GGGGggEEEggGGGG ", " GGGGggEEEggGGGG ", " GGGGggEEEggGGGG ", "  A   ggggg   A  ", "   A   ggg   A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "                 ", "       GHG       ", "      AG GA      ", "    BA G G AB    ", "   B   GGG   B   ", "   A    F    A   ", "  A    BFB    A  ", " GGGG BEFEB GGGG ", " H  GFFFEFFFG  H ", " GGGG BEFEB GGGG ", "  A    BFB    A  ", "   A    F    A   ", "   B   GGG   B   ", "    BA G G AB    ", "      AG GA      ", "       GHG       ", "                 " },
                    { "                 ", "       GGG       ", "      AGGGA      ", "    BA GGG AB    ", "   B   GGG   B   ", "   A    B    A   ", "  A    BEB    A  ", " GGGG BEEEB GGGG ", " GGGGBEEEEEBGGGG ", " GGGG BEEEB GGGG ", "  A    BEB    A  ", "   A    B    A   ", "   B   GGG   B   ", "    BA GGG AB    ", "      AGGGA      ", "       GGG       ", "                 " },
                    { "      AAAAA      ", "    AAAAAAAAA    ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", "AAAAAAAAAAAAAAAAA", " AAAAAAAAAAAAAAA ", " AAAAAAAAAAAAAAA ", "  AAAAAAAAAAAAA  ", "  AAAAAAAAAAAAA  ", "    AAAAAAAAA    ", "      AAAAA      " } }))
        //spotless:on
        .addElement(
            'A',
            buildHatchAdder(MTESpinmatron.class)
                .atLeast(InputBus, OutputBus, InputHatch, OutputHatch, Maintenance, Energy, ExoticEnergy)
                .casingIndex(((BlockCasings12) GregTechAPI.sBlockCasings12).getTextureIndex(9))
                .hint(1)
                .buildAndChain(onElementPass(MTESpinmatron::onCasingAdded, ofBlock(GregTechAPI.sBlockCasings12, 9))))
        .addElement('B', ofBlock(GregTechAPI.sBlockCasings9, 0)) // PBI Pipe Casing
        .addElement('C', ofBlock(GregTechAPI.sBlockGlass1, 6)) // Central Grate Casing
        .addElement('D', chainAllGlasses())
        .addElement('E', Casings.IsaMillGearboxCasing.asElement()) // Isamill central casing
        .addElement('F', Casings.TurbineShaft.asElement()) // Turbine Central Casing
        .addElement('G', ofBlock(supercriticalFluidTurbineCasing, 0)) // Turbine External Casing
        .addElement('H', CentrifugeHatchElement.ROTOR_ASSEMBLY.newAny(1538, 2)) // turbine hatches
        .addElement('a', ofBlock(GregTechAPI.sBlockMetal4, 13)) // t1 block, Naq Alloy
        .addElement(
            'b',
            lazy(
                t -> ofBlock(
                    Block.getBlockFromItem(
                        MaterialsAlloy.PIKYONIUM.getFrameBox(1)
                            .getItem()),
                    0))) // t1 frame, Pikyonium
        .addElement(
            'c',
            lazy(
                t -> Mods.Avaritia.isModLoaded() ? ofBlock(LudicrousBlocks.resource_block, 0)
                    : ofBlock(GregTechAPI.sBlockMetal5, 2))) // t2 block, Cosmic Neutronium. fallback included for dev
        .addElement('d', ofFrame(Materials.Neutronium)) // t2 frame, Neutronium
        .addElement(
            'e',
            lazy(
                t -> Mods.Avaritia.isModLoaded() ? ofBlock(LudicrousBlocks.resource_block, 1)
                    : ofBlock(GregTechAPI.sBlockMetal5, 3))) // t3 block, Infinity. fallback included for dev
        .addElement('f', ofFrame(Materials.Infinity)) // t3 frame, Infinity
        .addElement('g', ofBlock(GregTechAPI.sBlockMetal9, 6)) // t4 block, WDM.
        .addElement('h', lazy(t -> ofFrame(Materials.SpaceTime))) // t4 frame
        .build();

    public MTESpinmatron(final int aID, final String aName, final String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTESpinmatron(String aName) {
        super(aName);
    }

    @Override
    public IStructureDefinition<MTESpinmatron> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void onBlockDestroyed() {

        final IGregTechTileEntity meta = getBaseMetaTileEntity();
        World w = getBaseMetaTileEntity().getWorld();
        final int aX = meta.getXCoord(), aY = meta.getYCoord(), aZ = meta.getZCoord();
        for (int i = 0; i < tier * 2; i++) {
            if (turbineHolder.getStackInSlot(i) != null) {
                ItemStack currentItem = turbineHolder.extractItem(i, 1, false);
                EntityItem entityItem = new EntityItem(w, aX, aY, aZ, currentItem);
                w.spawnEntityInWorld(entityItem);

            }
        }
        this.setTurbineInactive();
        this.turbineRotorHatchList.clear();
        super.onBlockDestroyed();
    }

    public boolean addTurbineHatch(final IGregTechTileEntity aTileEntity, final int aBaseCasingIndex) {
        if (aTileEntity == null) {
            return false;
        }
        final IMetaTileEntity aMetaTileEntity = aTileEntity.getMetaTileEntity();
        if (aMetaTileEntity instanceof MTEHatchTurbine turbine) {
            turbine.updateTexture(aBaseCasingIndex);
            turbineRotorHatchList.add(turbine);
            return true;
        }
        return false;
    }

    private void rotateTurbines() {
        for (int i = 0; i < turbineRotorHatchList.size(); i++) {
            if (turbineRotorHatchList.get(i) == null) continue;
            MTEHatchTurbine turbine = turbineRotorHatchList.get(i);
            ExtendedFacing direction = getExtendedFacing();
            IGregTechTileEntity te = turbine.getBaseMetaTileEntity();
            // 0, 1 = front top, front bottom
            // 2, 4 = left top, left bottom
            // 3, 5 = right top, right bottom
            // 6, 7 = back top, back bottom (all in theory)
            switch (i) {
                case 0, 1 -> te.setFrontFacing(direction.getRelativeForwardInWorld());
                case 2, 4 -> te.setFrontFacing(direction.getRelativeRightInWorld());
                case 3, 5 -> te.setFrontFacing(direction.getRelativeLeftInWorld());
                case 6, 7 -> te.setFrontFacing(direction.getRelativeBackInWorld());

            }
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        tier = aNBT.getInteger("multiTier");
        mode = aNBT.getDouble("multiMode");
        RP = aNBT.getInteger("RP");
        staticAnimations = aNBT.getBoolean("turbineAnimationsStatic");
        tier2Fluid = aNBT.getBoolean("tier2FluidOn");
        lastCheckedTierIndex = aNBT.getInteger("lastCheckedTierIndex");
        if (turbineHolder != null) {
            turbineHolder.deserializeNBT(aNBT.getCompoundTag("inventory"));
        }
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("multiTier", tier);
        aNBT.setDouble("multiMode", mode);
        aNBT.setBoolean("tier2FluidOn", tier2Fluid);
        aNBT.setInteger("RP", RP);
        aNBT.setBoolean("turbineAnimationsStatic", staticAnimations);
        aNBT.setInteger("lastCheckedTierIndex", lastCheckedTierIndex);
        if (turbineHolder != null) {
            aNBT.setTag("inventory", turbineHolder.serializeNBT());
        }

    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTESpinmatron(this.mName);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            TEXTURE_CONTROLLER,
            TEXTURE_CONTROLLER_GLOW,
            TEXTURE_CONTROLLER_ACTIVE,
            TEXTURE_CONTROLLER_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons
            .getCasingTextureForId(GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings12, 9));
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.centrifuge"))
            .addMarkdown(
                new ResourceLocation("gregtech", "spinmatron"),
                ImmutableMap.<String, Object>builder()
                    .put("slots_per_tier", TURBINE_SLOTS_PER_TIER)
                    .put("parallels", PARALLELS_PER_ROTOR_LEVEL)
                    .put("speed", Math.round(BASE_SPEED * 100))
                    .put("eu_eff", Math.round(BASE_EU_MODIFIER * 100))
                    .put("fluid_per_tier", FLUID_PER_RECIPE_TIER)
                    .put("tier2_mult", TIER2_FLUID_PARALLEL_MULTIPLIER)
                    .put("light_speed", 100)
                    .put("light_offset", LIGHT_MODE_TIER_OFFSET)
                    .put("heavy_div", HEAVY_MODE_PARALLEL_DIVISOR)
                    .put("heavy_eu", HEAVY_MODE_EU_MULTIPLIER)
                    .build())
            .addSeparator()
            .addSupportAny()
            .addUnlimitedTierSkips()
            .addSeparator()
            .addInfo(
                EnumChatFormatting.DARK_RED + "" + EnumChatFormatting.ITALIC + "" + EnumChatFormatting.BOLD
                    + StatCollector.translateToLocal("gt.mbtt.flavor.spinmatron"))
            .beginStructureBlock(17, 17, 17, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_9th_layer"))
            .addCasing("550-712", Casings.VibrationSafeCasing.getLocalizedName(), false)
            .addCasing("264", Casings.SCTurbineCasing.getLocalizedName(), false)
            .addCasing("160", Casings.PBIPipeCasing.getLocalizedName(), false)
            .addCasing("144", Casings.ChamberGrate.getLocalizedName(), false)
            .addCasing("81", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing("54", Casings.IsaMillGearboxCasing.getLocalizedName(), false)
            .addCasing("24", Casings.TurbineShaft.getLocalizedName(), false)
            .addCasing("8", StatCollector.translateToLocal("GTPP.tooltip.structure.rotor_assembly"), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_vibration_safe_casing"), 1)
            .addMaintenanceHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_vibration_safe_casing"), 1)
            .addInputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_vibration_safe_casing"), 1)
            .addOutputAny("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_vibration_safe_casing"), 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.One"))
            .addCasing("56", OrePrefixes.block.getLocalizedNameForItem(Materials.NaquadahAlloy), false)
            .addCasing("9", OrePrefixes.frameGt.getLocalizedNameForItem(MaterialsAlloy.PIKYONIUM), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Two"))
            .addCasing("56", Mods.Avaritia.isModLoaded() ? new ItemStack(LudicrousBlocks.resource_block, 1, 0).getDisplayName() : OrePrefixes.block.getLocalizedNameForItem(Materials.CosmicNeutronium), false)
            .addCasing("9", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Neutronium), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Three"))
            .addCasing("56", Mods.Avaritia.isModLoaded() ? new ItemStack(LudicrousBlocks.resource_block, 1, 1).getDisplayName() : OrePrefixes.block.getLocalizedNameForItem(Materials.Infinity), false)
            .addCasing("9", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.Infinity), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Four"))
            .addCasing("56", OrePrefixes.block.getLocalizedNameForItem(Materials.WhiteDwarfMatter), false)
            .addCasing("9", OrePrefixes.frameGt.getLocalizedNameForItem(Materials.SpaceTime), false)
            .addStructureInfo("")
            .addStructureFooter(StatCollector.translateToLocal("gt.mbtt.structure.rotors_go_in_controller"))
            .addMasterChannel(StatCollector.translateToLocal("channels.gregtech.master.structuretier"))
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void construct(ItemStack holoStack, boolean hintsOnly) {
        if (holoStack.stackSize == 1) {
            buildPiece(STRUCTURE_TIER_1, holoStack, hintsOnly, horizontalOffset, verticalOffset, depthOffset);
        }
        if (holoStack.stackSize == 2) {
            buildPiece(STRUCTURE_TIER_2, holoStack, hintsOnly, horizontalOffset, verticalOffset, depthOffset);
        }

        if (holoStack.stackSize == 3) {
            buildPiece(STRUCTURE_TIER_3, holoStack, hintsOnly, horizontalOffset, verticalOffset, depthOffset);
        }

        if (holoStack.stackSize >= 4) {
            buildPiece(STRUCTURE_TIER_4, holoStack, hintsOnly, horizontalOffset, verticalOffset, depthOffset);
        }

    }

    @Override
    public int survivalConstruct(ItemStack holoStack, int elementBudget, ISurvivalBuildEnvironment env) {
        int realBudget = elementBudget >= 200 ? elementBudget : Math.min(200, elementBudget * 5);

        if (mMachine) return -1;
        if (holoStack.stackSize == 1) {
            return survivalBuildPiece(
                STRUCTURE_TIER_1,
                holoStack,
                horizontalOffset,
                verticalOffset,
                depthOffset,
                realBudget,
                env,
                false,
                true);
        }
        if (holoStack.stackSize == 2) {
            return survivalBuildPiece(
                STRUCTURE_TIER_2,
                holoStack,
                horizontalOffset,
                verticalOffset,
                depthOffset,
                realBudget,
                env,
                false,
                true);
        }
        if (holoStack.stackSize == 3) {
            return survivalBuildPiece(
                STRUCTURE_TIER_3,
                holoStack,
                horizontalOffset,
                verticalOffset,
                depthOffset,
                realBudget,
                env,
                false,
                true);
        }
        if (holoStack.stackSize >= 4) {
            return survivalBuildPiece(
                STRUCTURE_TIER_4,
                holoStack,
                horizontalOffset,
                verticalOffset,
                depthOffset,
                realBudget,
                env,
                false,
                true);
        }
        return 0;
    }

    private int casingAmount;

    private void onCasingAdded() {
        casingAmount++;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        tier = 0;
        if (lastCheckedTierIndex != 0) Collections.swap(tierCheckOrderList, 0, lastCheckedTierIndex);
        for (int i = 0; i < tierCheckOrderList.size(); i++) {
            StructureData piece = tierCheckOrderList.get(i);
            resetParameters();
            errors.clear();
            if (checkPiece(piece.structurePiece, horizontalOffset, verticalOffset, depthOffset, errors)) {
                tier = piece.machineTier;
                lastCheckedTierIndex = i;
                rotateTurbines();
                checkCasingMin(errors, casingAmount, 550);
                checkHasAnyEnergy(errors);
                checkHasMaintenanceHatch(errors);
                checkHasAnyInput(errors);
                checkHasAnyOutput(errors);
                return;
            }
        }
        errors.add(UNKNOWN_TIER);
    }

    private void resetParameters() {
        clearHatches();
        casingAmount = 0;
        turbineRotorHatchList.clear();
    }

    private static final Knob<Integer> SPIN_MODE = Knob.ofInt("gregtech:spinmatron_mode", 0, 2);
    private static final Knob<Boolean> TIER2_FLUID = Knob.ofBoolean("gregtech:spinmatron_tier2_fluid");
    private static final Knob<Integer> ROTOR_LEVELS = Knob.ofInt("gregtech:spinmatron_rotor_levels", 0, 64);

    @Override
    protected void declareKnobs(KnobList knobs) {
        super.declareKnobs(knobs);
        knobs.add(SPIN_MODE, () -> (int) mode)
            .add(TIER2_FLUID, () -> tier2Fluid)
            .add(ROTOR_LEVELS, this::getSumRotorLevels)
            .add(Knobs.EXOTIC_ENERGY_HATCH, () -> !mExoticEnergyHatches.isEmpty() || debugEnergyPresent);
    }

    @Override
    public OverclockCalculator createCalculator(KnobValues knobs) {
        final boolean isHeavy = knobs.get(SPIN_MODE) == 2;
        final double speed = knobs.get(SPIN_MODE) == 0 ? LIGHT_MODE_SPEED : BASE_SPEED;
        final double euMultiplier = isHeavy ? HEAVY_MODE_EU_MULTIPLIER : 1;
        final int voltageTier = GTUtility.getTier(knobs.voltage());

        final OverclockCalculator calculator = knobs.get(Knobs.EXOTIC_ENERGY_HATCH) ? super.createCalculator(knobs)
            : new OverclockCalculator().setEUt(GTUtility.roundUpVoltage(knobs.maxInputVoltage()))
                .setAmperage(1)
                .setAmperageOC(true);
        // the machine overclocks one tier above the energy hatch
        return calculator.setUnlimitedTierSkips()
            .setDurationModifier(1.0D / speed)
            .setEUtDiscount(BASE_EU_MODIFIER * euMultiplier)
            .setParallel(getMaxParallel(knobs, isHeavy))
            .setRecipeRule(
                (recipeCalculator, recipe) -> recipeCalculator
                    .setMaxOverclocks(isHeavy ? Integer.MAX_VALUE : voltageTier - GTUtility.getTier(recipe.mEUt) + 1));
    }

    private static int getMaxParallel(KnobValues knobs, boolean isHeavy) {
        int parallels = PARALLELS_PER_ROTOR_LEVEL * knobs.get(ROTOR_LEVELS);
        if (knobs.get(TIER2_FLUID)) {
            parallels = (int) Math.floor(parallels * TIER2_FLUID_PARALLEL_MULTIPLIER);
        }
        if (isHeavy) {
            parallels /= HEAVY_MODE_PARALLEL_DIVISOR;
        }
        return Math.max(1, parallels);
    }

    @NotNull
    @Override
    public CheckRecipeResult validateRecipe(KnobValues knobs, GTRecipe recipe) {
        final int spinMode = knobs.get(SPIN_MODE);
        final int tierDifference = GTUtility.getTier(knobs.voltage()) - GTUtility.getTier(recipe.mEUt);
        if (spinMode == 0 && tierDifference < LIGHT_MODE_TIER_OFFSET) return CheckRecipeResultRegistry.NO_RECIPE;
        if (spinMode == 2 && !knobs.get(TIER2_FLUID)) return SimpleCheckRecipeResult.ofFailure("invalidfluidsup");

        final boolean needsHeavyMode = recipe.getMetadataOrDefault(CentrifugeRecipeKey.INSTANCE, Boolean.FALSE);
        return needsHeavyMode && spinMode != 2 ? CheckRecipeResultRegistry.NO_RECIPE
            : CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                final int recipeTier = GTUtility.getTier(recipe.mEUt);
                amountToDrain = Math.max(1, recipeTier) * FLUID_PER_RECIPE_TIER;
                if (!checkFluid(5 * amountToDrain)) return SimpleCheckRecipeResult.ofFailure("invalidfluidsup");
                getSpeed();
                return super.validateRecipe(recipe);
            }

            @Override
            protected @NotNull CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                setTurbineActive();
                return super.onRecipeStart(recipe);
            }
        };
    }

    @Override
    public void stopMachine(@NotNull ShutDownReason reason) {
        setTurbineInactive();
        super.stopMachine(reason);
    }

    public boolean isTurbine(ItemStack aStack) { // thank you airfilter!
        if (aStack == null) return false;
        if (!(aStack.getItem() instanceof MetaGeneratedTool01 tool)) return false;
        if (aStack.getItemDamage() < 170 || aStack.getItemDamage() > 179) return false;

        IToolStats stats = tool.getToolStats(aStack);
        if (stats == null || stats.getSpeedMultiplier() <= 0) return false;

        Materials material = MetaGeneratedTool.getPrimaryMaterial(aStack);
        return material != null && material.mToolSpeed > 0;
    }

    private int getSumRotorLevels() {
        int sumRotorLevels = 0;

        for (int i = 0; i < tier * 2; i++) {
            if (turbineHolder.getStackInSlot(i) != null) { // operate under the assumption the tool in the slot IS a
                // rotor.
                ItemStack currentItem = turbineHolder.getStackInSlot(i);
                IToolStats toolStats = ((MetaGeneratedTool) currentItem.getItem()).getToolStats(currentItem);
                int harvestLevel = ((MetaGeneratedTool) currentItem.getItem()).getHarvestLevel(currentItem, "test");

                if (toolStats instanceof ToolTurbineHuge) {
                    sumRotorLevels += harvestLevel;
                    continue;
                }
                if (toolStats instanceof ToolTurbineLarge) {
                    sumRotorLevels += (int) (0.75F * harvestLevel);
                    continue;
                }
                if (toolStats instanceof ToolTurbineNormal) {
                    sumRotorLevels += (int) (0.5F * harvestLevel);
                    continue;
                }
                if (toolStats instanceof ToolTurbineSmall) {
                    sumRotorLevels += (int) (0.25F * harvestLevel);
                }

            }
        }

        return sumRotorLevels;
    }

    private boolean checkFluid(int amount) {
        // checks for fluid in hatch, does not drain it.
        final FluidStack tFluid = tier2Fluid ? Materials.BiocatalyzedPropulsionFluid.getFluid(amount)
            : new FluidStack(GTPPFluids.Kerosene, amount);

        return this.depleteInput(tFluid, true);
    }

    public void setTurbineActive() {
        if (staticAnimations) return;

        for (MTEHatchTurbine h : validMTEList(this.turbineRotorHatchList)) {
            h.setActive(true);
            h.onTextureUpdate();
        }
    }

    public void setTurbineInactive() {
        for (MTEHatchTurbine h : validMTEList(this.turbineRotorHatchList)) {
            h.setActive(false);
            h.onTextureUpdate();
        }
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (aTick % 100 == 0) {
            if (!getBaseMetaTileEntity().isActive() && !this.turbineRotorHatchList.isEmpty()) {
                setTurbineInactive();
            }
        }
    }

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) {
            return false;
        }
        // might need a cleanup here
        if (ticker % 21 == 0) {

            FluidStack tFluid = tier2Fluid ? Materials.BiocatalyzedPropulsionFluid.getFluid(amountToDrain)
                : new FluidStack(GTPPFluids.Kerosene, amountToDrain); // gets fluid to drain
            for (MTEHatchInput mInputHatch : mInputHatches) {
                if (drain(mInputHatch, tFluid, true)) {
                    ticker = 1;
                    return true;
                }
            }
            stopMachine(ShutDownReasonRegistry.outOfFluid(tFluid));
            ticker = 1;
            return false;
        }
        ticker++;
        return true;
    }

    @Override
    protected @NotNull MTESpinmatronGui getGui() {
        return new MTESpinmatronGui(this);
    }

    public int getRP() {
        RP = PARALLELS_PER_ROTOR_LEVEL * getSumRotorLevels();
        return RP;
    }

    public double getSpeed() {
        speed = BASE_SPEED;
        if (mode == 0.0) {
            speed = LIGHT_MODE_SPEED;
        }
        return speed;
    }

    public String getSpeedStr() {
        return (getSpeed()) * 100 + "%";
    }

    public String modeToString() {
        if (mode == 0.0) {
            return "Light";
        }
        if (mode == 1.0) {
            return "Standard";
        }
        if (mode == 2.0) {
            return "Heavy";
        }
        return "Unset";
    }

    @Override
    public void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        staticAnimations = !staticAnimations;
        GTUtility.sendChatTrans(
            aPlayer,
            staticAnimations ? "GT5U.chat.spinmatron.texture.static" : "GT5U.chat.spinmatron.texture.animated");
        for (MTEHatchTurbine h : validMTEList(this.turbineRotorHatchList)) {
            h.mUsingAnimation = staticAnimations;
        }
    }

    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_SPINMATRON;
    }

    @Override
    protected float getSoundRadiusMultiplier() {
        return 5f;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.centrifugeNonCellRecipes;
    }

    @Override
    public int getMaxEfficiency(ItemStack aStack) {
        return 10000;
    }

    @Override
    public int getDamageToComponent(ItemStack aStack) {
        return 0;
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

    @Override
    public String getCopiedDataIdentifier(EntityPlayer player) {
        return COPY_PASTE_IDENTIFIER;
    }

    @Override
    public @Nullable NBTTagCompound getCopiedData(EntityPlayer player) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("type", COPY_PASTE_IDENTIFIER);
        tag.setBoolean("tier2FluidOn", tier2Fluid);
        tag.setDouble("multiMode", mode);
        tag.setBoolean("turbineAnimationsStatic", staticAnimations);
        return tag;
    }

    @Override
    public boolean pasteCopiedData(EntityPlayer player, @Nullable NBTTagCompound nbt) {
        if (nbt == null) return false;
        if (!COPY_PASTE_IDENTIFIER.equals(nbt.getString("type"))) return false;

        this.tier2Fluid = nbt.getBoolean("tier2FluidOn");
        this.mode = nbt.getDouble("multiMode");
        this.staticAnimations = nbt.getBoolean("turbineAnimationsStatic");

        return true;
    }

    @Override
    public int getSizeInventory() {
        // The controller reserve 2 slots
        // We add 8 more for turbines
        return 2 + 8;
    }

    @Override
    public boolean isItemValidForSlot(int index, ItemStack itemStack) {
        if (index < 2) return super.isItemValidForSlot(index, itemStack);
        else return isTurbine(itemStack);
    }

    @Override
    public void setInventorySlotContents(int aIndex, ItemStack aStack) {
        if (aIndex < 2) super.setInventorySlotContents(aIndex, aStack);
        else {
            turbineHolder.setStackInSlot(aIndex - 2, aStack);
            markDirty();
        }
    }

    @Override
    public ItemStack getStackInSlot(int index) {
        if (index < 2) return super.getStackInSlot(index);
        else return turbineHolder.getStackInSlot(index - 2);
    }

    private enum CentrifugeHatchElement implements IHatchElement<MTESpinmatron> {

        ROTOR_ASSEMBLY("GT5U.MBTT.RotorAssembly", MTESpinmatron::addTurbineHatch, MTEHatchTurbine.class) {

            @Override
            public long count(MTESpinmatron mteSpinmatron) {
                return mteSpinmatron.turbineRotorHatchList.size();
            }
        };

        private final String name;
        private final List<Class<? extends IMetaTileEntity>> mteClasses;
        private final IGTHatchAdder<MTESpinmatron> adder;

        @SafeVarargs
        CentrifugeHatchElement(String name, IGTHatchAdder<MTESpinmatron> adder,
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
        public IGTHatchAdder<? super MTESpinmatron> adder() {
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
}

// struct for packaging data for structure piece so i don't have to do String manipulation
enum StructureData {

    tier1(1, "t1"),
    tier2(2, "t2"),
    tier3(3, "t3"),
    tier4(4, "t4");

    public final int machineTier;
    public final String structurePiece;

    StructureData(int machineTier, String structurePiece) {
        this.machineTier = machineTier;
        this.structurePiece = structurePiece;
    }

}
