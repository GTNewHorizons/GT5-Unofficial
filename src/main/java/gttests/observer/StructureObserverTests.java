package gttests.observer;

import static com.gtnewhorizons.horizonqa.api.TestPos.at;
import static gregtech.api.util.GTRecipeConstants.COIL_HEAT;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.observer.StructureOverlords;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.annotation.AfterBatch;
import com.gtnewhorizons.horizonqa.api.annotation.BeforeBatch;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.gtnewhorizons.horizonqa.api.gt.Multiblock;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.TierEU;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.structure.StructureCheckMode;
import gregtech.api.structure.StructureObservation;

/// Game tests for how an Electric Blast Furnace reacts to structure changes when the structure observer drives its
/// checks.
///
/// A formed furnace keeps running through the grace period and is checked once it ends. An unformed one is checked soon
/// after its structure changes. A change notification at a hatch requests a check although no block changed, and the
/// block audit finds changes that bypass `World.setBlock`.
///
/// The batch runs in `OBSERVER` mode whatever the config says.
@GameTestHolder(value = Mods.ModIDs.GREG_TECH, templatePrefix = "multiblock/electric_blast_furnace")
public class StructureObserverTests {

    private static final TestPos CONTROLLER = at(1, 0, 0);
    private static final TestPos ENERGY_HATCH = at(0, 0, 0);
    private static final TestPos SIDE_CASING = at(2, 0, 1);
    private static final TestPos TOP_CASING = at(2, 3, 0);
    private static final TestPos UPPER_CORE = at(1, 2, 1);
    private static final int HEAT_PROOF_CASING_META = 11;
    private static final int CUPRONICKEL_COIL_META = 0;

    private static final String BATCH = "gt5.observer";

    /// Ticks a formed furnace stays formed after a change, well inside the 50-tick grace period.
    private static final int WITHIN_GRACE = 30;
    /// Ticks by which a requested check has run: the grace period plus a margin.
    private static final int CHECK_DUE = 80;
    /// Ticks by which the start-up check has run: the 100-tick start-up countdown plus a margin.
    private static final int START_UP_DUE = 160;
    /// Ticks by which the block audit has re-read every observed cell: its 60-second cycle plus the grace period.
    private static final int AUDIT_CYCLE_DUE = 1_300;

