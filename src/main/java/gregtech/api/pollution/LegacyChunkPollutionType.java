package gregtech.api.pollution;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

import javax.annotation.ParametersAreNonnullByDefault;

import net.minecraft.world.World;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import gregtech.GTMod;
import gregtech.api.enums.TickTime;
import gregtech.api.util.GTChunkAssociatedData;
import gregtech.api.util.GTUtility;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

@ParametersAreNonnullByDefault
// TODO: remove with the chunk based air pollution once air moves to a block based implementation
public class LegacyChunkPollutionType implements PollutionType {

    private static final int CYCLE_TICKS = TickTime.MINUTE;

    private final String id;
    private final double decayPerCycle;
    private final Storage storage;
    private final Int2ObjectOpenHashMap<DimensionState> dimensions = new Int2ObjectOpenHashMap<>();

    public LegacyChunkPollutionType(String id, String saveId, double decayPerCycle) {
        this.id = id;
        this.decayPerCycle = decayPerCycle;
        this.storage = new Storage(saveId);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public double getValue(World world, BlockPos pos) {
        return get(world, ChunkPos.fromBlock(pos.getX()), ChunkPos.fromBlock(pos.getZ()));
    }

    public int get(World world, int chunkX, int chunkZ) {
        if (world.isRemote) return 0;
        return storage.get(world, chunkX, chunkZ).amount;
    }

    public boolean has(World world, int chunkX, int chunkZ) {
        if (world.isRemote || !storage.exists(world, chunkX, chunkZ)) return false;
        return get(world, chunkX, chunkZ) > 0;
    }

    public void add(World world, int chunkX, int chunkZ, int delta) {
        if (delta == 0 || world.isRemote || !GTMod.proxy.mPollution) return;
        long newAmount = (long) get(world, chunkX, chunkZ) + delta;
        set(world, chunkX, chunkZ, GTUtility.safeInt(newAmount, 0));
    }

    public void set(World world, int chunkX, int chunkZ, int amount) {
        if (world.isRemote) return;
        ChunkAmount data = storage.get(world, chunkX, chunkZ);
        boolean wasPolluted = data.isPolluted();
        data.setAmount(amount);
        if (data.isPolluted() != wasPolluted) {
            dimension(world).setPolluted(ChunkPos.key(chunkX, chunkZ), data.isPolluted());
        }
    }

    protected void updateChunk(World world, int chunkX, int chunkZ, int amount) {
        set(world, chunkX, chunkZ, decay(amount));
    }

    protected int decay(int amount) {
        return (int) (amount * (1 - decayPerCycle));
    }

    @Override
    public void onWorldTick(World world) {
        DimensionState dimension = dimensions.get(world.provider.dimensionId);
        if (dimension == null) return;

        if (isCycleStart(world)) dimension.startCycle();
        updateNextChunks(world, dimension);
    }

    private static boolean isCycleStart(World world) {
        return world.getTotalWorldTime() % CYCLE_TICKS == 0;
    }

    private void updateNextChunks(World world, DimensionState dimension) {
        for (int i = 0; i < dimension.chunksPerTick && dimension.hasNextChunk(); i++) {
            long key = dimension.nextChunk();
            int chunkX = ChunkPos.xOf(key);
            int chunkZ = ChunkPos.zOf(key);
            int amount = get(world, chunkX, chunkZ);
            if (amount > 0) updateChunk(world, chunkX, chunkZ, amount);
        }
    }

    @Override
    public void onWorldLoad(World world) {
        dimensions.remove(world.provider.dimensionId);
        storage.loadAll(world);
    }

    @Override
    public void onWorldUnload(World world) {
        dimensions.remove(world.provider.dimensionId);
    }

    @Override
    public void onServerStopped() {
        dimensions.clear();
    }

    private DimensionState dimension(World world) {
        return dimensions.computeIfAbsent(world.provider.dimensionId, id -> new DimensionState());
    }

    private static final class DimensionState {

        private final LongOpenHashSet pollutedChunks = new LongOpenHashSet();
        private long[] cycleQueue = new long[0];
        private int cyclePosition;
        private int chunksPerTick;

        void setPolluted(long chunkKey, boolean polluted) {
            if (polluted) pollutedChunks.add(chunkKey);
            else pollutedChunks.remove(chunkKey);
        }

        void startCycle() {
            cycleQueue = pollutedChunks.toLongArray();
            cyclePosition = 0;
            chunksPerTick = (cycleQueue.length + CYCLE_TICKS - 1) / CYCLE_TICKS;
        }

        boolean hasNextChunk() {
            return cyclePosition < cycleQueue.length;
        }

        long nextChunk() {
            return cycleQueue[cyclePosition++];
        }
    }

    private static final class ChunkAmount implements GTChunkAssociatedData.IData {

        private int amount;

        ChunkAmount(int amount) {
            setAmount(amount);
        }

        void setAmount(int amount) {
            this.amount = Math.max(0, amount);
        }

        boolean isPolluted() {
            return amount > 0;
        }

        @Override
        public boolean isSameAsDefault() {
            return amount == 0;
        }
    }

    private final class Storage extends GTChunkAssociatedData<ChunkAmount> {

        private static final int REGION_SIZE_IN_CHUNKS = 64;
        private static final byte SAVE_FORMAT_VERSION = 0;

        Storage(String saveId) {
            super(saveId, ChunkAmount.class, REGION_SIZE_IN_CHUNKS, SAVE_FORMAT_VERSION, false);
        }

        @Override
        protected void writeElement(DataOutput output, ChunkAmount element, World world, int chunkX, int chunkZ)
            throws IOException {
            output.writeInt(element.amount);
        }

        @Override
        protected ChunkAmount readElement(DataInput input, int version, World world, int chunkX, int chunkZ)
            throws IOException {
            if (version != SAVE_FORMAT_VERSION) throw new IOException("Region file corrupted");
            ChunkAmount data = new ChunkAmount(input.readInt());
            if (data.isPolluted()) dimension(world).setPolluted(ChunkPos.key(chunkX, chunkZ), true);
            return data;
        }

        @Override
        protected ChunkAmount createElement(World world, int chunkX, int chunkZ) {
            return new ChunkAmount(0);
        }

        @Override
        protected void loadAll(World world) {
            super.loadAll(world);
        }

        boolean exists(World world, int chunkX, int chunkZ) {
            return isCreated(world.provider.dimensionId, chunkX, chunkZ);
        }
    }
}
