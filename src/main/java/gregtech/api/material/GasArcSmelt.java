package gregtech.api.material;

import com.ruling_0.materiallib.api.MaterialRef;

/// The material another material arc-smelts into when the arc furnace runs it in `gas`, such as copper in oxygen
/// giving annealed copper.
public record GasArcSmelt(MaterialRef gas, MaterialRef into) {}
