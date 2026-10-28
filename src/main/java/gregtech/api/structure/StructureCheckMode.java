package gregtech.api.structure;

/// What triggers multiblock structure checks.
public enum StructureCheckMode {
    /// StructureLib's structure observer watches every block a structure check reads, and requests a check when one
    /// changes.
    OBSERVER,
    /// The machine-block update flood fill triggers checks.
    FLOOD_FILL
}
