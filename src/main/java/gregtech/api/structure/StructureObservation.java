package gregtech.api.structure;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.observer.StructureOverlords;

import gregtech.api.GregTechAPI;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.common.config.Gregtech;

/**
 * Connects GT multiblocks to StructureLib's structure observer.
 * <p>
 * GT's dummy worlds are not observed, and machine tile entities are captured with their machine id, facing and colour.
 */
public final class StructureObservation {

    private StructureObservation() {}

    public static void init() {
        StructureOverlords.addWorldFilter(world -> !GregTechAPI.isDummyWorld(world));
        StructureLibAPI.registerCaptureDecoder("BaseMetaTileEntity", BaseMetaTileEntity::captureSignatureFromNBT);
    }

    public static StructureCheckMode mode() {
        return Gregtech.machines.structureChecks;
    }
}
