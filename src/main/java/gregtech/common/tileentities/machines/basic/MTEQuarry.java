package gregtech.common.tileentities.machines.basic;

import static gregtech.api.enums.GTValues.V;

import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidBlock;

import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;
import com.google.common.io.ByteArrayDataInput;

import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.enums.VoltageIndex;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.render.TextureFactory;
import gregtech.api.util.GTSplit;
import gregtech.api.util.GTUtility;
import gregtech.common.gui.modularui.singleblock.MTEQuarryGui;
import gregtech.common.ores.OreManager;
import gregtech.common.render.IMTERenderer;
import gregtech.common.render.QuarryRenderer;
import io.netty.buffer.ByteBuf;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;

/**
 * Excavates a rectangular pit next to the controller, one block at a time from the top layer down. The frame and
 * drill head are only rendered and never placed in the world. {@link QuarryArea} maps the {@link #cursor} to block
 * positions, so the excavation needs no stored block list.
 */
@IMetaTileEntity.SkipGenerateDescription
public final class MTEQuarry extends MTEBasicMachine implements IMTERenderer {

    public enum Phase {
        SURVEY,
        DEPLOY,
        MINE,
        RETRACT,
        DONE
    }

    private static final int SLOTS = 9;
    // From LV to EV, doubling the longest side each time
    private static final int MAX_BOUNDS_TIER = 3;
    private static final int MAX_SCANS = 64;
    private static final int BLOCK_WORK = 10240;
    private static final int MAX_BLOCKS = 4;
    // Work detectors divide the maximum by 15 using integer division, even for one-block pits
    private static final int PROGRESS_SCALE = 1500;
    private static final String TOOLTIP = "gt.blockmachines.basicmachine.quarry.tooltip";

    private QuarryArea area = new QuarryArea(9, 9, 64, ForgeDirection.SOUTH);
    private Phase phase = Phase.SURVEY;
    private int boundsTier;
    private int cursor;
    private int frame;
    private int work;
    private boolean outputBlocked;
    private boolean waitingForChunk;
    private boolean renderDirty;
    private int headTarget = -1;
    private int previousTarget;
    private long lastMove;

    public MTEQuarry(int id, String name, String localName) {
        super(
            id,
            name,
            localName,
            2,
            1,
            TOOLTIP,
            0,
            SLOTS,
            null,
            null,
            overlay("OVERLAY_FRONT_ACTIVE"),
            overlay("OVERLAY_FRONT"));
    }

    private MTEQuarry(String name, ITexture[][][] textures) {
        super(name, 2, 1, new String[] { TOOLTIP }, textures, 0, SLOTS);
    }

    private static ITexture overlay(String name) {
        return TextureFactory
            .of(Textures.BlockIcons.customOptional(Mods.GregTech.resourceDomain, "basicmachines/miner/" + name));
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tile) {
        return new MTEQuarry(mName, mTextures);
    }

    @Override
    public String[] getDescription() {
        return GTSplit.splitLocalized(TOOLTIP);
    }

    @Override
    public void initDefaultModes(NBTTagCompound tag) {
        super.initDefaultModes(tag);
        setDirection(mMainFacing.getOpposite());
    }

    @Override
    public boolean willExplodeInRain() {
        return false;
    }

    @Override
    public boolean needsClientTick() {
        return true;
    }

    @Override
    public int rechargerSlotCount() {
        return 0;
    }

    @Override
    public int dechargerSlotCount() {
        return 0;
    }

    @Override
    public long getInputTier() {
        return VoltageIndex.MAX;
    }

    @Override
    public long maxEUInput() {
        return V[VoltageIndex.MAX];
    }

    @Override
    public long maxEUStore() {
        return maxEUInput();
    }

    @Override
    public long maxAmperesIn() {
        // Keep a single packet intact across tick boundaries, including while stalled.
        return getBaseMetaTileEntity() == null || getEUVar() == 0 ? 1 : 0;
    }

    public QuarryArea area() {
        return area;
    }

    public Phase phase() {
        return phase;
    }

    public int cursor() {
        return cursor;
    }

    @Override
    public int maxProgresstime() {
        return phase == Phase.SURVEY || phase == Phase.DONE ? 0 : PROGRESS_SCALE;
    }

    @Override
    public int getProgresstime() {
        if (maxProgresstime() == 0) return 0;
        int volume = area.volume(getBaseMetaTileEntity().getYCoord());
        int total = volume + 2 * area.frameLength();
        int completed = phase == Phase.RETRACT ? total - frame : frame + cursor;
        return (int) ((long) completed * PROGRESS_SCALE / total);
    }

