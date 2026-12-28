package tectech.voidcraft.machine;

import static net.minecraft.util.StatCollector.translateToLocal;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IItemSource;
import com.gtnewhorizon.structurelib.util.Vec3Impl;

import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICoverable;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.covers.Cover;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import tectech.thing.metaTileEntity.multi.base.TTMultiblockBase;
import tectech.thing.metaTileEntity.multi.base.render.TTRenderedExtendedFacingTexture;
import tectech.voidcraft.block.BlockAssemblyBayCasing;
import tectech.voidcraft.cover.CoverVoidcraftComponent;
import tectech.voidcraft.gui.AssemblerGui;
import tectech.voidcraft.machine.AssemblerReadout.Problem;
import tectech.voidcraft.multiblock.MultiblockControllerRef;
import tectech.voidcraft.multiblock.VoidcraftMultiblockRegistry;
import tectech.voidcraft.render.AssemblerVisuals;
import tectech.voidcraft.ship.VoidcraftBlueprint;
import tectech.voidcraft.ship.VoidcraftComponent;
import tectech.voidcraft.ship.VoidcraftComponentRegistry;
import tectech.voidcraft.ship.VoidcraftConstants;
import tectech.voidcraft.ship.VoidcraftNbt;
import tectech.voidcraft.uss.USSProgram;

/**
 * What the Voidcraft Assembler and the Voidbase Assembler share: an assembly bay (see {@link AssemblyBayLayout})
 * whose controller looks out over the bay's build volume, scans it, validates the placed parts — full blocks plus the
 * covers on their faces — digitizes the build into an item and clears the part blocks.
 *
 * <p>
 * The subclasses supply the bay kind, the build rules ({@link #blueprintOf}, {@link #validateBuild}) and the item
 * the build becomes ({@link #outputItem}).
 *
 * <p>
 * The controller screen ({@link AssemblerGui}) shows the build live: a hologram, its stats and every problem that
 * keeps it from being digitized. The server builds that view from a scan at most once a second
 * ({@link #readout()}).
 */
public abstract class MTEAssemblerBase extends TTMultiblockBase implements ISurvivalConstructable {

    private static final Logger LOGGER = LogManager.getLogger("Voidcraft Assembler");

    /** How often the screen's readout is rebuilt from a fresh scan (ticks). */
    private static final int READOUT_INTERVAL_TICKS = 20;

    /** Foreign blocks listed by name in the readout (the rest are counted). */
    private static final int MAX_FOREIGN_LISTED = 4;

    /** The formed bay tier (1..3; 0 = not formed) - it sets the build volume. Persisted. */
    protected int bayTier = 0;

    // Digitized-but-not-yet-output build (persisted across chunk reloads)
    private @Nullable VoidcraftBlueprint pendingBuild;
    private long pendingCreatedAt;

    /**
     * The controller's stored program captured from the scanned build volume — written into the digitized item's NBT
     * ({@link VoidcraftNbt#TAG_PROGRAM}) at output. Null = the controller had no program.
     */
    private @Nullable NBTTagList pendingProgram;

    private @Nullable AssemblerReadout readout;
    private long readoutAt;

