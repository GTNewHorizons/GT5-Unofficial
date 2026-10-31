package gttests.observer;

import static com.gtnewhorizons.horizonqa.api.TestPos.at;
import static gregtech.api.util.GTRecipeConstants.COIL_HEAT;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.common.ForgeChunkManager.Ticket;

import com.gtnewhorizon.structurelib.observer.LegacyStructureRecord;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.gt.Multiblock;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.structure.error.StructureError;

/// Copies of the Electric Blast Furnace template far from spawn, with chunk tickets holding them loaded. The main copy
/// lies over a chunk corner:
///
/// ```
/// chunk (m-1, n-1): template column x 0..1 at z 0, with the controller and the energy hatch
/// chunk (m, n-1): x 2 at z 0, with a hatch
/// chunk (m-1, n): x 0..1 at z 1..2, with hatches and the muffler
/// chunk (m, n): x 2 at z 1..2, casings and coils only
/// ```
///
/// The chunks stay loaded until a test unloads them, and every copy is removed after the test.
final class ObserverTestSite {

    static final int Y = 100;
    private static final int DISTANCE = 4096;
    private static final int SPACING = 256;

    private final GameTestHelper helper;
    private final WorldServer world;
    /// The main copy's template origin. Column x 2 starts chunk m, and row z 1 starts chunk n.
    final int x0, z0;
    private final List<Ticket> tickets = new ArrayList<>();
    private final List<ChunkCoordIntPair> held = new ArrayList<>();
    private final List<int[]> copies = new ArrayList<>();
    private List<Cell> template;

    private record Cell(int dx, int dy, int dz, Block block, int meta, NBTTagCompound tag) {}

    /// A site for `helper`'s test. `index` keeps apart the sites of tests that run together.
    ObserverTestSite(GameTestHelper helper, int index) {
        this.helper = helper;
        this.world = helper.getWorld();
        TestPos origin = helper.absolute(0, 0, 0);
        int m = (origin.x() + DISTANCE + SPACING * index) >> 4;
        int n = origin.z() >> 4;
        x0 = 16 * m - 2;
        z0 = 16 * n - 1;
        helper.afterTest(this::release);
    }

    void copy() {
        copyTo(x0, Y, z0);
        clearTemplate();
    }

    void copyTo(int x, int y, int z) {
        if (template == null) {
            template = new ArrayList<>();
            for (int dx = 0; dx < 3; dx++) for (int dy = 0; dy < 4; dy++) for (int dz = 0; dz < 3; dz++) {
                TestPos from = helper.absolute(dx, dy, dz);
                TileEntity tile = world.getTileEntity(from.x(), from.y(), from.z());
                NBTTagCompound tag = null;
                if (tile != null) {
                    tag = new NBTTagCompound();
                    tile.writeToNBT(tag);
                }
                template.add(
                    new Cell(
                        dx,
                        dy,
                        dz,
                        world.getBlock(from.x(), from.y(), from.z()),
                        world.getBlockMetadata(from.x(), from.y(), from.z()),
                        tag));
            }
        }
        copies.add(new int[] { x, y, z });
        for (int dx = -1; dx <= 3; dx++) for (int dz = -1; dz <= 3; dz++) hold(x + dx, z + dz);
        for (Cell cell : template) {
            int cx = x + cell.dx(), cy = y + cell.dy(), cz = z + cell.dz();
            world.setBlock(cx, cy, cz, cell.block(), cell.meta(), 2);
            if (cell.tag() != null) {
                NBTTagCompound tag = (NBTTagCompound) cell.tag()
                    .copy();
                tag.setInteger("x", cx);
                tag.setInteger("y", cy);
                tag.setInteger("z", cz);
                world.setTileEntity(cx, cy, cz, TileEntity.createAndLoadEntity(tag));
            }
        }
    }

    /// Clears every copy and the block ring around it.
    void clearCopies() {
        for (int[] origin : copies) clear(origin[0], origin[1], origin[2], 1);
        copies.clear();
    }

    void clearTemplate() {
        TestPos origin = helper.absolute(0, 0, 0);
        clear(origin.x(), origin.y(), origin.z(), 0);
    }

    private void clear(int x, int y, int z, int margin) {
        for (int dx = -margin; dx < 3 + margin; dx++) for (int dy = 0; dy < 4; dy++)
            for (int dz = -margin; dz < 3 + margin; dz++) world.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
    }

    TestPos absolute(int dx, int dy, int dz) {
        return at(x0 + dx, Y + dy, z0 + dz);
    }

    void setBlock(int[] cell, Block block, int meta) {
        world.setBlock(x0 + cell[0], Y + cell[1], z0 + cell[2], block, meta, 3);
    }

    void setCasing(int[] cell) {
        setBlock(cell, GregTechAPI.sBlockCasings1, 11);
    }

    MTEMultiBlockBase controller() {
        return controllerAt(new int[] { x0, Y, z0 });
    }

    MTEMultiBlockBase controllerAt(int[] origin) {
        int x = origin[0] + 1, y = origin[1], z = origin[2];
        if (!world.theChunkProviderServer.chunkExists(x >> 4, z >> 4)) return null;
        return world.getTileEntity(x, y, z) instanceof IGregTechTileEntity tile
            && tile.getMetaTileEntity() instanceof MTEMultiBlockBase multi ? multi : null;
    }