    public int progressPercent() {
        return phase == Phase.DONE ? 100 : getProgresstime() / (PROGRESS_SCALE / 100);
    }

    public int frame() {
        return frame;
    }

    public boolean isOutputBlocked() {
        return outputBlocked;
    }

    public boolean isWaitingForChunk() {
        return waitingForChunk;
    }

    /** The highest voltage received so far decides, so a weaker packet never shrinks the area. */
    public int maxSide() {
        return QuarryArea.MAX_SIDE >> MAX_BOUNDS_TIER - boundsTier;
    }

    public void configure(int width, int length, int depth) {
        if (phase != Phase.SURVEY) return;
        area = new QuarryArea(Math.min(width, maxSide()), Math.min(length, maxSide()), depth, area.direction());
        changed();
    }

    public void rotate() {
        setDirection(
            area.direction()
                .getRotation(ForgeDirection.UP));
    }

    private void setDirection(ForgeDirection direction) {
        if (phase != Phase.SURVEY) return;
        area = new QuarryArea(area.width(), area.length(), area.depth(), direction);
        changed();
    }

    public void start() {
        if (phase != Phase.SURVEY) return;
        phase = Phase.DEPLOY;
        changed();
    }

    public void reset() {
        phase = Phase.SURVEY;
        cursor = frame = work = 0;
        headTarget = -1;
        outputBlocked = waitingForChunk = false;
        changed();
    }

    private void changed() {
        markDirty();
        renderDirty = true;
    }

    @Override
    public void onPostTick(IGregTechTileEntity tile, long tick) {
        if (tile.isClientSide()) return;
        int tier = Math.min(MAX_BOUNDS_TIER, GTUtility.getTier(getEUVar()) - 1);
        if (tier > boundsTier) {
            boundsTier = tier;
            changed();
        }
        boolean running = phase != Phase.SURVEY && phase != Phase.DONE
            && tile.isAllowedToWork()
            && (phase == Phase.RETRACT || getEUVar() > 0 || work >= BLOCK_WORK);
        if (running && (!outputBlocked && !waitingForChunk || tick % 20 == 0)) advance(tile);
        // Exports the drops, but also clears the active state because no recipe is running
        super.onPostTick(tile, tick);
        tile.setActive(running && !outputBlocked && !waitingForChunk && phase != Phase.DONE);
        if (renderDirty && tick % 4 == 0) {
            sendRenderDataToClient(this);
            renderDirty = false;
        }
    }

    private void advance(IGregTechTileEntity tile) {
        if (phase == Phase.RETRACT) {
            if (--frame == 0) phase = Phase.DONE;
            changed();
            return;
        }
        if (phase == Phase.DEPLOY) {
            setEUVar(0);
            if (++frame == area.frameLength()) phase = Phase.MINE;
            changed();
            return;
        }

        // Reserve the packet while searching. Charge only once per tick, even at MAX
        boolean charge = work < BLOCK_WORK;
        if (charge && headTarget == cursor) {
            chargeDrill();
            if (work < BLOCK_WORK) return;
            charge = false;
        }
        int start = cursor;
        boolean previouslyBlocked = outputBlocked || waitingForChunk;
        outputBlocked = waitingForChunk = false;
        int volume = area.volume(tile.getYCoord());
        World world = tile.getWorld();
        for (int scans = 0; scans < MAX_SCANS && cursor < volume; scans++) {
            int x = tile.getXCoord() + area.x(cursor);
            int y = area.y(cursor, tile.getYCoord());
            int z = tile.getZCoord() + area.z(cursor);
            if (!world.blockExists(x, y, z)) {
                waitingForChunk = true;
                break;
            }
            Block block = world.getBlock(x, y, z);
            if (canMine(world, block, x, y, z)) {
                if (headTarget != cursor) {
                    headTarget = cursor;
                    renderDirty = true;
                }
                if (charge) {
                    chargeDrill();
                    charge = false;
                }
                if (work < BLOCK_WORK) break;
                if (!excavate(tile, world, block, x, y, z)) {
                    outputBlocked = true;
                    break;
                }
                work -= BLOCK_WORK;
            }
            cursor++;
        }
        if (cursor == volume) {
            phase = Phase.RETRACT;
            renderDirty = true;
        }
        if (previouslyBlocked != (outputBlocked || waitingForChunk)) renderDirty = true;
        // Automatic output runs only after a change, so keep a full inventory trying to export
        if (cursor != start || renderDirty || outputBlocked) markDirty();
    }

