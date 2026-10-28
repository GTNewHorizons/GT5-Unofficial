package gregtech.api.structure;

import javax.annotation.Nullable;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.observer.StructureOverlords;

import gregtech.api.GregTechAPI;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.common.config.Gregtech;

/// Connects GT multiblocks to StructureLib's structure observer.
///
/// GT's dummy worlds are not observed, and machine tile entities are captured with their machine id, facing, and
/// colour.
public final class StructureObservation {

    @Nullable
    private static StructureCheckMode modeOverride;

    private StructureObservation() {}

    public static void init() {
        StructureOverlords.addWorldFilter(world -> !GregTechAPI.isDummyWorld(world));
        StructureLibAPI.registerCaptureDecoder("BaseMetaTileEntity", BaseMetaTileEntity::captureSignatureFromNBT);
    }

    public static StructureCheckMode mode() {
        return modeOverride != null ? modeOverride : Gregtech.machines.structureChecks;
    }

    /// Uses `mode` in place of the configured mode until called with null. Whether a multiblock has a structure record
    /// is settled on its first tick.
    public static void overrideMode(@Nullable StructureCheckMode mode) {
        modeOverride = mode;
    }
}
