package gregtech.api.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.util.List;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;

import org.junit.jupiter.api.Test;

import com.google.common.io.ByteStreams;

import gregtech.api.util.ClientWeatherShields;
import gregtech.api.util.WeatherShieldField;
import gregtech.api.util.WeatherShieldField.Area;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

class GTPacketWeatherShieldsTest {

    private static World client(int dimension) {
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = dimension;
        World world = mock(
            World.class,
            withSettings().useConstructor(null, "client", provider, mock(WorldSettings.class), null));
        world.isRemote = true;
        return world;
    }

    private static void send(World client, List<Area> areas) {
        ByteBuf buffer = Unpooled.buffer();
        try {
            new GTPacketWeatherShields(-5, areas).encode(buffer);
            byte[] data = new byte[buffer.readableBytes()];
            buffer.readBytes(data);
            new GTPacketWeatherShields().decode(ByteStreams.newDataInput(data))
                .process(client);
        } finally {
            buffer.release();
        }
    }

    @Test
    void rainStopsAtHighestDomeAndNeverResumesBelowIt() {
        World server = mock(World.class);
        World client = client(-5);
        var low = new WeatherShieldField(0, 64, 0, 1, false);
        var high = new WeatherShieldField(0, 99, 0, 1, false);
        low.register(server);
        high.register(server);
        send(client, WeatherShieldField.nearby(server, 0, 0));
        for (World world : List.of(server, client)) {
            assertTrue(WeatherShieldField.protects(world, 0, 115, 0));
            assertFalse(WeatherShieldField.protects(world, 0, 116, 0));
            assertFalse(WeatherShieldField.protects(world, 16, 115, 0));
            assertTrue(WeatherShieldField.protects(world, 16, -500, 0));
            assertFalse(WeatherShieldField.protects(world, 17, -500, 0));
        }
        assertEquals(116, ClientWeatherShields.rainFloor(client, 0, 0, 20));
        assertEquals(140, ClientWeatherShields.rainFloor(client, 0, 0, 140));
        assertEquals(140, ClientWeatherShields.splashHeight(client, 0, 0, 140));
        assertEquals(Integer.MAX_VALUE, ClientWeatherShields.splashHeight(client, 0, 0, 20));
        high.remove(server);
        send(client, WeatherShieldField.nearby(server, 0, 0));
        assertEquals(81, ClientWeatherShields.rainFloor(client, 0, 0, 20));
        ClientWeatherShields.clear(client);
    }

    @Test
    void synchronizesDistantShieldAndInvalidatesStationaryCamera() {
        World server = mock(World.class);
        World client = client(-5);
        var field = new WeatherShieldField(-256, 0, 30, 5, true);
        field.register(server);
        assertTrue(
            WeatherShieldField.nearby(server, 500, 30)
                .isEmpty());
        List<Area> areas = WeatherShieldField.nearby(server, 0, 30);
        assertEquals(List.of(new Area(-256, 0, 30, 256)), areas);
        send(client, areas);
        int revision = ClientWeatherShields.revision();
        assertTrue(WeatherShieldField.protects(client, 0, 0, 30));
        assertFalse(WeatherShieldField.protects(client, 1, 0, 30));
        send(client, areas);
        assertEquals(revision, ClientWeatherShields.revision());
        field.tick(server, 0, false);
        send(client, WeatherShieldField.nearby(server, -250, 30));
        assertEquals(revision + 1, ClientWeatherShields.revision());
        assertFalse(WeatherShieldField.protects(client, 0, 0, 30));
        assertTrue(WeatherShieldField.protects(client, -256, 0, 30));
        field.remove(server);
        send(client, WeatherShieldField.nearby(server, -250, 30));
        assertFalse(WeatherShieldField.protects(client, -256, 0, 30));
        ClientWeatherShields.clear(client);
    }

    @Test
    void disabledPreviewShowsBothLimitsWithoutProtectingTheCenter() {
        World server = mock(World.class);
        World client = client(-5);
        var field = new WeatherShieldField(3, 0, -9, 5, false);
        field.register(server);
        field.setDisplayState(false, true);
        send(client, WeatherShieldField.nearby(server, 259, -9));
        assertEquals(List.of(new Area(3, 0, -9, 0, 64)), ClientWeatherShields.areas(client));
        assertFalse(WeatherShieldField.protects(server, 3, 0, -9));
        assertFalse(WeatherShieldField.protects(client, 3, 0, -9));
        field.setDisplayState(true, false);
        send(client, WeatherShieldField.nearby(server, 3, -9));
        assertEquals(List.of(new Area(3, 0, -9, 64)), ClientWeatherShields.areas(client));
        assertTrue(WeatherShieldField.protects(client, 3, 0, -9));
        ClientWeatherShields.clear(client);
    }

    @Test
    void observersOnOppositeEdgesReceiveIndependentSnapshots() {
        World server = mock(World.class);
        var shared = new WeatherShieldField(0, 0, 0, 5, true);
        var west = new WeatherShieldField(-256, 0, 0, 1, false);
        shared.register(server);
        west.register(server);
        List<Area> left = WeatherShieldField.nearby(server, -256, 0);
        List<Area> right = WeatherShieldField.nearby(server, 256, 0);
        assertEquals(2, left.size());
        assertTrue(left.containsAll(right));
        assertEquals(List.of(new Area(0, 0, 0, 256)), right);
        shared.tick(server, 0, false);
        assertEquals(List.of(new Area(-256, 0, 0, 16)), WeatherShieldField.nearby(server, -256, 0));
        assertTrue(
            WeatherShieldField.nearby(server, 256, 0)
                .isEmpty());
        assertEquals(
            256,
            right.get(0)
                .radius());
    }

    @Test
    void ignoresWrongDimensionAndClearsOnUnload() {
        World client = client(-5);
        World other = client(7);
        var areas = List.of(new Area(3, 0, -9, 16));
        send(client, areas);
        send(other, areas);
        assertFalse(WeatherShieldField.protects(other, 3, 0, -9));
        ClientWeatherShields.clear(other);
        assertTrue(WeatherShieldField.protects(client, 3, 0, -9));
        ClientWeatherShields.clear(client);
        assertFalse(WeatherShieldField.protects(client, 3, 0, -9));
    }
}
