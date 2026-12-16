package gregtech.api;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import net.minecraft.block.Block;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StructureMetalMachineBlockRegistrationTest {

    private Block block;

    @BeforeEach
    void setUp() {
        block = mock(Block.class);
    }

    @AfterEach
    void tearDown() {
        if (block != null) {
            GregTechAPI.sMachineIDs.remove(block);
        }
    }

    @Test
    void registerMachineBlockMetas_mergesNewMetasWithoutClobberingExistingOnes() {
        assertTrue(GregTechAPI.registerMachineBlockMetas(block, 2));
        assertTrue(GregTechAPI.registerMachineBlockMetas(block, 3, 6, -1, 32));

        assertTrue(GregTechAPI.isMachineBlock(block, 2));
        assertTrue(GregTechAPI.isMachineBlock(block, 3));
        assertTrue(GregTechAPI.isMachineBlock(block, 6));
        assertFalse(GregTechAPI.isMachineBlock(block, 0));
        assertFalse(GregTechAPI.isMachineBlock(block, 4));
        assertFalse(GregTechAPI.registerMachineBlockMetas(null, 0));
        assertFalse(GregTechAPI.registerMachineBlockMetas(block));
    }
}
