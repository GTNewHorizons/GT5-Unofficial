package gttests.observer;

import static com.gtnewhorizons.horizonqa.api.TestPos.at;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.annotation.AfterBatch;
import com.gtnewhorizons.horizonqa.api.annotation.BeforeBatch;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.Mods;
import gregtech.api.structure.StructureCheckMode;
import gregtech.api.structure.StructureObservation;
import gregtech.common.tileentities.machines.multi.MTEBrickedBlastFurnace;

/// Game tests for the Bricked Blast Furnace, which is not a GT multiblock base class, when the structure observer
/// drives its checks. The batch runs in `OBSERVER` mode whatever the config says.
@GameTestHolder(value = Mods.ModIDs.GREG_TECH, templatePrefix = "multiblock/bricked_blast_furnace")
public class BrickedBlastFurnaceObserverTests {

    private static final TestPos CONTROLLER = at(1, 1, 0);
    private static final TestPos SIDE_CASING = at(0, 2, 1);
    private static final int FIREBRICK_META = 15;
    private static final String BATCH = "gt5.observer.bbf";

    /// Ticks by which the furnace's first check, 5 ticks after it loads, has run.
    private static final int FIRST_CHECK_DUE = 20;
    /// Ticks a formed furnace stays formed after a change, well inside the 50-tick grace period.
    private static final int WITHIN_GRACE = 30;
    /// Ticks by which a requested check has run: the grace period plus a margin.
    private static final int CHECK_DUE = 80;

    @GameTest(template = "valid", timeoutTicks = 300, batch = BATCH)
    public static void brokenCasingUnformsWhenGraceEndsAndReformsWhenReplaced(GameTestHelper helper) {
        helper.startSequence()
            .thenWaitUntil(FIRST_CHECK_DUE, () -> helper.assertTrue(furnace(helper).mMachine, "did not form"))
            .thenExecute(() -> helper.destroyBlock(SIDE_CASING))
            .thenExecuteFor(
                WITHIN_GRACE,
                () -> helper.assertTrue(furnace(helper).mMachine, "unformed before the grace ended"))
            .thenWaitUntil(CHECK_DUE, () -> helper.assertFalse(furnace(helper).mMachine, "still formed"))
            .thenExecute(() -> helper.setBlock(SIDE_CASING, GregTechAPI.sBlockCasings4, FIREBRICK_META))
            .thenWaitUntil(CHECK_DUE, () -> helper.assertTrue(furnace(helper).mMachine, "did not re-form"))
            .thenSucceed();
    }

    @BeforeBatch(BATCH)
    public static void observeStructures() {
        StructureObservation.overrideMode(StructureCheckMode.OBSERVER);
    }

    @AfterBatch(BATCH)
    public static void restoreStructureCheckMode() {
        StructureObservation.overrideMode(null);
    }

    private static MTEBrickedBlastFurnace furnace(GameTestHelper helper) {
        return (MTEBrickedBlastFurnace) helper.gtnh()
            .metaTileEntity(CONTROLLER);
    }
}
