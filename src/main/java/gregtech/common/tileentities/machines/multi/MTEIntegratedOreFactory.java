package gregtech.common.tileentities.machines.multi;

import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.ExoticEnergy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Muffler;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_FACTORY;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_FACTORY_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_FACTORY_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ORE_FACTORY_GLOW;
import static gregtech.api.enums.TickTime.SECOND;
import static gregtech.api.recipe.RecipeMaps.simpleWasherRecipes;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofFrame;
import static gregtech.api.util.GTStructureUtility.ofSheetMetal;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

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
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.jetbrains.annotations.NotNull;

import com.cleanroommc.modularui.drawable.UITexture;
import com.google.common.collect.ImmutableMap;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.ruling_0.materiallib.api.Material;
import com.ruling_0.materiallib.api.MaterialLibAPI;

import gregtech.api.casing.Casings;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.materials.FluidShapes;
import gregtech.api.enums.materials.Materials;
import gregtech.api.enums.materials.Shapes;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechDeviceInformation;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.material.MaterialUtils;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.objects.XSTR;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

@IMetaTileEntity.SkipGenerateDescription
public class MTEIntegratedOreFactory extends MTEExtendedPowerMultiBlockBase<MTEIntegratedOreFactory>
    implements ISurvivalConstructable, ICasingTextureProvider {

    private static final long RECIPE_EUT = 30;
    private static final int LUBRICANT_PER_ORE = 2;
    private static final int WATER_PER_ORE = 200;
    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final int OFFSET_X = 7;
    private static final int OFFSET_Y = 6;
    private static final int OFFSET_Z = 1;

    private static final UITexture[] MODE_ICONS = { GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_MACERATOR, // mac wash
        // thermal
        // mac
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_WASHER, // mac wash mac centri
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_CENTRIFUGE, // mac mac centri
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_SIFTER, // mac wash sift
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_BATH, // mac chem mac centri
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_THERMAL, // mac chem thermal mac
        GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_IOF_FORGE, // forge forge simplewash
    };

    private static final IStructureDefinition<MTEIntegratedOreFactory> STRUCTURE_DEFINITION = StructureDefinition
        .<MTEIntegratedOreFactory>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            // spotless:off
            new String[][] {
                { "               ", "               ", "               ", "               ", "     DDDDD     ", "    GG   GG    ", "    G     G    ", "  J G     G J  ", " JJJG     GJJJ " },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFFDDDDDFFAF ", " FFFFDD~DDFFFF ", " FFFFDDDDDFFFF ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " AEF       FBA ", " AEFJ     JFBA ", " AEFFJJGJJFFBA ", " AEFFDDDDDFFBA ", " AEF       FBA ", " FEF       FBF ", "JFEFJ     JFBFJ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFF     FFAF ", " FFFF     FFFF ", " FFFF     FFFF ", "JFFFJDDDDDJFFFJ" },
                { "               ", "               ", "               ", "               ", "    DDDDDDD    ", "    D     D    ", "    D     D    ", "  J D     D J  ", " JJJDDDDDDDJJJ " },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFF     FFAF ", " FFFF     FFFF ", " FFFF     FFFF ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " A F       FCA ", " A FJ     JFCA ", " A FFJJGJJFFCA ", " A FFDDDDDFFCA ", " A F       FCA ", " F F       FCF ", "JF FJ     JFCFJ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFF     FFAF ", " FFFF     FFFF ", " FFFF     FFFF ", "JFFFJDDDDDJFFFJ" },
                { "               ", "               ", "               ", "               ", "    DDDDDDD    ", "    D     D    ", "    D     D    ", "  J D     D J  ", " JJJDDDDDDDJJJ " },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFF     FFAF ", " FFFF     FFFF ", " FFFF     FFFF ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " AHF       FIA ", " AHFJ     JFIA ", " AHFFJJGJJFFIA ", " AHFFDDDDDFFIA ", " AHF       FIA ", " FHF       FIF ", "JFHFJ     JFIFJ", "JFFFJDDDDDJFFFJ" },
                { " FFF       FFF ", " FAF       FAF ", " FAFF     FFAF ", " FAFFFF FFFFAF ", " FAFFDDDDDFFAF ", " FAFFDDDDDFFAF ", " FFFFDDDDDFFFF ", " FFFFDDDDDFFFF ", "JFFFJDDDDDJFFFJ" },
                { "               ", "               ", "               ", "               ", "     DDDDD     ", "    GG   GG    ", "    G     G    ", "  J G     G J  ", " JJJG     GJJJ " } })
        //spotless:on
        .addElement('A', chainAllGlasses())
        .addElement('B', Casings.TitaniumGearBoxCasing.asElement())
        .addElement('C', Casings.GrateMachineCasing.asElement())
        .addElement(
            'D',
            buildHatchAdder(MTEIntegratedOreFactory.class)
                .atLeast(Energy, ExoticEnergy, InputBus, InputHatch, Muffler, OutputBus)
                .casingIndex(Casings.CleanStainlessSteelMachineCasing.textureId)
                .hint(1)
                .buildAndChain(Casings.CleanStainlessSteelMachineCasing.asElement()))
        .addElement('E', Casings.ElectrumFluxCoilBlock.asElement()) // the latest available at uhv
        .addElement('F', Casings.AdvancedIridiumPlatedMachineCasing.asElement())

        .addElement('G', ofFrame(Materials.StainlessSteel))
        .addElement('J', ofSheetMetal(Materials.Iridium))
        .addElement('I', Casings.CentrifugeCasing.asElement())
        .addElement('H', Casings.LargeSieveGrate.asElement())
        .build();

    private static final IntOpenHashSet isCrushedOre = new IntOpenHashSet();
    private static final IntOpenHashSet isCrushedPureOre = new IntOpenHashSet();
    private static final IntOpenHashSet isPureDust = new IntOpenHashSet();
    private static final IntOpenHashSet isImpureDust = new IntOpenHashSet();
    private static final IntOpenHashSet isThermal = new IntOpenHashSet();
    private static final IntOpenHashSet isOre = new IntOpenHashSet();
    private static final IntOpenHashSet isVoidableStoneDust = new IntOpenHashSet();
    private static boolean isInit = false;

    /// The dusts the stone-voiding toggle discards. Held as materials rather than stacks because the shape items
    /// do not exist yet when this class initializes; [#initHash] resolves them.
    private static final Material[] VOIDABLE_STONE_MATERIALS = { Materials.Stone, Materials.Netherrack,
        Materials.Endstone, Materials.Marble, Materials.GraniteRed };

    private ItemStack[] midProduct;
    private ProcessingMode mode = ProcessingMode.MAC_WASH_THERMAL_MAC;
    private boolean doesVoidStone = false;
    private final XSTR random = new XSTR();

    // setting alwaysMaxParallel to true here combined with supportsPowerPanel() returning false
    // will result in WAILA never using the overridden parallels format
    public MTEIntegratedOreFactory(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        this.alwaysMaxParallel = true;
    }

    public MTEIntegratedOreFactory(String aName) {
        super(aName);
        this.alwaysMaxParallel = true;
    }

    private static void registerOrePrefix(String prefix, IntOpenHashSet target) {
        for (ItemStack stack : OreDictionary.getOres(prefix)) {
            target.add(GTUtility.stackToInt(stack));
        }
    }

    private static void initHash() {
        for (String name : OreDictionary.getOreNames()) {
            if (name == null || name.isEmpty()) continue;

            if (name.startsWith("crushedPurified")) registerOrePrefix(name, isCrushedPureOre);
            else if (name.startsWith("crushedCentrifuged")) registerOrePrefix(name, isThermal);
            else if (name.startsWith("crushed")) registerOrePrefix(name, isCrushedOre);
            else if (name.startsWith("dustImpure")) registerOrePrefix(name, isImpureDust);
            else if (name.startsWith("dustPure")) registerOrePrefix(name, isPureDust);
            else if (name.startsWith("ore") || name.startsWith("rawOre")) registerOrePrefix(name, isOre);
        }

        for (Material material : VOIDABLE_STONE_MATERIALS) {
            isVoidableStoneDust.add(GTUtility.stackToInt(MaterialLibAPI.getStack(material, Shapes.dust, 1)));
        }
    }

    @Override
    public IStructureDefinition<MTEIntegratedOreFactory> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack itemStack, boolean b) {
        buildPiece(STRUCTURE_PIECE_MAIN, itemStack, b, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        // other order makes nei preview go crazy
        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;
        checkHatchMax(errors, ExoticEnergy, 1);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasInputHatch(errors);
        checkHasOutputBus(errors);
    }

    private static int getRecipeTickTime(ProcessingMode mode) {
        return switch (mode) {
            case MAC_WASH_THERMAL_MAC -> 30 * SECOND;
            case MAC_WASH_MAC_CENTRI -> 15 * SECOND;
            case MAC_MAC_CENTRI -> 10 * SECOND;
            case MAC_WASH_SIFT -> 20 * SECOND;
            case MAC_CHEM_MAC_CENTRI -> 17 * SECOND;
            case MAC_CHEM_THERMAL_MAC -> 32 * SECOND;
            case FORGE_FORGE_SIMPLEWASH -> 1 * SECOND;
        };
    }

    @Override
    @NotNull
    public CheckRecipeResult checkProcessing() {
        if (!isInit) {
            initHash();
            isInit = true;
        }

        ArrayList<ItemStack> inputItem = getStoredInputs();
        ArrayList<FluidStack> inputFluid = getStoredFluids();
        if (inputItem.isEmpty() || inputFluid.isEmpty()) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        final int maxParallelFromPower = GTUtility.safeInt(getMaxInputEu() / RECIPE_EUT);

        long lubricantAmount = 0L;
        long waterAmount = 0L;

        for (FluidStack fluid : inputFluid) {
            if (fluid == null) continue;
            if (fluid.equals(MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1)))
                waterAmount += GTUtility.getFluidAmount(fluid);
            else if (fluid.equals(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidLiquid, 1)))
                lubricantAmount += GTUtility.getFluidAmount(fluid);
        }

        final long parallelFromFluids = Math.min(lubricantAmount / LUBRICANT_PER_ORE, waterAmount / WATER_PER_ORE);
        if (parallelFromFluids <= 0) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        long parallelFromItems = 0L;
        for (ItemStack ore : inputItem) {
            int tID = GTUtility.stackToInt(ore);
            if (tID == 0 || !isValidOreInput(tID)) continue;
            parallelFromItems += ore.stackSize;
        }

        final int baseParallel = GTUtility
            .safeInt(Math.min(Math.min((long) maxParallelFromPower, parallelFromFluids), parallelFromItems));
        if (baseParallel <= 0) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        final int effectiveParallel = GTUtility.safeInt(baseParallel);
        if (effectiveParallel <= 0) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }

        long totalWaterToDrain = (long) effectiveParallel * WATER_PER_ORE;
        while (totalWaterToDrain > 0) {
            long tryDrain = totalWaterToDrain;
            if (!depleteInput(
                GTUtility.createFluidStack(
                    MaterialLibAPI.getFluid(Materials.DistilledWater, FluidShapes.fluidLiquid),
                    tryDrain))) {
                long maxHatch = 0;
                for (FluidStack sf : getStoredFluids()) {
                    if (sf != null
                        && sf.isFluidEqual(
                            MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, 1))
                        && GTUtility.getFluidAmount(sf) > maxHatch) {
                        maxHatch = GTUtility.getFluidAmount(sf);
                    }
                }
                if (maxHatch <= 0) break;
                tryDrain = Math.min(totalWaterToDrain, maxHatch);
                if (!depleteInput(
                    GTUtility.createFluidStack(
                        MaterialLibAPI.getFluid(Materials.DistilledWater, FluidShapes.fluidLiquid),
                        tryDrain)))
                    break;
            }
            totalWaterToDrain -= tryDrain;
        }

        long totalLubricantToDrain = (long) effectiveParallel * LUBRICANT_PER_ORE;
        while (totalLubricantToDrain > 0) {
            long tryDrain = totalLubricantToDrain;
            if (!depleteInput(
                GTUtility.createFluidStack(
                    MaterialLibAPI.getFluid(Materials.Lubricant, FluidShapes.fluidLiquid),
                    tryDrain))) {
                long maxHatch = 0;
                for (FluidStack sf : getStoredFluids()) {
                    if (sf != null
                        && sf
                            .isFluidEqual(MaterialLibAPI.getFluidStack(Materials.Lubricant, FluidShapes.fluidLiquid, 1))
                        && GTUtility.getFluidAmount(sf) > maxHatch) {
                        maxHatch = GTUtility.getFluidAmount(sf);
                    }
                }
                if (maxHatch <= 0) break;
                tryDrain = Math.min(totalLubricantToDrain, maxHatch);
                if (!depleteInput(
                    GTUtility.createFluidStack(
                        MaterialLibAPI.getFluid(Materials.Lubricant, FluidShapes.fluidLiquid),
                        tryDrain)))
                    break;
            }
            totalLubricantToDrain -= tryDrain;
        }

        final long fixedEUt = -RECIPE_EUT * baseParallel;

        List<ItemStack> tOres = new ArrayList<>();
        int remaining = effectiveParallel;

        for (int i = 0; i < inputItem.size() && remaining > 0; i++) {
            ItemStack ore = inputItem.get(i);
            int tID = GTUtility.stackToInt(ore);
            if (tID == 0 || !isValidOreInput(tID)) continue;

            int take = Math.min(remaining, ore.stackSize);

            tOres.add(GTUtility.copyAmountUnsafe(take, ore));
            ore.stackSize -= take;
            remaining -= take;
        }

        if (tOres.isEmpty()) {
            return CheckRecipeResultRegistry.NO_RECIPE;
        }
        midProduct = tOres.toArray(new ItemStack[0]);

        switch (mode) {
            case MAC_WASH_THERMAL_MAC -> {
                macerate(isOre);
                wash(isCrushedOre);
                thermalRefine(isCrushedPureOre, isCrushedOre);
                macerate(isThermal, isOre, isCrushedOre, isCrushedPureOre);
            }
            case MAC_WASH_MAC_CENTRI -> {
                macerate(isOre);
                wash(isCrushedOre);
                macerate(isOre, isCrushedOre, isCrushedPureOre);
                centrifuge(isImpureDust, isPureDust);
            }
            case MAC_MAC_CENTRI -> {
                macerate(isOre);
                macerate(isThermal, isOre, isCrushedOre, isCrushedPureOre);
                centrifuge(isImpureDust, isPureDust);
            }
            case MAC_WASH_SIFT -> {
                macerate(isOre);
                wash(isCrushedOre);
                sift(isCrushedPureOre);
            }
            case MAC_CHEM_MAC_CENTRI -> {
                macerate(isOre);
                chemicalWash(isCrushedOre, isCrushedPureOre);
                macerate(isCrushedOre, isCrushedPureOre);
                centrifuge(isImpureDust, isPureDust);
            }
            case MAC_CHEM_THERMAL_MAC -> {
                macerate(isOre);
                chemicalWash(isCrushedOre, isCrushedPureOre);
                thermalRefine(isCrushedPureOre, isCrushedOre);
                macerate(isThermal, isOre, isCrushedOre, isCrushedPureOre);
            }
            case FORGE_FORGE_SIMPLEWASH -> {
                forgeHammer(isOre);
                forgeHammer(isThermal, isOre, isCrushedOre, isCrushedPureOre);
                simpleWash(isImpureDust, isPureDust);
            }
            default -> {
                return CheckRecipeResultRegistry.NO_RECIPE;
            }
        }

        this.mEfficiency = 10000 - (getIdealStatus() - getRepairStatus()) * 1000;
        this.mEfficiencyIncrease = 10000;
        this.mOutputItems = midProduct;
        this.mMaxProgresstime = getRecipeTickTime(this.mode);
        this.lEUt = fixedEUt;

        lastParallel = effectiveParallel;
        maxParallel = effectiveParallel;

        this.updateSlots();
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private static boolean isValidOreInput(int id) {
        return isPureDust.contains(id) || isImpureDust.contains(id)
            || isCrushedPureOre.contains(id)
            || isThermal.contains(id)
            || isCrushedOre.contains(id)
            || isOre.contains(id);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic().setMaxParallelSupplier(this::getTrueParallel);
    }

    @Override
    protected void runMachine(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        if (mProgresstime >= mMaxProgresstime - 1 && mMaxProgresstime > 0) {
            // MTEExtendedPowerMultiBlockBase already counts 1 parallel; add the rest.
            this.recipesDone += lastParallel - 1;
        }
        super.runMachine(aBaseMetaTileEntity, aTick);
    }

    @FunctionalInterface
    private interface RecipeLookup {

        /** Returns the recipe for {@code stack}, or {@code null} if none found. */
        GTRecipe find(ItemStack stack);
    }

    private void processStep(RecipeLookup lookup, IntOpenHashSet... tables) {
        if (midProduct == null) return;
        List<ItemStack> output = new ArrayList<>();
        for (ItemStack stack : midProduct) {
            int id = GTUtility.stackToInt(stack);
            if (checkTypes(id, tables)) {
                GTRecipe recipe = lookup.find(stack);
                if (recipe != null) {
                    output.addAll(getOutputStack(recipe, stack.stackSize));
                } else {
                    output.add(stack);
                }
            } else {
                output.add(stack);
            }
        }
        doCompress(output);
    }

    private void macerate(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.maceratorRecipes.findRecipeQuery()
                .caching(false)
                .items(stack)
                .find(),
            tables);
    }

    private void wash(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.oreWasherRecipes.findRecipeQuery()
                .caching(false)
                .items(stack)
                .fluids(
                    MaterialLibAPI.getFluidStack(Materials.DistilledWater, FluidShapes.fluidLiquid, Integer.MAX_VALUE))
                .find(),
            tables);
    }

    private void thermalRefine(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.thermalCentrifugeRecipes.findRecipeQuery()
                .caching(false)
                .items(stack)
                .find(),
            tables);
    }

    private void centrifuge(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.centrifugeRecipes.findRecipeQuery()
                .items(stack)
                .find(),
            tables);
    }

    private void sift(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.sifterRecipes.findRecipeQuery()
                .items(stack)
                .find(),
            tables);
    }

    private void forgeHammer(IntOpenHashSet... tables) {
        processStep(
            stack -> RecipeMaps.hammerRecipes.findRecipeQuery()
                .caching(false)
                .items(stack)
                .find(),
            tables);
    }

    private void simpleWash(IntOpenHashSet... tables) {
        processStep(
            stack -> simpleWasherRecipes.findRecipeQuery()
                .items(stack)
                .fluids(GTUtility.getWater(100))
                .find(),
            tables);
    }

    private void chemicalWash(IntOpenHashSet... tables) {
        if (midProduct == null) return;
        List<ItemStack> output = new ArrayList<>();
        for (ItemStack stack : midProduct) {
            int id = GTUtility.stackToInt(stack);
            if (!checkTypes(id, tables)) {
                output.add(stack);
                continue;
            }
            GTRecipe recipe = RecipeMaps.chemicalBathRecipes.findRecipeQuery()
                .items(stack)
                .fluids(getStoredFluids().toArray(new FluidStack[0]))
                .find();

            if (recipe != null && recipe.getRepresentativeFluidInput(0) != null) {
                FluidStack requiredFluid = recipe.getRepresentativeFluidInput(0)
                    .copy();
                long available = getFluidAmount(requiredFluid);
                int canProcess = (int) Math.min(available / GTUtility.getFluidAmount(requiredFluid), stack.stackSize);

                long totalChemToDrain = (long) canProcess * GTUtility.getFluidAmount(requiredFluid);
                while (totalChemToDrain > 0) {
                    long tryDrain = totalChemToDrain;
                    if (!depleteInput(GTUtility.createFluidStack(requiredFluid.getFluid(), tryDrain))) {
                        long maxHatch = 0;
                        for (FluidStack sf : getStoredFluids()) {
                            if (sf != null && sf.isFluidEqual(requiredFluid)
                                && GTUtility.getFluidAmount(sf) > maxHatch) {
                                maxHatch = GTUtility.getFluidAmount(sf);
                            }
                        }
                        if (maxHatch <= 0) break;
                        tryDrain = Math.min(totalChemToDrain, maxHatch);
                        if (!depleteInput(GTUtility.createFluidStack(requiredFluid.getFluid(), tryDrain))) break;
                    }
                    totalChemToDrain -= tryDrain;
                }
                output.addAll(getOutputStack(recipe, canProcess));

                if (canProcess < stack.stackSize) {
                    output.add(GTUtility.copyAmountUnsafe(stack.stackSize - canProcess, stack));
                }
            } else {
                output.add(stack);
            }
        }
        doCompress(output);
    }

    private boolean checkTypes(int aID, IntOpenHashSet... aTables) {
        for (IntOpenHashSet set : aTables) {
            if (set.contains(aID)) return true;
        }
        return false;
    }

    private long getFluidAmount(FluidStack aFluid) {
        if (aFluid == null) return 0L;
        long total = 0L;
        for (FluidStack fluid : getStoredFluids()) {
            if (aFluid.isFluidEqual(fluid)) total += GTUtility.getFluidAmount(fluid);
        }
        return total;
    }

    private List<ItemStack> getOutputStack(GTRecipe aRecipe, int aTime) {
        List<ItemStack> outputs = new ArrayList<>();
        for (int i = 0; i < aRecipe.mOutputs.length; i++) {
            ItemStack template = aRecipe.getOutput(i);
            if (template == null) continue;

            int chance = aRecipe.getOutputChance(i);
            long quantity;
            if (chance == 10000) {
                quantity = (long) aTime * template.stackSize;
            } else {
                // Normal-distribution approximation for probabilistic drops
                double p = chance / 10000.0;
                double mean = aTime * p;
                double std = Math.sqrt(aTime * p * (1 - p));
                quantity = (long) Math.ceil(std * random.nextGaussian() + mean);
                quantity *= template.stackSize;
            }
            if (quantity > 0) {
                Collections.addAll(outputs, GTUtility.splitItemStack(template, quantity));
            }
        }
        return outputs;
    }

    private void doCompress(List<ItemStack> aList) {
        Int2LongMap merged = new Int2LongOpenHashMap();
        for (ItemStack stack : aList) {
            int id = GTUtility.stackToInt(stack);
            if (doesVoidStone && isVoidableStoneDust.contains(id)) continue;
            if (id != 0) {
                merged.merge(id, (long) stack.stackSize, Long::sum);
            }
        }

        List<ItemStack> midProductList = new ObjectArrayList<>();
        for (Map.Entry<Integer, Long> entry : merged.entrySet()) {
            ItemStack template = GTUtility.intToStack(entry.getKey());
            Collections.addAll(midProductList, GTUtility.splitItemStack(template, entry.getValue()));
        }

        midProduct = midProductList.toArray(new ItemStack[0]);
    }

    // needed for MTEMultiBlockBase WAILA parallel tag to work
    @Override
    public int getMaxParallelRecipes() {
        return maxParallel;
    }

    // Parallels are automatical
    @Override
    public boolean supportsPowerPanel() {
        return false;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public int getPollutionPerSecond(ItemStack aStack) {
        return 200;
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEIntegratedOreFactory(mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.ore_processor"))
            .addMarkdown(
                new ResourceLocation("gregtech", "integrated-ore-factory"),
                ImmutableMap.<String, Object>builder()
                    .put("eut_per_ore", RECIPE_EUT)
                    .put("lubricant_per_ore", LUBRICANT_PER_ORE)
                    .put("water_per_ore", WATER_PER_ORE)
                    .build())
            .addSupportAny()
            .addPollutionAmount(getPollutionPerSecond(null))
            .beginStructureBlock(15, 9, 13, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_3rd_layer"))
            .addCasing("462", Casings.AdvancedIridiumPlatedMachineCasing.getLocalizedName(), false)
            .addCasing("0-163", Casings.CleanStainlessSteelMachineCasing.getLocalizedName(), false)
            .addCasing(
                "98",
                OrePrefixes.sheetmetal.getLocalizedNameForItem(MaterialUtils.internalName(Materials.Iridium)),
                false)
            .addCasing("90", StatCollector.translateToLocal("gt.mbtt.structure.any_tiered_glass"), false)
            .addCasing(
                "23",
                OrePrefixes.frameGt.getLocalizedNameForItem(MaterialUtils.internalName(Materials.StainlessSteel)),
                false)
            .addCasing("7", Casings.ElectrumFluxCoilBlock.getLocalizedName(), false)
            .addCasing("7", Casings.TitaniumGearBoxCasing.getLocalizedName(), false)
            .addCasing("7", Casings.LargeSieveGrate.getLocalizedName(), false)
            .addCasing("7", Casings.GrateMachineCasing.getLocalizedName(), false)
            .addCasing("7", Casings.CentrifugeCasing.getLocalizedName(), false)
            .addEnergyHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_stainless_steel_casing"), 1)
            .addMufflerHatch("1", StatCollector.translateToLocal("gt.mbtt.structure.any_stainless_steel_casing"), 1)
            .addInputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_stainless_steel_casing"), 1)
            .addInputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_stainless_steel_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_stainless_steel_casing"), 1)
            .addStructureInfo("")
            .addSubChannel(GTStructureChannels.BOROGLASS)
            .toolTipFinisher();
        return tt;
    }

    private static List<String> getDisplayMode(ProcessingMode mode) {
        final EnumChatFormatting GRAY = EnumChatFormatting.GRAY;
        List<String> lines = new ArrayList<>();
        String[] steps = mode.stepKeys;
        for (int i = 0; i < steps.length; i++) {
            String step = StatCollector.translateToLocalFormatted(steps[i])
                .replace(" ", " " + GRAY);
            lines.add(GRAY + step + (i < steps.length - 1 ? " " + GRAY + "-> " : " "));
        }
        lines.add(StatCollector.translateToLocalFormatted("GT5U.machines.oreprocessor2", getRecipeTickTime(mode) / 20));
        return lines;
    }

    @Override
    public String[] getInfoData() {
        List<String> info = new ArrayList<>(Arrays.asList(super.getInfoData()));
        info.add(
            IGregTechDeviceInformation
                .encode("GT5U.infodata.integrated_ore_factory.parallelism", getMaxParallelRecipes()));
        info.add(IGregTechDeviceInformation.encode("GT5U.machines.oreprocessor.void", doesVoidStone));
        info.add("GT5U.multiblock.runningMode");
        info.addAll(getDisplayMode(mode));
        return info.toArray(new String[0]);
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            aFacing,
            aActive,
            OVERLAY_FRONT_ORE_FACTORY,
            OVERLAY_FRONT_ORE_FACTORY_GLOW,
            OVERLAY_FRONT_ORE_FACTORY_ACTIVE,
            OVERLAY_FRONT_ORE_FACTORY_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Casings.CleanStainlessSteelMachineCasing.getCasingTexture();
    }

    @Override
    public final void onScrewdriverRightClick(ForgeDirection side, EntityPlayer aPlayer, float aX, float aY, float aZ,
        ItemStack aTool) {
        if (aPlayer.isSneaking()) {
            doesVoidStone = !doesVoidStone;
            GTUtility.sendChatTrans(aPlayer, "GT5U.machines.oreprocessor.void", doesVoidStone);
            return;
        }
        mode = mode.next();
        GTUtility.sendChatTrans(aPlayer, "GT5U.MULTI_MACHINE_CHANGE", getDisplayModeComponent(mode));
    }

    /**
     * Lazily-translated equivalent of {@link #getDisplayMode(ProcessingMode)}, for chat messages sent to a specific
     * player. getDisplayMode itself is only used client-side (tooltips/WAILA/GUI), where eager translation is fine.
     */
    private static IChatComponent getDisplayModeComponent(ProcessingMode mode) {
        ChatStyle gray = new ChatStyle().setColor(EnumChatFormatting.GRAY);
        IChatComponent result = new ChatComponentText("");

        String[] steps = mode.stepKeys;
        for (int i = 0; i < steps.length; i++) {
            if (i > 0) result.appendSibling(new ChatComponentText(" -> ").setChatStyle(gray));
            result.appendSibling(new ChatComponentTranslation(steps[i]).setChatStyle(gray));
        }
        result.appendText(" ")
            .appendSibling(new ChatComponentTranslation("GT5U.machines.oreprocessor2", getRecipeTickTime(mode) / 20));

        return result;
    }

    @Override
    public int getMachineMode() {
        return mode.ordinal();
    }

    @Override
    public void setMachineMode(int idx) {
        mode = ProcessingMode.fromOrdinal(idx);
    }

    @Override
    public String getMachineModeName() {
        return String.join("\n", getDisplayMode(mode));
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return super.getGui().withMachineModeIcons(MODE_ICONS);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        mode = ProcessingMode.fromOrdinal(aNBT.getInteger("mode"));
        doesVoidStone = aNBT.getBoolean("doesVoidStone");
        super.loadNBTData(aNBT);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        aNBT.setInteger("mode", mode.ordinal());
        aNBT.setBoolean("doesVoidStone", doesVoidStone);
        super.saveNBTData(aNBT);
    }

    @Override
    public void getExtraWailaBody(ItemStack itemStack, List<String> list, NBTTagCompound tag,
        IWailaDataAccessor accessor, IWailaConfigHandler config) {
        list.add(StatCollector.translateToLocal("GT5U.multiblock.runningMode"));
        list.addAll(getDisplayMode(ProcessingMode.fromOrdinal(tag.getInteger("machineMode"))));
        list.add(
            StatCollector
                .translateToLocalFormatted("GT5U.machines.oreprocessor.void", tag.getBoolean("doesVoidStone")));
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        return false;
    }

    @Override
    public void getExtraWailaNBT(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        tag.setInteger("machineMode", mode.ordinal());
        tag.setBoolean("doesVoidStone", doesVoidStone);
    }

    private enum ProcessingMode {

        MAC_WASH_THERMAL_MAC(KEY_MACERATE, KEY_ORE_WASHER, KEY_THERMAL_CENTRIFUGE, KEY_MACERATE),
        MAC_WASH_MAC_CENTRI(KEY_MACERATE, KEY_ORE_WASHER, KEY_MACERATE, KEY_CENTRIFUGE),
        MAC_MAC_CENTRI(KEY_MACERATE, KEY_MACERATE, KEY_CENTRIFUGE),
        MAC_WASH_SIFT(KEY_MACERATE, KEY_ORE_WASHER, KEY_SIFTER),
        MAC_CHEM_MAC_CENTRI(KEY_MACERATE, KEY_CHEMICAL_BATHING, KEY_MACERATE, KEY_CENTRIFUGE),
        MAC_CHEM_THERMAL_MAC(KEY_MACERATE, KEY_CHEMICAL_BATHING, KEY_THERMAL_CENTRIFUGE, KEY_MACERATE),
        FORGE_FORGE_SIMPLEWASH(KEY_FORGE_HAMMER, KEY_FORGE_HAMMER, KEY_SIMPLE_WASHER);

        private static final ProcessingMode[] VALUES = values();

        /**
         * Translation keys for each processing step, shared by {@link #getDisplayMode} and
         * {@link #getDisplayModeComponent}.
         */
        final String[] stepKeys;

        ProcessingMode(String... stepKeys) {
            this.stepKeys = stepKeys;
        }

        public static ProcessingMode fromOrdinal(int ordinal) {
            if (0 <= ordinal && ordinal < VALUES.length) {
                return VALUES[ordinal];
            }
            return ProcessingMode.MAC_WASH_THERMAL_MAC;
        }

        public ProcessingMode next() {
            return fromOrdinal(this.ordinal() + 1);
        }
    }

    private static final String KEY_MACERATE = "GT5U.machines.oreprocessor.Macerate";
    private static final String KEY_ORE_WASHER = "GT5U.machines.oreprocessor.Ore_Washer";
    private static final String KEY_THERMAL_CENTRIFUGE = "GT5U.machines.oreprocessor.Thermal_Centrifuge";
    private static final String KEY_CENTRIFUGE = "GT5U.machines.oreprocessor.Centrifuge";
    private static final String KEY_SIFTER = "GT5U.machines.oreprocessor.Sifter";
    private static final String KEY_CHEMICAL_BATHING = "GT5U.machines.oreprocessor.Chemical_Bathing";
    private static final String KEY_FORGE_HAMMER = "GT5U.machines.oreprocessor.Forge_Hammer";
    private static final String KEY_SIMPLE_WASHER = "GT5U.machines.oreprocessor.Simple_Washer";

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
