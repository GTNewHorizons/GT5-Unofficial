package gtneioreplugin.plugin.gregtech5;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.getFluidUnit;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.realmsclient.gui.ChatFormatting;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.StackInfo;
import gregtech.common.UndergroundOil;
import gtneioreplugin.plugin.PluginBase;
import gtneioreplugin.plugin.item.ItemDimensionDisplay;
import gtneioreplugin.util.GT5UndergroundFluidHelper;
import gtneioreplugin.util.GT5UndergroundFluidHelper.UndergroundFluidWrapper;

public class PluginGT5UndergroundFluid extends PluginBase {

    private static final int HEADER_Y_POS = 27;
    private static final int ROW_START_Y = 43;
    private static final int lineSpace = 20;
    private static final int halfItemLength = 16 / 2;
    private static final int COLUMN_GAP = 10;
    private static final DecimalFormat format = new DecimalFormat("0.#");

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(getOutputId())) {
            for (Map.Entry<String, List<UndergroundFluidWrapper>> entry : GT5UndergroundFluidHelper.getAllEntries()
                .entrySet()) {
                Fluid fluid = FluidRegistry.getFluid(entry.getKey());
                if (fluid != null) {
                    this.arecipes.add(new CachedUndergroundFluidRecipe(fluid, entry.getValue()));
                }
            }
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FluidStack fluidStack = StackInfo.getFluid(result);
        if (fluidStack == null) return;

        Fluid fluid = fluidStack.getFluid();
        if (fluid == null) return;

        List<UndergroundFluidWrapper> wrappers = GT5UndergroundFluidHelper.getEntry(fluid.getName());
        if (wrappers != null) {
            this.arecipes.add(new CachedUndergroundFluidRecipe(fluid, wrappers));
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        String dimension = ItemDimensionDisplay.getDimension(ingredient);
        if (dimension != null) {
            for (Map.Entry<String, List<UndergroundFluidWrapper>> entry : GT5UndergroundFluidHelper.getAllEntries()
                .entrySet()) {
                boolean found = false;
                for (UndergroundFluidWrapper wrapper : entry.getValue()) {
                    if (wrapper.dimension.equals(dimension)) {
                        found = true;
                        break;
                    }
                }
                if (found) {
                    Fluid fluid = FluidRegistry.getFluid(entry.getKey());
                    if (fluid != null) {
                        this.arecipes.add(new CachedUndergroundFluidRecipe(fluid, entry.getValue()));
                    }
                }
            }
        }
    }

    /**
     * Centers of the dimension, chance and amount columns. The three columns, with a fixed gap between them, are
     * centered in the panel.
     */
    private int[] getColumnCenters() {
        int dimensionWidth = Math
            .max(2 * halfItemLength, GuiDraw.fontRenderer.getStringWidth(I18n.format("gtnop.gui.nei.dimension")));
        int chanceWidth = GuiDraw.fontRenderer.getStringWidth(I18n.format("gtnop.gui.nei.chance"));
        int amountWidth = GuiDraw.fontRenderer
            .getStringWidth(I18n.format("gtnop.gui.nei.fluidAmountPerOperation", getFluidUnit()));
        int x = (getGuiWidth() - (dimensionWidth + chanceWidth + amountWidth + 2 * COLUMN_GAP)) / 2;
        int dimensionCenter = x + dimensionWidth / 2;
        x += dimensionWidth + COLUMN_GAP;
        int chanceCenter = x + chanceWidth / 2;
        x += chanceWidth + COLUMN_GAP;
        return new int[] { dimensionCenter, chanceCenter, x + amountWidth / 2 };
    }

    @Override
    public void drawExtras(int recipeIndex) {
        CachedUndergroundFluidRecipe recipe = (CachedUndergroundFluidRecipe) this.arecipes.get(recipeIndex);
        drawTitle(recipe.title);

        int xDimension = recipe.xDimension;
        int xChance = recipe.xChance;
        int xAmount = recipe.xAmount;
        int yHeader = HEADER_Y_POS + recipe.titleHeight;

        GuiDraw.drawStringC(
            ChatFormatting.UNDERLINE + I18n.format("gtnop.gui.nei.dimension"),
            xDimension,
            yHeader,
            LINE_KEY_COLOR,
            false);
        GuiDraw.drawStringC(
            ChatFormatting.UNDERLINE + I18n.format("gtnop.gui.nei.chance"),
            xChance,
            yHeader,
            LINE_KEY_COLOR,
            false);
        GuiDraw.drawStringC(
            ChatFormatting.UNDERLINE + I18n.format("gtnop.gui.nei.fluidAmountPerOperation", getFluidUnit()),
            xAmount,
            yHeader,
            LINE_KEY_COLOR,
            false);
        int y = ROW_START_Y + recipe.titleHeight;
        for (int i = 0; i < recipe.dimensionDisplayItems.size(); i++) {
            String chanceValue = format.format((double) recipe.chances.get(i) / 100);
            GuiDraw.drawStringC(
                I18n.format("gtnop.gui.nei.chance.value", chanceValue),
                xChance,
                y,
                LINE_VALUE_COLOR,
                false);
            GuiDraw.drawStringC(
                I18n.format(
                    "gtnop.gui.nei.fluidAmount.value",
                    formatNumber(UndergroundOil.toAmountPerOperation(recipe.minAmounts.get(i))),
                    formatNumber(UndergroundOil.toAmountPerOperation(recipe.maxAmounts.get(i)))),
                xAmount,
                y,
                LINE_VALUE_COLOR,
                false);
            y += lineSpace;
        }
    }

    @Override
    public String getOutputId() {
        return "GTOrePluginUndergroundFluid";
    }

    @Override
    public String getRecipeName() {
        return I18n.format("gtnop.gui.undergroundFluid.name");
    }

    @Override
    public int getRecipeHeight(int recipeIndex) {
        CachedUndergroundFluidRecipe recipe = (CachedUndergroundFluidRecipe) this.arecipes.get(recipeIndex);
        return recipe.totalHeight;
    }

    private class CachedUndergroundFluidRecipe extends CachedRecipe {

        private final PositionedStack targetFluidDisplay;
        private final List<PositionedStack> dimensionDisplayItems = new ArrayList<>();
        private final List<Integer> chances = new ArrayList<>();
        private final List<Integer> maxAmounts = new ArrayList<>();
        private final List<Integer> minAmounts = new ArrayList<>();

        private final List<String> title;
        public final int titleHeight;
        public final int totalHeight;
        private final int xDimension;
        private final int xChance;
        private final int xAmount;

        private CachedUndergroundFluidRecipe(Fluid fluid, List<UndergroundFluidWrapper> wrappers) {
            String titleText = fluid.getLocalizedName(new FluidStack(fluid, 1));
            if (titleText == null) {
                titleText = fluid.getName();
            }
            title = getTitleLines(titleText);
            titleHeight = title.size() * 10 + 1;
            int[] columnCenters = getColumnCenters();
            xDimension = columnCenters[0];
            xChance = columnCenters[1];
            xAmount = columnCenters[2];

            targetFluidDisplay = new PositionedStack(
                new FluidStack(fluid, 0),
                getGuiWidth() / 2 - halfItemLength,
                3 + titleHeight);
            int xDimensionIcon = xDimension - halfItemLength;
            int y = ROW_START_Y - halfItemLength + titleHeight;
            for (UndergroundFluidWrapper wrapper : wrappers) {
                ItemStack dimensionDisplay = ItemDimensionDisplay.getItem(wrapper.dimension);
                if (dimensionDisplay != null) {
                    dimensionDisplayItems.add(
                        new PositionedStack(
                            dimensionDisplay,
                            xDimensionIcon,
                            y + GuiDraw.fontRenderer.FONT_HEIGHT / 2));
                    y += lineSpace;
                    chances.add(wrapper.chance);
                    maxAmounts.add(wrapper.maxAmount);
                    minAmounts.add(wrapper.minAmount);
                }
            }
            totalHeight = y + 6 + RECIPE_COLUMN_PADDING;
        }

        @Override
        public PositionedStack getResult() {
            return targetFluidDisplay;
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return dimensionDisplayItems;
        }
    }
}
