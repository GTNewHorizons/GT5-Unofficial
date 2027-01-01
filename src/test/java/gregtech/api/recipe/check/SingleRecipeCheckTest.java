package gregtech.api.recipe.check;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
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

    @Test
    void simulatingLeavesTheInputsAlone() {
        Fluid a = new Fluid("first");
        SingleRecipeCheck check = SingleRecipeCheck.builder(mock(RecipeMap.class))
            .setBefore(NO_ITEMS, new FluidStack[] { fluid(a, 1000) })
            .setAfter(NO_ITEMS, new FluidStack[] { fluid(a, 900) })
            .setRecipe(mock(GTRecipe.class))
            .build();
        FluidStack[] inputs = { null, fluid(a, 175), fluid(a, 140) };

        assertEquals(3, check.checkRecipeInputs(false, 5, NO_ITEMS, inputs));
        assertEquals(175, ((LongFluidStack) inputs[1]).getAmountLong());
        assertEquals(140, ((LongFluidStack) inputs[2]).getAmountLong());

        assertEquals(3, check.checkRecipeInputs(true, 5, NO_ITEMS, inputs));
        assertEquals(0, ((LongFluidStack) inputs[1]).getAmountLong());
        assertEquals(15, ((LongFluidStack) inputs[2]).getAmountLong());
    }

    @Test
    void consumesOrdinaryStacksInOrder() {
        Fluid a = new Fluid("first");
        Fluid b = new Fluid("second");
        SingleRecipeCheck check = SingleRecipeCheck.builder(mock(RecipeMap.class))
            .setBefore(NO_ITEMS, new FluidStack[] { intFluid(a, 1000), intFluid(b, 1000) })
            .setAfter(NO_ITEMS, new FluidStack[] { intFluid(a, 900), intFluid(b, 950) })
            .setRecipe(mock(GTRecipe.class))
            .build();

        FluidStack[] inputs = { intFluid(a, 150), intFluid(b, 500), intFluid(a, 200), intFluid(a, 70) };
        assertEquals(3, check.checkRecipeInputs(true, 3, NO_ITEMS, inputs));
        assertEquals(0, inputs[0].amount);
        assertEquals(350, inputs[1].amount);
        assertEquals(50, inputs[2].amount);
        assertEquals(70, inputs[3].amount);

        FluidStack[] notEnough = { intFluid(a, 5000), intFluid(b, 49) };
        assertEquals(0, check.checkRecipeInputs(true, 8, NO_ITEMS, notEnough));
        assertEquals(5000, notEnough[0].amount);
        assertEquals(49, notEnough[1].amount);
    }

    @Test
    void loadedCostCoversRepeatedInputs() {
        Fluid a = new Fluid("first");
        GTRecipe recipe = recipe(null, fluid(a, 100), fluid(a, 0), fluid(a, 200));

        assertEquals(Map.of(a, 300L), SingleRecipeCheck.completeFluidCost(recipe, Map.of()));
        assertEquals(Map.of(a, 300L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(a, 300L)));

        recipe.mAltFluidInputs = new FluidStack[][] { null, { fluid(a, 100) }, null, { fluid(a, 200) } };
        assertEquals(Map.of(a, 300L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(a, 100L)));
    }

    @Test
    void loadedCostKeepsTheAlternativeThatWasUsed() {
        Fluid a = new Fluid("first");
        Fluid b = new Fluid("second");
        GTRecipe recipe = recipe(fluid(a, 100), fluid(b, 50));
        recipe.mAltFluidInputs = new FluidStack[][] { { fluid(a, 100), fluid(b, 200) }, { fluid(b, 50) } };

        assertEquals(Map.of(b, 250L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(b, 250L)));
        assertEquals(Map.of(b, 250L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(b, 125L)));
        assertEquals(Map.of(a, 100L, b, 50L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(a, 100L, b, 50L)));
        assertEquals(Map.of(a, 100L, b, 50L), SingleRecipeCheck.completeFluidCost(recipe, Map.of()));
    }

    @Test
    void loadedCostKeepsInputsWithAConsumptionChance() {
        Fluid a = new Fluid("first");
        GTRecipe recipe = recipe(fluid(a, 100));
        recipe.mFluidInputChances = new int[] { 5000 };

        assertEquals(Map.of(), SingleRecipeCheck.completeFluidCost(recipe, Map.of()));
        assertEquals(Map.of(a, 100L), SingleRecipeCheck.completeFluidCost(recipe, Map.of(a, 100L)));
    }

    private static GTRecipe recipe(FluidStack... inputs) {
        GTRecipe recipe = mock(GTRecipe.class);
        when(recipe.getFluidInputChance(anyInt())).thenCallRealMethod();
        recipe.mFluidInputs = inputs;
        return recipe;
    }

    private static FluidStack intFluid(Fluid fluid, int amount) {
        FluidStack stack = mock(FluidStack.class);
        when(stack.getFluid()).thenReturn(fluid);
        stack.amount = amount;
        return stack;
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
