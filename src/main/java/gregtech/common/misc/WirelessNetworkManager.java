package gregtech.common.misc;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.teams.Team;
import com.gtnewhorizon.gtnhlib.teams.TeamManager;
import com.gtnewhorizon.gtnhlib.util.ServerPlayerUtils;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.GTLoggers;
import gregtech.api.interfaces.metatileentity.IWirelessHatch;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

public class WirelessNetworkManager {

    private final Long2ObjectMap<List<IWirelessHatch>> hatchesByInterval = new Long2ObjectOpenHashMap<>();
    private long tick = 0;

    public WirelessNetworkManager() {}

    /**
     * Makes sure the player has a team, which holds their wireless network.
     */
    public static void strongCheckOrAddUser(UUID user_uuid) {
        getTeam(user_uuid);
    }

    /**
     * The player's team, made for them if they don't have one yet. GTNHLib only makes a team when a player logs in, so
     * an owner who hasn't joined since teams came in has none while their machines keep running. Teams belong to the
     * server, so only call this there.
     */
    @Nullable
    private static Team getTeam(@Nullable UUID user_uuid) {
        if (user_uuid == null) return null;
        String name = ServerPlayerUtils.getPlayerName(user_uuid);
        return TeamManager.getOrCreateTeam(name != null ? name : user_uuid.toString(), user_uuid);
    }

    // ------------------------------------------------------------------------------------
    // region Wireless Energy
    // ------------------------------------------------------------------------------------

    // Ticks between energy additions to the hatch. For a dynamo this is how many ticks between energy being consumed
    // and added to the global energy map.
    public static final long TICKS_BETWEEN_ENERGY_ADDITION = 100L * 20L;

    // Total number of energy additions this multi can store before it is full.
    public static final long NUMBER_OF_ENERGY_ADDITIONS = 4L;

    /**
     * Add EU to a user's team global energy. Enter a negative number to subtract from it.
     * If the value goes below {@code 0} it will return {@code false} and not perform the operation.
     * {@link BigInteger BigIntegers} have much slower operations than longs/ints.
     * You should call these methods as infrequently as possible and bulk store values to add to the global map.
     */
    public static boolean addEUToGlobalEnergyMap(UUID user_uuid, BigInteger EU) {
        Team team = getTeam(user_uuid);
        if (team == null) return false;
        var data = (WirelessTeamData) team.getData(WirelessTeamData.DATA_KEY);
        // this should never happen unless the data is unregistered!
        if (data == null) return false;

        // Get the teams' total energy stored. If they have none, the default team data's value 0 is returned.
        BigInteger totalEU = data.wirelessEnergy;
        totalEU = totalEU.add(EU);

        // If there is sufficient EU then complete the operation and return true.
        if (totalEU.signum() >= 0) {
            data.wirelessEnergy = totalEU;
            team.markDirty();
            return true;
        }

        // There is insufficient EU so cancel the operation and return false.
        return false;
    }

    public static boolean addEUToGlobalEnergyMap(UUID user_uuid, long EU) {
        return addEUToGlobalEnergyMap(user_uuid, BigInteger.valueOf(EU));
    }

    public static boolean addEUToGlobalEnergyMap(UUID user_uuid, int EU) {
        return addEUToGlobalEnergyMap(user_uuid, BigInteger.valueOf(EU));
    }

    public static long totalStorage(long tier_eu_per_tick) {
        return tier_eu_per_tick * TICKS_BETWEEN_ENERGY_ADDITION * NUMBER_OF_ENERGY_ADDITIONS;
    }

    /**
     * Get the EU of a team, any member UUID can be used. Will fetch the team for you.
     */
    public static BigInteger getUserEU(UUID user_uuid) {
        Team team = getTeam(user_uuid);
        if (team == null) return BigInteger.ZERO;
        var data = (WirelessTeamData) team.getData(WirelessTeamData.DATA_KEY);
        // this should never happen unless the data is unregistered!
        if (data == null) return BigInteger.ZERO;
        return data.wirelessEnergy;
    }

    /**
     * This overwrites the EU in the network. Only use this if you are absolutely sure you know what you are doing.
     * Any member UUID can be used, will fetch the team for you.
     */
    public static void setUserEU(UUID user_uuid, BigInteger EU) {
        Team team = getTeam(user_uuid);
        if (team == null) return;
        var data = (WirelessTeamData) team.getData(WirelessTeamData.DATA_KEY);
        // this should never happen unless the data is unregistered!
        if (data == null) return;
        data.wirelessEnergy = EU;
        team.markDirty();
    }

    /**
     * Do not use this unless you are 100% certain you know what you are doing.
     */
    public static void clearGlobalEnergyInformationMaps() {
        TeamManager.getTeamMap()
            .forEach((_teamUuid, team) -> {
                var data = (WirelessTeamData) team.getData(WirelessTeamData.DATA_KEY);
                data.wirelessEnergy = BigInteger.ZERO;
                team.markDirty();
            });
    }

    public void addHatch(IWirelessHatch hatch) {
        final long interval = hatch.getTicksBetweenEnergyAddition();
        if (interval < 1) {
            throw new AssertionError(
                hatch.getClass()
                    .getName() + ".getTicksBetweenEnergyAddition() returned "
                    + interval
                    + ", expected greater than zero");
        }

        hatchesByInterval.computeIfAbsent(interval, _ -> new ArrayList<>())
            .add(hatch);
    }

    // endregion

    public static UUID processInitialSettings(final IGregTechTileEntity machine) {
        // UUID and username of the owner.
        final UUID UUID = machine.getOwnerUuid();

        strongCheckOrAddUser(UUID);
        return UUID;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) return;
        tick++;
        // This is set up in a way to be as optimized as possible.
        // If a user has a relatively plentiful energy network, it should make no difference to them.
        // Minimizing the number of operations on BigInteger is essential.
        for (Long2ObjectMap.Entry<List<IWirelessHatch>> intervalHatches : Long2ObjectMaps
            .fastIterable(hatchesByInterval)) {
            if (tick % intervalHatches.getLongKey() != 0L) continue;
            Iterator<IWirelessHatch> it = intervalHatches.getValue()
                .iterator();
            while (it.hasNext()) {
                IWirelessHatch hatch = it.next();
                if (!hatch.isValid()) {
                    it.remove();
                    continue;
                }
                hatch.transferEnergy();
            }
        }
    }

}
