package gtPlusPlus.xmod.gregtech.common.tileentities.automation;

import java.util.ArrayList;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.Textures;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicTank;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTItemTransfer;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEElectricAutoWorkbenchGui;
import gtPlusPlus.core.lib.GTPPCore;
import gtPlusPlus.xmod.gregtech.common.blocks.textures.TexturesGtBlock;

@IMetaTileEntity.SkipGenerateDescription
@IMetaTileEntity.SkipGenerateName
public class MTEElectricAutoWorkbench extends MTEBasicTank {

    private static final int MODE_NORMAL = 0;
    private static final int MODE_AUTO = 1;
    private static final int MODE_SINGLE = 2;
    private static final int MODE_SQUARE = 3;
    private static final int MODE_FULL = 4;
    private static final int MODE_UNIFY = 5;
    private static final int MODE_DUST = 6;
    private static final int MODE_NUGGET = 7;
    private static final int MODE_REPAIR = 8;
    private static final int MODE_CIRCLE = 9;

    public static final int MAX_MODES = 10;
    public static final int MAX_THROUGHPUT = 4;

    public static final int INPUT_SLOT_OFFSET = 0;
    public static final int INPUT_SLOT_COUNT = 9;
    public static final int OUTPUT_SLOT_OFFSET = INPUT_SLOT_OFFSET + INPUT_SLOT_COUNT;
    public static final int OUTPUT_SLOT_COUNT = 9;
    public static final int RESULT_SLOT = OUTPUT_SLOT_OFFSET + OUTPUT_SLOT_COUNT;
    public static final int PHANTOM_SLOT_OFFSET = RESULT_SLOT + 1;
    public static final int PHANTOM_SLOT_COUNT = 9;
    public static final int PREVIEW_SLOT = PHANTOM_SLOT_OFFSET + PHANTOM_SLOT_COUNT;

    private static final int INVENTORY_SIZE = PREVIEW_SLOT + 2;
    private static final int LAST_INPUT_SLOT = OUTPUT_SLOT_OFFSET - 1;
    private static final int LAST_BUFFER_SLOT = RESULT_SLOT - 1;
    private static final int IDLE_UPDATE_INTERVAL = 32;
    private static final int CRAFTING_GRID_WIDTH = 3;
    private static final long STANDARD_CRAFT_COST = 2048;
    private static final long REDUCED_CRAFT_COST = 128;
    private static final long ITEM_TRANSFER_COST = 10;

    private int mode;
    private int throughput;
    private int currentSlot;
    private int ticksUntilNextUpdate = 20;
    private boolean lastCraftSuccessful;

    public MTEElectricAutoWorkbench(final int id, final int tier, final String description) {
        super(
            id,
            "basicmachine.automation.autoworkbench.0" + tier,
            "Auto Workbench (" + GTValues.VN[tier] + ")",
            tier,
            INVENTORY_SIZE,
            description);
    }

    public MTEElectricAutoWorkbench(final String name, final int tier, final String[] description,
        final ITexture[][][] textures) {
        super(name, tier, INVENTORY_SIZE, description, textures);
    }

    @Override
    public boolean isValidSlot(int index) {
        return index >= INPUT_SLOT_OFFSET && index <= RESULT_SLOT;
    }

    @Override
    public boolean isFacingValid(ForgeDirection facing) {
        return true;
    }

    @Override
    public boolean isEnetInput() {
        return true;
    }

    @Override
    public boolean isEnetOutput() {
        return true;
    }

    @Override
    public boolean isInputFacing(ForgeDirection side) {
        return !isOutputFacing(side);
    }

    @Override
    public boolean isOutputFacing(ForgeDirection side) {
        return side == getBaseMetaTileEntity().getBackFacing();
    }

    @Override
    public boolean isTeleporterCompatible() {
        return false;
    }

    @Override
    public long maxEUInput() {
        return GTValues.V[mTier];
    }

    @Override
    public long maxEUOutput() {
        return throughput % 2 == 0 ? GTValues.V[mTier] : 0;
    }

    @Override
    public long getMinimumStoredEU() {
        return GTValues.V[mTier];
    }

