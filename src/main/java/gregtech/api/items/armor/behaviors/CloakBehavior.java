package gregtech.api.items.armor.behaviors;

import java.util.List;
import java.util.Set;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.gtnhlib.keybind.SyncedKeybind;

import gregtech.api.items.armor.ArmorActionManager;
import gregtech.api.items.armor.ArmorContext;

public class CloakBehavior implements IArmorBehavior {

    public static final CloakBehavior INSTANCE = new CloakBehavior();

    private static final double EU_PER_TICK = 8;
    private static final int INVISIBILITY_DURATION_TICKS = 40;
    private static final int INVISIBILITY_REFRESH_TICKS = 20;
    private static final int TARGET_CHECK_INTERVAL = 10;
    private static final double TARGET_CHECK_RANGE = 32;

    protected CloakBehavior() {}

    @Override
    public BehaviorName getName() {
        return BehaviorName.Cloak;
    }

    @Override
    public void onKeyPressed(@NotNull ArmorContext context, SyncedKeybind keyPressed, boolean isDown) {
        if (!isDown) return;

        context.toggleBehavior(BehaviorName.Cloak);
    }

    @Override
    public Set<SyncedKeybind> getListenedKeys(@NotNull ArmorContext context) {
        return ArmorActionManager.getKeybindsForBehavior(getName());
    }

    @Override
    public void onArmorTick(@NotNull ArmorContext context) {
        if (context.isRemote()) return;

        EntityPlayer player = context.getPlayer();
        boolean cloaked = context.isBehaviorActive(BehaviorName.Cloak) && context.drainEnergy(EU_PER_TICK);

        if (cloaked) {
            applyInvisibility(player);
            if (player.ticksExisted % TARGET_CHECK_INTERVAL == 0) loseNearbyMobs(player);
        } else {
            removeCloakInvisibility(player);
        }
    }

    @Override
    public void onArmorUnequip(@NotNull ArmorContext context) {
        removeCloakInvisibility(context.getPlayer());
    }

    private static void applyInvisibility(EntityPlayer player) {
        PotionEffect effect = player.getActivePotionEffect(Potion.invisibility);
        if (effect != null && effect.getDuration() > INVISIBILITY_REFRESH_TICKS) return;
        player.addPotionEffect(new PotionEffect(Potion.invisibility.id, INVISIBILITY_DURATION_TICKS, 0, true));
    }

    private static void loseNearbyMobs(EntityPlayer player) {
        List<EntityLiving> mobs = player.worldObj.getEntitiesWithinAABB(
            EntityLiving.class,
            player.boundingBox.expand(TARGET_CHECK_RANGE, TARGET_CHECK_RANGE / 2, TARGET_CHECK_RANGE));
        for (EntityLiving mob : mobs) {
            forgetPlayer(mob, player);
        }
    }

    public static void forgetPlayer(EntityLiving mob, EntityPlayer player) {
        if (mob.getAITarget() == player) return;
        if (mob.getAttackTarget() == player) mob.setAttackTarget(null);
        if (mob instanceof EntityCreature creature && creature.getEntityToAttack() == player) {
            creature.setTarget(null);
        }
    }

    private static void removeCloakInvisibility(EntityPlayer player) {
        PotionEffect effect = player.getActivePotionEffect(Potion.invisibility);
        if (isCloakInvisibility(effect)) {
            player.removePotionEffect(Potion.invisibility.id);
        }
    }

    private static boolean isCloakInvisibility(PotionEffect effect) {
        return effect != null && effect.getIsAmbient() && effect.getDuration() <= INVISIBILITY_DURATION_TICKS;
    }
}
