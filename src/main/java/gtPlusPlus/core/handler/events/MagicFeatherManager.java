package gtPlusPlus.core.handler.events;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import cpw.mods.fml.relauncher.Side;
import gtPlusPlus.core.item.general.ItemMagicFeather;

/** Server-side flight state of the players carrying an {@link ItemMagicFeather}. */
public class MagicFeatherManager {

    private final Map<UUID, MagicFeatherData> playerData = new HashMap<>();
    private final Map<UUID, Set<TileEntityBeacon>> beaconsInRange = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.side != Side.SERVER || event.phase != Phase.END) {
            return;
        }
        final EntityPlayer player = event.player;
        final UUID playerId = player.getUniqueID();
        if (!hasItem(player)) {
            // Landing can take several ticks, so the player stays tracked until flight is really gone
            if (playerData.containsKey(playerId) && revokeFlight(player)) {
                removePlayer(player);
            }
            return;
        }
        final Set<TileEntityBeacon> beacons = beaconsInRange.get(playerId);
        if (beacons != null) {
            beacons.removeIf(
                beacon -> beacon.isInvalid() || beacon.getWorldObj() != player.worldObj || !isInRange(player, beacon));
        }
        final MagicFeatherData data = playerData.computeIfAbsent(playerId, k -> new MagicFeatherData());
        // Override other flight methods since you are literally holding this item in your own inventory.
        // You have sent your consent.
        setMayFly(player, player.capabilities.isCreativeMode || data.checkBeaconInRange(player));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDeath(LivingDeathEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj == null || player.worldObj.isRemote)
            return;
        removePlayer(player);
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        // The client recreates its player with default abilities, while the server player keeps its own
        if (playerData.containsKey(event.player.getUniqueID())) {
            event.player.sendPlayerAbilities();
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        final EntityPlayer player = event.player;
        // The abilities are saved right after this event, so a player still landing would log back in able to fly
        if (playerData.containsKey(player.getUniqueID()) && !hasItem(player) && !player.capabilities.isCreativeMode) {
            player.capabilities.isFlying = false;
            player.capabilities.allowFlying = false;
        }
        removePlayer(player);
    }

    public void clear() {
        playerData.clear();
        beaconsInRange.clear();
    }

    private void removePlayer(EntityPlayer player) {
        final UUID playerId = player.getUniqueID();
        playerData.remove(playerId);
        beaconsInRange.remove(playerId);
    }

    private boolean isInBeaconRange(EntityPlayer player) {
        final World world = player.getEntityWorld();
        if (world.isRemote) {
            return false;
        }
        final Set<TileEntityBeacon> beacons = beaconsInRange
            .computeIfAbsent(player.getUniqueID(), k -> new HashSet<>());
        final int chunkXlo = (int) (player.posX - 50) >> 4, chunkXhi = (int) (player.posX + 50) >> 4,
            chunkZlo = (int) (player.posZ - 50) >> 4, chunkZhi = (int) (player.posZ + 50) >> 4;
        for (int chunkX = chunkXlo; chunkX <= chunkXhi; chunkX++) {
            for (int chunkZ = chunkZlo; chunkZ <= chunkZhi; chunkZ++) {
                if (!world.getChunkProvider()
                    .chunkExists(chunkX, chunkZ)) continue;
                findSuitableBeacon(
                    player,
                    world.getChunkFromChunkCoords(chunkX, chunkZ).chunkTileEntityMap.values(),
                    beacons);
            }
        }
        return !beacons.isEmpty();
    }

    private static void findSuitableBeacon(EntityPlayer player, Collection<TileEntity> tileEntities,
        Set<TileEntityBeacon> beacons) {
        for (final TileEntity tileEntity : tileEntities) {
            if (tileEntity instanceof TileEntityBeacon beacon && isInRange(player, beacon)) {
                beacons.add(beacon);
            }
        }
    }

    private static boolean isInRange(EntityPlayer player, TileEntityBeacon beacon) {
        final int level = beacon.getLevels();
        if (level == 0) {
            return false;
        }
        final int radius = level * 10 + 10;
        return Math.abs(player.posX - beacon.xCoord) <= radius && Math.abs(player.posZ - beacon.zCoord) <= radius;
    }

    /** @return true once the player can no longer fly because of the feather */
    private static boolean revokeFlight(EntityPlayer player) {
        if (player.capabilities.isCreativeMode) {
            return true;
        }
        setMayFly(player, false);
        return !player.capabilities.allowFlying;
    }

    private static void setMayFly(EntityPlayer player, boolean mayFly) {
        if (player.capabilities.allowFlying == mayFly) {
            return;
        }
        if (!mayFly) {
            // force the player on the ground then remove ability to fly
            // this prevent crashing the the ground and dying
            // when you accidentally get out of the beacon range
            player.capabilities.isFlying = false;
            if (player.onGround && player.fallDistance < 1F) {
                player.capabilities.allowFlying = false;
            }
        } else {
            player.capabilities.allowFlying = true;
        }
        player.sendPlayerAbilities();
    }

    private static boolean hasItem(EntityPlayer player) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            final ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() instanceof ItemMagicFeather) {
                return true;
            }
        }
        return false;
    }

    private class MagicFeatherData {

        private int checkTick = 0;
        private boolean beaconInRangeCache;

        private boolean checkBeaconInRange(EntityPlayer player) {
            if (checkTick++ % 40 != 0) {
                return beaconInRangeCache;
            }
            beaconInRangeCache = isInBeaconRange(player);
            return beaconInRangeCache;
        }
    }
}
