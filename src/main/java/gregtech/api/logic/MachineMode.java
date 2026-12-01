package gregtech.api.logic;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import com.cleanroommc.modularui.drawable.UITexture;

import gregtech.api.recipe.RecipeMap;

/**
 * Each mode that a player can select on a multiblock is a {@code MachineMode}. The Electromagnetic Separator has a
 * separator mode and a polarizer mode.
 */
public record MachineMode(@Nullable RecipeMap<?> recipeMap, @Nonnull String nameKey, @Nullable UITexture guiIcon) {}
