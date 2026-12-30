package gregtech.common.render.items;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

public class MachineItemRenderer implements IItemRenderer {

    private final Map<Integer, IItemRenderer> renderers = new HashMap<>();

    public MachineItemRenderer register(int metaTileEntityId, IItemRenderer renderer) {
        renderers.put(metaTileEntityId, renderer);
        return this;
    }

    private IItemRenderer get(ItemStack item) {
        return item == null ? null : renderers.get(item.getItemDamage());
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        IItemRenderer renderer = get(item);
        return renderer != null && renderer.handleRenderType(item, type);
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        IItemRenderer renderer = get(item);
        return renderer != null && renderer.shouldUseRenderHelper(type, item, helper);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        IItemRenderer renderer = get(item);
        if (renderer != null) renderer.renderItem(type, item, data);
    }
}
