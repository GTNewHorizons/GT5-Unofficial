package gregtech.common.gui.modularui.widget;

import static com.gtnewhorizon.gtnhlib.util.numberformatting.NumberFormatUtil.formatNumber;
import static org.lwjgl.opengl.GL11.GL_LINES;
import static org.lwjgl.opengl.GL11.GL_LINE_STRIP;
import static org.lwjgl.opengl.GL11.GL_QUADS;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.client.renderer.Tessellator;

import org.lwjgl.opengl.GL11;

import com.cleanroommc.modularui.drawable.text.TextRenderer;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Alignment;
import com.cleanroommc.modularui.utils.Color;
import com.cleanroommc.modularui.widget.Widget;
import com.gtnewhorizons.modularui.api.GlStateManager;

public class MultiLineChartWidget extends Widget<MultiLineChartWidget> {

    private final Supplier<List<Double>> firstSeries;
    private final Supplier<List<Double>> secondSeries;
    private final IntSupplier upperBound;
    private final IntSupplier totalSeconds;
    private final int firstColor;
    private final int secondColor;

    private int hoverIndex = -1;
    private int hoverTime;
    private int hoverFirst;
    private int hoverSecond;

    private int lineMarginLeft = 34;
    private int lineMarginTop = 6;
    private int lineMarginRight = 4;
    private int lineMarginBottom = 16;
    private int lineWidth = 2;

    public MultiLineChartWidget(Supplier<List<Double>> firstSeries, int firstColor, Supplier<List<Double>> secondSeries,
        int secondColor, IntSupplier upperBound, IntSupplier totalSeconds) {
        this.firstSeries = firstSeries;
        this.firstColor = firstColor;
        this.secondSeries = secondSeries;
        this.secondColor = secondColor;
        this.upperBound = upperBound;
        this.totalSeconds = totalSeconds;
    }

    public boolean isHoveringPoint() {
        return hoverIndex >= 0;
    }

    public int getHoverTime() {
        return hoverTime;
    }

    public int getHoverFirst() {
        return hoverFirst;
    }

    public int getHoverSecond() {
        return hoverSecond;
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        List<Double> first = firstSeries.get();
        List<Double> second = secondSeries.get();
        if (first.isEmpty() && second.isEmpty()) return;

        int yAxisMax = Math.max(1, upperBound.getAsInt());
        int yStep = chooseAxisStep(yAxisMax);
        List<Integer> yTicks = buildTicks(yAxisMax, yStep);

        int xAxisMax = Math.max(0, totalSeconds.getAsInt());
        int xStep = chooseAxisStep(xAxisMax);
        List<Integer> xTicks = xAxisMax == 0 ? Collections.singletonList(0) : buildTicks(xAxisMax, xStep);

        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.disableLighting();
        GlStateManager.tryBlendFuncSeparate(
            GlStateManager.SourceFactor.SRC_ALPHA,
            GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            GlStateManager.SourceFactor.ONE,
            GlStateManager.DestFactor.ZERO);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);