    @Override
    public long maxEUStore() {
        return Math.max(STANDARD_CRAFT_COST, GTValues.V[mTier] * (mTier * GTValues.V[mTier]));
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public boolean onRightclick(final IGregTechTileEntity base, final EntityPlayer player) {
        openGui(player);
        return true;
    }

    @Override
    public MetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEElectricAutoWorkbench(mName, mTier, mDescriptionArray, mTextures);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("mMode", mode);
        nbt.setInteger("mThroughPut", throughput);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        mode = validateSetting(nbt.getInteger("mMode"), MAX_MODES);
        throughput = validateSetting(nbt.getInteger("mThroughPut"), MAX_THROUGHPUT);
    }

    @Override
    public boolean doesFillContainers() {
        return false;
    }

    @Override
    public boolean doesEmptyContainers() {
        return false;
    }

    @Override
    public boolean canTankBeFilled() {
        return true;
    }

    @Override
    public boolean canTankBeEmptied() {
        return true;
    }

    @Override
    public boolean allowCoverOnSide(ForgeDirection side, ItemStack coverItem) {
        return side != getBaseMetaTileEntity().getFrontFacing() && side != getBaseMetaTileEntity().getBackFacing();
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        int validMode = validateSetting(mode, MAX_MODES);
        if (this.mode == validMode) return;
        this.mode = validMode;
        setRecipePreview(null);
        lastCraftSuccessful = false;
        ticksUntilNextUpdate = 1;
        markDirty();
    }

    public int getThroughput() {
        return throughput;
    }

    public void setThroughput(int throughput) {
        int validThroughput = validateSetting(throughput, MAX_THROUGHPUT);
        if (this.throughput == validThroughput) return;
        this.throughput = validThroughput;
        markDirty();
    }

    private static int validateSetting(int value, int count) {
        return value >= 0 && value < count ? value : 0;
    }

    private boolean canEject() {
        return throughput < 2;
    }

    private long minimumCraftEnergy() {
        return mode == MODE_UNIFY || mode == MODE_DUST ? REDUCED_CRAFT_COST : STANDARD_CRAFT_COST;
    }

    private long craftCost() {
        return mode == MODE_NUGGET ? REDUCED_CRAFT_COST : minimumCraftEnergy();
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (!base.isServerSide() || !base.isAllowedToWork()
            || base.getUniversalEnergyStored() < minimumCraftEnergy()
            || (!base.hasWorkJustBeenEnabled() && --ticksUntilNextUpdate > 0)) return;

        ticksUntilNextUpdate = IDLE_UPDATE_INTERVAL;
        preparePhantomTools();

        if (mInventory[RESULT_SLOT] == null) {
            fillContainers(base);
            processCrafting(base);
        }

        if (canEject()) {
            GTItemTransfer transfer = new GTItemTransfer();
            transfer.outOfMachine(this, base.getBackFacing());
            base.decreaseStoredEnergyUnits(transfer.transfer() * ITEM_TRANSFER_COST, true);
        }
    }

    private void preparePhantomTools() {
        for (int slot = PHANTOM_SLOT_OFFSET; slot < PREVIEW_SLOT; slot++) {
            ItemStack stack = mInventory[slot];
            if (stack != null && stack.isItemStackDamageable()
                && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE
                && stack.getItem()
                    .hasContainerItem(stack)) {
                stack.setItemDamage(OreDictionary.WILDCARD_VALUE);
                markDirty();
            }
        }
    }

    private void fillContainers(IGregTechTileEntity base) {
        for (int slot = INPUT_SLOT_OFFSET; slot < RESULT_SLOT && mFluid != null; slot++) {
            ItemStack input = mInventory[slot];
            if (input == null || input.stackSize <= 0) continue;
            ItemStack filled = GTUtility.fillFluidContainer(mFluid, input, false, true);
            if (filled == null || filled.stackSize <= 0) continue;
            FluidStack fluid = GTUtility.getFluidForFilledItem(filled, true);
            if (fluid == null || fluid.amount <= 0) continue;
            long amount = (long) fluid.amount * filled.stackSize;
            if (amount > mFluid.amount) continue;

            for (int target = INPUT_SLOT_OFFSET; target < OUTPUT_SLOT_OFFSET; target++) {
                ItemStack existing = mInventory[target];
                if (target == slot && input.stackSize == 1) existing = null;
                if (!canInsert(existing, filled)) continue;

                base.decrStackSize(slot, 1);
                if (mInventory[target] == null) {
                    mInventory[target] = filled;
                } else {
                    mInventory[target].stackSize += filled.stackSize;
                }
                mFluid.amount -= (int) amount;
                if (mFluid.amount <= 0) mFluid = null;
                markDirty();
                break;
            }
        }
    }

