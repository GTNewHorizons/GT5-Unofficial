package gregtech.api.hazards;

import java.util.Collections;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.Mods;
import gregtech.common.config.Gregtech;

/** Radiation damage and fuel exposure shared by GregTech integrations. */
public final class Radiation extends Potion {

    /** Registered during GregTech preinitialization. */
    public static Radiation INSTANCE;

    private static final DamageSource DAMAGE = new DamageSource("gregtech.radiation").setDamageBypassesArmor();

    public Radiation() {
        super(availablePotionId(), true, 0x4E9331);
        setPotionName("potion.gregtech.radiation");
        setIconIndex(6, 0);
        INSTANCE = this;
        MinecraftForge.EVENT_BUS.register(this);
    }

    private static int availablePotionId() {
        int id = Gregtech.general.radiationPotionId;
        if (id < 0 || id >= Potion.potionTypes.length || Potion.potionTypes[id] != null) {
            throw new IllegalStateException(
                "GregTech radiation potion ID " + id
                    + " is unavailable. Set general.radiationPotionId in GregTech/GregTech.cfg to a free potion ID");
        }
        return id;
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        // Carried fuel refreshes the duration every tick, so check the entity's age in performEffect
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.worldObj.isRemote || !Potion.poison.isReady(entity.ticksExisted, amplifier)) return;
        // Each complete group of 100 amplifier levels adds 1 HP
        entity.attackEntityFrom(DAMAGE, 0.5f + amplifier / 100);
    }

    /** Applies fuel exposure with no curative items. */
    public void applyTo(EntityLivingBase entity, int duration, int amplifier) {
        PotionEffect effect = new PotionEffect(id, duration, amplifier);
        effect.setCurativeItems(Collections.emptyList());
        entity.addPotionEffect(effect);
    }

    @SubscribeEvent
    public void onItemUseFinish(PlayerUseItemEvent.Finish event) {
        if (event.entityPlayer.worldObj.isRemote) return;
        PotionEffect effect = event.entityPlayer.getActivePotionEffect(this);
        if (effect == null || event.item.getItem() != GameRegistry.findItem(Mods.CropsNH.ID, "gaiaWart")) return;
        int remaining = effect.getDuration() - 600;
        event.entityPlayer.removePotionEffect(id);
        if (remaining > 0) {
            event.entityPlayer.addPotionEffect(new PotionEffect(id, remaining, effect.getAmplifier()));
        }
    }
}
