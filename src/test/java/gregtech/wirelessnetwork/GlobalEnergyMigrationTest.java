package gregtech.wirelessnetwork;

import static gregtech.common.misc.WirelessNetworkManager.getUserEU;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.gtnewhorizon.gtnhlib.teams.Team;
import com.gtnewhorizon.gtnhlib.teams.TeamDataRegistry;
import com.gtnewhorizon.gtnhlib.teams.TeamManager;

import gregtech.common.misc.GlobalEnergyWorldSavedData;
import gregtech.common.misc.WirelessTeamData;

class GlobalEnergyMigrationTest {

    private static final String ENERGY_TAG = "GregTech_GlobalEnergy_MapNBTTag";
    private static final String DEPRECATED_TAG = "deprecated";

    @BeforeAll
    static void registerWirelessTeamData() {
        if (!TeamDataRegistry.getRegisteredKeys()
            .contains(WirelessTeamData.DATA_KEY))
            TeamDataRegistry.register(WirelessTeamData.DATA_KEY, WirelessTeamData::new);
    }

    /** What 2.9 writes: a serialized map of network leader to EU. */
    private static NBTTagCompound oldSave(Map<Object, Object> energy) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(bytes)) {
            stream.writeObject(new HashMap<>(energy));
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByteArray(ENERGY_TAG, bytes.toByteArray());
        return tag;
    }

    private static GlobalEnergyWorldSavedData load(NBTTagCompound tag) {
        GlobalEnergyWorldSavedData data = new GlobalEnergyWorldSavedData();
        data.readFromNBT(tag);
        return data;
    }

    @Test
    void ownersSharingATeamKeepTheSumOfTheirEU() throws IOException {
        Map<Object, Object> energy = new HashMap<>();
        BigInteger sum = BigInteger.ZERO;
        UUID first = UUID.randomUUID();
        Team team = TeamManager.createTeam("Shared", first);
        for (int i = 0; i < 20; i++) {
            UUID owner = i == 0 ? first : UUID.randomUUID();
            team.addMember(owner);
            // every other owner never used their own network
            BigInteger eu = i % 2 == 0 ? BigInteger.TEN.pow(i) : BigInteger.ZERO;
            energy.put(owner, eu);
            sum = sum.add(eu);
        }
        load(oldSave(energy));
        assertEquals(sum, getUserEU(first));
    }

    @Test
    void ownersWithoutATeamGetOne() throws IOException {
        UUID owner = UUID.randomUUID();
        BigInteger eu = BigInteger.TEN.pow(40);
        load(oldSave(Map.of(owner, eu)));
        assertEquals(eu, getUserEU(owner));
    }

    @Test
    void badEntriesDontStopTheRest() throws IOException {
        UUID owner = UUID.randomUUID();
        UUID stringOwner = UUID.randomUUID();
        Map<Object, Object> energy = new HashMap<>();
        energy.put(null, BigInteger.ONE);
        energy.put("not a uuid", BigInteger.ONE);
        energy.put(UUID.randomUUID(), null);
        energy.put(UUID.randomUUID(), BigInteger.ONE.negate());
        energy.put(owner, BigInteger.TEN);
        energy.put(stringOwner.toString(), BigInteger.TWO);
        load(oldSave(energy));
        assertEquals(BigInteger.TEN, getUserEU(owner));
        assertEquals(BigInteger.TWO, getUserEU(stringOwner));
    }

    @Test
    void migratedSavesAreLeftAlone() throws IOException {
        UUID owner = UUID.randomUUID();
        NBTTagCompound tag = oldSave(Map.of(owner, BigInteger.TEN));
        tag.setBoolean(DEPRECATED_TAG, true);
        load(tag);
        assertEquals(BigInteger.ZERO, getUserEU(owner));
    }

    @Test
    void oldDataIsKeptUntilTheTeamsAreSaved() throws IOException {
        NBTTagCompound old = oldSave(Map.of(UUID.randomUUID(), BigInteger.TEN));
        NBTTagCompound saved = new NBTTagCompound();
        load(old).writeToNBT(saved);
        assertFalse(saved.hasKey(DEPRECATED_TAG));
        assertArrayEquals(old.getByteArray(ENERGY_TAG), saved.getByteArray(ENERGY_TAG));
    }

    @Test
    void unreadableDataIsKept() {
        NBTTagCompound old = new NBTTagCompound();
        old.setByteArray(ENERGY_TAG, new byte[] { 1, 2, 3 });
        NBTTagCompound saved = new NBTTagCompound();
        load(old).writeToNBT(saved);
        assertFalse(saved.hasKey(DEPRECATED_TAG));
        assertArrayEquals(old.getByteArray(ENERGY_TAG), saved.getByteArray(ENERGY_TAG));
    }

    @Test
    void newWorldsHaveNothingToMigrate() {
        NBTTagCompound saved = new NBTTagCompound();
        new GlobalEnergyWorldSavedData().writeToNBT(saved);
        assertTrue(saved.getBoolean(DEPRECATED_TAG));
    }
}