    protected MTEAssemblerBase(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTEAssemblerBase(String aName) {
        super(aName);
    }

    // region what the subclasses supply

    /** The assembly bay kind (it sets the build volume per tier). */
    protected abstract AssemblyBayLayout.Kind kind();

    /** True for the Voidbase Assembler (station rules; drives the client visuals and the screen). */
    public abstract boolean isBaseAssembler();

    /** Build the blueprint of the scanned grids (ship or base rules). */
    protected abstract VoidcraftBlueprint blueprintOf(int width, int height, int depth, byte[] grid, byte[] facingGrid,
        byte[] coverGrid);

    /** Validate the scanned build, collecting every failure key. */
    protected abstract boolean validateBuild(VoidcraftBlueprint blueprint, int maxComponentTier, List<String> errors);

    /** The item a digitized build becomes. */
    protected abstract ItemStack outputItem(VoidcraftBlueprint build, long createdAt, @Nullable NBTTagList program);

    /** The machine type line and the guide page of the tooltip. */
    protected abstract String machineTypeKey();

    protected abstract String guidePage();

    // endregion

    @Override
    public void checkMachine(IGregTechTileEntity aMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        bayTier = AssemblyBayStructure.checkTier(this, kind(), errors);
        if (bayTier == 0) {
            return;
        }
        checkHasAnyEnergy(errors);
        checkHasMaintenanceHatch(errors);
        checkHasOutputBus(errors);
    }

    /** The build volume's width at the current bay tier (tier 1 while unformed). */
    protected int scanWidth() {
        return kind().interior(Math.max(1, bayTier));
    }

    /** The build volume's height at the current bay tier. */
    protected int scanHeight() {
        return kind().interior(Math.max(1, bayTier));
    }

    /** The build volume's depth at the current bay tier. */
    protected int scanDepth() {
        return kind().depth(Math.max(1, bayTier));
    }

    /**
     * Highest component tier this assembler may digitize: its formed assembly-bay tier (tier-1 bay = Mk I / UIV,
     * tier 2 = up to Mk II / UMV, tier 3 = everything).
     */
    protected int maxComponentTier() {
        return VoidcraftComponentRegistry.maxTierForBay(bayTier);
    }

    /** @return true while the work bar runs */
    protected boolean isDigitizing() {
        return mMaxProgresstime > 0 && mProgresstime < mMaxProgresstime;
    }

    /** @return the digitizing progress in permille (0 when idle) */
    public int digitizeProgressPermille() {
        return isDigitizing() ? (int) (1000L * mProgresstime / mMaxProgresstime) : 0;
    }

    /** The ticks digitizing a build of this many parts takes. */
    public static int digitizeTicks(int parts) {
        return Math.max(VoidcraftConstants.DIGITIZE_MIN_TICKS, parts * VoidcraftConstants.DIGITIZE_TICKS_PER_CELL);
    }

    /** The total EU digitizing a build of this many parts takes. */
    public static long digitizeEU(int parts) {
        return (long) parts * VoidcraftConstants.DIGITIZE_EU_PER_CELL;
    }

    /**
     * World position of the scan cell at (i, j, depth): i/j across the front face (centred on the controller), depth
     * along the facing direction.
     */
    private Vec3Impl scanCell(int i, int j, int depth) {
        Vec3Impl base = getPos();
        ForgeDirection front = getBaseMetaTileEntity().getFrontFacing();
        // Two perpendicular axes spanning the front face
        Vec3Impl a1, a2;
        if (front.offsetY != 0) {
            // facing up/down: the build plane is horizontal (X-Z)
            a1 = new Vec3Impl(1, 0, 0);
            a2 = new Vec3Impl(0, 0, 1);
        } else if (front.offsetX != 0) {
            // facing east/west: the build plane is vertical (Y-Z)
            a1 = new Vec3Impl(0, 1, 0);
            a2 = new Vec3Impl(0, 0, 1);
        } else {
            // facing north/south: the build plane is vertical (X-Y)
            a1 = new Vec3Impl(1, 0, 0);
            a2 = new Vec3Impl(0, 1, 0);
        }
        return base.offset(front, depth)
            .add(a1.get0() * i, a1.get1() * i, a1.get2() * i)
            .add(a2.get0() * j, a2.get1() * j, a2.get2() * j);
    }

    // region scan

    /** One scan of the build volume. */
    private static final class VolumeScan {

        /** The build (untrimmed, foreign blocks left out); null when the grids were rejected. */
        @Nullable
        VoidcraftBlueprint blueprint;
        /** A copy of the controller's program when it is a valid one, else null. */
        @Nullable
        NBTTagList program;
        /** The multiblock component controllers found (for the audit). */
        final List<MultiblockControllerRef> controllers = new ArrayList<>();
        /** The first few foreign blocks, as problems. */
        final List<Problem> foreign = new ArrayList<>();
        int foreignCount;
        boolean hasParts;
    }

    /**
     * Scan the build volume in front of the machine's front face.
     *
     * <p>
     * Captures each part block (and its facing) plus every Voidcraft cover mounted on any of its six faces — covers
     * are part of the build and contribute their stats. Multiblock component blocks (their own GT multiblocks) are
     * captured too; each multiblock controller found is collected for the audit, which applies the component's stats
     * only when its own structure is formed. Blocks that are neither air nor a Voidcraft part are left out of the grid
     * and recorded as foreign — any foreign block fails the digitize.
     */
    private VolumeScan scanVolume() {
        VolumeScan scan = new VolumeScan();
        World world = getBaseMetaTileEntity().getWorld();
        int width = scanWidth(), height = scanHeight(), depth = scanDepth();
        int cells = width * height * depth;
        byte[] grid = new byte[cells];
        byte[] facingGrid = new byte[cells];
        byte[] coverGrid = new byte[cells * 6];
        ForgeDirection front = getBaseMetaTileEntity().getFrontFacing();
        for (int d = 1; d <= depth; d++) {
            for (int j = -height / 2; j <= height / 2; j++) {
                for (int i = -width / 2; i <= width / 2; i++) {
                    Vec3Impl cell = scanCell(i, j, d);
                    int x = cell.get0(), y = cell.get1(), z = cell.get2();
                    if (y < 0 || y >= world.getHeight()) {
                        continue; // out of world counts as empty
                    }
                    Block block = world.getBlock(x, y, z);
                    if (block == null || block == Blocks.air) {
                        continue;
                    }
                    IMetaTileEntity mte = GTUtility.getMetaTileEntity(world.getTileEntity(x, y, z));
                    MTEVoidcraftComponent hull = mte instanceof MTEVoidcraftComponent component ? component : null;
                    VoidcraftComponent scanned = hull != null ? hull.getComponent()
                        : VoidcraftMultiblockRegistry.componentOf(mte);
                    if (scanned == null) {
                        if (scan.foreign.size() < MAX_FOREIGN_LISTED) {
                            scan.foreign.add(
                                new Problem(
                                    AssemblerReadout.FOREIGN_BLOCK,
                                    blockName(world, block, x, y, z),
                                    String.valueOf(x),
                                    String.valueOf(y),
                                    String.valueOf(z)));
                        }
                        scan.foreignCount++;
                        continue;
                    }
                    scan.hasParts = true;
                    int idx = i + width / 2 + width * (j + height / 2 + height * (d - 1));
                    grid[idx] = (byte) scanned.toGridValue();
                    facingGrid[idx] = (byte) (mte.getBaseMetaTileEntity()
                        .getFrontFacing()
                        .ordinal() + 1);
                    if (hull != null) {
                        if (hull.getComponent() == VoidcraftComponent.CONTROLLER) {
                            NBTTagList p = hull.getProgramTag();
                            if (p != null && p.copy() instanceof NBTTagList copy
                                && USSProgram.readFromNBT(copy) != null) {
                                scan.program = copy;
                            }
                        }
                        if (hull.getBaseMetaTileEntity() instanceof ICoverable coverable) {
                            for (int worldSide = 0; worldSide < 6; worldSide++) {
                                Cover cover = coverable.getCoverAtSide(ForgeDirection.getOrientation(worldSide));
                                if (cover instanceof CoverVoidcraftComponent vc && vc.getComponent() != null) {
                                    // The cover's side is stored in GRID space (the blueprint's depth axis is the
                                    // assembler's front, not a world axis), so "back face" is the same grid side no
                                    // matter which way the assembler itself faces.
                                    coverGrid[idx * 6 + VoidcraftBlueprint
                                        .toGridSide(front.offsetX, front.offsetY, front.offsetZ, worldSide)] = (byte) vc
                                            .getComponent()
                                            .toGridValue();
                                }
                            }
                        }
                    } else {
                        // A multiblock component controller — its stats only count when its own structure is
                        // formed (the audit forces the structure check).
                        scan.controllers.add(new MultiblockControllerRef(scanned, mte, mte.getBaseMetaTileEntity()));
                    }
                }
            }
        }
        try {
            scan.blueprint = blueprintOf(width, height, depth, grid, facingGrid, coverGrid);
        } catch (IllegalArgumentException e) {
            scan.blueprint = null;
        }
        return scan;
    }

    /** The name a foreign block shows under (its item's name where it has one). */
    private static String blockName(World world, Block block, int x, int y, int z) {
        try {
            Item item = Item.getItemFromBlock(block);
            if (item != null) {
                return new ItemStack(item, 1, block.getDamageValue(world, x, y, z)).getDisplayName();
            }
            return block.getLocalizedName();
        } catch (RuntimeException e) {
            return String.valueOf(Block.blockRegistry.getNameForObject(block));
        }
    }

    /**
     * Clear the part blocks of a digitized build from the world (only cells that still hold a Voidcraft part MTE —
     * classic full blocks or multiblock component blocks — so foreign blocks placed meanwhile are never destroyed).
     */
    private void clearBuildBlocks() {
        World world = getBaseMetaTileEntity().getWorld();
        int width = scanWidth(), height = scanHeight(), depth = scanDepth();
        for (int d = 1; d <= depth; d++) {
            for (int j = -height / 2; j <= height / 2; j++) {
                for (int i = -width / 2; i <= width / 2; i++) {
                    Vec3Impl cell = scanCell(i, j, d);
                    int x = cell.get0(), y = cell.get1(), z = cell.get2();
                    if (y < 0 || y >= world.getHeight()) {
                        continue;
                    }
                    IMetaTileEntity mte = GTUtility.getMetaTileEntity(world.getTileEntity(x, y, z));
                    if (mte instanceof MTEVoidcraftComponent || VoidcraftMultiblockRegistry.componentOf(mte) != null) {
                        world.setBlock(x, y, z, Blocks.air);
                    }
                }
            }
        }
    }

    // endregion

    // region digitizing

    @Override
    @NotNull
    protected CheckRecipeResult checkProcessing_EM() {
        VolumeScan scan = scanVolume();
        if (scan.blueprint == null || scan.foreignCount > 0) {
            pendingProgram = null;
            return SimpleCheckRecipeResult.ofFailure("voidcraft_scan_failed");
        }
        // The multiblock components found in the volume: force each controller's own structure check, then audit
        // (unformed structure / structure reaching beyond the volume → the scan fails with that error key).
        List<String> multiblockErrors = VoidcraftMultiblockRegistry.auditScan(scan.blueprint, scan.controllers);
        if (!multiblockErrors.isEmpty()) {
            pendingProgram = null;
            return SimpleCheckRecipeResult.ofFailure(multiblockErrors.get(0));
        }
        List<String> errors = new ArrayList<>();
        if (!validateBuild(scan.blueprint, maxComponentTier(), errors)) {
            pendingProgram = null;
            return SimpleCheckRecipeResult.ofFailure(errors.isEmpty() ? "voidcraft_invalid" : errors.get(0));
        }

        int parts = scan.blueprint.componentCount();
        int ticks = digitizeTicks(parts);
        long euPerTick = Math.max(1L, digitizeEU(parts) / ticks);

        pendingBuild = scan.blueprint.trim();
        pendingCreatedAt = System.currentTimeMillis();
        pendingProgram = scan.program;

        mEUt = (int) -euPerTick;
        mEfficiencyIncrease = 10000;
        mMaxProgresstime = ticks;
        readout = null; // the screen shows the digitize at once
        return SimpleCheckRecipeResult.ofSuccess("voidcraft_digitizing");
    }

    @Override
    public void outputAfterRecipe_EM() {
        readout = null;
        if (pendingBuild == null) {
            afterRecipeCheckFailed();
            return;
        }
        // The blocks are cleared NOW, but the blueprint was captured when digitizing started: re-scan and refuse to
        // emit (and to clear anything) if the volume changed in between — blocks mined back out would otherwise be
        // duplicated into the build, and blocks added meanwhile would be deleted without being part of it.
        VolumeScan current = scanVolume();
        if (current.blueprint == null || current.foreignCount > 0 || !pendingBuild.equals(current.blueprint.trim())) {
            LOGGER.warn("[Voidcraft] assembler: the build volume changed while digitizing — nothing digitized");
            clearPending();
            afterRecipeCheckFailed();
            return;
        }
        // The controller's program (as it is now) rides the item NBT (vc_program) into the payload.
        pendingProgram = current.program;
        ItemStack result = outputItem(pendingBuild, pendingCreatedAt, pendingProgram);
        if (addOutputAtomic(result)) {
            clearBuildBlocks();
        } else {
            afterRecipeCheckFailed();
        }
        clearPending();
    }

    private void clearPending() {
        pendingBuild = null;
        pendingCreatedAt = 0;
        pendingProgram = null;
    }

    // endregion

    // region controller screen

    /**
     * The live view of the build volume for the controller screen: rebuilt from a fresh scan at most once a second
     * (server side; the screen syncs it).
     */
    public AssemblerReadout readout() {
        if (getBaseMetaTileEntity().isClientSide()) {
            // the screen shows the server's readout; the client copy never scans (or forces structure checks)
            return readout != null ? readout : AssemblerReadout.empty();
        }
        long now = getBaseMetaTileEntity().getWorld()
            .getTotalWorldTime();
        if (readout == null || now - readoutAt >= READOUT_INTERVAL_TICKS || now < readoutAt) {
            readout = buildReadout();
            readoutAt = now;
        }
        return readout;
    }

    private AssemblerReadout buildReadout() {
        VolumeScan scan = scanVolume();
        List<Problem> errors = new ArrayList<>(scan.foreign);
        if (scan.foreignCount > scan.foreign.size()) {
            errors.add(
                new Problem(AssemblerReadout.FOREIGN_MORE, String.valueOf(scan.foreignCount - scan.foreign.size())));
        }
        List<Problem> warnings = new ArrayList<>();
        VoidcraftBlueprint build = null;
        int ticks = 0;
        long eu = 0L;
        if (scan.hasParts) {
            if (scan.blueprint == null) {
                errors.add(new Problem("voidcraft_scan_failed"));
            } else {
                // The rules depend on the bay tier: an unformed bay has none to check against yet.
                if (mMachine) {
                    for (String key : VoidcraftMultiblockRegistry.auditScan(scan.blueprint, scan.controllers)) {
                        errors.add(new Problem(key));
                    }
                    List<String> keys = new ArrayList<>();
                    validateBuild(scan.blueprint, maxComponentTier(), keys);
                    for (String key : keys) {
                        Problem problem = new Problem(key);
                        if (!errors.contains(problem)) {
                            errors.add(problem);
                        }
                    }
                }
                build = scan.blueprint.trim();
                int parts = scan.blueprint.componentCount();
                ticks = digitizeTicks(parts);
                eu = digitizeEU(parts);
                if (!isBaseAssembler() && scan.program == null) {
                    warnings.add(new Problem(AssemblerReadout.NO_PROGRAM));
                }
            }
        }
        return new AssemblerReadout(
            AssemblerReadout.statusOf(mMachine, scan.hasParts, isDigitizing(), !errors.isEmpty()),
            isBaseAssembler(),
            bayTier,
            maxComponentTier(),
            ticks,
            eu,
            errors,
            warnings,
            build);
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new AssemblerGui(this);
    }

    // endregion

    // region client visuals (scan wireframe / scanning planes / preview hologram — see RenderVoidcraftAssembler)

    /**
     * The visuals' state, synced to the client in the machine's update byte: bit 0 formed, bit 1 digitizing, bits 2-3
     * the bay tier (the scan volume's size).
     */
    private int clientVisualState;

    @Override
    public byte getUpdateData() {
        return (byte) ((mMachine ? 1 : 0) | (isDigitizing() ? 2 : 0) | (Math.max(0, Math.min(3, bayTier)) << 2));
    }

    @Override
    public void onValueUpdate(byte value) {
        clientVisualState = value;
        bayTier = (value >> 2) & 3;
    }

    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity aBaseMetaTileEntity, long aTick) {
        super.onPostTick(aBaseMetaTileEntity, aTick);
        // The visuals are drawn by the client from its own copy of the machine (the server syncs the state byte), so
        // they show on dedicated servers too.
        if (aBaseMetaTileEntity.isClientSide()) {
            AssemblerVisuals.publish(
                this,
                aBaseMetaTileEntity.getWorld().provider.dimensionId,
                aBaseMetaTileEntity.getXCoord(),
                aBaseMetaTileEntity.getYCoord(),
                aBaseMetaTileEntity.getZCoord(),
                aBaseMetaTileEntity.getFrontFacing()
                    .ordinal(),
                scanWidth(),
                scanHeight(),
                scanDepth(),
                isBaseAssembler(),
                (clientVisualState & 1) != 0,
                (clientVisualState & 2) != 0,
                aBaseMetaTileEntity.getWorld()
                    .getTotalWorldTime());
        }
    }

