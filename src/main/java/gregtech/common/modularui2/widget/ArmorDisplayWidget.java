package gregtech.common.modularui2.widget;

import net.minecraft.entity.EntityLivingBase;

import org.jetbrains.annotations.NotNull;
import org.lwjgl.opengl.GL11;

import com.cleanroommc.modularui.api.GuiAxis;
import com.cleanroommc.modularui.api.widget.Interactable;
import com.cleanroommc.modularui.drawable.Stencil;
import com.cleanroommc.modularui.screen.viewport.ModularGuiContext;
import com.cleanroommc.modularui.theme.WidgetThemeEntry;
import com.cleanroommc.modularui.utils.Platform;
import com.cleanroommc.modularui.widget.Widget;
import com.cleanroommc.modularui.widgets.EntityDisplayWidget;

import gregtech.common.items.armor.ArmorRenderContext;

public class ArmorDisplayWidget extends Widget<ArmorDisplayWidget> implements Interactable {

    private static final float DEFAULT_YAW = 24F;
    private static final float TILT = 5F;
    private static final float DEGREES_PER_PIXEL = 2F;

    private final EntityDisplayWidget display;
    private float yaw = DEFAULT_YAW;
    private int lastMouseX;

    private float bodyYaw;
    private float rotationYaw;
    private float headYaw;
    private float previousHeadYaw;
    private float pitch;

    public ArmorDisplayWidget(EntityLivingBase wearer) {
        this.display = new EntityDisplayWidget(() -> wearer).preDraw(this::pose)
            .postDraw(this::restore);
    }

    @Override
    public void draw(ModularGuiContext context, WidgetThemeEntry<?> widgetTheme) {
        Stencil.applyAtZero(getArea(), context);
        Platform.setupDrawTex();
        display.drawAtZeroPadded(context, getArea(), widgetTheme.getTheme());
        Stencil.remove();
    }

    @Override
    public @NotNull Result onMousePressed(int mouseButton) {
        lastMouseX = getContext().getMouse(GuiAxis.X);
        return Result.SUCCESS;
    }

    @Override
    public void onMouseDrag(int mouseButton, long timeSinceClick) {
        int mouseX = getContext().getMouse(GuiAxis.X);
        yaw = (yaw - (mouseX - lastMouseX) * DEGREES_PER_PIXEL) % 360F;
        lastMouseX = mouseX;
    }

    private void pose(EntityLivingBase wearer) {
        bodyYaw = wearer.renderYawOffset;
        rotationYaw = wearer.rotationYaw;
        headYaw = wearer.rotationYawHead;
        previousHeadYaw = wearer.prevRotationYawHead;
        pitch = wearer.rotationPitch;
        turn(wearer, yaw, yaw, yaw, yaw, 0F);
        ArmorRenderContext.setDisplayed(true);
        GL11.glColor4f(1F, 1F, 1F, 1F);
        GL11.glRotatef(TILT, 1F, 0F, 0F);
        GL11.glTranslatef(0F, wearer.yOffset, 0F);
    }

    private void restore(EntityLivingBase wearer) {
        ArmorRenderContext.setDisplayed(false);
        turn(wearer, bodyYaw, rotationYaw, headYaw, previousHeadYaw, pitch);
    }

    private static void turn(EntityLivingBase wearer, float bodyYaw, float rotationYaw, float headYaw,
        float previousHeadYaw, float pitch) {
        wearer.renderYawOffset = bodyYaw;
        wearer.rotationYaw = rotationYaw;
        wearer.rotationYawHead = headYaw;
        wearer.prevRotationYawHead = previousHeadYaw;
        wearer.rotationPitch = pitch;
    }
}
