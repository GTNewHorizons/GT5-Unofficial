package detrav.items.behaviours;

import static detrav.items.DetravMetaGeneratedTool01.MODE_ALL_ORES;
import static detrav.items.DetravMetaGeneratedTool01.MODE_BIG_ORES;
import static detrav.items.DetravMetaGeneratedTool01.MODE_FLUIDS;
import static gregtech.api.enums.Mods.VisualProspecting;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Future;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fluids.FluidStack;

import com.google.common.collect.MapMaker;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluid;
import com.gtnewhorizon.gtnhlib.chat.customcomponents.ChatComponentFluidName;
import com.sinthoras.visualprospecting.VisualProspecting_API;

import detrav.items.DetravMetaGeneratedTool01;
import detrav.net.DetravNetwork;
import detrav.net.ProspectingPacket;
import gregtech.GTMod;
import gregtech.api.items.MetaBaseItem;
import gregtech.api.task.CooperativeScheduler;
import gregtech.common.UndergroundOil;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;
import gregtech.common.pollution.Pollution;

/**
 * Created by wital_000 on 19.03.2016.
 */
public class BehaviourDetravToolElectricProspector extends BehaviourDetravToolProspector {

    private final Map<UUID, Future<?>> PENDING_SCANS = new MapMaker().weakValues()
        .makeMap();

    public BehaviourDetravToolElectricProspector(int aCosts) {
        super(aCosts);
    }

    /** Returns the scan radius in chunks around the player's chunk for the given scanner. */
    public static int getScanRadius(MetaBaseItem aItem, ItemStack aStack) {
        return aItem.getHarvestLevel(aStack, "");
    }

    /** Returns the side length in chunks of the square area scanned with the given radius. */
    public static int getScanDiameter(int radius) {
        return 2 * radius + 1;
    }

    @Override
    public ItemStack onItemRightClick(MetaBaseItem aItem, ItemStack aStack, World aWorld, EntityPlayer aPlayer) {
        if (!aWorld.isRemote) {
            Future<?> scan = PENDING_SCANS.remove(aPlayer.getUniqueID());

            if (scan != null && !scan.isDone()) {
                scan.cancel(true);
                aPlayer.addChatMessage(new ChatComponentTranslation("detrav.scanner.chat.cancel"));
            }

            if (aPlayer.isSneaking()) {
                int data = DetravMetaGeneratedTool01.INSTANCE.getToolGTDetravData(aStack)
                    .intValue();

                data++;
                if (data > 3) data = 0;
                aPlayer.addChatMessage(new ChatComponentTranslation("detrav.scanner.mode." + data));

                DetravMetaGeneratedTool01.INSTANCE.setToolGTDetravData(aStack, data);
                return super.onItemRightClick(aItem, aStack, aWorld, aPlayer);
            }

            int data = DetravMetaGeneratedTool01.INSTANCE.getToolGTDetravData(aStack)
                .intValue();

            final int cX = ((int) aPlayer.posX) >> 4;
            final int cZ = ((int) aPlayer.posZ) >> 4;
            final List<Chunk> chunks = new ArrayList<>();
            aPlayer.addChatMessage(new ChatComponentTranslation("detrav.scanner.chat.scanning"));

            final int radius = getScanRadius(aItem, aStack);

            for (int i = -radius; i <= radius; i++) {
                for (int j = -radius; j <= radius; j++) {
                    chunks.add(aWorld.getChunkFromChunkCoords(cX + i, cZ + j));
                }
            }

            final DetravMetaGeneratedTool01 tool = (DetravMetaGeneratedTool01) aItem;
            if (!aPlayer.capabilities.isCreativeMode) tool.doDamage(aStack, (long) this.mCosts * chunks.size());

            final ProspectingPacket packet = new ProspectingPacket(
                cX,
                cZ,
                (int) aPlayer.posX,
                (int) aPlayer.posZ,
                radius,
                data);

            final CooperativeScheduler scheduler = GTMod.proxy.getCooperativeScheduler();
            Future<?> task = scheduler.schedule(ctx -> {
                while (!ctx.shouldYield()) {
                    if (chunks.isEmpty()) {
                        ctx.stop(null);
                        break;
                    }

                    Chunk c = chunks.remove(chunks.size() - 1);

                    switch (data) {
                        case MODE_BIG_ORES, MODE_ALL_ORES -> {
                            for (int x = 0; x < 16; x++) {
                                for (int z = 0; z < 16; z++) {
                                    final int height = c.getHeightValue(x, z);

                                    for (int y = 1; y < height; y++) {
                                        Block block = c.getBlock(x, y, z);
                                        int meta = c.getBlockMetadata(x, y, z);

                                        try (OreInfo<?> info = OreManager.getOreInfo(block, meta)) {
                                            if (info == null || !info.isNatural) continue;
                                            if (data != MODE_ALL_ORES && info.isSmall) continue;

                                            packet.addBlock(c.xPosition * 16 + x, y, c.zPosition * 16 + z, block, meta);
                                        }
                                    }
                                }
                            }
                        }
                        case MODE_FLUIDS -> {
                            FluidStack fluid = UndergroundOil.undergroundOil(c, -1);

                            packet.addFluid(c.xPosition, c.zPosition, fluid);
                        }
                        case DetravMetaGeneratedTool01.MODE_POLLUTION -> {
                            int pollution = Pollution.getPollution(c);

                            packet.addPollution(c.xPosition, c.zPosition, pollution);
                        }
                    }
                }
            })
                .onFinished(x -> {
                    PENDING_SCANS.remove(aPlayer.getUniqueID());

                    DetravNetwork.INSTANCE.sendToPlayer(packet, (EntityPlayerMP) aPlayer);

                    if (VisualProspecting.isModLoaded()) {
                        if (data == MODE_BIG_ORES || data == MODE_ALL_ORES) {
                            VisualProspecting_API.LogicalServer.sendProspectionResultsToClient(
                                (EntityPlayerMP) aPlayer,
                                VisualProspecting_API.LogicalServer.prospectOreVeinsWithinRadius(
                                    aWorld.provider.dimensionId,
                                    (int) aPlayer.posX,
                                    (int) aPlayer.posZ,
                                    radius * 16),
                                new ArrayList<>());
                        } else if (data == MODE_FLUIDS) {
                            VisualProspecting_API.LogicalServer.sendProspectionResultsToClient(
                                (EntityPlayerMP) aPlayer,
                                new ArrayList<>(),
                                VisualProspecting_API.LogicalServer.prospectUndergroundFluidsWithingRadius(
                                    aWorld,
                                    (int) aPlayer.posX,
                                    (int) aPlayer.posZ,
                                    radius * 16));
                        }
                    }
                });

            PENDING_SCANS.put(aPlayer.getUniqueID(), task);
        } else {
            // This tells minecraft that the item was used.
            return aStack.copy();
        }
        return super.onItemRightClick(aItem, aStack, aWorld, aPlayer);
    }