    private static boolean canInsert(ItemStack existing, ItemStack stack) {
        return existing == null ? stack.stackSize <= stack.getMaxStackSize()
            : GTUtility.areStacksEqual(existing, stack)
                && (long) existing.stackSize + stack.stackSize <= stack.getMaxStackSize();
    }

    private void processCrafting(IGregTechTileEntity base) {
        // preserve the overflow slots existing behaviour
        if (mode != MODE_NORMAL && canEject() && mInventory[LAST_BUFFER_SLOT] != null) {
            moveToResult(LAST_BUFFER_SLOT, false);
            lastCraftSuccessful = false;
            setRecipePreview(null);
            return;
        }

        advanceCurrentSlot();
        ItemStack[] recipe = switch (mode) {
            case MODE_NORMAL -> buildModeZeroRecipe(mInventory, currentSlot, throughput);
            case MODE_CIRCLE -> buildCircleRecipe(mInventory);
            default -> new ItemStack[INPUT_SLOT_COUNT];
        };
        ItemStack output = selectRecipe(base, recipe);
        if (output == null || output.stackSize <= 0 || mInventory[RESULT_SLOT] != null) {
            setRecipePreview(null);
            lastCraftSuccessful = false;
            return;
        }

        ItemStack unified = GTOreDictUnificator.get(true, output);
        if (unified != null) {
            int amount = output.stackSize;
            output = GTUtility.copy(unified);
            output.stackSize = amount;
        }
        setRecipePreview(output);

        // applied even with auto eject off
        ItemStack[] remaining = mode == MODE_DUST || mode == MODE_NUGGET || mInventory[LAST_BUFFER_SLOT] == null
            ? prepareCraft(mInventory, recipe)
            : null;
        lastCraftSuccessful = remaining != null;
        if (lastCraftSuccessful) {
            System.arraycopy(remaining, 0, mInventory, INPUT_SLOT_OFFSET, RESULT_SLOT);
            mInventory[RESULT_SLOT] = GTUtility.copy(output);
            base.decreaseStoredEnergyUnits(craftCost(), true);
            ticksUntilNextUpdate = 1;
            markDirty();
        } else if (canEject()) {
            moveToResult(mode == MODE_NORMAL ? LAST_INPUT_SLOT : LAST_BUFFER_SLOT, true);
            ejectDuplicate();
        }
    }

    private void advanceCurrentSlot() {
        if (lastCraftSuccessful) return;
        for (int i = 0; i < RESULT_SLOT; i++) {
            currentSlot = (currentSlot + 1) % RESULT_SLOT;
            if (mInventory[currentSlot] != null) return;
        }
    }

    private ItemStack selectRecipe(IGregTechTileEntity base, ItemStack[] recipe) {
        if (mode == MODE_NORMAL) {
            if (isStrayBeingEjectedInModeZero(mInventory, currentSlot, throughput)) {
                moveToResult(currentSlot, true);
                return null;
            }
            return findRecipe(base, recipe);
        }
        if (mode == MODE_CIRCLE) {
            return findRecipe(base, recipe);
        }

        ItemStack input = mInventory[currentSlot];
        if (input == null || input.stackSize <= 0) return null;
        if (isItemTypeOrItsEmptyLiquidContainerInCraftingGrid(mInventory, input)) {
            if (canEject()) moveToResult(currentSlot, true);
            return null;
        }

        return switch (mode) {
            case MODE_AUTO -> findAutomaticRecipe(base, recipe, input);
            case MODE_SINGLE -> findSizedRecipe(base, recipe, input, 1);
            case MODE_SQUARE -> findSizedRecipe(base, recipe, input, 2);
            case MODE_FULL -> findSizedRecipe(base, recipe, input, 3);
            case MODE_UNIFY -> findUnifiedRecipe(recipe, input);
            case MODE_DUST -> {
                if (OrePrefixes.dustSmall.contains(input)) yield findSizedRecipe(base, recipe, input, 2);
                if (OrePrefixes.dustTiny.contains(input)) yield findSizedRecipe(base, recipe, input, 3);
                if (canEject()) moveToResult(currentSlot, true);
                yield null;
            }
            case MODE_NUGGET -> {
                if (OrePrefixes.nugget.contains(input)) yield findSizedRecipe(base, recipe, input, 3);
                if (canEject()) moveToResult(currentSlot, true);
                yield null;
            }
            case MODE_REPAIR -> findRepairRecipe(base, recipe, input);
            default -> null;
        };
    }