        GlStateManager.glLineWidth(1);
        drawGrid(yTicks, yAxisMax, xTicks, xAxisMax, yAxisMax % yStep != 0, xAxisMax % xStep != 0);

        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glHint(GL11.GL_LINE_SMOOTH_HINT, GL11.GL_NICEST);
        GlStateManager.glLineWidth(lineWidth);
        drawSeries(first, firstColor, yAxisMax);
        drawSeries(second, secondColor, yAxisMax);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);

        updateHover(first, second, yAxisMax, xAxisMax);
        if (hoverIndex >= 0) drawHover(first, second, yAxisMax);

        GlStateManager.shadeModel(7424);
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();

        drawTickLabels(yTicks, yAxisMax, yStep, xTicks, xAxisMax, xStep);
    }

    private void drawGrid(List<Integer> yTicks, int yAxisMax, List<Integer> xTicks, int xAxisMax, boolean yEdge,
        boolean xEdge) {
        int left = lineMarginLeft;
        int right = getArea().width - lineMarginRight;
        int top = lineMarginTop;
        int bottom = getArea().height - lineMarginBottom;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL_LINES);
        tessellator.setColorRGBA(255, 255, 255, 70);
        for (int tick : yTicks) {
            int y = (int) Math.round(mapY(tick, yAxisMax));
            tessellator.addVertex(left, y, 0);
            tessellator.addVertex(right, y, 0);
        }
        for (int tick : xTicks) {
            int x = (int) Math.round(mapX(tick, xAxisMax));
            tessellator.addVertex(x, top, 0);
            tessellator.addVertex(x, bottom, 0);
        }
        if (yEdge) {
            int y = (int) Math.round(mapY(yAxisMax, yAxisMax));
            tessellator.addVertex(left, y, 0);
            tessellator.addVertex(right, y, 0);
        }
        if (xEdge) {
            int x = (int) Math.round(mapX(xAxisMax, xAxisMax));
            tessellator.addVertex(x, top, 0);
            tessellator.addVertex(x, bottom, 0);
        }
        tessellator.draw();
    }

    private void drawSeries(List<Double> data, int color, int yAxisMax) {
        if (data.isEmpty()) return;
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL_LINE_STRIP);
        tessellator
            .setColorRGBA(Color.getRed(color), Color.getGreen(color), Color.getBlue(color), Color.getAlpha(color));

        int left = lineMarginLeft;
        int right = getArea().width - lineMarginRight;
        double xStep = data.size() > 1 ? (double) (right - left) / (data.size() - 1) : 0;
        double x = left;
        double y = mapY(data.get(0), yAxisMax);
        tessellator.addVertex(x, y, 0);
        for (int i = 0; i < data.size(); i++) {
            x = left + xStep * i;
            y = mapY(data.get(i), yAxisMax);
            tessellator.addVertex(x, y, 0);
        }
        tessellator.draw();
    }

    private void updateHover(List<Double> first, List<Double> second, int yAxisMax, int xAxisMax) {
        int count = Math.min(first.size(), second.size());
        if (count == 0) {
            hoverIndex = -1;
            return;
        }
        int left = lineMarginLeft;
        int right = getArea().width - lineMarginRight;
        int top = lineMarginTop;
        int bottom = getArea().height - lineMarginBottom;
        int mouseX = getContext().getMouseX();
        int mouseY = getContext().getMouseY();
        if (mouseX < left || mouseX > right || mouseY < top || mouseY > bottom) {
            hoverIndex = -1;
            return;
        }
        int index = (int) Math.round((double) (mouseX - left) / Math.max(1, right - left) * (count - 1));
        index = Math.max(0, Math.min(count - 1, index));
        double firstY = mapY(first.get(index), yAxisMax);
        double secondY = mapY(second.get(index), yAxisMax);
        if (Math.abs(mouseY - firstY) > 6 && Math.abs(mouseY - secondY) > 6) {
            hoverIndex = -1;
            return;
        }
        hoverIndex = index;
        hoverTime = count <= 1 ? 0 : (int) Math.round((double) index / (count - 1) * xAxisMax);
        hoverFirst = (int) Math.round(first.get(index));
        hoverSecond = (int) Math.round(second.get(index));
    }

    private void drawHover(List<Double> first, List<Double> second, int yAxisMax) {
        int count = Math.min(first.size(), second.size());
        if (count == 0) return;
        int left = lineMarginLeft;
        int right = getArea().width - lineMarginRight;
        int top = lineMarginTop;
        int bottom = getArea().height - lineMarginBottom;
        double x = count <= 1 ? left : left + (double) (right - left) * hoverIndex / (count - 1);

        GlStateManager.glLineWidth(1);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL_LINES);
        tessellator.setColorRGBA(255, 255, 255, 90);
        tessellator.addVertex(x, top, 0);
        tessellator.addVertex(x, bottom, 0);
        tessellator.draw();

        drawMarker(tessellator, x, mapY(first.get(hoverIndex), yAxisMax), firstColor);
        drawMarker(tessellator, x, mapY(second.get(hoverIndex), yAxisMax), secondColor);
    }

    private void drawMarker(Tessellator tessellator, double x, double y, int color) {
        tessellator.startDrawing(GL_QUADS);
        tessellator.setColorRGBA(Color.getRed(color), Color.getGreen(color), Color.getBlue(color), 255);
        tessellator.addVertex(x - 2, y - 2, 0);
        tessellator.addVertex(x + 2, y - 2, 0);
        tessellator.addVertex(x + 2, y + 2, 0);
        tessellator.addVertex(x - 2, y + 2, 0);
        tessellator.draw();
    }

    private void drawTickLabels(List<Integer> yTicks, int yAxisMax, int yStep, List<Integer> xTicks, int xAxisMax,
        int xStep) {
        float labelScale = 0.8f;
        TextRenderer renderer = TextRenderer.SHARED;
        renderer.setColor(0xFFFFFFFF);
        renderer.setScale(labelScale);
        renderer.setShadow(true);
        renderer.setSimulate(false);
        renderer.setAlignment(Alignment.TopLeft, getArea().width);

        int fontHeight = (int) renderer.getFontHeight();
        int lastY = Integer.MIN_VALUE;
        for (int tick : yTicks) {
            String text = formatNumber(tick);
            int textWidth = Math.round(
                TextRenderer.getFontRenderer()
                    .getStringWidth(text) * labelScale);
            int y = (int) Math.round(mapY(tick, yAxisMax));
            renderer.setPos(lineMarginLeft - 4 - textWidth, y - fontHeight / 2);
            renderer.draw(text);
            lastY = y;
        }
        if (yAxisMax % yStep != 0) {
            String text = formatNumber(yAxisMax);
            int textWidth = Math.round(
                TextRenderer.getFontRenderer()
                    .getStringWidth(text) * labelScale);
            int y = (int) Math.round(mapY(yAxisMax, yAxisMax));
            if (lastY - y >= fontHeight + 2) {
                renderer.setPos(lineMarginLeft - 4 - textWidth, y - fontHeight / 2);
                renderer.draw(text);
            }
        }

        int lastX = Integer.MIN_VALUE;
        int lastXWidth = 0;
        for (int tick : xTicks) {
            String text = formatNumber(tick) + "s";
            int textWidth = Math.round(
                TextRenderer.getFontRenderer()
                    .getStringWidth(text) * labelScale);
            int x = (int) Math.round(mapX(tick, xAxisMax));
            int labelX = Math.max(0, Math.min(getArea().width - textWidth, x - textWidth / 2));
            renderer.setPos(labelX, getArea().height - fontHeight);
            renderer.draw(text);
            lastX = x;
            lastXWidth = textWidth;
        }
        if (xAxisMax > 0 && xAxisMax % xStep != 0) {
            String text = formatNumber(xAxisMax) + "s";
            int textWidth = Math.round(
                TextRenderer.getFontRenderer()
                    .getStringWidth(text) * labelScale);
            int x = (int) Math.round(mapX(xAxisMax, xAxisMax));
            if (x - lastX >= (lastXWidth + textWidth) / 2 + 2) {
                int labelX = Math.max(0, Math.min(getArea().width - textWidth, x - textWidth / 2));
                renderer.setPos(labelX, getArea().height - fontHeight);
                renderer.draw(text);
            }
        }
    }

    private double mapX(double tick, int xAxisMax) {
        int left = lineMarginLeft;
        int right = getArea().width - lineMarginRight;
        if (xAxisMax <= 0) return left;
        return left + (double) (right - left) * tick / xAxisMax;
    }

    private double mapY(double value, int yAxisMax) {
        int top = lineMarginTop;
        int bottom = getArea().height - lineMarginBottom;
        return top + (double) (bottom - top) * (1 - value / yAxisMax);
    }

    private static List<Integer> buildTicks(int axisMax, int step) {
        List<Integer> ticks = new ArrayList<>();
        for (int value = 0; value <= axisMax; value += step) {
            ticks.add(value);
        }
        return ticks;
    }

    private static int chooseAxisStep(int max) {
        if (max <= 0) return 1;
        int bestStep = 1;
        int bestTicks = max + 1;
        int bestScore = Integer.MAX_VALUE;
        for (int magnitude = 1; magnitude <= max; magnitude *= 10) {
            for (int multiplier : new int[] { 1, 2, 5 }) {
                int step = magnitude * multiplier;
                int niceTicks = max / step + 1;
                int remainder = max % step;
                // Only count the axis-end label if there is enough room for it.
                int total = niceTicks + (remainder != 0 && remainder * 10 >= max ? 1 : 0);
                if (total < 5 || total > 9) continue;
                int score = Math.abs(total - 6);
                if (score < bestScore || (score == bestScore && total < bestTicks)) {
                    bestScore = score;
                    bestTicks = total;
                    bestStep = step;
                }
            }
            if (magnitude > max / 10) break;
        }
        return bestStep;
    }
}
