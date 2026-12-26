package gregtech.api.recipe.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.atomic.AtomicLong;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.junit.jupiter.api.Test;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.LongFluidStack;

class SingleRecipeCheckTest {

    private static final ItemStack[] NO_ITEMS = new ItemStack[0];

    @Test
    void consumesTheCostOfEveryParallel() {
        Fluid first = new Fluid("first");
        Fluid second = new Fluid("second");
        SingleRecipeCheck check = SingleRecipeCheck.builder(mock(RecipeMap.class))
            .setBefore(NO_ITEMS, new FluidStack[] { fluid(first, 1000), fluid(second, 1000) })
            .setAfter(NO_ITEMS, new FluidStack[] { fluid(first, 856), fluid(second, 712) })
            .setRecipe(mock(GTRecipe.class))
            .build();

        FluidStack[] inputs = { fluid(first, 4_000_000_000L), fluid(second, 4_000_000_000L),
            fluid(second, 4_000_000_000L) };

        assertEquals(20_000_000, check.checkRecipeInputs(true, 20_000_000, NO_ITEMS, inputs));
        assertEquals(4_000_000_000L - 20_000_000L * 144, ((LongFluidStack) inputs[0]).getAmountLong());
        assertEquals(0, ((LongFluidStack) inputs[1]).getAmountLong());
        assertEquals(8_000_000_000L - 20_000_000L * 288, ((LongFluidStack) inputs[2]).getAmountLong());
    }

    /** Real fluid stacks need the fluid registry, which is not available in unit tests. */
    private static LongFluidStack fluid(Fluid fluid, long amount) {
        AtomicLong stored = new AtomicLong(amount);
        LongFluidStack stack = mock(LongFluidStack.class);
        when(stack.getFluid()).thenReturn(fluid);
        when(stack.getAmountLong()).thenAnswer(call -> stored.get());
        doAnswer(call -> {
            stored.set(call.getArgument(0));
            return null;
        }).when(stack)
            .setAmountLong(anyLong());
        return stack;
    }
}