    private static boolean canMine(World world, Block block, int x, int y, int z) {
        return !block.isAir(world, x, y, z) && !(block instanceof BlockLiquid)
            && !(block instanceof IFluidBlock)
            && !block.getMaterial()
                .isLiquid()
            && block.getBlockHardness(world, x, y, z) >= 0
            && !block.hasTileEntity(world.getBlockMetadata(x, y, z))
            && world.getTileEntity(x, y, z) == null;
    }

    private void chargeDrill() {
        // Four times the voltage halves the cycle time
        work += Math.min(MAX_BLOCKS * BLOCK_WORK, (int) Math.sqrt(getEUVar() * 2048L));
        setEUVar(0);
    }

    /** Returns false if the drops do not fit. Protected blocks are left in place and count as handled. */
    private boolean excavate(IGregTechTileEntity tile, World world, Block block, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        FakePlayer player = GTUtility.getFakePlayer(tile);
        // Fake players are cached by owner and keep the world they were last used in
        player.setWorld(world);
        player.setPosition(tile.getXCoord() + 0.5, tile.getYCoord(), tile.getZCoord() + 0.5);
        if (!GTUtility.eraseBlockByFakePlayer(player, x, y, z, true)) return true;
        if (world.getBlock(x, y, z) != block || world.getBlockMetadata(x, y, z) != meta) return true;
        List<ItemStack> drops = OreManager.mineBlock(world.rand, world, x, y, z, false, 0, true, false);
        ItemStack[] result = getAllOutputs();
        for (ItemStack drop : drops) {
            if (drop != null && !insert(result, drop)) return false;
        }
        if (world.getBlock(x, y, z) == block && world.getBlockMetadata(x, y, z) == meta
            && world.setBlockToAir(x, y, z)) {
            System.arraycopy(result, 0, mInventory, getOutputSlot(), SLOTS);
            tile.markDirty();
        }
        return true;
    }

