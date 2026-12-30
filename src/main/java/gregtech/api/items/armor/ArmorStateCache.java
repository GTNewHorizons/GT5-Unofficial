package gregtech.api.items.armor;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

public final class ArmorStateCache {

    private static final Cache<NBTTagCompound, ArmorState> CACHE = CacheBuilder.newBuilder()
        .weakKeys()
        .maximumSize(512)
        .build();

    private ArmorStateCache() {}

    public static ArmorState get(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return ArmorState.load(stack);
        ArmorState state = CACHE.getIfPresent(tag);
        if (state == null) {
            state = ArmorState.load(stack);
            CACHE.put(tag, state);
        }
        return state;
    }
}
