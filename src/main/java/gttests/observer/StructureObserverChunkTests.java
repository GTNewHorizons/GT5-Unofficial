package gttests.observer;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;
import com.gtnewhorizon.structurelib.observer.StructureCoordinator;
import com.gtnewhorizon.structurelib.observer.StructureOverlords;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.AfterBatch;
import com.gtnewhorizons.horizonqa.api.annotation.BeforeBatch;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import gregtech.api.enums.Mods;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.structure.StructureCheckMode;
import gregtech.api.structure.StructureObservation;
import gregtech.api.structure.error.StructureErrorRegistry;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

/// Game tests for observed Electric Blast Furnaces whose chunks unload and load again.
///
/// An unchanged block in an unloaded chunk passes, a changed one fails with `BLOCK_NOT_LOADED`, and loading the chunk
/// checks the furnace again. The checks of many furnaces loading in one tick spread over ticks within the coordinator's
/// budget.
///
/// Each test works on [ObserverTestSite] copies of the furnace template. The batch runs in `OBSERVER` mode whatever the
/// config says.
@GameTestHolder(value = Mods.ModIDs.GREG_TECH, templatePrefix = "multiblock/electric_blast_furnace")
public class StructureObserverChunkTests {

    private static final String BATCH = "gt5.observer.chunks";
    private static final int CHECK_DUE = 80;
    private static final int FORM_DUE = 200;
    private static final int UNLOAD_DUE = 100;

    private static final int[] CASING_CHUNK = { 0, 0 };
    private static final int[] HATCH_CHUNK = { -1, 0 };
    /// A top casing in the casing-only chunk.
    private static final int[] FAR_CASING = { 2, 3, 2 };

    @GameTest(template = "valid", timeoutTicks = 2_000, batch = BATCH)
    public static void unloadedCasingChunkKeepsRunning(GameTestHelper helper) {
        ObserverTestSite site = new ObserverTestSite(helper, 0);
        long[] checksBefore = new long[1];
        helper.startSequence()
            .thenExecute(site::copy)
            .thenWaitUntil(FORM_DUE, () -> helper.assertTrue(site.formed(), "copy did not form"))
            .thenExecute(site::startRecipe)
            .thenWaitUntil(
                40,
                () -> helper.assertTrue(
                    site.multiblock()
                        .isProcessing(),
                    "recipe did not start"))
            .thenExecute(() -> site.unload(CASING_CHUNK))
            .thenWaitUntil(UNLOAD_DUE, () -> helper.assertFalse(site.loaded(CASING_CHUNK), "chunk still loaded"))
            .thenExecute(() -> {
                checksBefore[0] = site.checks();
                site.controller()
                    .requestStructureCheck();
            })
            .thenExecuteFor(CHECK_DUE, () -> assertRunningWithChunkUnloaded(helper, site))
            .thenExecute(
                () -> site.controller()
                    .requestStructureCheck())
            .thenExecuteFor(CHECK_DUE, () -> assertRunningWithChunkUnloaded(helper, site))
            .thenExecute(() -> {
                helper.assertTrue(
                    site.multiblock()
                        .isProcessing(),
                    "recipe stopped");
                long checks = site.checks() - checksBefore[0];
                helper.assertTrue(checks >= 2, "only " + checks + " checks ran while the chunk was unloaded");
            })
            .thenSucceed();
    }

    /// When a casing is broken and then restored within the grace period as its chunk unloads, the next check fails the
    /// casing's cell as not loaded, through the walker's `unloadedCellChanged`. Loading the chunk checks the furnace
    /// again.
    @GameTest(template = "valid", timeoutTicks = 1_000, batch = BATCH)
    public static void casingRestoredThenUnloadedReformsOnLoad(GameTestHelper helper) {
        ObserverTestSite site = new ObserverTestSite(helper, 1);
        helper.startSequence()
            .thenExecute(site::copy)
            .thenWaitUntil(FORM_DUE, () -> helper.assertTrue(site.formed(), "copy did not form"))
            .thenExecute(() -> site.setBlock(FAR_CASING, Blocks.air, 0))
            .thenIdle(10)
            .thenExecute(() -> {
                site.setCasing(FAR_CASING);
                site.unload(CASING_CHUNK);
            })
            .thenWaitUntil(UNLOAD_DUE, () -> helper.assertFalse(site.loaded(CASING_CHUNK), "chunk still loaded"))
            .thenWaitUntil(
                CHECK_DUE,
                () -> helper.assertTrue(
                    site.errorList()
                        .contains(StructureErrorRegistry.BLOCK_NOT_LOADED),
                    "unformed with " + site.errors()))
            .thenExecute(() -> site.load(CASING_CHUNK))
            .thenWaitUntil(CHECK_DUE, () -> helper.assertTrue(site.formed(), "did not form again: " + site.errors()))
            .thenSucceed();
    }

