package gregtech.api.material;

import com.ruling_0.materiallib.api.MaterialRef;

/// An amount of a referenced material, e.g. a composition or ore byproduct entry.
public record MaterialRefStack(MaterialRef material, long amount) {}
