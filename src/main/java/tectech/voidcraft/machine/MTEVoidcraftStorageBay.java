package tectech.voidcraft.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static net.minecraft.util.EnumChatFormatting.RESET;
import static net.minecraft.util.EnumChatFormatting.YELLOW;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.FluidEjectionHelper;
import gregtech.api.util.GTUtility;
import gregtech.api.util.ItemEjectionHelper;
import gregtech.api.util.MultiblockTooltipBuilder;
import tectech.thing.casing.TTCasingsContainer;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.voidcraft.uss.MTEUnstableSolarSystem;
import tectech.voidcraft.uss.USSShipCargo;
import tectech.voidcraft.uss.USSYieldBuffer;
import tectech.voidcraft.uss.VoidcraftCargoPool;
import tectech.voidcraft.uss.VoidcraftFluidPool;

/**
 * {@link MTEVoidcraftStorageBay} is a Voidcraft Storage Bay for the shared item and fluid pools.
 *
 * <p>
 * The multiblock has dimensions 5 by 5 by 3. The shared {@link VoidcraftCargoPool} has 16 slots. Mining ship cargo is
 * delivered into the pool, and items are pulled out of the pool by players.
 *
 * <p>
 * The bay is a buffer. Energy input, maintenance, and recipes are absent.
 * <ul>
 * <li>Input bus contents are merged into the pool, with the remainder left in the bus.</li>
 * <li>The pool is pumped into output buses as space is available. Void protection is on, so leftovers are left in the
 * pool.</li>
 * <li>Ship cargo is delivered through output buses first. An ME output bus is the bulk sink, with a cache that is
 * flushed to the ME network.</li>
 * <li>Fluid cargo is delivered by Starlifter missions into a parallel {@link VoidcraftFluidPool}. Output hatches are
 * used to pump the fluid out. An ME output hatch is the bulk sink. The ME-first, pool-fallback, and no-silent-void
 * contract is shared with the item path.</li>
 * <li>Both pump directions are active every machine tick while the structure is valid.</li>
 * </ul>
 *
 * <p>
 * BA0 meta 10 is used for back planes, and BA0 meta 11 is used for the front face ring. Buses are around the front
 * face. The silhouette matches the Voidcraft Assembler.
 *
 * <p>
 * The pools persist in NBT across chunk reloads and belong to the bay rather than the USS.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidcraftStorageBay extends TTMultiblockBase implements ISurvivalConstructable {

    private static final Logger LOGGER = LogManager.getLogger("Voidcraft Storage Bay");

    private static final String STRUCTURE_PIECE_MAIN = "main";

    /**
     * The structure has dimensions 5 by 5 by 3. The controller is at the front center at x=2, y=2, z=0. Bus slots C
     * ring the front face. A is BA0 casing meta 10 for the two back planes, and B is BA0 casing meta 11 for the front
     * ring.
     */
    private static final IStructureDefinition<MTEVoidcraftStorageBay> STRUCTURE_DEFINITION = IStructureDefinition
        .<MTEVoidcraftStorageBay>builder()
        .addShape(
            STRUCTURE_PIECE_MAIN,
            transpose(
                new String[][] { { "CCCCC", "AAAAA", "AAAAA" }, { "CBBBC", "AAAAA", "AAAAA" },
                    { "CB~BC", "AAAAA", "AAAAA" }, { "CBBBC", "AAAAA", "AAAAA" }, { "CCCCC", "AAAAA", "AAAAA" } }))
        .addElement('A', ofBlock(TTCasingsContainer.sBlockCasingsBA0, 10))
        .addElement('B', ofBlock(TTCasingsContainer.sBlockCasingsBA0, 11))
        .addElement(
            'C',
            buildHatchAdder(MTEVoidcraftStorageBay.class)
                // Input and output buses are the item path, including ME item buses. Output hatches are the fluid path,
                // and Stellar Plasma from the pool is accepted by these hatches.
                .atLeast(InputBus, OutputBus, OutputHatch)
                .casingIndex(Casings.HighPowerCasing.getTextureId())
                .hint(1)
                .buildAndChain(Casings.HighPowerCasing.asElement()))
        .build();

    /** The bay depth is the back plate distance from the docked Eye of Harmony face. See {@link VoidcraftModules}. */
    public static final int DEPTH = 3;

    /** The docking refresh interval in ticks. */
    private static final long DOCK_INTERVAL = 20;

    /**
     * The docked Eye of Harmony, or null when the bay is not docked. The host is re-resolved every
     * {@link #DOCK_INTERVAL}.
     */
    private MTEUnstableSolarSystem host;

    /** The shared cargo pool with 16 slots. */
    private @Nullable VoidcraftCargoPool pool = new VoidcraftCargoPool();

    /** The shared fluid pool for Starlifter produced star fluids. */
    private @Nullable VoidcraftFluidPool fluidPool = new VoidcraftFluidPool();

    public MTEVoidcraftStorageBay(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEVoidcraftStorageBay(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidcraftStorageBay(mName);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 2, 2, 0, errors)) {
            return;
        }
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public CheckRecipeResult checkProcessing_EM() {
        // The buffer logic is in onPostTick rather than a recipe machine.
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (!aBaseMetaTileEntity.isServerSide()) return;
        if (aTick % DOCK_INTERVAL == 0) {
            redock();
        }
        if (!mMachine) return;
        if (pool == null) {
            pool = new VoidcraftCargoPool();
        }

        // 1) Input bus contents are merged into the pool. The remainder is left in the bus.
        for (MTEHatchInputBus inputBus : mInputBusses) {
            IGregTechTileEntity busBase = inputBus.getBaseMetaTileEntity();
            if (busBase == null) continue;
            for (int i = 0; i < busBase.getSizeInventory(); i++) {
                ItemStack inSlot = busBase.getStackInSlot(i);
                if (inSlot == null) continue;
                ItemStack toInsert = inSlot.copy();
                int inserted = pool.insert(toInsert);
                if (inserted > 0) {
                    ItemStack deplete = inSlot.copy();
                    deplete.stackSize = inserted;
                    depleteInput(deplete);
                }
            }
        }

        // 2) The pool is pumped into output buses as space is available. Void protection is on. A full ME cache has
        // limited capacity. Items that are not accepted are left in the pool slot.
        boolean poolHasContent = false;
        for (int slot = 0; slot < VoidcraftCargoPool.SLOTS; slot++) {
            if (pool.get(slot) != null) {
                poolHasContent = true;
                break;
            }
        }
        if (poolHasContent) {
            ItemEjectionHelper helper = new ItemEjectionHelper(getOutputBusses(), true);
            for (int slot = 0; slot < VoidcraftCargoPool.SLOTS; slot++) {
                ItemStack inPool = pool.get(slot);
                if (inPool == null) continue;
                ItemStack toEject = inPool.copy();
                int accepted = helper.ejectStack(toEject); // the accepted amount is removed, and the remainder is left
                                                           // in toEject
                if (accepted > 0) {
                    pool.remove(slot, accepted);
                }
            }
            helper.commit();
        }

        // 3) The fluid pool is pumped into output hatches with the same void protection contract. The accepted mB is
        // removed, and the remainder is left in the pool slot. ME output hatches are the bulk sink.
        if (!fluidPool.isEmpty()) {
            FluidEjectionHelper helper = new FluidEjectionHelper(getOutputHatches(), true);
            for (int slot = 0; slot < VoidcraftFluidPool.SLOTS; slot++) {
                String materialName = fluidPool.getMaterial(slot);
                if (materialName == null) continue;
                FluidStack toEject = resolveFluid(materialName, fluidPool.getAmount(slot));
                if (toEject == null || toEject.amount <= 0) continue;
                long accepted = helper.ejectStack(toEject); // the accepted mB is removed, and the remainder is left in
                                                            // toEject
                if (accepted > 0) {
                    fluidPool.remove(slot, accepted);
                }
            }
            helper.commit();
        }
    }

    /**
     * Abstract cargo is delivered when a USS mining leg is complete.
     *
     * <p>
     * <strong>This is the delivery boundary</strong>. Cargo is received as abstract {@code {id, Damage, amount}}
     * entries and is converted to 64-chunked item stacks here. Delivery order:
     * <ol>
     * <li><strong>Output buses first</strong>, with GT ejection and void protection on. Items that are not accepted by
     * buses are not lost. An ME output bus is the bulk sink. The bus has a cache for any number of items and a flush to
     * the ME network on a regular interval. Regular output buses are limited by slot capacity.</li>
     * <li><strong>The 16-slot pool</strong> is used for items that are not accepted by buses. The items are buffered
     * for a later pump-out.</li>
     * <li><strong>Item entities at the bay</strong> are the last resort. Silent loss is not allowed.</li>
     * </ol>
     *
     * @param items the abstract cargo entry list in {@code USSShipCargo.TAG_ITEMS} format
     * @return true when everything was accepted, or false when some items were dropped at the bay
     */
    public boolean deliver(net.minecraft.nbt.NBTTagList items) {
        if (pool == null) {
            pool = new VoidcraftCargoPool();
        }
        List<ItemStack> stacks = USSShipCargo.toStacks(items);
        boolean allFitted = true;
        List<ItemStack> overflow = new java.util.ArrayList<>();
        // 1) Output buses are attempted first. An ME bus is the bulk sink, and a regular bus is limited by slot
        // capacity.
        // Void protection is on. The accepted count is returned, and the remainder is left in the stack.
        if (!stacks.isEmpty()) {
            ItemEjectionHelper helper = new ItemEjectionHelper(getOutputBusses(), true);
            for (ItemStack stack : stacks) {
                helper.ejectStack(stack);
            }
            helper.commit();
        }
        // 2) Items that are not accepted by buses are placed into the pool.
        for (ItemStack stack : stacks) {
            if (stack.stackSize <= 0) {
                continue;
            }
            pool.insert(stack);
            // The insert method subtracts the accepted amount. A remainder is pool overflow.
            if (stack.stackSize > 0) {
                allFitted = false;
                overflow.add(stack);
            }
        }
        // 3) Last resort: item entities are dropped at the bay. Silent loss is not allowed.
        if (!overflow.isEmpty()) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            if (base != null) {
                GTUtility.dropItemsOrClusters(
                    base.getWorld(),
                    base.getXCoord() + 0.5f,
                    base.getYCoord() + 0.5f,
                    base.getZCoord() + 0.5f,
                    overflow);
            }
        }
        return allFitted;
    }

    /**
     * Abstract fluid cargo is delivered when a Starlifter completes a mining leg.
     *
     * <p>
     * <strong>This is the fluid delivery boundary</strong>. Cargo is received as abstract {@code {material, mB}}
     * entries and is resolved to Forge fluids exactly once here. The pool is abstract. The delivery order matches
     * {@link #deliver}:
     * <ol>
     * <li><strong>Output hatches first</strong>, with an ME output hatch as the bulk sink and void protection on.</li>
     * <li><strong>The fluid pool</strong> is used for fluid that is not accepted by hatches. The fluid is buffered
     * until the pump-out has room.</li>
     * <li>Overflow is logged loudly because a fluid cannot be dropped as an entity. The pool requires a full 160k L
     * capacity before overflow.</li>
     * </ol>
     */
    /**
     * Returns the Forge fluid for a pool key. A GT material name is resolved directly, and a molten key is resolved to
     * the material molten form. An unknown material or a missing molten form gives null, and the pool entry is then
     * unresolved.
     *
     * @param key    the pool key, either a GT material name or a molten prefixed name
     * @param amount the offered mB, which is clamped to an int for one hatch transaction
     * @return the resolved Forge fluid, or null when the key cannot be resolved
     */
    public static FluidStack resolveFluid(String key, long amount) {
        if (key == null || key.isEmpty() || amount <= 0L) {
            return null;
        }
        final boolean molten = key.startsWith(USSYieldBuffer.MOLTEN_PREFIX);
        final Materials material = Materials.get(molten ? key.substring(USSYieldBuffer.MOLTEN_PREFIX.length()) : key);
        if (material == null || material == Materials._NULL) {
            return null;
        }
        final int mb = (int) Math.min(Integer.MAX_VALUE, amount);
        final FluidStack fluid = molten ? material.getMolten(mb) : material.getFluid(mb);
        return fluid == null || fluid.amount <= 0 ? null : fluid;
    }

    /**
     * Fluid is taken up to the bay capacity. Output hatches are used first. An ME output hatch is the bulk sink, and
     * then the fluid pool is used. Whatever is not accepted is kept by the caller, so the fluid is not voided.
     *
     * @param key    a pool key, see {@link #resolveFluid}
     * @param amount the offered mB
     * @return the accepted mB, or 0 when the fluid cannot be formed
     */
    public long acceptFluid(String key, long amount) {
        if (!mMachine) {
            return 0L;
        }
        if (fluidPool == null) {
            fluidPool = new VoidcraftFluidPool();
        }
        final FluidStack fluid = resolveFluid(key, amount);
        if (fluid == null) {
            return 0L;
        }
        final long offered = fluid.amount;
        final FluidEjectionHelper helper = new FluidEjectionHelper(getOutputHatches(), true);
        helper.ejectStack(fluid);
        helper.commit();
        final long toHatches = offered - fluid.amount;
        return toHatches + fluidPool.insert(key, offered - toHatches);
    }

    public boolean deliverFluids(NBTTagList entries) {
        if (fluidPool == null) {
            fluidPool = new VoidcraftFluidPool();
        }
        boolean allFitted = true;

        // The cargo arrives as ABSTRACT {material, mB} entries. The fluid identity is the material NAME, which is
        // stable and save-safe. A Forge Fluid is materialized only for the hatch transaction.
        for (int i = 0; i < entries.tagCount(); i++) {
            NBTTagCompound entry = entries.getCompoundTagAt(i);
            if (entry == null) {
                continue;
            }
            String materialName = entry.getString(USSShipCargo.FLUID_ENTRY_MATERIAL);
            long amount = Math.max(0L, entry.getLong(USSShipCargo.FLUID_ENTRY_AMOUNT));
            Materials material = materialName.isEmpty() ? null : Materials.get(materialName);
            if (material == null || material == Materials._NULL) {
                continue; // the unknown material entry is left in the cargo NBT and is not placed in the pool
            }
            FluidStack fluid = material.getFluid(amount);
            if (fluid == null || fluid.amount <= 0) {
                continue; // the fluid form is absent for the material, and the entry is left in the cargo NBT rather
                          // than the pool
            }

            // 1) Output hatches are attempted first. An ME output hatch is the bulk sink. Void protection is on.
            // The accepted mB is returned, and the remainder is left in the stack.
            FluidEjectionHelper helper = new FluidEjectionHelper(getOutputHatches(), true);
            helper.ejectStack(fluid);
            helper.commit();

            // 2) Fluid that is not accepted by hatches is placed into the abstract fluid pool by material name.
            long remaining = fluid.amount;
            if (remaining > 0) {
                long accepted = fluidPool.insert(materialName, remaining);
                if (remaining - accepted > 0) {
                    allFitted = false;
                    try {
                        LOGGER.warn(
                            "[Voidcraft] Storage bay fluid pool overflow: {} mB of {} lost — the pool was full",
                            remaining - accepted,
                            materialName);
                    } catch (Throwable ignored) {}
                }
            }
        }
        return allFitted;
    }

    /**
     * The docked host is looked up again and registered when the bay is formed with the back plate on a free face and
     * centered on the face window. Gateway deliveries are directed here for the same structure.
     */
    private void redock() {
        host = mMachine ? VoidcraftModules.findHost(getBaseMetaTileEntity(), getExtendedFacing(), 0, DEPTH) : null;
        if (host != null) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            host.registerBay(base.getXCoord(), base.getYCoord(), base.getZCoord());
        }
    }

    /** Returns the docked Eye of Harmony, or null when the bay is not docked. */
    public MTEUnstableSolarSystem getHost() {
        return host;
    }

    @Override
    public void getInfoData(List<IChatComponent> str) {
        super.getInfoData(str);
        str.add(
            new ChatComponentTranslation(
                host != null ? "tt.voidcraft.module.infodata.docked" : "tt.voidcraft.module.infodata.undocked"));
        str.add(new ChatComponentTranslation("tt.voidcraft.bay.infodata.header"));
        int used = pool == null ? 0 : pool.size();
        str.add(
            new ChatComponentTranslation(
                "tt.voidcraft.bay.infodata.slots",
                "" + YELLOW + used + RESET,
                "" + VoidcraftCargoPool.SLOTS));
        if (pool != null) {
            for (int slot = 0; slot < VoidcraftCargoPool.SLOTS; slot++) {
                ItemStack stack = pool.get(slot);
                if (stack == null) continue;
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft.bay.infodata.item",
                        "" + stack.stackSize,
                        stack.getDisplayName()));
            }
        }
        // The fluid pool is for Starlifter Stellar Plasma.
        if (fluidPool != null && !fluidPool.isEmpty()) {
            str.add(new ChatComponentTranslation("tt.voidcraft.bay.infodata.fluids.header"));
            for (int slot = 0; slot < VoidcraftFluidPool.SLOTS; slot++) {
                String materialName = fluidPool.getMaterial(slot);
                if (materialName == null) continue;
                FluidStack fluid = resolveFluid(materialName, fluidPool.getAmount(slot));
                String displayName = fluid == null ? materialName : fluid.getLocalizedName();
                str.add(
                    new ChatComponentTranslation(
                        "tt.voidcraft.bay.infodata.fluid",
                        "" + fluidPool.getAmount(slot),
                        displayName + " mB"));
            }
        }
    }

    // region NBT persistence

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        NBTTagCompound poolTag = new NBTTagCompound();
        if (pool != null) {
            pool.writeToNBT(poolTag);
        }
        aNBT.setTag("vc_cargo_pool", poolTag);
        NBTTagCompound fluidPoolTag = new NBTTagCompound();
        if (fluidPool != null) {
            fluidPool.writeToNBT(fluidPoolTag);
        }
        aNBT.setTag("vc_fluid_pool", fluidPoolTag);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        NBTTagCompound poolTag = aNBT.getCompoundTag("vc_cargo_pool");
        pool = VoidcraftCargoPool.readFromNBT(poolTag);
        NBTTagCompound fluidPoolTag = aNBT.getCompoundTag("vc_fluid_pool");
        fluidPool = VoidcraftFluidPool.readFromNBT(fluidPoolTag);
    }

    // endregion

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(translateToLocal("gt.mbtt.machine_type.storage"))
            .addMarkdown(new ResourceLocation("gregtech", "voidcraft-storage-bay"))
            .addSupportAny()
            .beginStructureBlock(5, 5, 3, false)
            .addController(translateToLocal("tt.keyword.Structure.FrontCenter3rd"))
            .addCasing("36", new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 10).getDisplayName(), false)
            .addCasing("9", new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 11).getDisplayName(), false)
            .addInputBus("1+", translateToLocal("tt.keyword.Structure.AnyHighPowerCasing"), 1)
            .addOutputBus("1+", translateToLocal("tt.keyword.Structure.AnyHighPowerCasing"), 1)
            .addStructureInfo(translateToLocal("tt.voidcraft.module.dock_hint"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 2, 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) {
            return -1;
        }
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 2, 2, 0, elementBudget, source, actor, false, true);
    }

    @Override
    public IStructureDefinition<MTEVoidcraftStorageBay> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        // The maintenance damage and repair system is not applicable because energy input is absent. Service through a
        // maintenance hatch is not supported. Existing issues are auto-fixed on load.
        return false;
    }

    @Override
    public boolean isSafeVoidButtonEnabled() {
        return false;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return false;
    }
}