    @GameTest(template = "valid", timeoutTicks = 1_000, batch = BATCH)
    public static void unloadedHatchChunkReformsOnLoad(GameTestHelper helper) {
        ObserverTestSite site = new ObserverTestSite(helper, 2);
        helper.startSequence()
            .thenExecute(site::copy)
            .thenWaitUntil(FORM_DUE, () -> helper.assertTrue(site.formed(), "copy did not form"))
            .thenExecute(() -> site.unload(HATCH_CHUNK))
            .thenWaitUntil(UNLOAD_DUE, () -> helper.assertFalse(site.loaded(HATCH_CHUNK), "chunk still loaded"))
            .thenExecute(
                () -> site.controller()
                    .requestStructureCheck())
            .thenIdle(CHECK_DUE)
            .thenExecute(() -> site.load(HATCH_CHUNK))
            .thenWaitUntil(CHECK_DUE, () -> helper.assertTrue(site.formed(), "did not form again: " + site.errors()))
            .thenSucceed();
    }

    /// The first checks of many furnaces loaded in one tick spread over several ticks when together they exceed the
    /// coordinator's budget, which the test lowers.
    @GameTest(template = "valid", timeoutTicks = 3_000, batch = BATCH)
    public static void startupChecksSpread(GameTestHelper helper) {
        int count = 24;
        ObserverTestSite site = new ObserverTestSite(helper, 3);
        List<int[]> origins = new ArrayList<>();
        for (int i = 0; i < count; i++)
            origins.add(new int[] { site.x0 + 4 * (i % 6), ObserverTestSite.Y, site.z0 + 4 * (i / 6) });
        Long2IntOpenHashMap firstCheck = new Long2IntOpenHashMap();
        long[] budget = new long[1];
        helper.startSequence()
            .thenExecute(() -> {
                for (int[] origin : origins) site.copyTo(origin[0], origin[1], origin[2]);
                site.clearTemplate();
            })
            .thenWaitUntil(FORM_DUE, () -> {
                for (int[] origin : origins) helper
                    .assertTrue(site.controllerAt(origin) != null && site.controllerAt(origin).mMachine, "not formed");
            })
            .thenExecute(site::unloadAll)
            .thenWaitUntil(UNLOAD_DUE, () -> {
                for (int[] origin : origins) helper.assertFalse(
                    helper.getWorld().theChunkProviderServer.chunkExists(origin[0] >> 4, origin[2] >> 4),
                    "chunks still loaded");
            })
            .thenExecute(() -> {
                budget[0] = setCheckBudget(50_000);
                site.loadAll();
                helper.onEachTick("first checks", () -> {
                    int now = MinecraftServer.getServer()
                        .getTickCounter();
                    for (int[] origin : origins) {
                        long key = CoordinatePacker.pack(origin[0], origin[1], origin[2]);
                        MTEMultiBlockBase controller = site.controllerAt(origin);
                        if (!firstCheck.containsKey(key) && controller != null
                            && ObserverTestSite.checks(controller) > 0) firstCheck.put(key, now);
                    }
                });
            })
            .thenWaitUntil(300, () -> helper.assertEquals(count, firstCheck.size(), "not every furnace was checked"))
            .thenExecute(() -> {
                setCheckBudget(budget[0]);
                TreeMap<Integer, Integer> perTick = new TreeMap<>();
                for (int tick : firstCheck.values()) perTick.merge(tick, 1, Integer::sum);
                for (int[] origin : origins)
                    helper.assertTrue(site.controllerAt(origin).mMachine, "a furnace did not form again");
                helper.assertTrue(perTick.size() >= 3, "first checks ran in " + perTick.size() + " ticks");
            })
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

    private static void assertRunningWithChunkUnloaded(GameTestHelper helper, ObserverTestSite site) {
        helper.assertTrue(site.formed(), "unformed: " + site.errors());
        helper.assertFalse(site.loaded(CASING_CHUNK), "chunk was loaded again");
    }

    /// Sets the coordinator's time budget per tick and returns the previous one.
    private static long setCheckBudget(long nanos) {
        StructureCoordinator coordinator = StructureOverlords.coordinatorIfStarted();
        try {
            Field field = StructureCoordinator.class.getDeclaredField("budgetNanos");
            field.setAccessible(true);
            long before = field.getLong(coordinator);
            field.setLong(coordinator, nanos);
            return before;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
