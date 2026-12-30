package gregtech;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import gregtech.api.util.ClientWeatherShields;
import gregtech.api.util.WeatherShieldManager;
import gregtech.common.GTProxy;

public abstract class WeatherShieldTestBase {

    protected final WeatherShieldManager manager = new WeatherShieldManager();
    private GTProxy previous;

    @BeforeEach
    protected void installProxy() {
        previous = GTMod.proxy;
        GTMod.proxy = mock(GTProxy.class);
        when(GTMod.proxy.weatherShields()).thenReturn(manager);
        when(GTMod.proxy.clientWeatherShields()).thenReturn(new ClientWeatherShields());
    }

    @AfterEach
    protected void restoreProxy() {
        GTMod.proxy = previous;
    }

    protected static World serverWorld(int dimension) {
        WorldProvider provider = mock(WorldProvider.class);
        provider.dimensionId = dimension;
        return mock(
            World.class,
            withSettings().useConstructor(null, "server", provider, mock(WorldSettings.class), null));
    }
}