    Multiblock multiblock() {
        TestPos origin = helper.absolute(0, 0, 0);
        return helper.gtnh()
            .multiblock(at(x0 + 1 - origin.x(), Y - origin.y(), z0 - origin.z()));
    }

    boolean formed() {
        MTEMultiBlockBase controller = controller();
        if (controller == null || !controller.mMachine) return false;
        helper.gtnh()
            .adapter()
            .fixAllMaintenanceIssues(controller);
        return true;
    }

    long checks() {
        return checks(controller());
    }

    /// The errors of the controller's last structure check.
    List<StructureError> errorList() {
        try {
            Field field = MTEMultiBlockBase.class.getDeclaredField("structureErrors");
            field.setAccessible(true);
            List<StructureError> errors = new ArrayList<>();
            for (Object error : (List<?>) field.get(controller())) errors.add((StructureError) error);
            return errors;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    String errors() {
        List<String> errors = new ArrayList<>();
        for (StructureError error : errorList()) errors.add(error.getDisplayString());
        return errors.toString();
    }

    /// Starts a long recipe in the main copy, with its energy hatch topped up every tick.
    void startRecipe() {
        Multiblock ebf = multiblock();
        ebf.fixMaintenance();
        ItemStack input = new ItemStack(Blocks.dirt);
        helper.gtnh()
            .withTestRecipe(
                ebf,
                GTValues.RA.stdBuilder()
                    .itemInputs(input.copy())
                    .itemOutputs(new ItemStack(Blocks.cobblestone))
                    .duration(4_000)
                    .eut(TierEU.RECIPE_MV)
                    .metadata(COIL_HEAT, 1_200));
        ebf.inputBus(0)
            .insert(input);
        helper.onEachTick("energy", () -> {
            MTEMultiBlockBase controller = controller();
            if (controller == null) return;
            TestPos hatch = absolute(0, 0, 0);
            if (world.getTileEntity(hatch.x(), hatch.y(), hatch.z()) instanceof IGregTechTileEntity tile)
                tile.increaseStoredEnergyUnits(TierEU.EV, true);
        });
    }

    /// The chunk `offset` from chunk (m, n).
    private int[] chunk(int[] offset) {
        return new int[] { ((x0 + 2) >> 4) + offset[0], ((z0 + 1) >> 4) + offset[1] };
    }

    boolean loaded(int[] offset) {
        int[] c = chunk(offset);
        return world.theChunkProviderServer.chunkExists(c[0], c[1]);
    }

    void hold(int x, int z) {
        ChunkCoordIntPair chunk = new ChunkCoordIntPair(x >> 4, z >> 4);
        if (held.contains(chunk)) return;
        force(chunk);
        held.add(chunk);
    }

    /// Forces `chunk` in the first ticket with room, requesting a ticket when none has any.
    private void force(ChunkCoordIntPair chunk) {
        Ticket room = null;
        for (Ticket ticket : tickets) {
            if (ticket.getChunkList()
                .size() < ticket.getChunkListDepth()) {
                room = ticket;
                break;
            }
        }
        if (room == null) {
            room = ForgeChunkManager.requestTicket(GTMod.GT, world, ForgeChunkManager.Type.NORMAL);
            if (room == null) throw new IllegalStateException("no chunk loading ticket left");
            tickets.add(room);
        }
        ForgeChunkManager.forceChunk(room, chunk);
        world.theChunkProviderServer.loadChunk(chunk.chunkXPos, chunk.chunkZPos);
    }

    void unload(int[] offset) {
        int[] c = chunk(offset);
        unloadAt(c[0], c[1]);
    }

    void unloadAt(int cx, int cz) {
        for (Ticket ticket : tickets) ForgeChunkManager.unforceChunk(ticket, new ChunkCoordIntPair(cx, cz));
        world.theChunkProviderServer.unloadChunksIfNotNearSpawn(cx, cz);
    }

    void load(int[] offset) {
        int[] c = chunk(offset);
        loadAt(c[0], c[1]);
    }

    void loadAt(int cx, int cz) {
        force(new ChunkCoordIntPair(cx, cz));
    }

    void unloadAll() {
        for (Ticket ticket : tickets) ForgeChunkManager.releaseTicket(ticket);
        tickets.clear();
        for (ChunkCoordIntPair chunk : held)
            world.theChunkProviderServer.unloadChunksIfNotNearSpawn(chunk.chunkXPos, chunk.chunkZPos);
    }

    void loadAll() {
        for (ChunkCoordIntPair chunk : held) force(chunk);
    }

    private void release() {
        for (ChunkCoordIntPair chunk : held) world.theChunkProviderServer.loadChunk(chunk.chunkXPos, chunk.chunkZPos);
        clearCopies();
        for (Ticket ticket : tickets) ForgeChunkManager.releaseTicket(ticket);
        tickets.clear();
    }

    /// The number of full structure checks run by `controller`'s structure record, or 0 if it has none.
    static long checks(MTEMultiBlockBase controller) {
        try {
            Field field = MTEMultiBlockBase.class.getDeclaredField("structureRecord");
            field.setAccessible(true);
            LegacyStructureRecord record = (LegacyStructureRecord) field.get(controller);
            return record == null ? 0 : record.checksRun();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
