package gregtech.common.render.items;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;

import gregtech.common.render.ModificationTableRenderer;

public class ModificationTableItemRenderer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return switch (helper) {
            case ENTITY_ROTATION, ENTITY_BOBBING, EQUIPPED_BLOCK, INVENTORY_BLOCK -> true;
            default -> false;
        };
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        GL11.glPushMatrix();
        if (type != ItemRenderType.ENTITY) {
            GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        }
        float scale = type == ItemRenderType.INVENTORY ? 0.88F : 0.9F;
        GL11.glScalef(scale, scale, scale);
        GL11.glRotatef(type == ItemRenderType.EQUIPPED_FIRST_PERSON ? 90F : 180F, 0F, 1F, 0F);
        GL11.glTranslatef(0F, -0.62F, 0F);
        GL11.glScalef(1F / 16F, 1F / 16F, 1F / 16F);
        ModificationTableRenderer.renderItem();
        GL11.glPopMatrix();
    }
}