    @Override
    void addChatMassageByValue(EntityPlayer aPlayer, int value, IChatComponent name) {
        aPlayer.addChatMessage(amountMessage(value, name));
    }

    /** Builds the "Found <name> <amount>" chat line. */
    private static IChatComponent amountMessage(int value, IChatComponent name) {
        if (value < 0) return new ChatComponentTranslation("detrav.scanner.found.texts.6", name);
        if (value < 1) return new ChatComponentTranslation("detrav.scanner.found.texts.6", "");
        return new ChatComponentTranslation("detrav.scanner.found.texts.6", name).appendText(" " + value);
    }

    private void sendFluidAmount(EntityPlayer aPlayer, FluidStack fluid) {
        if (fluid.amount < 1) {
            addChatMassageByValue(aPlayer, fluid.amount, fluidName(fluid));
            return;
        }
        aPlayer.addChatMessage(
            new ChatComponentTranslation(
                "detrav.scanner.found.fluid_per_operation",
                fluidName(fluid),
                new ChatComponentFluid(UndergroundOil.toAmountPerOperation(fluid.amount))));
    }

    /** Returns the fluid name in brackets, localized on the client like ChatComponentItemName. */
    private static IChatComponent fluidName(FluidStack fluid) {
        return new ChatComponentText("[").appendSibling(new ChatComponentFluidName(fluid))
            .appendText("]");
    }

    @Override
    public boolean onItemUse(MetaBaseItem aItem, ItemStack aStack, EntityPlayer aPlayer, World aWorld, int aX, int aY,
        int aZ, int aSide, float hitX, float hitY, float hitZ) {
        long data = DetravMetaGeneratedTool01.INSTANCE.getToolGTDetravData(aStack);
        if (data < 2) {
            if (aWorld.getBlock(aX, aY, aZ) == Blocks.bedrock) {
                if (!aWorld.isRemote) {
                    FluidStack fStack = UndergroundOil.undergroundOil(aWorld.getChunkFromBlockCoords(aX, aZ), -1);
                    sendFluidAmount(aPlayer, fStack);
                    if (!aPlayer.capabilities.isCreativeMode)
                        ((DetravMetaGeneratedTool01) aItem).doDamage(aStack, this.mCosts);
                }
            } else {
                if (!aWorld.isRemote) {
                    prospectSingleChunk(aItem, aStack, aPlayer, aWorld, aX, aY, aZ);
                }
            }
            return true;
        }
        if (data < 3) if (!aWorld.isRemote) {
            FluidStack fStack = UndergroundOil.undergroundOil(aWorld.getChunkFromBlockCoords(aX, aZ), -1);
            sendFluidAmount(aPlayer, fStack);
            if (!aPlayer.capabilities.isCreativeMode) ((DetravMetaGeneratedTool01) aItem).doDamage(aStack, this.mCosts);
            return true;
        }
        if (!aWorld.isRemote) {
            addChatMassageByValue(
                aPlayer,
                getPollution(aWorld, aX, aZ),
                new ChatComponentTranslation("gui.detrav.scanner.pollution"));
        }
        return true;
    }

}
