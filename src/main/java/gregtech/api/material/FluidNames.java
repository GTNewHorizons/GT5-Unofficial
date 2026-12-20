package gregtech.api.material;

/// The legacy Forge fluid names of one [gregtech.api.enums.materials.MaterialFluidNames] entry, per state. A slot is
/// null where the material had no fluid in that state.
///
/// @deprecated Migration support -- remove for 2.11
@Deprecated
public record FluidNames(String fluid, String gas, String plasma, String molten) {}
