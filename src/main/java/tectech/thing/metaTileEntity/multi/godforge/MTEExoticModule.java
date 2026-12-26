package tectech.thing.metaTileEntity.multi.godforge;

import static gregtech.api.util.GTRecipeBuilder.INGOTS;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.common.misc.WirelessNetworkManager.addEUToGlobalEnergyMap;
import static gregtech.common.misc.WirelessNetworkManager.getUserEU;
import static net.minecraft.util.EnumChatFormatting.RED;
import static net.minecraft.util.EnumChatFormatting.YELLOW;
import static tectech.loader.recipe.Godforge.exoticModuleMagmatterItemMap;
import static tectech.loader.recipe.Godforge.exoticModulePlasmaFluidMap;
import static tectech.loader.recipe.Godforge.exoticModulePlasmaItemMap;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.cleanroommc.modularui.utils.fluid.FluidStackTank;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentNumber;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTStreamUtil;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.shutdown.ShutDownReasonRegistry;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.gui.modularui.multiblock.godforge.MTEExoticModuleGui;
import tectech.recipe.TecTechRecipeMaps;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath;

@IMetaTileEntity.SkipGenerateDescription
public class MTEExoticModule extends MTEBaseModule {

    public static final int RECIPE_REFRESH_LIMIT = 60 * SECONDS;
    public static final int NUMBER_OF_INPUTS = 7;
    // getRandomIntInRange excludes its upper bound, so the largest rolled amount is one below it
    public static final int MAGMATTER_MIN_TIME = 1, MAGMATTER_MAX_TIME = 49;
    public static final int MAGMATTER_MIN_SPACE = 51, MAGMATTER_MAX_SPACE = 99;

    private int numberOfFluids = 0;
    private int numberOfItems = 0;
    private long ticker = 0;
    private long EUt = 0;
    private long actualParallel = 0;
    private boolean recipeInProgress = false;
    private boolean recipeRegenerated = false;
    private boolean magmatterMode = false;
    private FluidStack[] randomizedFluidInput = GTValues.emptyFluidStackArray;
    private ItemStack[] randomizedItemInput = GTValues.emptyItemStackArray;
    // The items and fluids that tell the player what the current recipe needs
    private final List<FluidStack> pendingFluidMarkers = new ArrayList<>();
    private final List<ItemStack> pendingItemMarkers = new ArrayList<>();
    private GTRecipe plasmaRecipe = null;
    private final FluidStack[] fluidStacks = new FluidStack[NUMBER_OF_INPUTS];
    public final FluidStackTank[] fluidTanks = new FluidStackTank[NUMBER_OF_INPUTS];
    private BigInteger powerForRecipe = BigInteger.ZERO;

    public MTEExoticModule(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
        initialize();
    }

    public MTEExoticModule(String aName) {
        super(aName);
        initialize();
    }

