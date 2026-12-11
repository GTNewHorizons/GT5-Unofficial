package gregtech.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class StructureMetalMachineBlockRegistrationTest {

    private Block prevMetal2;
    private Block prevMetal4;
    private Block prevMetal5;
    private Block prevMetal6;
    private Block prevMetal8;
    private Block prevMetal9;
    private Block ironBlock;
    private Block unregisteredBlock;

    @BeforeEach
    void setUp() {
        prevMetal2 = GregTechAPI.sBlockMetal2;
        prevMetal4 = GregTechAPI.sBlockMetal4;
        prevMetal5 = GregTechAPI.sBlockMetal5;
        prevMetal6 = GregTechAPI.sBlockMetal6;
        prevMetal8 = GregTechAPI.sBlockMetal8;
        prevMetal9 = GregTechAPI.sBlockMetal9;

        GregTechAPI.sBlockMetal2 = mock(Block.class);
        GregTechAPI.sBlockMetal4 = mock(Block.class);
        GregTechAPI.sBlockMetal5 = mock(Block.class);
        GregTechAPI.sBlockMetal6 = mock(Block.class);
        GregTechAPI.sBlockMetal8 = mock(Block.class);
        GregTechAPI.sBlockMetal9 = mock(Block.class);
        ironBlock = mock(Block.class);
        unregisteredBlock = mock(Block.class);
    }

    @AfterEach
    void tearDown() {
        clearEntry(ironBlock);
        clearEntry(unregisteredBlock);
        clearEntry(GregTechAPI.sBlockMetal2);
        clearEntry(GregTechAPI.sBlockMetal4);
        clearEntry(GregTechAPI.sBlockMetal5);
        clearEntry(GregTechAPI.sBlockMetal6);
        clearEntry(GregTechAPI.sBlockMetal8);
        clearEntry(GregTechAPI.sBlockMetal9);

        GregTechAPI.sBlockMetal2 = prevMetal2;
        GregTechAPI.sBlockMetal4 = prevMetal4;
        GregTechAPI.sBlockMetal5 = prevMetal5;
        GregTechAPI.sBlockMetal6 = prevMetal6;
        GregTechAPI.sBlockMetal8 = prevMetal8;
        GregTechAPI.sBlockMetal9 = prevMetal9;
    }

    private static void clearEntry(Block block) {
        if (block != null) {
            GregTechAPI.sMachineIDs.remove(block);
        }
    }

    @Test
    void registerMachineBlockMetas_mergesNewMetasWithoutClobberingExistingOnes() {
        assertTrue(GregTechAPI.registerMachineBlockMetas(ironBlock, 2));
        assertTrue(GregTechAPI.registerMachineBlockMetas(ironBlock, 3, 6, -1, 32));

        assertTrue(GregTechAPI.isMachineBlock(ironBlock, 2));
        assertTrue(GregTechAPI.isMachineBlock(ironBlock, 3));
        assertTrue(GregTechAPI.isMachineBlock(ironBlock, 6));
        assertFalse(GregTechAPI.isMachineBlock(ironBlock, 0));
        assertFalse(GregTechAPI.isMachineBlock(ironBlock, 4));
        assertFalse(GregTechAPI.registerMachineBlockMetas(null, 0));
        assertFalse(GregTechAPI.registerMachineBlockMetas(ironBlock));
    }

    @Test
    void registerStructureMetalMachineBlocks_registersSteamPresserAndOtherMetalMultiblocks() {
        GregTechAPI.registerStructureMetalMachineBlocks(ironBlock);

        // Steam Presser / Compressor / Mixer
        assertTrue(GregTechAPI.isMachineBlock(ironBlock, 0));
        assertFalse(GregTechAPI.isMachineBlock(ironBlock, 1));
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal6, 13));
        assertFalse(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal6, 0));

        // Industrial Chemical Bath
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal2, 7));
        assertFalse(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal2, 0));
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal8, 6));
        assertFalse(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal8, 0));

        // Spinmatron / EIC / Exo-Foundry
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal4, 13));
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal5, 2));
        assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal5, 3));
        for (int meta : new int[] { 3, 4, 6, 7, 8, 13 }) {
            assertTrue(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal9, meta));
        }
        assertFalse(GregTechAPI.isMachineBlock(GregTechAPI.sBlockMetal9, 0));
    }

    @Test
    void causeMachineUpdateIfRegistered_onlyNotifiesServerForRegisteredBlockAndMeta() {
        GregTechAPI.registerMachineBlockMetas(ironBlock, 0);
        World serverWorld = mock(World.class);
        serverWorld.isRemote = false;
        World clientWorld = mock(World.class);
        clientWorld.isRemote = true;

        try (MockedStatic<GregTechAPI> api = mockStatic(GregTechAPI.class, CALLS_REAL_METHODS)) {
            api.when(() -> GregTechAPI.causeMachineUpdate(serverWorld, 10, 64, -5))
                .thenReturn(true);
            api.clearInvocations();

            assertTrue(GregTechAPI.causeMachineUpdateIfRegistered(ironBlock, serverWorld, 10, 64, -5, 0));
            assertFalse(GregTechAPI.causeMachineUpdateIfRegistered(ironBlock, serverWorld, 10, 64, -5, 1));
            assertFalse(GregTechAPI.causeMachineUpdateIfRegistered(unregisteredBlock, serverWorld, 10, 64, -5, 0));
            assertFalse(GregTechAPI.causeMachineUpdateIfRegistered(ironBlock, clientWorld, 10, 64, -5, 0));
            assertFalse(GregTechAPI.causeMachineUpdateIfRegistered(ironBlock, null, 10, 64, -5, 0));

            api.verify(() -> GregTechAPI.causeMachineUpdate(serverWorld, 10, 64, -5), times(1));
            api.verify(() -> GregTechAPI.causeMachineUpdate(clientWorld, 10, 64, -5), never());
        }
    }
}
