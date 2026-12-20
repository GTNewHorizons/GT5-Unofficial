package gregtech.api.material;

import gregtech.api.enums.TCAspects;

/// An amount of a Thaumcraft aspect.
public record AspectRefStack(TCAspects aspect, int amount) {}
