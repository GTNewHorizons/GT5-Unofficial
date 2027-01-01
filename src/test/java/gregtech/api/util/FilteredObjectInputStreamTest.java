package gregtech.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.UUID;

import org.junit.jupiter.api.Test;

public class FilteredObjectInputStreamTest {

    private static int probesRead;

    private static class Probe implements Serializable {

        private static final long serialVersionUID = 1L;

        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            in.defaultReadObject();
            probesRead++;
        }
    }

    private static byte[] write(Object data) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(data);
        }
        return bytes.toByteArray();
    }

    private static Object readEnergyMap(byte[] bytes) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new FilteredObjectInputStream(
            new ByteArrayInputStream(bytes),
            HashMap.class,
            UUID.class,
            BigInteger.class,
            Number.class,
            byte[].class)) {
            return in.readObject();
        }
    }

    @Test
    void readsWirelessEnergyMap() throws Exception {
        HashMap<UUID, BigInteger> energy = new HashMap<>(100, 0.9f);
        energy.put(UUID.randomUUID(), BigInteger.ZERO);
        energy.put(
            UUID.randomUUID(),
            BigInteger.valueOf(Long.MAX_VALUE)
                .pow(3));
        energy.put(UUID.randomUUID(), BigInteger.valueOf(-42));

        assertEquals(energy, readEnergyMap(write(energy)));
    }

    @Test
    void readsMapWithStringKeys() throws Exception {
        HashMap<String, String> teams = new HashMap<>();
        teams.put(
            UUID.randomUUID()
                .toString(),
            UUID.randomUUID()
                .toString());

        try (ObjectInputStream in = new FilteredObjectInputStream(
            new ByteArrayInputStream(write(teams)),
            HashMap.class)) {
            assertEquals(teams, in.readObject());
        }
    }

    @Test
    void refusesOtherClassBeforeReadingIt() throws Exception {
        probesRead = 0;
        byte[] bytes = write(new Probe());

        assertThrows(InvalidClassException.class, () -> readEnergyMap(bytes));
        assertEquals(0, probesRead);
    }

    @Test
    void refusesOtherClassInsideMap() throws Exception {
        probesRead = 0;
        HashMap<Object, Object> map = new HashMap<>();
        map.put(UUID.randomUUID(), new Probe());
        map.put("list", new ArrayList<>());
        byte[] bytes = write(map);

        assertThrows(InvalidClassException.class, () -> readEnergyMap(bytes));
        assertEquals(0, probesRead);
    }
}