    private void initialize() {
        for (int i = 0; i < fluidTanks.length; i++) {
            final int ii = i;
            fluidTanks[i] = new FluidStackTank(() -> fluidStacks[ii], val -> fluidStacks[ii] = val, 128000);
        }
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEExoticModule(mName);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new GorgeModuleProcessingLogic() {

            @NotNull
            @Override
            protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
                if (!recipeInProgress) {
                    if (magmatterMode) {
                        setPlasmaRecipe(generateMagmatterRecipe());
                    } else {
                        setPlasmaRecipe(generateQuarkGluonRecipe());
                    }
                }
                return GTStreamUtil.ofNullable(plasmaRecipe);
            }

            @NotNull
            @Override
            protected CheckRecipeResult validateRecipe(@NotNull GTRecipe recipe) {
                if (!recipeInProgress || recipeRegenerated) {
                    pendingFluidMarkers.clear();
                    for (FluidStack fluid : randomizedFluidInput) {
                        pendingFluidMarkers.add(new FluidStack(fluid, fluid.amount / 1000));
                    }
                    pendingItemMarkers.clear();
                    for (ItemStack item : randomizedItemInput) {
                        pendingItemMarkers.add(item.copy());
                    }

                    recipeInProgress = true;
                    recipeRegenerated = false;
                }

                // Markers that don't fit are kept until there is room for them
                pendingFluidMarkers.removeIf(MTEExoticModule.this::addOutputAtomic);
                pendingItemMarkers.removeIf(MTEExoticModule.this::addOutputAtomic);

                for (FluidStack stack : recipe.mFluidInputs) {
                    if (!ArrayUtils.contains(inputFluids, stack)
                        || inputFluids[ArrayUtils.indexOf(inputFluids, stack)].amount != stack.amount) {
                        return SimpleCheckRecipeResult.ofFailure("waiting_for_inputs");
                    }
                }

                // Can only be predicted once all inputs are present
                powerForRecipe = predictDrainedEnergy(recipe).multiply(BigInteger.valueOf(actualParallel));
                if (getUserEU(userUUID).compareTo(powerForRecipe) < 0) {
                    return CheckRecipeResultRegistry.insufficientStartupPower(powerForRecipe);
                }
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected CheckRecipeResult onRecipeStart(@NotNull GTRecipe recipe) {
                EUt = calculatedEut;
                powerForRecipe = BigInteger.valueOf(EUt)
                    .multiply(BigInteger.valueOf(duration * actualParallel));

                if (!addEUToGlobalEnergyMap(userUUID, powerForRecipe.negate())) {
                    stopMachine(ShutDownReasonRegistry.POWER_LOSS);
                    return CheckRecipeResultRegistry.insufficientStartupPower(powerForRecipe);
                }

                addToPowerTally(powerForRecipe);
                addToRecipeTally(calculatedParallels);
                overwriteCalculatedEut(0);
                setPlasmaRecipe(null);
                pendingFluidMarkers.clear();
                pendingItemMarkers.clear();
                recipeInProgress = false;
                return CheckRecipeResultRegistry.SUCCESSFUL;
            }

            @NotNull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setEUt(getSafeProcessingVoltage())
                    .setDurationDecreasePerOC(getOverclockTimeFactor());
            }

        };
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        logic.setAvailableVoltage(Long.MAX_VALUE);
        logic.setAvailableAmperage(Integer.MAX_VALUE);
        logic.setAmperageOC(false);
        logic.setUnlimitedTierSkips();
        logic.setSpeedBonus(getSpeedBonus());
        logic.setEuModifier(getEnergyDiscount());
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return TecTechRecipeMaps.godforgeExoticMatterRecipes;
    }

    private GTRecipe generateQuarkGluonRecipe() {
        actualParallel = getActualParallel();
        numberOfFluids = GodforgeMath.getRandomIntInRange(0, NUMBER_OF_INPUTS);
        numberOfItems = NUMBER_OF_INPUTS - numberOfFluids;
        randomizedFluidInput = getRandomFluidInputs(exoticModulePlasmaFluidMap, numberOfFluids);
        randomizedItemInput = getRandomItemInputs(exoticModulePlasmaItemMap, numberOfItems);

        if (numberOfFluids != 0) {
            for (FluidStack fluidStack : randomizedFluidInput) {
                fluidStack.amount = 1000 * GodforgeMath.getRandomIntInRange(1, 64);
            }
        }

        if (numberOfItems != 0) {
            for (ItemStack itemStack : randomizedItemInput) {
                itemStack.stackSize = GodforgeMath.getRandomIntInRange(1, 7);
            }
        }

        return new GTRecipe(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            ArrayUtils
                .addAll(convertItemToPlasma(randomizedItemInput, 9), convertFluidToPlasma(randomizedFluidInput, 1)),
            new FluidStack[] { Materials.QuarkGluonPlasma.getFluid(1000 * actualParallel) },
            10 * SECONDS,
            (int) TierEU.RECIPE_MAX,
            0);
    }

    private GTRecipe generateMagmatterRecipe() {
        actualParallel = getActualParallel();
        randomizedItemInput = getRandomItemInputs(exoticModuleMagmatterItemMap, 1);
        numberOfItems = 1;
        numberOfFluids = 2;
        int timeAmount = GodforgeMath.getRandomIntInRange(MAGMATTER_MIN_TIME, MAGMATTER_MAX_TIME + 1);
        int spaceAmount = GodforgeMath.getRandomIntInRange(MAGMATTER_MIN_SPACE, MAGMATTER_MAX_SPACE + 1);
        randomizedFluidInput = new FluidStack[] { Materials.Time.getMolten(timeAmount * 1000L),
            Materials.Space.getMolten(spaceAmount * 1000L) };

        return new GTRecipe(
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            ArrayUtils.addAll(
                convertItemToPlasma(randomizedItemInput, spaceAmount - timeAmount),
                Materials.Time.getMolten(timeAmount),
                Materials.Space.getMolten(spaceAmount)),
            new FluidStack[] { Materials.MagMatter.getMolten(576 * actualParallel) },
            10 * SECONDS,
            (int) TierEU.RECIPE_MAX,
            0);
    }

    /** Only magmatter recipes use molten time, everything else is made from plasmas. */
    static boolean isMagmatterRecipe(FluidStack[] inputs) {
        Fluid time = Materials.Time.getMolten(1)
            .getFluid();
        for (FluidStack input : inputs) {
            if (input != null && input.getFluid() == time) return true;
        }
        return false;
    }

    private void setPlasmaRecipe(GTRecipe plasmaRecipe) {
        this.plasmaRecipe = plasmaRecipe;

        for (int i = 0; i < NUMBER_OF_INPUTS; i++) {
            if (plasmaRecipe == null) {
                fluidStacks[i] = null;
                continue;
            }

            if (i < plasmaRecipe.mFluidInputs.length) {
                FluidStack plasma = plasmaRecipe.mFluidInputs[i];
                fluidStacks[i] = new FluidStack(plasma.getFluid(), plasma.amount);
            } else {
                fluidStacks[i] = null;
            }
        }
    }

    private FluidStack[] getRandomFluidInputs(HashMap<FluidStack, Integer> fluidMap, int numberOfFluids) {
        int cumulativeWeight = 0;

        List<Map.Entry<FluidStack, Integer>> fluidEntryList = new ArrayList<>(fluidMap.entrySet());

        List<Integer> cumulativeWeights = new ArrayList<>();
        for (Map.Entry<FluidStack, Integer> entry : fluidEntryList) {
            cumulativeWeight += entry.getValue();
            cumulativeWeights.add(cumulativeWeight);
        }

        List<FluidStack> pickedFluids = new ArrayList<>();
        for (int i = 0; i < numberOfFluids; i++) {
            int randomWeight = GodforgeMath.getRandomIntInRange(1, cumulativeWeight);
            // Find the corresponding FluidStack based on randomWeight
            for (int j = 0; j < cumulativeWeights.size(); j++) {
                if (randomWeight <= cumulativeWeights.get(j)) {
                    FluidStack pickedFluid = fluidEntryList.get(j)
                        .getKey();
                    // prevent duplicates
                    if (pickedFluids.contains(pickedFluid)) {
                        i--;
                        break;
                    }
                    pickedFluids.add(pickedFluid);
                    break;
                }
            }
        }

        // The picked stacks are shared by all modules
        return pickedFluids.stream()
            .map(FluidStack::copy)
            .toArray(FluidStack[]::new);

    }

    private ItemStack[] getRandomItemInputs(HashMap<ItemStack, Integer> itemMap, int numberOfItems) {
        int cumulativeWeight = 0;

        List<Map.Entry<ItemStack, Integer>> itemEntryList = new ArrayList<>(itemMap.entrySet());

        List<Integer> cumulativeWeights = new ArrayList<>();
        for (Map.Entry<ItemStack, Integer> entry : itemEntryList) {
            cumulativeWeight += entry.getValue();
            cumulativeWeights.add(cumulativeWeight);
        }

        List<ItemStack> pickedItems = new ArrayList<>();
        for (int i = 0; i < numberOfItems; i++) {
            int randomWeight = GodforgeMath.getRandomIntInRange(1, cumulativeWeight);
            // Find the corresponding ItemStack based on randomWeight
            for (int j = 0; j < cumulativeWeights.size(); j++) {
                if (randomWeight <= cumulativeWeights.get(j)) {
                    ItemStack pickedItem = itemEntryList.get(j)
                        .getKey();
                    // prevent duplicates
                    if (pickedItems.contains(pickedItem)) {
                        i--;
                        break;
                    }
                    pickedItems.add(pickedItem);
                    break;
                }
            }
        }
        // The picked stacks are shared by all modules
        return pickedItems.stream()
            .map(ItemStack::copy)
            .toArray(ItemStack[]::new);

    }

    private FluidStack[] convertItemToPlasma(ItemStack[] items, long multiplier) {
        List<FluidStack> plasmas = new ArrayList<>();

        for (ItemStack itemStack : items) {
            int[] oreIDs = OreDictionary.getOreIDs(itemStack);

            // Retry until it finds a falid vluid
            for (int oreID : oreIDs) {
                String oreDict = OreDictionary.getOreName(oreID);
                // substring 4 because dust is 4 characters long and there is no other possible oreDict
                String strippedOreDict = oreDict.substring(4);
                FluidStack plasma = FluidRegistry.getFluidStack(
                    "plasma." + strippedOreDict.toLowerCase(),
                    (int) (INGOTS * multiplier * itemStack.stackSize));

                if (plasma != null) {
                    plasmas.add(plasma);
                    break;
                }
            }
        }

        return plasmas.toArray(new FluidStack[0]);
    }

    private FluidStack[] convertFluidToPlasma(FluidStack[] fluids, long multiplier) {
        List<FluidStack> plasmas = new ArrayList<>();

        for (FluidStack fluidStack : fluids) {
            String[] fluidName = fluidStack.getUnlocalizedName()
                .split("\\.");
            plasmas.add(
                FluidRegistry.getFluidStack(
                    "plasma." + fluidName[fluidName.length - 1],
                    (int) (multiplier * fluidStack.amount)));
        }

        return plasmas.toArray(new FluidStack[0]);
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }

    @Override
    public void saveNBTData(NBTTagCompound NBT) {

        NBT.setBoolean("recipeInProgress", recipeInProgress);
        NBT.setBoolean("magmatterMode", magmatterMode);
        NBT.setLong("maxParallel", actualParallel);

        // Store damage values/stack sizes of input plasmas
        NBTTagCompound fluidStackListNBTTag = new NBTTagCompound();

        if (plasmaRecipe != null) {
            fluidStackListNBTTag.setLong("numberOfPlasmas", plasmaRecipe.mFluidInputs.length);

            int index = 0;
            for (FluidStack stack : plasmaRecipe.mFluidInputs) {
                // Save fluid amount to NBT
                fluidStackListNBTTag.setLong(index + "fluidAmount", stack.amount);

                // Save FluidStack to NBT
                NBT.setTag(index + "fluidStack", stack.writeToNBT(new NBTTagCompound()));

                index++;
            }
        } else {
            fluidStackListNBTTag.setLong("numberOfPlasmas", 0);
        }

        NBT.setTag("inputPlasmas", fluidStackListNBTTag);
        super.saveNBTData(NBT);
    }

    @Override
    public void loadNBTData(final NBTTagCompound NBT) {

        recipeInProgress = NBT.getBoolean("recipeInProgress");
        magmatterMode = NBT.getBoolean("magmatterMode");
        actualParallel = NBT.getLong("maxParallel");

        // Load damage values/fluid amounts of input plasmas and convert back to fluids
        NBTTagCompound tempFluidTag = NBT.getCompoundTag("inputPlasmas");

        long numberOfPlasmas = tempFluidTag.getLong("numberOfPlasmas");
        if (numberOfPlasmas > 0) {

            FluidStack[] stacks = new FluidStack[(int) numberOfPlasmas];
            for (int i = 0; i < numberOfPlasmas; i++) {
                // Load fluid amount from NBT
                int amount = tempFluidTag.getInteger(i + "fluidAmount");

                // Load FluidStack from NBT
                FluidStack stack = FluidStack.loadFluidStackFromNBT(NBT.getCompoundTag(i + "fluidStack"));

                stacks[i] = new FluidStack(stack, amount);
            }

            // The output is not saved, it follows from the inputs
            FluidStack outputFluid;
            if (isMagmatterRecipe(stacks)) {
                outputFluid = Materials.MagMatter.getMolten(actualParallel * 4 * INGOTS);
            } else {
                outputFluid = Materials.QuarkGluonPlasma.getFluid(1000L * actualParallel);
            }

            setPlasmaRecipe(
                new GTRecipe(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    stacks,
                    new FluidStack[] { outputFluid },
                    10 * SECONDS,
                    (int) TierEU.RECIPE_MAX,
                    0));
        }

        super.loadNBTData(NBT);
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        ticker++;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEExoticModuleGui(this);
    }

    public void refreshRecipe() {
        if (ticker <= RECIPE_REFRESH_LIMIT) return;

        if (magmatterMode) {
            setPlasmaRecipe(generateMagmatterRecipe());
        } else {
            setPlasmaRecipe(generateQuarkGluonRecipe());
        }
        recipeRegenerated = true;
        ticker = 0;
    }

    public boolean isMagmatterModeOn() {
        return magmatterMode;
    }

    public void setMagmatterMode(boolean enabled) {
        magmatterMode = enabled;
    }

    public long getTicker() {
        return ticker;
    }

    public void setTicker(long val) {
        ticker = val;
    }

    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        final MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(StatCollector.translateToLocal("gt.mbtt.machine_type.exotic_matter_producer"))
            .addMarkdown(new ResourceLocation("gregtech", "godforge-exotic-module"))
            .beginStructureBlock(7, 7, 13, false)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addCasing("0-20", CustomItemList.Godforge_SingularityShieldingCasing.get(1).getDisplayName(), false)
            .addCasing("20", CustomItemList.Godforge_BoundlessStructureCasing.get(1).getDisplayName(), false)
            .addCasing("5", CustomItemList.Godforge_GuidanceCasing.get(1).getDisplayName(), false)
            .addCasing("5", CustomItemList.Godforge_HarmonicPhononTransmissionConduit.get(1).getDisplayName(), false)
            .addCasing("1", CustomItemList.Godforge_StellarEnergySiphonCasing.get(1).getDisplayName(), false)
            .addInputBus("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addInputHatch("0+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addOutputBus("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .addOutputHatch("1+", StatCollector.translateToLocal("gt.mbtt.structure.any_front_shielding_casing"), 1)
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void getInfoData(List<IChatComponent> str) {
        str.add(
            new ChatComponentTranslation(
                "GT5U.infodata.progress",
                new ChatComponentNumber(mProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.GREEN)),
                new ChatComponentNumber(mMaxProgresstime / 20)
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.currently_using",
                new ChatComponentNumber(getBaseMetaTileEntity().isActive() ? EUt * actualParallel : 0)
                    .setChatStyle(new ChatStyle().setColor(RED))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.max_parallel",
                new ChatComponentNumber(getActualParallel())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "GT5U.infodata.parallel.current",
                new ChatComponentNumber(getBaseMetaTileEntity().isActive() ? getActualParallel() : 0)
                    .setChatStyle(new ChatStyle().setColor(YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.multiplier.recipe_time",
                new ChatComponentNumber(getSpeedBonus())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.multiplier.energy",
                new ChatComponentNumber(getEnergyDiscount())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
        str.add(
            new ChatComponentTranslation(
                "tt.infodata.multi.divisor.recipe_time.non_perfect_oc",
                new ChatComponentNumber(getOverclockTimeFactor())
                    .setChatStyle(new ChatStyle().setColor(EnumChatFormatting.YELLOW))));
    }

}
