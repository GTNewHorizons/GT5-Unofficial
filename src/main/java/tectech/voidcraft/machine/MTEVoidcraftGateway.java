package tectech.voidcraft.machine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchOutputBus;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gtPlusPlus.core.util.minecraft.ItemUtils;
import tectech.thing.casing.TTCasingsContainer;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.voidcraft.VoidcraftLog;
import tectech.voidcraft.item.ItemVoidbaseBlueprint;
import tectech.voidcraft.item.ItemVoidcraft;
import tectech.voidcraft.loader.VoidcraftLoader;
import tectech.voidcraft.render.GatewayPortals;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftCoverComponent;
import tectech.voidcraft.ship.VoidcraftEngineType;
import tectech.voidcraft.ship.VoidcraftFuel;
import tectech.voidcraft.ship.VoidcraftNbt;
import tectech.voidcraft.uss.CargoHold;
import tectech.voidcraft.uss.MTEUnstableSolarSystem;
import tectech.voidcraft.uss.USSBaseAnchor;
import tectech.voidcraft.uss.USSCommand;
import tectech.voidcraft.uss.USSItemCargo;
import tectech.voidcraft.uss.USSNode;
import tectech.voidcraft.uss.USSProgram;
import tectech.voidcraft.uss.USSProgramDefaults;
import tectech.voidcraft.uss.VoidcraftActiveShip;

/**
 * Dimensional Gateway: the module that sends Voidcraft into the Unstable Solar System and receives them back.
 *
 * <p>
 * A module docks on one of the Eye of Harmony's five free faces (see {@link VoidcraftModules}): its back plate against
 * the face, centered on the face's window. The Gateway comes in three sizes ({@link GatewayLayout}): its outer face is
 * a frame around a 1x1, 3x3 or 5x5 opening, which caps the cross-section of the ships that fit through; a ship with
 * room to spare enters and leaves the system faster. The opening shows a window into the system (rendered by
 * {@code RenderGatewayPortal}).
 *
 * <p>
 * The INPUT side is the ship source: feed a digitized {@link ItemVoidcraft} through the input buses and — when the
 * gateway is docked on a running system and a Storage Bay is docked on the same structure — the gateway launches it.
 * Everything else on the input side loads into the ship's cargo hold, and the input hatches pay the launch fuel. A
 * ship that finishes inside its time limit is re-emitted into the OUTPUT bus; one that runs out of integrity is lost
 * with its cargo. A Voidbase blueprint in the blueprint slot (right-click with it) turns launches into construction
 * missions; the blueprint is kept.
 */
@IMetaTileEntity.SkipGenerateDescription
public class MTEVoidcraftGateway extends TTMultiblockBase implements ISurvivalConstructable {

    /** How often (ticks) the gateway re-resolves the Eye of Harmony it is docked on. */
    private static final long DOCK_INTERVAL = 20;

    private static final IStructureDefinition<MTEVoidcraftGateway> STRUCTURE_DEFINITION = defineStructure();

    private static IStructureDefinition<MTEVoidcraftGateway> defineStructure() {
        StructureDefinition.Builder<MTEVoidcraftGateway> builder = StructureDefinition.builder();
        for (int tier = 1; tier <= GatewayLayout.TIERS; tier++) {
            builder.addShape(GatewayLayout.piece(tier), GatewayLayout.shape(tier));
        }
        return builder.addElement(GatewayLayout.FRAME, ofBlock(TTCasingsContainer.sBlockCasingsBA0, 11))
            .addElement(GatewayLayout.BACK, ofBlock(TTCasingsContainer.sBlockCasingsBA0, 10))
            .addElement(GatewayLayout.OPEN, isAir())
            .addElement(
                GatewayLayout.WALL,
                buildHatchAdder(MTEVoidcraftGateway.class)
                    // InputBus: the ship and cargo source; InputHatch: the launch fuel; OutputBus: the return path
                    // for the surviving ship. Wall cells without a hatch are High Power Casing.
                    .atLeast(InputBus, InputHatch, OutputBus)
                    .casingIndex(Casings.HighPowerCasing.getTextureId())
                    .hint(1)
                    .buildAndChain(Casings.HighPowerCasing.asElement()))
            .build();
    }

    /** Rate-limits launch-failure chat (ticks). */
    private long lastErrorTick = -1000;

    /** The formed size tier (1..3; 0 = not formed). Synced to the client (the portal's size). */
    private int gatewayTier;

    /** The Eye of Harmony this gateway is docked on (null = not docked); re-resolved every {@link #DOCK_INTERVAL}. */
    private MTEUnstableSolarSystem host;

    /**
     * The Voidbase blueprint in the blueprint slot (a single {@code ItemVoidbaseBlueprint} stack — REUSABLE: it
     * stays here between launches; each Constructor launch copies its data into the ship payload). Server-only:
     * the gateway has no GUI and renders nothing of its own, so no client sync.
     */
    private ItemStack blueprint;

