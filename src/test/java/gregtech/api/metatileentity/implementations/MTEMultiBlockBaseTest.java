package gregtech.api.metatileentity.implementations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Answers;
import org.mockito.Mockito;

import com.gtnewhorizon.structurelib.structure.IStructureWalker;
import com.gtnewhorizon.structurelib.util.Vec3Impl;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;

/**
 * Tests some functions of {@link MTEMultiBlockBase}.
 * <p>
 * The classes and tests are non-public because JUnit5
 * <a href="https://junit.org/junit5/docs/snapshot/user-guide/#writing-tests-classes-and-methods">recommends</a> to omit
 * the {@code public} modifier.
 */
class MTEMultiBlockBaseTest {

    @Test
    void formedStructureIncludesOnlyAcceptedPiecesInVisitOrder() {
        MTEMultiBlockBase machine = Mockito.mock(MTEMultiBlockBase.class, Answers.CALLS_REAL_METHODS);
        IGregTechTileEntity base = Mockito.mock(IGregTechTileEntity.class);
        World world = Mockito.mock(World.class);
        Mockito.doReturn(base)
            .when(machine)
            .getBaseMetaTileEntity();
        Mockito.when(base.isServerSide())
            .thenReturn(true);
        Mockito.when(world.isAirBlock(3, 64, 0))
            .thenReturn(true);
        IStructureWalker<Object> walker = (element, w, x, y, z, a, b, c) -> x != 5;
        assertSame(walker, machine.trackStructurePiece(walker));
        assertTrue(
            machine.getFormedStructureBlocks()
                .isEmpty());

        machine.mMachine = true;
        Mockito.doAnswer(invocation -> {
            machine.trackStructurePiece(walker)
                .visit(null, world, 0, 64, 0, 0, 0, 0);
            int firstSlice = machine.markStructureBlocks();
            machine.trackStructurePiece(walker)
                .visit(null, world, -1, 64, 0, 0, 0, 0);
            machine.discardStructureBlocksFrom(firstSlice);
            IStructureWalker<Object> accepted = machine.trackStructurePiece(walker);
            for (int x : new int[] { 2, 1, 2, 3 }) accepted.visit(null, world, x, 64, 0, 0, 0, 0);
            IStructureWalker<Object> rejected = machine.trackStructurePiece(walker);
            rejected.visit(null, world, 4, 64, 0, 0, 0, 0);
            rejected.visit(null, world, 5, 64, 0, 0, 0, 0);
            return true;
        })
            .when(machine)
            .checkStructure(true, base);

        assertEquals(
            List.of(new Vec3Impl(0, 64, 0), new Vec3Impl(2, 64, 0), new Vec3Impl(1, 64, 0)),
            new ArrayList<>(machine.getFormedStructureBlocks()));
        assertSame(walker, machine.trackStructurePiece(walker));
    }

    @ParameterizedTest
    @CsvSource({ "0,0,false", "2,0,false", "1,0,true", "1,1,false", "0,1,true", "0,2,true", "0,3,false" })
    void checkExoticAndNormalEnergyHatches_parametrizedTest(int exoticEnergyHatchesCount, int normalEnergyHatchesCount,
        boolean expectedResult) {
        MTEMultiBlockBase testedClassInstance = Mockito.mock(MTEMultiBlockBase.class, Answers.CALLS_REAL_METHODS);
        List<StructureError> errors = new ArrayList<>();

        testedClassInstance.setEnergyHatches(fillList(MTEHatchEnergy.class, normalEnergyHatchesCount));
        testedClassInstance.setExoticEnergyHatches(fillList(MTEHatch.class, exoticEnergyHatchesCount));
        testedClassInstance.checkExoticAndNormalEnergyHatches(errors);
        assertEquals(expectedResult, errors.isEmpty());
    }

    private <T> ArrayList<T> fillList(Class<T> classData, int returnedListSize) {
        T objectToInsert = Mockito.mock(classData);
        ArrayList<T> listToReturn = new ArrayList<>();
        for (int i = 0; i < returnedListSize; i++) {
            listToReturn.add(objectToInsert);
        }
        return listToReturn;
    }
}