    // Copy changed stacks so the full batch can be committed after successful removal
    private static boolean insert(ItemStack[] slots, ItemStack drop) {
        int left = drop.stackSize;
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            for (int i = 0; i < slots.length && left > 0; i++) {
                ItemStack stack = slots[i];
                if (pass == 0 ? stack == null || !GTUtility.areStacksEqual(stack, drop) : stack != null) continue;
                int count = stack == null ? 0 : stack.stackSize;
                int add = Math.min(left, Math.min(64, drop.getMaxStackSize()) - count);
                if (add <= 0) continue;
                slots[i] = drop.copy();
                slots[i].stackSize = count + add;
                left -= add;
            }
        }
        return left == 0;
    }

    @Override
    public void saveNBTData(NBTTagCompound tag) {
        super.saveNBTData(tag);
        tag.setInteger("boundsTier", boundsTier);
        tag.setInteger("width", area.width());
        tag.setInteger("length", area.length());
        tag.setInteger("depth", area.depth());
        tag.setInteger(
            "direction",
            area.direction()
                .ordinal());
        tag.setString("phase", phase.name());
        tag.setInteger("cursor", cursor);
        tag.setInteger("headTarget", headTarget);
        tag.setInteger("frame", frame);
        tag.setInteger("work", work);
    }

    @Override
    public void loadNBTData(NBTTagCompound tag) {
        super.loadNBTData(tag);
        if (!tag.hasKey("phase")) return;
        boundsTier = tag.getInteger("boundsTier");
        area = new QuarryArea(
            tag.getInteger("width"),
            tag.getInteger("length"),
            tag.getInteger("depth"),
            ForgeDirection.getOrientation(tag.getInteger("direction")));
        phase = Phase.valueOf(tag.getString("phase"));
        cursor = tag.getInteger("cursor");
        headTarget = tag.getInteger("headTarget");
        frame = tag.getInteger("frame");
        work = tag.getInteger("work");
    }

    private String statusKey() {
        if (phase != Phase.SURVEY && phase != Phase.DONE) {
            IGregTechTileEntity tile = getBaseMetaTileEntity();
            if (!tile.isAllowedToWork()) return "GT5U.gui.button.feature_disabled";
            if (outputBlocked) return "GT5U.gui.quarry.full";
            if (waitingForChunk) return "GT5U.gui.quarry.chunk";
            if (!tile.isActive() && phase != Phase.RETRACT) return "GT5U.gui.quarry.no_power";
        }
        return "GT5U.gui.quarry." + phase.name();
    }

    public IChatComponent statusText() {
        return new ChatComponentTranslation(
            "GT5U.gui.quarry.status",
            new ChatComponentTranslation(statusKey()),
            new ChatComponentTranslation(
                "GT5U.interface.coverTabs." + area.direction()
                    .name()
                    .toLowerCase(Locale.ROOT)));
    }

    @Override
    public void getInfoData(List<IChatComponent> info) {
        info.add(statusText());
        info.add(
            new ChatComponentTranslation(
                "GT5U.gui.quarry.progress",
                getBaseMetaTileEntity().getAverageElectricInput(),
                progressPercent()));
    }

    @Override
    public void getWailaNBTData(EntityPlayerMP player, TileEntity tile, NBTTagCompound tag, World world, int x, int y,
        int z) {
        super.getWailaNBTData(player, tile, tag, world, x, y, z);
        tag.setInteger("quarryProgress", progressPercent());
        tag.setLong("quarryInput", getBaseMetaTileEntity().getAverageElectricInput());
    }

    @Override
    public void getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor,
        IWailaConfigHandler config) {
        NBTTagCompound tag = accessor.getNBTData();
        tip.add(statusText().getUnformattedText());
        tip.add(
            StatCollector.translateToLocalFormatted(
                "GT5U.gui.quarry.progress",
                tag.getLong("quarryInput"),
                tag.getInteger("quarryProgress")));
        tip.add(
            StatCollector.translateToLocalFormatted(
                "GT5U.waila.machine.output",
                getFacingNameLocalized(tag.getInteger("outputFacingSingleBlock"))));
    }

    @Override
    protected boolean useMui2() {
        return true;
    }

    @Override
    public ModularPanel buildUI(PosGuiData data, PanelSyncManager sync, UISettings settings) {
        return new MTEQuarryGui(this, getUIProperties()).build(data, sync, settings);
    }

    @Override
    public void writeToStream(ByteBuf buffer) {
        super.writeToStream(buffer);
        encodeRenderData(buffer);
    }

    @Override
    public void readFromStream(ByteBuf buffer) {
        super.readFromStream(buffer);
        updateRender(buffer.readInt(), buffer.readInt(), buffer.readInt());
    }

    @Override
    public void encodeRenderData(ByteBuf buffer) {
        buffer.writeInt(
            area.width() | area.length() << 9
                | area.depth() << 18
                | area.direction()
                    .ordinal() << 27);
        buffer.writeInt(
            phase.ordinal() | (outputBlocked ? 16 : 0) | (waitingForChunk ? 32 : 0) | boundsTier << 6 | frame << 8);
        // Park above the first cell until the scanner finds a block
        buffer.writeInt(Math.max(0, headTarget));
    }

    @Override
    public void decodeRenderData(ByteArrayDataInput input) {
        updateRender(input.readInt(), input.readInt(), input.readInt());
    }

    private void updateRender(int dimensions, int state, int target) {
        area = new QuarryArea(
            dimensions & 511,
            dimensions >> 9 & 511,
            dimensions >> 18 & 511,
            ForgeDirection.getOrientation(dimensions >>> 27));
        phase = Phase.values()[state & 15];
        outputBlocked = (state & 16) != 0;
        waitingForChunk = (state & 32) != 0;
        boundsTier = state >> 6 & 3;
        frame = state >>> 8;
        if (headTarget != target) {
            previousTarget = Math.max(0, headTarget);
            IGregTechTileEntity tile = getBaseMetaTileEntity();
            if (tile != null) lastMove = tile.getTimer();
            headTarget = target;
        }
    }

    @Override
    public void renderTESR(double x, double y, double z, float partialTick) {
        if (phase == Phase.DONE) return;
        IGregTechTileEntity tile = getBaseMetaTileEntity();
        if (tile == null) return;
        float fraction = Math.min(1, (tile.getTimer() - lastMove + partialTick) / 4f);
        QuarryRenderer
            .render(x, y, z, tile.getYCoord(), area, phase, frame, previousTarget, Math.max(0, headTarget), fraction);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox(int x, int y, int z) {
        int radius = Math.max(area.width(), area.length()) + 2;
        return AxisAlignedBB.getBoundingBox(x - radius, y - area.depth(), z - radius, x + radius, y + 5, z + radius);
    }

    @Override
    public double getMaxRenderDistanceSquared() {
        // Large pits stay visible from their far side
        double range = 128 + Math.max(area.width(), area.length());
        return range * range;
    }
}
