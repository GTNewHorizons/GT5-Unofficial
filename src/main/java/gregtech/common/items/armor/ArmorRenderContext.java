package gregtech.common.items.armor;

import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.items.armor.behaviors.BehaviorName;

@SideOnly(Side.CLIENT)
public final class ArmorRenderContext {

    private Entity entity;
    private float ticks;
    private float scale;
    private boolean newTick;
    private Predicate<BehaviorName> activeBehaviors = behavior -> false;

    void update(Entity entity, float ticks, float scale, boolean newTick) {
        this.entity = entity;
        this.ticks = ticks;
        this.scale = scale;
        this.newTick = newTick;
    }

    void setActiveBehaviors(Predicate<BehaviorName> activeBehaviors) {
        this.activeBehaviors = activeBehaviors;
    }

    public Entity entity() {
        return entity;
    }

    public float ticks() {
        return ticks;
    }

    public float scale() {
        return scale;
    }

    public boolean isNewTick() {
        return newTick;
    }

    public boolean isActive(BehaviorName behavior) {
        return activeBehaviors.test(behavior);
    }

    public boolean isFlying() {
        return entity instanceof EntityPlayer player && player.capabilities.isFlying;
    }

    public boolean isAirborne() {
        if (entity == null) return false;
        if (isFlying()) return true;
        return !entity.onGround && !entity.isInWater();
    }
}