    /**
     * Plain log4j logger at INFO (NOT {@code GTLog.conditionalLogger}, which forces Level.OFF) — gateway lifecycle
     * and scan diagnostics must actually reach the game log.
     */
    private static final Logger LOGGER = LogManager.getLogger("Voidcraft Gateway");

    public MTEVoidcraftGateway(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public MTEVoidcraftGateway(String aName) {
        super(aName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTEVoidcraftGateway(mName);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        gatewayTier = 0;
        // The largest complete size wins; a failed larger attempt leaves no hatches behind for the smaller one.
        for (int tier = GatewayLayout.TIERS; tier >= 1; tier--) {
            List<StructureError> tierErrors = new ArrayList<>();
            if (checkPiece(
                GatewayLayout.piece(tier),
                GatewayLayout.controllerColumn(tier),
                GatewayLayout.controllerRow(tier),
                0,
                tierErrors)) {
                gatewayTier = tier;
                break;
            }
            mInputBusses.clear();
            mInputHatches.clear();
            mOutputBusses.clear();
            if (tier == 1) {
                errors.addAll(tierErrors);
            }
        }
        if (gatewayTier == 0) {
            return;
        }
        // The input bus is the ship source (and the Constructor parts path); the output bus is the return path
        // (surviving ships + unused Constructor parts) — both are required.
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
    }

    @Override
    public CheckRecipeResult checkProcessing_EM() {
        // Not a recipe machine — the launch logic runs in onPostTick.
        return CheckRecipeResultRegistry.NO_RECIPE;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        // Insert a Voidbase blueprint into the empty blueprint slot, or take it back with an empty hand. The item is
        // consumed from the hand on insertion and remains in the slot for the next launch. Ships are not inserted by
        // hand — the gateway consumes them from its input buses.
        if (aBaseMetaTileEntity.isServerSide()) {
            if (blueprint != null && aPlayer.getHeldItem() == null) {
                ItemStack retrieved = blueprint;
                blueprint = null;
                aPlayer.setCurrentItemOrArmor(0, retrieved);
                markDirty();
                return true;
            }
            if (blueprint == null) {
                ItemStack heldItem = aPlayer.getHeldItem();
                if (heldItem != null && heldItem.getItem() == ItemVoidbaseBlueprint.INSTANCE
                    && !ItemVoidbaseBlueprint.isEmptyBlueprint(heldItem)) {
                    blueprint = heldItem.copy();
                    blueprint.stackSize = 1;
                    aPlayer.setCurrentItemOrArmor(0, ItemUtils.depleteStack(heldItem, 1));
                    markDirty();
                    return true;
                }
            }
        }
        return super.onRightclick(aBaseMetaTileEntity, aPlayer);
    }

    /** Persist the blueprint slot (ships live in the input buses, nothing of the machine's own to save). */
    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        if (blueprint != null) {
            NBTTagCompound stackTag = new NBTTagCompound();
            blueprint.writeToNBT(stackTag);
            aNBT.setTag("vc_blueprint", stackTag);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        blueprint = null;
        if (aNBT.hasKey("vc_blueprint")) {
            ItemStack stack = ItemStack.loadItemStackFromNBT(aNBT.getCompoundTag("vc_blueprint"));
            if (stack != null && stack.getItem() == ItemVoidbaseBlueprint.INSTANCE
                && !ItemVoidbaseBlueprint.isEmptyBlueprint(stack)) {
                blueprint = stack;
            }
        }
    }

    @Override
    public void onBlockDestroyed() {
        dropBlueprint();
        super.onBlockDestroyed();
    }

    /** Drop the reusable blueprint with the gateway instead of leaving it inside the removed machine. */
    private void dropBlueprint() {
        if (blueprint == null) {
            return;
        }
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base == null ? null : base.getWorld();
        if (world != null && !world.isRemote) {
            GTUtility.dropItemsOrClusters(
                world,
                base.getXCoord() + 0.5f,
                base.getYCoord() + 0.5f,
                base.getZCoord() + 0.5f,
                java.util.Collections.singletonList(blueprint));
        }
        blueprint = null;
        markDirty();
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        if (!aBaseMetaTileEntity.isServerSide()) {
            // The window into the system: the client renders the opening of a formed gateway.
            if (gatewayTier > 0) {
                GatewayPortals.publish(this, aBaseMetaTileEntity, gatewayTier);
            }
            return;
        }
        cleanupLegacyDockAnchor();
        migrateLegacyShipSlot();
        if (aTick % DOCK_INTERVAL == 0) {
            redock();
        }
        if (!mMachine) {
            return;
        }

        attemptLaunch(aTick);
    }

    /** The synced byte: the formed size tier (0 when not formed) — the client draws the opening from it. */
    @Override
    public byte getUpdateData() {
        return (byte) (mMachine ? gatewayTier : 0);
    }

    @Override
    public void onValueUpdate(byte value) {
        gatewayTier = Math.max(0, Math.min(GatewayLayout.TIERS, value));
    }

    /**
     * Re-resolve the Eye of Harmony behind the gateway (a formed gateway with its back plate on a free face, centered
     * on the face's window) and register with it — the system renders its gateways and launches ships from them.
     */
    private void redock() {
        host = mMachine && gatewayTier > 0 ? VoidcraftModules.findHost(
            getBaseMetaTileEntity(),
            getExtendedFacing(),
            GatewayLayout.openingAbove(gatewayTier),
            GatewayLayout.depth(gatewayTier)) : null;
        if (host != null) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            host.registerGateway(base.getXCoord(), base.getYCoord(), base.getZCoord());
        }
    }

    /** @return the formed size tier (1..3), 0 when not formed */
    public int getGatewayTier() {
        return gatewayTier;
    }

    // region launch

    /**
     * Try to launch a ship from the input side (input hatch slot 0 + input buses). The ship item is consumed
     * from the input ONLY when the launch succeeds — a rejected launch leaves the ship in the input (and the
     * error is reported, rate-limited, to nearby players).
     *
     * <p>
     * Launch fuel (validated + drained against the INPUT HATCHES only, same tick as the successful launch): a
     * ship with a fuel-burning engine needs its fuel tank FULL (the blueprint's Fuel Storage capacity, mB of the
     * engine's fluid) and every reactor cover its per-reactor launch fuel (Deuterium / Semi-Stable Antimatter,
     * scaled by the reactor count per type). A shortfall rejects the launch — ship and fuel stay in place.
     */
    private void attemptLaunch(long aTick) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base == null ? null : base.getWorld();
        if (world == null) {
            return;
        }
        ItemStack ship = findShipInput();
        if (ship == null) {
            return; // idle — no ship on the input side
        }

        // The ship payload is the item's tag compound (the vc_* keys sit at its top level — see
        // ItemVoidcraft.getBlueprint). The full ItemStack NBT nests it one level deeper under the vanilla
        // "tag" key, so writeToNBT must NOT be used here. It is COPIED before the mission is loaded: the
        // launch mutates the payload (the cargo hold, the Constructor's blueprint data + flag), and the input
        // item is consumed by full-NBT equality against the bus's stack — a mutated payload would never match.
        NBTTagCompound shipTag = ship.getTagCompound();
        if (shipTag == null) {
            reportError(aTick, "invalid_ship");
            return;
        }
        NBTTagCompound payload = (NBTTagCompound) shipTag.copy();
        if (VoidcraftNbt.read(payload) == null) {
            reportError(aTick, "invalid_ship");
            return;
        }
        int cx = base.getXCoord();
        int cy = base.getYCoord();
        int cz = base.getZCoord();

        // The targets come from the dock: the Eye of Harmony behind the gateway, and a Storage Bay docked on the
        // same structure.
        MTEUnstableSolarSystem targetUSS = host != null && isLive(host) ? host : null;
        if (targetUSS == null) {
            reportError(aTick, "not_docked");
            return;
        }
        if (!targetUSS.canAcceptLaunch()) {
            reportError(aTick, "no_uss");
            return;
        }
        MTEVoidcraftStorageBay targetBay = targetUSS.firstDockedBay();
        if (targetBay == null) {
            reportError(aTick, "no_bay");
            return;
        }

        // The opening caps the ship's cross-section; a ship with room to spare transits faster.
        VoidcraftBlueprint sized = VoidcraftNbt.read(payload);
        if (!GatewayLayout.fits(gatewayTier, sized.width, sized.height)) {
            reportError(aTick, "too_large", new ChatComponentText("(" + sized.width + "x" + sized.height + ")"));
            return;
        }
        int transitBoost = GatewayLayout.transitBoost(gatewayTier, sized.width, sized.height);

        // The launch fuel (validated + drained against the INPUT HATCHES only — the ship's fuel tank is filled
        // at launch, the reactor fees are paid at launch): the ship's fuel-burning engine needs its tank FULL
        // (the blueprint's Fuel Storage capacity), and every reactor cover needs its per-reactor launch fuel.
        // A shortfall rejects the launch (the ship AND the fuel stay in place).
        VoidcraftBlueprint launchBlueprint = VoidcraftNbt.read(payload);
        if (!preflightLaunchFuel(aTick, launchBlueprint, payload)) {
            return;
        }

        // The ship's cargo: everything on the input side (the input-hatch slot 0 + every input-bus slot) but the
        // ship item itself loads into the ship's cargo hold — no validity checks (it is up to the user to load
        // what the mission needs, for whatever role the ship is), clamped by the ship's cargo space (a full hold
        // simply stops accepting). The hold enters the USS as part of the ship payload. The input stacks are only
        // PLANNED here — they leave the input after the launch succeeds, so a rejected launch loses nothing.
        List<CargoPull> cargoPulls = loadCargoFromInput(payload);

        // A Voidbase blueprint in the blueprint slot turns the launch into a construction mission: the ship
        // leaves loaded with a DATA COPY of the blueprint (the item stays in the slot — reusable). The parts it
        // builds with are its cargo — the CONSTRUCT leg credits the site part by part, drawing from the hold (the
        // first Constructor creates the construction site, the rest fill it). Without a blueprint the launch is a
        // plain mission.
        payload.removeTag(VoidcraftNbt.TAG_BUILD_MISSION);
        payload.removeTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT);
        if (VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_CONSTRUCTION) > 0L && prepareVoidbaseMission(payload)) {
            payload.setBoolean(VoidcraftNbt.TAG_BUILD_MISSION, true);
        }

        int[] bayPos = new int[] { targetBay.getBaseMetaTileEntity()
            .getXCoord(),
            targetBay.getBaseMetaTileEntity()
                .getYCoord(),
            targetBay.getBaseMetaTileEntity()
                .getZCoord() };

        if (targetUSS.launchShip(payload, new int[] { cx, cy, cz }, bayPos, transitBoost)) {
            // The launch is in flight — consume the ship from the input side. The pull matches on item +
            // payload NBT (the consumed ship IS the found ship, even when several ships wait on the input),
            // and the find + pull run in the same tick, so the found stack cannot vanish in between.
            if (!pullShipInput(ship)) {
                try {
                    LOGGER.warn("[Voidcraft] gateway launched a ship but could not consume its item from the input");
                } catch (Throwable ignored) {}
            }
            // The cargo loaded into the hold leaves the input side now that the ship is in flight.
            for (CargoPull pull : cargoPulls) {
                pull.base.decrStackSize(pull.slot, pull.count);
            }
            // The validated launch fuel leaves the input hatches in the same tick (the tank + the reactor fees).
            pullLaunchFuel(launchBlueprint, payload);
        } else {
            reportError(aTick, "uss_busy");
        }
    }

    /**
     * The launch fuel preflight (input hatches only): the ship's fuel-burning engine needs its tank FULL
     * (capacity = the blueprint's Fuel Storage stat) and every reactor cover needs its per-reactor launch fuel
     * (scaled by the reactor count, per type).
     *
     * @return false (error reported, rate-limited) when an input hatch cannot cover a requirement.
     */
    private boolean preflightLaunchFuel(long aTick, VoidcraftBlueprint blueprint, NBTTagCompound payload) {
        long tankCapacity = Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_FUEL));
        Fluid tankFluid = VoidcraftFuel
            .engineFuel(VoidcraftEngineType.byId(VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE)));
        Map<Fluid, Long> requiredFluids = new HashMap<>();
        if (tankFluid != null && tankCapacity > 0L) {
            requiredFluids.put(tankFluid, tankCapacity);
        }
        if (blueprint != null) {
            for (Map.Entry<VoidcraftCoverComponent, Long> fee : blueprint.reactorLaunchFuel()
                .entrySet()) {
                Fluid feeFluid = VoidcraftFuel.reactorLaunchFluid(fee.getKey());
                long required = Math.max(0L, fee.getValue());
                if (feeFluid == null) {
                    reportError(aTick, "reactor_fuel_short", null);
                    return false;
                }
                if (required > 0L) {
                    requiredFluids.merge(feeFluid, required, Long::sum);
                }
            }
        }
        // Combine requirements before checking so a shared fluid is not counted twice.
        for (Map.Entry<Fluid, Long> requirement : requiredFluids.entrySet()) {
            Fluid fluid = requirement.getKey();
            if (countFluidInput(fluid) < requirement.getValue()) {
                String key = fluid == tankFluid ? "fuel_short" : "reactor_fuel_short";
                reportError(aTick, key, new ChatComponentTranslation(fluid.getUnlocalizedName()));
                return false;
            }
        }
        return true;
    }

    /**
     * Drain the validated launch fuel from the input hatches (same tick as the successful launch): the tank
     * fill + every reactor's launch fuel.
     */
    private void pullLaunchFuel(VoidcraftBlueprint blueprint, NBTTagCompound payload) {
        long tankCapacity = Math.max(0L, VoidcraftNbt.readLong(payload, VoidcraftNbt.TAG_FUEL));
        Fluid tankFluid = VoidcraftFuel
            .engineFuel(VoidcraftEngineType.byId(VoidcraftNbt.readInt(payload, VoidcraftNbt.TAG_ENGINE)));
        if (tankFluid != null && tankCapacity > 0L) {
            pullFluidInput(tankFluid, tankCapacity);
        }
        if (blueprint != null) {
            for (Map.Entry<VoidcraftCoverComponent, Long> fee : blueprint.reactorLaunchFuel()
                .entrySet()) {
                Fluid feeFluid = VoidcraftFuel.reactorLaunchFluid(fee.getKey());
                long required = Math.max(0L, fee.getValue());
                if (feeFluid != null && required > 0L) {
                    pullFluidInput(feeFluid, required);
                }
            }
        }
    }

    /**
     * The total mB of a fluid across the INPUT HATCHES (the ship's fuel + reactor fees come from hatches only —
     * not the buses).
     */
    private long countFluidInput(Fluid fluid) {
        if (fluid == null) {
            return 0L;
        }
        long total = 0L;
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            FluidStack held = hatch.getFluid();
            if (held != null && held.getFluid() == fluid) {
                total += held.amount;
            }
        }
        return total;
    }

    /**
     * Drain up to {@code amount} mB of a fluid from the INPUT HATCHES.
     *
     * @return the mB actually drained (the shortfall stays in the hatches — a launch that was preflight-checked
     *         cannot short).
     */
    private long pullFluidInput(Fluid fluid, long amount) {
        if (fluid == null || amount <= 0L) {
            return 0L;
        }
        long remaining = amount;
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            if (remaining <= 0L) {
                break;
            }
            FluidStack held = hatch.getFluid();
            if (held == null || held.getFluid() != fluid) {
                continue;
            }
            FluidStack drained = hatch.drain((int) Math.min(remaining, held.amount), true);
            if (drained != null) {
                remaining -= drained.amount;
            }
        }
        return amount - remaining;
    }

    /**
     * Load the ship's cargo from the input side (input-hatch slot 0 + every input-bus slot — the same slot set
     * the ship is found on): everything there but the digitized ship items becomes cargo (keyed by item identity
     * — {@link USSItemCargo#keyOf}), clamped by the ship's cargo space (a full hold simply stops accepting; the
     * rest stays in the input). The gateway does no validity checks: it is up to the user to load what the
     * mission needs — the parts a Voidbase Constructor has to carry, the infrastructure payloads a base has to
     * build, the Field Generators a matrix consumes, or anything else the user wants carried. The updated hold
     * is written into the payload. The input stacks are NOT touched here: the returned pulls are applied by the
     * caller only once the launch has succeeded.
     *
     * @return the planned input pulls (one per slot that contributed to the hold)
     */
    private List<CargoPull> loadCargoFromInput(NBTTagCompound payload) {
        List<CargoPull> pulls = new ArrayList<>();
        CargoHold hold = CargoHold.of(VoidcraftActiveShip.holdCapacityFor(payload));
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            IGregTechTileEntity base = hatch.getBaseMetaTileEntity();
            if (base != null) {
                hold = planCargoPull(hold, base, 0, pulls);
            }
        }
        for (MTEHatchInputBus bus : GTUtility.validMTEList(mInputBusses)) {
            IGregTechTileEntity base = bus.getBaseMetaTileEntity();
            if (base == null) {
                continue;
            }
            for (int i = 0; i < base.getSizeInventory(); i++) {
                hold = planCargoPull(hold, base, i, pulls);
            }
        }
        NBTTagCompound holdTag = new NBTTagCompound();
        hold.writeToNBT(holdTag);
        payload.setTag(VoidcraftNbt.TAG_HOLD, holdTag);
        return pulls;
    }

    /** One planned input pull: {@code count} items out of {@code slot} of {@code base}, applied after launch. */
    private static final class CargoPull {

        final IGregTechTileEntity base;
        final int slot;
        final int count;

        CargoPull(IGregTechTileEntity base, int slot, int count) {
            this.base = base;
            this.slot = slot;
            this.count = count;
        }
    }

    /**
     * Plan one input slot into the hold (a digitized ship item is never cargo — the launch consumes it
     * separately; a full hold keeps the slot untouched). The slot itself is not modified — the pull is recorded.
     *
     * @return the updated hold (unchanged when the slot is empty, a ship item, or the hold has no room)
     */
    private CargoHold planCargoPull(CargoHold hold, IGregTechTileEntity base, int slot, List<CargoPull> pulls) {
        if (hold.isFull()) {
            return hold;
        }
        ItemStack stack = base.getStackInSlot(slot);
        if (stack == null || stack.getItem() == ItemVoidcraft.INSTANCE) {
            return hold;
        }
        String key = USSItemCargo.keyOf(stack);
        if (key == null) {
            return hold;
        }
        long take = Math.min(stack.stackSize, hold.remainingUnits());
        if (take <= 0L) {
            return hold;
        }
        pulls.add(new CargoPull(base, slot, (int) take));
        return hold.addItem(key, take);
    }

    /** True when the MTE is still the live machine at its position (not removed / unloaded since the scan). */
    private static boolean isLive(IMetaTileEntity mte) {
        IGregTechTileEntity base = mte == null ? null : mte.getBaseMetaTileEntity();
        return base != null && !base.isDead() && !base.isInvalidTileEntity() && base.getMetaTileEntity() == mte;
    }

    /**
     * Load a Voidbase construction mission into the ship payload: copy the blueprint's data (the blueprint item
     * stays in the slot — reusable). The parts a Constructor has to carry are plain cargo (see
     * {@link #loadCargoFromInput}) — the CONSTRUCT leg credits the site part by part, drawing them from the
     * ship's hold.
     *
     * @return true when the payload carries the blueprint data; false when there is no (valid) blueprint in the
     *         blueprint slot (the launch then proceeds as a plain mission)
     */
    private boolean prepareVoidbaseMission(NBTTagCompound payload) {
        if (blueprint == null || blueprint.getItem() != ItemVoidbaseBlueprint.INSTANCE
            || ItemVoidbaseBlueprint.isEmptyBlueprint(blueprint)) {
            return false;
        }
        NBTTagCompound blueprintNbt = blueprint.getTagCompound();
        if (blueprintNbt == null || VoidcraftNbt.readBase(blueprintNbt) == null) {
            return false;
        }

        payload.setTag(VoidcraftNbt.TAG_BUILD_BLUEPRINT, blueprintNbt.copy());
        try {
            USSBaseAnchor anchor = resolveBuildAnchor(blueprintNbt);
            VoidcraftLog.info(
                LOGGER,
                "[Voidcraft] gateway loaded a constructor for the Voidbase at "
                    + (anchor != null ? anchor : "?dynamic anchor"));
        } catch (Throwable ignored) {}
        return true;
    }

    /**
     * The construction anchor implied by the blueprint's stored program: the first MOVE instruction's target,
     * when it resolves to a STATIC anchor (STAR, a specific PLANET index, a specific RIPPLE index). Dynamic
     * targets (nearest/random planet, unscanned ripple) and non-anchor targets (HOME, SHIP) cannot be resolved
     * here — null (the launch log reports the anchor as dynamic).
     */
    @Nullable
    private static USSBaseAnchor resolveBuildAnchor(NBTTagCompound blueprintNbt) {
        if (!blueprintNbt.hasKey(VoidcraftNbt.TAG_PROGRAM)) {
            return null;
        }
        USSProgram program = USSProgram.readFromNBT(blueprintNbt.getTagList(VoidcraftNbt.TAG_PROGRAM, 10));
        if (program == null) {
            return null;
        }
        for (USSNode node : program.nodes()) {
            if (!node.isCommand() || node.cmdId() != USSCommand.MOVE) {
                continue;
            }
            NBTTagCompound params = node.params();
            String target = params.getString(USSProgramDefaults.PARAM_TARGET);
            switch (target) {
                case USSProgramDefaults.TARGET_STAR:
                    return USSBaseAnchor.star();
                case USSProgramDefaults.TARGET_PLANET:
                    return USSBaseAnchor.planet(params.getInteger(USSProgramDefaults.PARAM_INDEX));
                case USSProgramDefaults.TARGET_RIPPLE:
                    return USSBaseAnchor.ripple(params.getInteger(USSProgramDefaults.PARAM_INDEX));
                default:
                    return null;
            }
        }
        return null;
    }

    /**
     * The first Voidcraft on the input side (input-hatch slot 0 of every input hatch, then every slot of every
     * input bus). A copy is returned (the bus's stack is not touched); null when the input side holds no ship (the
     * gateway idles — no error).
     */
    @Nullable
    private ItemStack findShipInput() {
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            IGregTechTileEntity base = hatch.getBaseMetaTileEntity();
            if (base == null) {
                continue;
            }
            ItemStack inSlot = base.getStackInSlot(0);
            if (inSlot != null && inSlot.getItem() == ItemVoidcraft.INSTANCE) {
                return inSlot.copy();
            }
        }
        for (MTEHatchInputBus bus : GTUtility.validMTEList(mInputBusses)) {
            IGregTechTileEntity base = bus.getBaseMetaTileEntity();
            if (base == null) {
                continue;
            }
            for (int i = 0; i < base.getSizeInventory(); i++) {
                ItemStack inSlot = base.getStackInSlot(i);
                if (inSlot != null && inSlot.getItem() == ItemVoidcraft.INSTANCE) {
                    return inSlot.copy();
                }
            }
        }
        return null;
    }

    /**
     * Consume one ship from the input side — the stack equal to {@code match} (item + payload NBT, so the
     * consumed ship IS the found ship even when several ships wait on the input side). Called only on a
     * successful launch, in the same tick as the find.
     *
     * @param match the ship found by {@link #findShipInput()}
     * @return true when a ship was consumed
     */
    private boolean pullShipInput(ItemStack match) {
        for (MTEHatchInput hatch : GTUtility.validMTEList(mInputHatches)) {
            IGregTechTileEntity base = hatch.getBaseMetaTileEntity();
            if (base == null) {
                continue;
            }
            ItemStack inSlot = base.getStackInSlot(0);
            if (inSlot != null && GTUtility.areStacksEqual(match, inSlot)) {
                base.decrStackSize(0, 1);
                return true;
            }
        }
        for (MTEHatchInputBus bus : GTUtility.validMTEList(mInputBusses)) {
            IGregTechTileEntity base = bus.getBaseMetaTileEntity();
            if (base == null) {
                continue;
            }
            for (int i = 0; i < base.getSizeInventory(); i++) {
                ItemStack inSlot = base.getStackInSlot(i);
                if (inSlot != null && GTUtility.areStacksEqual(match, inSlot)) {
                    base.decrStackSize(i, 1);
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Output an item stack into the output bus buffers — each bus absorbs as much as it can, and whatever does
     * not fit stays in the given stack (its {@code stackSize} is reduced by the absorbed amount). Used for the
     * returned ship (mission complete).
     *
     * @param stack the stack to output (mutated in place: only the absorbed amount is removed)
     * @return the amount actually absorbed by the output buses (0 when the gateway has none)
     */
    public int outputItem(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return 0;
        }
        int before = stack.stackSize;
        for (MTEHatchOutputBus bus : GTUtility.validMTEList(mOutputBusses)) {
            bus.storePartial(stack, false);
            if (stack.stackSize <= 0) {
                break;
            }
        }
        return before - stack.stackSize;
    }

    private void reportError(long aTick, String key) {
        reportError(aTick, key, null);
    }

    /**
     * Same as {@link #reportError(long, String)} with an optional component suffix appended.
     */
    private void reportError(long aTick, String key, IChatComponent suffix) {
        if (aTick - lastErrorTick < 40) {
            return;
        }
        lastErrorTick = aTick;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        if (base == null) {
            return;
        }
        World world = base.getWorld();
        if (world == null) {
            return;
        }
        double cx = base.getXCoord() + 0.5;
        double cy = base.getYCoord() + 0.5;
        double cz = base.getZCoord() + 0.5;
        for (EntityPlayer player : world.playerEntities) {
            double dx = player.posX - cx;
            double dy = player.posY - cy;
            double dz = player.posZ - cz;
            if (dx * dx + dy * dy + dz * dz <= 16.0D * 16.0D) {
                ChatComponentTranslation message = new ChatComponentTranslation("tt.voidcraft.gateway.error." + key);
                if (suffix != null) {
                    message.appendSibling(new ChatComponentText(" "));
                    message.appendSibling(suffix);
                }
                player.addChatMessage(message);
            }
        }
    }

    // endregion

    // region legacy dock anchor cleanup

    /** Once per MTE lifetime (in-memory; the check is idempotent either way). */
    private boolean legacyDockCleaned;

    /**
     * Older builds rendered a docked-ship "preview" hologram anchored two blocks above the gateway controller. That
     * feature is gone — the gateway renders nothing; the ship's hologram exists only in flight and is owned by the
     * USS — so clear a stray legacy anchor if one is still in the world (otherwise it renders forever: nothing else
     * knows about it).
     */
    private void cleanupLegacyDockAnchor() {
        if (legacyDockCleaned) {
            return;
        }
        legacyDockCleaned = true;
        IGregTechTileEntity base = getBaseMetaTileEntity();
        World world = base == null ? null : base.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        int x = base.getXCoord();
        int y = base.getYCoord() + 2;
        int z = base.getZCoord();
        if (world.getBlock(x, y, z) == VoidcraftLoader.sBlockVoidcraftShipRender) {
            world.setBlockToAir(x, y, z);
            try {
                VoidcraftLog.info(LOGGER, "[Voidcraft] gateway removed legacy dock anchor @ " + x + "," + y + "," + z);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Once per MTE lifetime: a ship still sitting in the old docked slot (the controller's inventory slot) is
     * unreachable now that ships come from the input buses — hand it to the output bus (drop what does not
     * fit), so the item is not lost in an existing save.
     */
    private boolean legacyShipSlotMigrated;

    private void migrateLegacyShipSlot() {
        if (legacyShipSlotMigrated) {
            return;
        }
        legacyShipSlotMigrated = true;
        ItemStack docked = getControllerSlot();
        if (docked == null) {
            return;
        }
        mInventory[getControllerSlotIndex()] = null;
        updateSlots();
        int absorbed = outputItem(docked);
        if (docked.stackSize > 0) {
            IGregTechTileEntity base = getBaseMetaTileEntity();
            World world = base == null ? null : base.getWorld();
            if (world != null) {
                GTUtility.dropItemsOrClusters(
                    world,
                    base.getXCoord() + 0.5f,
                    base.getYCoord() + 0.5f,
                    base.getZCoord() + 0.5f,
                    java.util.Collections.singletonList(docked));
            }
        }
        try {
            VoidcraftLog.info(
                LOGGER,
                "[Voidcraft] gateway moved the legacy docked ship to the output bus ({} absorbed, {} dropped)",
                absorbed,
                docked.stackSize);
        } catch (Throwable ignored) {}
    }

    // endregion

    @Override
    public void getInfoData(List<IChatComponent> str) {
        super.getInfoData(str);
        str.add(
            new ChatComponentTranslation(
                host != null ? "tt.voidcraft.module.infodata.docked" : "tt.voidcraft.module.infodata.undocked"));
        if (gatewayTier > 0) {
            int opening = GatewayLayout.aperture(gatewayTier);
            str.add(new ChatComponentTranslation("tt.voidcraft.gateway.infodata.opening", opening + "x" + opening));
        }
        str.add(new ChatComponentTranslation("tt.voidcraft.gateway.infodata.header"));
        if (blueprint != null) {
            str.add(
                new ChatComponentTranslation("tt.voidcraft.gateway.infodata.blueprint", blueprint.getDisplayName()));
        } else {
            str.add(new ChatComponentTranslation("tt.voidcraft.gateway.infodata.blueprint", ""));
        }
    }

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        // spotless:off
        tt.addMachineType(translateToLocal("gt.mbtt.machine_type.launchpad"))
            .addMarkdown(new ResourceLocation("gregtech", "voidcraft-gateway"))
            .addInfo(translateToLocal("tt.voidcraft.gateway.tooltip.tiers"))
            .addInfo(translateToLocal("tt.voidcraft.gateway.tooltip.transit"))
            .addInfo(translateToLocal("tt.voidcraft.gateway.tooltip.upgrade"))
            .beginStructureBlock(GatewayLayout.face(3), GatewayLayout.face(3), GatewayLayout.depth(3), false)
            .addController(translateToLocal("tt.voidcraft.gateway.tooltip.controller"))
            .addCasing(perTier(GatewayLayout.FRAME), new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 11).getDisplayName(), false)
            .addCasing(perTier(GatewayLayout.BACK), new ItemStack(TTCasingsContainer.sBlockCasingsBA0, 1, 10).getDisplayName(), false)
            .addInputBus("1+", translateToLocal("tt.voidcraft.gateway.tooltip.walls"), 1)
            .addInputHatch("1+", translateToLocal("tt.voidcraft.gateway.tooltip.walls"), 1)
            .addOutputBus("1+", translateToLocal("tt.voidcraft.gateway.tooltip.walls"), 1)
            .addStructureInfo(translateToLocal("tt.voidcraft.gateway.tooltip.open"))
            .addStructureInfo(translateToLocal("tt.voidcraft.module.dock_hint"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    /** "n1 / n2 / n3": a part's block count at each size tier. */
    private static String perTier(char part) {
        StringBuilder sb = new StringBuilder();
        for (int tier = 1; tier <= GatewayLayout.TIERS; tier++) {
            int count = 0;
            for (String[] layer : GatewayLayout.shape(tier)) {
                for (String row : layer) {
                    for (char ch : row.toCharArray()) {
                        if (ch == part) count++;
                    }
                }
            }
            if (tier > 1) sb.append(" / ");
            sb.append(count);
        }
        return sb.toString();
    }

    /** The hologram projector's stack size picks the size tier (1, 2 or 3+). */
    private static int constructTier(ItemStack stackSize) {
        return Math.max(1, Math.min(GatewayLayout.TIERS, stackSize == null ? 1 : stackSize.stackSize));
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int tier = constructTier(stackSize);
        buildPiece(
            GatewayLayout.piece(tier),
            stackSize,
            hintsOnly,
            GatewayLayout.controllerColumn(tier),
            GatewayLayout.controllerRow(tier),
            0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) {
            return -1;
        }
        int tier = constructTier(stackSize);
        return survivalBuildPiece(
            GatewayLayout.piece(tier),
            stackSize,
            GatewayLayout.controllerColumn(tier),
            GatewayLayout.controllerRow(tier),
            0,
            elementBudget,
            source,
            actor,
            false,
            true);
    }

    @Override
    public IStructureDefinition<MTEVoidcraftGateway> getStructure_EM() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        // No energy input at all → the maintenance (damage/repair) system does not apply; it also cannot be
        // sensibly serviced through a maintenance hatch. Existing issues are auto-fixed on load.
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
