package kubatech.loaders;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class ArcFurnaceElectrodeTest {

    @Test
    void usedDurabilityReadsTheDurabilityTag() {
        ItemStack stack = new ItemStack(new Item());
        assertEquals(0, ArcFurnaceElectrode.usedDurability(stack));
        stack.stackTagCompound = new NBTTagCompound();
        stack.stackTagCompound.setInteger("durability", 42);
        assertEquals(42, ArcFurnaceElectrode.usedDurability(stack));
    }
}
