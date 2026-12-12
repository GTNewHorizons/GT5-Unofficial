package gregtech.common.handlers;

import java.util.ArrayList;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import com.kuba6000.mobsinfo.api.IMobExtraInfoProvider;
import com.kuba6000.mobsinfo.api.MobDrop;
import com.kuba6000.mobsinfo.api.MobRecipe;

import cpw.mods.fml.common.Optional;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Mods;

@Optional.Interface(iface = "com.kuba6000.mobsinfo.api.IMobExtraInfoProvider", modid = Mods.ModIDs.MOBS_INFO)
public class AnimalDropHandler implements IMobExtraInfoProvider {

    private static final int PANCREA_DROP_CHANCE = 10;

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.entityLiving instanceof EntityPig || event.entityLiving instanceof EntityCow)) return;
        if (!event.entityLiving.worldObj.getGameRules()
            .getGameRuleBooleanValue("doMobLoot")) return;
        if (event.entityLiving.worldObj.rand.nextInt(PANCREA_DROP_CHANCE) != 0) return;

        EntityItem drop = new EntityItem(
            event.entityLiving.worldObj,
            event.entityLiving.posX,
            event.entityLiving.posY,
            event.entityLiving.posZ,
            ItemList.Pancrea.get(1));
        drop.delayBeforeCanPickup = 10;
        event.drops.add(drop);
    }

    @Override
    @Optional.Method(modid = Mods.ModIDs.MOBS_INFO)
    public void provideExtraDropsInformation(String entityString, ArrayList<MobDrop> drops, MobRecipe recipe) {
        if (!(recipe.entity instanceof EntityPig || recipe.entity instanceof EntityCow)) return;
        drops.add(
            MobDrop.create(ItemList.Pancrea.get(1))
                .withChance(1d / PANCREA_DROP_CHANCE));
    }
}