    @GameTest(template = "valid", timeoutTicks = 200, batch = BATCH)
    public static void brokenCasingUnformsWhenGraceEnds(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                ebf.assertFormed();
                helper.destroyBlock(SIDE_CASING);
            })
            .thenExecuteFor(WITHIN_GRACE, () -> helper.assertTrue(ebf.isFormed(), "unformed before the grace ended"))
            .thenWaitUntil(CHECK_DUE, () -> helper.assertFalse(ebf.isFormed(), "still formed"))
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 400, batch = BATCH)
    public static void casingReplacedWithinGraceKeepsRecipeRunning(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        ItemStack input = new ItemStack(Blocks.dirt);
        int[] progressAtBreak = new int[1];
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                ebf.assertFormed();
                helper.gtnh()
                    .withTestRecipe(
                        ebf,
                        GTValues.RA.stdBuilder()
                            .itemInputs(input.copy())
                            .itemOutputs(new ItemStack(Blocks.cobblestone))
                            .duration(4_000)
                            .eut(TierEU.RECIPE_MV)
                            .metadata(COIL_HEAT, 1_200));
                ebf.inputBus(0)
                    .insert(input);
                IGregTechTileEntity energyHatch = helper.gtnh()
                    .gtTile(ENERGY_HATCH);
                helper.onEachTick("energy", () -> energyHatch.increaseStoredEnergyUnits(TierEU.EV, true));
            })
            .thenWaitUntil(40, () -> helper.assertTrue(ebf.isProcessing(), "recipe did not start"))
            .thenExecute(() -> {
                progressAtBreak[0] = ebf.progress();
                helper.destroyBlock(SIDE_CASING);
            })
            .thenIdle(10)
            .thenExecute(() -> setCasing(helper, SIDE_CASING))
            .thenExecuteFor(CHECK_DUE, () -> helper.assertTrue(ebf.isFormed(), "unformed after the casing returned"))
            .thenExecute(() -> {
                helper.assertTrue(ebf.isProcessing(), "recipe stopped");
                helper.assertTrue(ebf.progress() > progressAtBreak[0], "recipe progress was lost");
            })
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 200, batch = BATCH)
    public static void dirtInCoreUnformsFurnace(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                ebf.assertFormed();
                helper.setBlock(UPPER_CORE, Blocks.dirt, 0);
            })
            .thenWaitUntil(CHECK_DUE, () -> helper.assertFalse(ebf.isFormed(), "still formed"))
            .thenSucceed();
    }

    @GameTest(template = "missing_coils", timeoutTicks = 200, batch = BATCH)
    public static void placingTheMissingCoilsFormsFurnace(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                helper.assertFalse(ebf.checkStructure(true), "formed without coils");
                for (int y = 1; y <= 2; y++) for (int x = 0; x <= 2; x++) for (int z = 0; z <= 2; z++)
                    if (x != 1 || z != 1) helper.setBlock(x, y, z, GregTechAPI.sBlockCasings5, CUPRONICKEL_COIL_META);
            })
            .thenWaitUntil(CHECK_DUE, () -> helper.assertTrue(ebf.isFormed(), "did not form"))
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 200, batch = BATCH)
    public static void turnedControllerUnformsFurnace(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                ebf.assertFormed();
                IGregTechTileEntity controller = helper.gtnh()
                    .gtTile(CONTROLLER);
                ForgeDirection turned = controller.getFrontFacing()
                    .getRotation(ForgeDirection.UP);
                controller.setFrontFacing(turned);
                helper.assertTrue(controller.getFrontFacing() == turned, "controller did not turn");
            })
            .thenWaitUntil(CHECK_DUE, () -> helper.assertFalse(ebf.isFormed(), "still formed"))
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 400, batch = BATCH)
    public static void notifiedHatchRequestsCheck(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        long[] before = new long[1];
        helper.startSequence()
            .thenWaitUntil(
                START_UP_DUE,
                () -> helper.assertTrue(ebf.isFormed() && controller(helper).getmStartUpCheck() < 0, "not started"))
            .thenIdle(CHECK_DUE)
            .thenExecute(() -> {
                before[0] = ObserverTestSite.checks(controller(helper));
                TestPos hatch = helper.absolute(ENERGY_HATCH);
                StructureOverlords.notifyChanged(helper.getWorld(), hatch.x(), hatch.y(), hatch.z());
            })
            .thenWaitUntil(
                CHECK_DUE,
                () -> helper.assertTrue(ObserverTestSite.checks(controller(helper)) > before[0], "no check ran"))
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 1_400, batch = BATCH)
    public static void auditFindsCasingRemovedFromChunkStorage(GameTestHelper helper) {
        Multiblock ebf = observedEbf(helper);
        helper.startSequence()
            .thenIdle(1)
            .thenExecute(() -> {
                ebf.assertFormed();
                TestPos cell = helper.absolute(TOP_CASING);
                ExtendedBlockStorage storage = helper.getWorld()
                    .getChunkFromBlockCoords(cell.x(), cell.z())
                    .getBlockStorageArray()[cell.y() >> 4];
                storage.func_150818_a(cell.x() & 15, cell.y() & 15, cell.z() & 15, Blocks.air);
            })
            .thenWaitUntil(AUDIT_CYCLE_DUE, () -> helper.assertFalse(ebf.isFormed(), "still formed"))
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

    /// The furnace, with maintenance fixed. Its structure record attaches on the controller's first tick, so tests idle
    /// one tick before the first forced check.
    private static Multiblock observedEbf(GameTestHelper helper) {
        Multiblock ebf = helper.gtnh()
            .multiblock(CONTROLLER);
        ebf.fixMaintenance();
        return ebf;
    }

    private static MTEMultiBlockBase controller(GameTestHelper helper) {
        return (MTEMultiBlockBase) helper.gtnh()
            .gtTile(CONTROLLER)
            .getMetaTileEntity();
    }

    private static void setCasing(GameTestHelper helper, TestPos pos) {
        helper.setBlock(pos, GregTechAPI.sBlockCasings1, HEAT_PROOF_CASING_META);
    }
}
