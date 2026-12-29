package gregtech.api.metatileentity;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import gregtech.GTMod;
import gregtech.common.GTProxy;

/** Gives each test a mocked proxy holding a fresh {@link CableManager}. */
public class ManagedCableExtension implements BeforeEachCallback, AfterEachCallback {

    private GTProxy previousProxy;

    @Override
    public void beforeEach(ExtensionContext context) {
        previousProxy = GTMod.proxy;
        final GTProxy proxy = mock(GTProxy.class);
        when(proxy.getCableManager()).thenReturn(new CableManager());
        GTMod.proxy = proxy;
    }

    @Override
    public void afterEach(ExtensionContext context) {
        GTMod.proxy = previousProxy;
    }
}