    private static ItemStack findRecipe(IGregTechTileEntity base, ItemStack[] recipe) {
        for (ItemStack ingredient : recipe) {
            if (ingredient != null) return GTModHandler.getAllRecipeOutput(base.getWorld(), recipe);
        }
        return null;
    }

    private static void fillSquare(ItemStack[] recipe, ItemStack ingredient, int size) {
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                int slot = row * CRAFTING_GRID_WIDTH + column;
                if (recipe[slot] == null) recipe[slot] = GTUtility.copy(1, ingredient);
            }
        }
    }

    private ItemStack findAutomaticRecipe(IGregTechTileEntity base, ItemStack[] recipe, ItemStack input) {
        for (int size = 1; size <= CRAFTING_GRID_WIDTH; size++) {
            fillSquare(recipe, input, size);
            ItemStack output = findRecipe(base, recipe);
            if (output != null) return output;
        }
        moveToResult(currentSlot, true);
        return null;
    }

    private ItemStack findSizedRecipe(IGregTechTileEntity base, ItemStack[] recipe, ItemStack input, int size) {
        fillSquare(recipe, input, size);
        ItemStack output = findRecipe(base, recipe);
        if (output == null) moveToResult(currentSlot, true);
        return output;
    }

    private ItemStack findUnifiedRecipe(ItemStack[] recipe, ItemStack input) {
        recipe[0] = GTUtility.copy(1, input);
        ItemStack output = GTOreDictUnificator.get(true, recipe[0]);
        if (output != null && !GTUtility.areStacksEqual(output, recipe[0])) return output;
        moveToResult(currentSlot, true);
        return null;
    }

    private ItemStack findRepairRecipe(IGregTechTileEntity base, ItemStack[] recipe, ItemStack input) {
        if (input.getItemDamage() <= 0 || !input.getItem()
            .isRepairable()) {
            if (canEject()) moveToResult(currentSlot, true);
            return null;
        }

        for (int slot = currentSlot + 1; slot < RESULT_SLOT; slot++) {
            ItemStack other = mInventory[slot];
            if (other == null || other.getItem() != input.getItem()
                || input.getItemDamage() + other.getItemDamage() <= input.getMaxDamage()) continue;

            recipe[0] = GTUtility.copy(1, input);
            recipe[1] = GTUtility.copy(1, other);
            ItemStack output = findRecipe(base, recipe);
            if (output == null) moveToResult(currentSlot, true);
            return output;
        }
        return null;
    }

    private void moveToResult(int slot, boolean retryNextTick) {
        if (mInventory[RESULT_SLOT] != null || mInventory[slot] == null) return;
        mInventory[RESULT_SLOT] = mInventory[slot];
        mInventory[slot] = null;
        if (retryNextTick) ticksUntilNextUpdate = 1;
        markDirty();
    }

    private void ejectDuplicate() {
        if (mInventory[RESULT_SLOT] != null) return;
        for (int first = INPUT_SLOT_OFFSET; first < LAST_INPUT_SLOT; first++) {
            ItemStack stack = mInventory[first];
            if (stack == null || stack.getMaxStackSize() <= 8) continue;
            for (int second = first + 1; second < OUTPUT_SLOT_OFFSET; second++) {
                if (GTUtility.areStacksEqual(stack, mInventory[second])) {
                    moveToResult(second, true);
                    return;
                }
            }
        }
    }

    /**
     * Simulate consumption and container returns before committing any inventory changes.
     * Returned items cannot satisfy ingredients in the same craft.
     */
    static ItemStack[] prepareCraft(ItemStack[] inventory, ItemStack[] recipe) {
        ItemStack[] remaining = new ItemStack[RESULT_SLOT];
        System.arraycopy(inventory, INPUT_SLOT_OFFSET, remaining, 0, RESULT_SLOT);
        ItemStack[] containers = new ItemStack[INPUT_SLOT_COUNT];
        boolean consumed = false;

        for (int ingredientSlot = recipe.length - 1; ingredientSlot >= 0; ingredientSlot--) {
            ItemStack ingredient = recipe[ingredientSlot];
            if (ingredient == null) continue;

            int slot = LAST_BUFFER_SLOT;
            for (; slot >= INPUT_SLOT_OFFSET; slot--) {
                ItemStack stack = remaining[slot];
                if (stack != null && stack.stackSize > 0 && GTUtility.areStacksEqual(ingredient, stack)) break;
            }
            if (slot < INPUT_SLOT_OFFSET) return null;

            ItemStack stack = remaining[slot];
            ItemStack container = GTUtility.getContainerItem(GTUtility.copy(1, stack), true);
            if (container != null && container.stackSize > 0
                && (!container.isItemStackDamageable() || container.getItemDamage() < container.getMaxDamage())) {
                containers[ingredientSlot] = container;
            }

            if (stack.stackSize == 1) {
                remaining[slot] = null;
            } else {
                if (stack == inventory[slot]) remaining[slot] = GTUtility.copy(stack);
                remaining[slot].stackSize--;
            }
            consumed = true;
        }

        if (!consumed) return null;
        for (int i = containers.length - 1; i >= 0; i--) {
            ItemStack container = containers[i];
            if (container == null) continue;
            int slot = OUTPUT_SLOT_OFFSET;
            for (; slot < RESULT_SLOT; slot++) {
                ItemStack existing = remaining[slot];
                if (!canInsert(existing, container)) continue;
                if (existing == null) {
                    remaining[slot] = GTUtility.copy(container);
                } else {
                    if (existing == inventory[slot]) remaining[slot] = GTUtility.copy(existing);
                    remaining[slot].stackSize += container.stackSize;
                }
                break;
            }
            if (slot == RESULT_SLOT) return null;
        }
        return remaining;
    }

    static boolean isItemTypeOrItsEmptyLiquidContainerInCraftingGrid(ItemStack[] inventory, ItemStack stack) {
        if (stack == null) return true;
        for (int slot = PHANTOM_SLOT_OFFSET; slot < PREVIEW_SLOT; slot++) {
            ItemStack template = inventory[slot];
            if (template != null && (GTUtility.areStacksEqual(template, stack)
                || GTUtility.areStacksEqual(GTUtility.getContainerForFilledItem(template, true), stack))) return true;
        }
        return false;
    }

    static boolean isStrayBeingEjectedInModeZero(ItemStack[] inventory, int currentSlot, int throughput) {
        return currentSlot < LAST_INPUT_SLOT && throughput < 2
            && inventory[RESULT_SLOT] == null
            && inventory[currentSlot] != null
            && !isItemTypeOrItsEmptyLiquidContainerInCraftingGrid(inventory, inventory[currentSlot]);
    }

    private static void copyGrid(ItemStack[] inventory, int offset, ItemStack[] recipe) {
        for (int slot = 0; slot < recipe.length; slot++) {
            ItemStack stack = inventory[offset + slot];
            if (stack != null) recipe[slot] = GTUtility.copy(1, stack);
        }
    }

    static ItemStack[] buildModeZeroRecipe(ItemStack[] inventory, int currentSlot, int throughput) {
        ItemStack[] recipe = new ItemStack[INPUT_SLOT_COUNT];
        if (!isStrayBeingEjectedInModeZero(inventory, currentSlot, throughput)) {
            copyGrid(inventory, PHANTOM_SLOT_OFFSET, recipe);
        }
        return recipe;
    }

    static ItemStack[] buildCircleRecipe(ItemStack[] inventory) {
        ItemStack[] recipe = new ItemStack[INPUT_SLOT_COUNT];
        copyGrid(inventory, INPUT_SLOT_OFFSET, recipe);
        return recipe;
    }

    private void setRecipePreview(ItemStack output) {
        if (!ItemStack.areItemStacksEqual(mInventory[PREVIEW_SLOT], output)) {
            updateRecipePreview(mInventory, output == null ? null : GTUtility.copy(output));
            markDirty();
        }
    }

    static void updateRecipePreview(ItemStack[] inventory, ItemStack output) {
        inventory[PREVIEW_SLOT] = output;
    }

    // regression tests
    static ArrayList<ItemStack> benchContent(ItemStack[] inventory) {
        ArrayList<ItemStack> content = new ArrayList<>();
        for (int slot = INPUT_SLOT_OFFSET; slot < RESULT_SLOT; slot++) {
            ItemStack stack = inventory[slot];
            if (stack == null) continue;
            boolean merged = false;
            for (ItemStack existing : content) {
                if (GTUtility.areStacksEqual(stack, existing)) {
                    existing.stackSize += stack.stackSize;
                    merged = true;
                    break;
                }
            }
            if (!merged) content.add(GTUtility.copy(stack));
        }
        return content;
    }

    @Override
    public boolean allowPullStack(IGregTechTileEntity base, int index, ForgeDirection side, ItemStack stack) {
        return isValidSlot(index) && index >= (mode == MODE_NORMAL ? OUTPUT_SLOT_OFFSET : RESULT_SLOT);
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity base, int index, ForgeDirection side, ItemStack stack) {
        return index >= INPUT_SLOT_OFFSET && index < (mode == MODE_NORMAL ? OUTPUT_SLOT_OFFSET : RESULT_SLOT);
    }

    @Override
    public int getCapacity() {
        return 16000;
    }

    @Override
    public String getLocalName() {
        if (!hasOwnLocalName()) return super.getLocalName();
        return StatCollector.translateToLocalFormatted(
            "gt.blockmachines.basicmachine.automation.autoworkbench.name",
            GTValues.getLocalizedLongVoltageName(mTier),
            GTValues.VN[mTier]);
    }

    @Override
    public String[] getDescription() {
        return new String[] {
            StatCollector.translateToLocal("gt.blockmachines.basicmachine.automation.autoworkbench.tooltip"),
            GTPPCore.GT_Tooltip.get() };
    }

    @Override
    public ITexture[][][] getTextureSet(ITexture[] textures) {
        ITexture[][][] textureSet = new ITexture[10][17][];
        ITexture craftingOverlay = TextureFactory.of(TexturesGtBlock.Casing_Adv_Workbench_Crafting_Overlay);
        ITexture pipeOverlay = TextureFactory.of(BlockIcons.OVERLAY_PIPE);
        for (int color = 0; color < 17; color++) {
            ITexture casing = Textures.BlockIcons.MACHINE_CASINGS[mTier][color];
            ITexture[] crafting = { casing, craftingOverlay };
            ITexture[] back = { casing, pipeOverlay };
            ITexture[] bottom = { casing };
            textureSet[0][color] = crafting;
            textureSet[1][color] = back;
            textureSet[2][color] = bottom;
            textureSet[3][color] = crafting;
            textureSet[4][color] = crafting;
            for (int side = 0; side < 5; side++) {
                textureSet[side + 5][color] = textureSet[side][color];
            }
        }
        return textureSet;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstone) {
        int textureIndex = side == facing ? 0 : side.getOpposite() == facing ? 1 : 4;
        return mTextures[textureIndex][colorIndex + 1];
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager syncManager, UISettings uiSettings) {
        return new MTEElectricAutoWorkbenchGui(this).buildUI(data, syncManager, uiSettings);
    }

    @Override
    public boolean isItemValidForPhantomSlot(int index, ItemStack itemStack) {
        return isPhantomSlot(index);
    }

    @Override
    public int getSlotLimit(int slot) {
        return isPhantomSlot(slot) ? 1 : super.getSlotLimit(slot);
    }

    private boolean isPhantomSlot(int index) {
        return PHANTOM_SLOT_OFFSET <= index && index < PHANTOM_SLOT_OFFSET + PHANTOM_SLOT_COUNT;
    }
}
