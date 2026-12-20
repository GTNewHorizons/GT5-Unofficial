package gregtech.api.logic.spec;

import javax.annotation.Nullable;

/**
 * Each line of a {@link MachineSpec} adds a {@link Behaviour}, a {@link Requirement}, or a {@link RecipeRule}. The
 * machine of each method is the registered machine of the machine id, never a placed machine.
 */
public sealed interface Part<M> permits Behaviour,Requirement,RecipeRule {

    @Nullable
    default String describe(Survey survey) {
        return null;
    }
}