    @Override
    public void onRemoval() {
        super.onRemoval();
        AssemblerVisuals.unpublish(this);
    }

    // endregion

    // region NBT persistence

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("voidcraft_bay_tier", bayTier);
        if (pendingBuild != null) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("w", pendingBuild.width);
            tag.setInteger("h", pendingBuild.height);
            tag.setInteger("d", pendingBuild.depth);
            tag.setByteArray("grid", pendingBuild.copyGrid());
            tag.setByteArray("facing", pendingBuild.copyFacingGrid());
            tag.setByteArray("covers", pendingBuild.copyCoverGrid());
            tag.setLong("created", pendingCreatedAt);
            if (pendingProgram != null) {
                tag.setTag(VoidcraftNbt.TAG_PROGRAM, pendingProgram);
            }
            aNBT.setTag("voidcraft_pending", tag);
        }
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        bayTier = Math.max(0, Math.min(AssemblyBayLayout.TIERS, aNBT.getInteger("voidcraft_bay_tier")));
        clearPending();
        NBTTagCompound tag = aNBT.getCompoundTag("voidcraft_pending");
        if (tag.hasKey("grid")) {
            try {
                byte[] facing = tag.hasKey("facing") ? tag.getByteArray("facing") : null;
                byte[] covers = tag.hasKey("covers") ? tag.getByteArray("covers") : null;
                pendingBuild = blueprintOf(
                    tag.getInteger("w"),
                    tag.getInteger("h"),
                    tag.getInteger("d"),
                    tag.getByteArray("grid"),
                    facing,
                    covers);
                pendingCreatedAt = tag.getLong("created");
                if (tag.hasKey(VoidcraftNbt.TAG_PROGRAM)) {
                    NBTBase p = tag.getTag(VoidcraftNbt.TAG_PROGRAM);
                    if (p instanceof NBTTagList list && USSProgram.readFromNBT(list) != null) {
                        pendingProgram = list;
                    }
                }
            } catch (IllegalArgumentException ignored) {
                clearPending();
            }
        }
    }

    // endregion

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        return AssemblyBayStructure.tooltip(kind(), translateToLocal(machineTypeKey()), guidePage());
    }

    /** The controller sits in the white hull of the control room's window wall (the TecTech screen on its front). */
    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean aActive, boolean aRedstone) {
        ITexture hull = Textures.BlockIcons
            .getCasingTextureForId(BlockAssemblyBayCasing.TEXTURE_ID_BASE + BlockAssemblyBayCasing.HULL);
        if (side == facing) {
            return new ITexture[] { hull, new TTRenderedExtendedFacingTexture(aActive ? ScreenON : ScreenOFF) };
        }
        return new ITexture[] { hull };
    }

    /** The hologram projector builds the control room plus the bay of the tier its stack size asks for (1..3). */
    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        AssemblyBayLayout.Piece room = AssemblyBayLayout.roomPiece(kind());
        buildPiece(AssemblyBayStructure.ROOM, stackSize, hintsOnly, room.offsetA, room.offsetB, room.offsetC);
        int tier = AssemblyBayStructure.triggerTier(stackSize);
        AssemblyBayLayout.Piece bay = AssemblyBayLayout.bayPiece(kind(), tier);
        buildPiece(AssemblyBayStructure.bay(tier), stackSize, hintsOnly, bay.offsetA, bay.offsetB, bay.offsetC);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, IItemSource source, EntityPlayerMP actor) {
        if (mMachine) {
            return -1;
        }
        AssemblyBayLayout.Piece room = AssemblyBayLayout.roomPiece(kind());
        int built = survivalBuildPiece(
            AssemblyBayStructure.ROOM,
            stackSize,
            room.offsetA,
            room.offsetB,
            room.offsetC,
            elementBudget,
            source,
            actor,
            false,
            true);
        if (built >= 0) {
            return built;
        }
        int tier = AssemblyBayStructure.triggerTier(stackSize);
        AssemblyBayLayout.Piece bay = AssemblyBayLayout.bayPiece(kind(), tier);
        return survivalBuildPiece(
            AssemblyBayStructure.bay(tier),
            stackSize,
            bay.offsetA,
            bay.offsetB,
            bay.offsetC,
            elementBudget,
            source,
            actor,
            false,
            true);
    }

    @Override
    public boolean getDefaultHasMaintenanceChecks() {
        // Like the Gateway/Bay: no meaningful energy flow in the vertical slice → the maintenance (damage/repair)
        // system does not apply and a maintenance hatch would have nothing to service. Existing issues are
        // auto-fixed on load.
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
